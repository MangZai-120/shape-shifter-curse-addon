package net.jackcooper.shapeShifterCurseAddon.client;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.jackcooper.shapeShifterCurseAddon.ability.BoughStance;
import net.jackcooper.shapeShifterCurseAddon.ability.BoughTailStrike;
import net.jackcooper.shapeShifterCurseAddon.forms.BoughForm;
import net.jackcooper.shapeShifterCurseAddon.util.AbilityUseGuard;
import net.minecraft.util.Hand;
import net.minecraft.util.Identifier;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.hit.HitResult;
import net.onixary.shapeShifterCurseFabric.client.ShapeShifterCurseFabricClient;
import net.onixary.shapeShifterCurseFabric.render.form_render.FormRenderUtils;
import net.fabricmc.fabric.api.resource.ResourceManagerHelper;
import net.minecraft.resource.ResourceType;

public final class BoughClient {
    private static boolean stanceKeyDown;
    private static PlayerEntity lastAttacker;
    private static int nextTailAttack;

    private BoughClient() {}

    public static void register() {
        BoughBladeParticle.register();
        BoughParryVisual.register();
        ResourceManagerHelper.get(ResourceType.CLIENT_RESOURCES)
                .registerReloadListener(BoughClips.INSTANCE);
        ResourceManagerHelper.get(ResourceType.CLIENT_RESOURCES)
                .registerReloadListener(BoughAttachments.INSTANCE);
        FormRenderUtils.register_MAS(BoughForm.ID, BoughAnimation::new);
        ClientTickEvents.END_WORLD_TICK.register(BoughAnimation::tickMotion);
        ClientTickEvents.END_WORLD_TICK.register(BoughBindingRootsRenderer::tickParticles);
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (lastAttacker != client.player) lastAttacker = null;
            boolean down = client.player != null && client.currentScreen == null && BoughStance.isBough(client.player)
                    && ShapeShifterCurseFabricClient.useActiveSkill3PowerKeybind.isPressed()
                    && !AbilityUseGuard.blocked(client.player);
            if (down && !stanceKeyDown) ClientPlayNetworking.send(BoughStance.TOGGLE, PacketByteBufs.empty());
            stanceKeyDown = down;
        });
        ClientPlayNetworking.registerGlobalReceiver(BoughStance.STANCE_CHANGED, (client, handler, buf, sender) -> {
            boolean prone = buf.readBoolean();
            client.execute(() -> {
                if (client.getNetworkHandler() != handler || client.player == null) return;
                BoughStance.stanceChanged(client.player, prone);
                lastAttacker = null;
            });
        });
        registerAnimation(BoughStance.ANIMATE, false);
        registerAnimation(BoughStance.ANIMATED_TRAIL, true);
    }

    private static void registerAnimation(Identifier channel, boolean animatedTrail) {
        ClientPlayNetworking.registerGlobalReceiver(channel, (client, handler, buf, sender) -> {
            int id = buf.readVarInt();
            int attack = buf.readUnsignedByte();
            float sweepPitch = buf.readableBytes() >= Float.BYTES ? buf.readFloat() : 0f;
            client.execute(() -> {
                if (client.world == null || !(client.world.getEntityById(id) instanceof PlayerEntity player)
                        || attack < 1 || attack > BoughStance.HAND_3) return;
                if (player == client.player && attack <= 3) {
                    BoughStance.consumeThrust(player);
                    lastAttacker = player;
                    nextTailAttack = player.age + BoughStance.TAIL_RECOVERY_TICKS;
                }
                BoughAnimation.attack(player, attack, sweepPitch);
                if (animatedTrail && attack <= 3) BoughAnimation.startTrail(player);
            });
        });
    }

    public static void handAttackInput(MinecraftClient client) {
        var player = client.player;
        if (player != null && !player.isSpectator() && !player.isUsingItem() && BoughStance.hasHandAttack(player)
                && client.crosshairTarget != null && client.crosshairTarget.getType() != HitResult.Type.BLOCK) {
            ClientPlayNetworking.send(BoughStance.HAND_SWING, PacketByteBufs.empty());
        }
    }

    // Leave target selection and the actual hit to Minecraft, including Fabric's attack callbacks.
    public static boolean blocksAttack(MinecraftClient client) {
        if (client.player == null || client.player.isSpectator() || !BoughStance.hasTailAttack(client.player)
                || client.interactionManager == null || client.interactionManager.isBreakingBlock()
                || client.player.isRiding() || client.player.isUsingItem()) return false;
        HitResult target = client.crosshairTarget;
        if (target == null) return false;
        boolean beyondVanillaReach = target.getType() == HitResult.Type.BLOCK;
        if (beyondVanillaReach && (client.player.getAttackCooldownProgress(0) < 1f || !BoughTailStrike.hasThrustTarget(client.player))) return false;
        if (lastAttacker == client.player && client.player.age < nextTailAttack) return true;
        lastAttacker = client.player;
        // A click that reaches the server just before recovery ends can retry on the next input.
        // Only an accepted swing above starts the full local recovery.
        nextTailAttack = client.player.age + 2;
        if (target.getType() == HitResult.Type.MISS || beyondVanillaReach) {
            ClientPlayNetworking.send(BoughStance.MISS, PacketByteBufs.empty());
            if (beyondVanillaReach) {
                client.player.resetLastAttackedTicks();
                client.player.swingHand(Hand.MAIN_HAND);
                return true;
            }
        }
        return false;
    }
}
