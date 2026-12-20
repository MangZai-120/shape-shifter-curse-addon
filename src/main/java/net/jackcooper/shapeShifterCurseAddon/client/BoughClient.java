package net.jackcooper.shapeShifterCurseAddon.client;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.jackcooper.shapeShifterCurseAddon.client.sound.BrainFruitBurrowSound;
import net.jackcooper.shapeShifterCurseAddon.client.model.BoughGeometry;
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
import net.minecraft.item.Item;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.Direction;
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
        BoughAnimation.prepareMotion();
        BrainFruitCamera.register();
        BoughTransformView.register();
        BrainFruitBurrowSound.register();
        BoughBladeParticle.register();
        BoughParryVisual.register();
        BoughPounceMovement.register();
        ResourceManagerHelper.get(ResourceType.CLIENT_RESOURCES)
                .registerReloadListener(BoughClips.INSTANCE);
        ResourceManagerHelper.get(ResourceType.CLIENT_RESOURCES)
                .registerReloadListener(BoughDragRenderer.INSTANCE);
        ResourceManagerHelper.get(ResourceType.CLIENT_RESOURCES)
                .registerReloadListener(BoughAttachments.INSTANCE);
        ResourceManagerHelper.get(ResourceType.CLIENT_RESOURCES)
                .registerReloadListener(BoughGeometry.INSTANCE);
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
        ClientPlayNetworking.registerGlobalReceiver(BoughStance.BLOCK_WORK, (client, handler, buf, sender) -> {
            int id = buf.readVarInt();
            Item item = Item.byRawId(buf.readVarInt());
            client.execute(() -> {
                if (client.getNetworkHandler() == handler && client.world != null
                        && client.world.getEntityById(id) instanceof PlayerEntity player) {
                    if (!OrcafisBabyAnimation.observeMining(player, true, false))
                        BoughAnimation.blockWork(player, item, false);
                }
            });
        });
    }

    private static void registerAnimation(Identifier channel, boolean animatedTrail) {
        ClientPlayNetworking.registerGlobalReceiver(channel, (client, handler, buf, sender) -> {
            int id = buf.readVarInt();
            int stroke = buf.readUnsignedByte();
            float sweepPitch = buf.readableBytes() >= Float.BYTES ? buf.readFloat() : 0f;
            int attack = buf.isReadable() ? buf.readUnsignedByte() : stroke;
            client.execute(() -> {
                if (client.getNetworkHandler() != handler || client.world == null
                        || !(client.world.getEntityById(id) instanceof PlayerEntity player)) return;
                if (attack == BoughStance.POUNCE) {
                    BoughAnimation.pounce(player);
                    return;
                }
                if (attack < 1 || BoughAction.byId(attack) == null) return;
                if (player == client.player && stroke <= 3) {
                    BoughStance.consumeThrust(player);
                    lastAttacker = player;
                    nextTailAttack = BoughStance.startRecovery(player, BoughStance.hammerSlash(attack) || attack == BoughStance.HAMMER_SLAM);
                }
                BoughAnimation.attack(player, attack, sweepPitch);
                if (animatedTrail && stroke <= 3) BoughAnimation.startTrail(player);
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
        if (beyondVanillaReach) {
            if (client.player.getAttackCooldownProgress(0) < 1f) return false;
            if (BoughStance.hammerMounted(client.player)) {
                if (((BlockHitResult)target).getSide() != Direction.UP || !BoughTailStrike.canSlamAt(client.player, target.getPos())) return false;
            } else if (!BoughTailStrike.hasThrustTarget(client.player)) return false;
        }
        if (lastAttacker == client.player && client.player.age < nextTailAttack || BoughStance.hammerRecovering(client.player)) return true;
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
