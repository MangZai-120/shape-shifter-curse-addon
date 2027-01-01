package net.jackcooper.shapeShifterCurseAddon.client;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.jackcooper.shapeShifterCurseAddon.ability.FrostSpikeManager;
import net.jackcooper.shapeShifterCurseAddon.network.FrostThornSync;
import net.jackcooper.shapeShifterCurseAddon.network.SscAddonNetworking;
import net.jackcooper.shapeShifterCurseAddon.skill.FormSkillLoadout;
import net.jackcooper.shapeShifterCurseAddon.skill.FormSkills;
import net.jackcooper.shapeShifterCurseAddon.util.AbilityUseGuard;
import net.jackcooper.shapeShifterCurseAddon.util.EntityDisplayClock;
import net.jackcooper.shapeShifterCurseAddon.util.FormIdentifiers;
import net.jackcooper.shapeShifterCurseAddon.util.FormUtils;
import net.minecraft.client.MinecraftClient;

@Environment(EnvType.CLIENT)
public final class FrostSpikeClient {
    private static boolean primaryDown;
    private static boolean waitForPrimaryRelease;
    private static boolean secondaryDown;
    private static boolean holdingForge;
    private static boolean forgeOnPrimary;
    private static boolean waitForSecondaryRelease;

    private static boolean recoveryPaused;
    private static int readySlots;
    private static int duration;
    private static int[] progress;
    private static long anchor;

    private FrostSpikeClient() {}

    static void clearSlots() {
        FrostForgeReticle.clear();
        recoveryPaused = false;
        readySlots = 0;
        progress = null;
    }

    public static boolean hasHoverThorn() {
        return readySlots != 0;
    }

    static boolean ready(int slot) {
        return (readySlots & (1 << slot)) != 0;
    }

    static float recovery(int slot, long now, float tickDelta) {
        if (progress == null || progress[slot] == 0) return 0;
        float ticks = progress[slot];
        if (!recoveryPaused) ticks += tickDelta + EntityDisplayClock.elapsed(now, anchor);
        return Math.min(1, ticks / duration);
    }

    public static void register() {
        FrostForgeReticle.register();
        ClientPlayNetworking.registerGlobalReceiver(FrostThornSync.ID, (client, handler, buf, response) -> {
            var dimension = buf.readIdentifier();
            int owner = buf.readVarInt();
            if (owner < 0 || buf.readableBytes() != 2 + FrostSpikeManager.MAX_THORNS) return;
            int flags = buf.readUnsignedByte();
            if ((flags & ~(FrostThornSync.SLOT_MASK | FrostThornSync.PAUSED)) != 0) return;
            int ready = flags & FrostThornSync.SLOT_MASK;
            int interval = buf.readUnsignedByte();
            int[] ticks = new int[FrostSpikeManager.MAX_THORNS];
            for (int i = 0; i < ticks.length; i++) {
                ticks[i] = buf.readUnsignedByte();
                if (ticks[i] > interval || (ticks[i] > 0 && (ready & (1 << i)) != 0)) return;
            }
            AbilityVisualLifecycle.receiveOwner(client, handler, dimension, owner, () -> {
                recoveryPaused = (flags & FrostThornSync.PAUSED) != 0;
                if (!recoveryPaused) FrostForgeReticle.clear();
                readySlots = ready;
                duration = interval;
                progress = ticks;
                anchor = client.world.getTime();
                int growing = 0;
                if (!recoveryPaused) {
                    for (int i = 0; i < ticks.length; i++) if (ticks[i] > 0) growing |= 1 << i;
                }
                FrostSpikeChargeClientState.update(client.player.getUuid(), growing, ready);
            });
        });
        AbilityVisualLifecycle.onDisconnect((handler, client) -> {
            reset();
            waitForPrimaryRelease = waitForSecondaryRelease = false;
        });
        ClientTickEvents.END_CLIENT_TICK.register(FrostSpikeClient::onClientTick);
    }

    private static void reset() {
        primaryDown = secondaryDown = holdingForge = false;
    }

    static void onWorldChange() {
        // 旧世界的按键不能在新世界补发点按或强化冰锥。两槽分别等到松手。
        waitForPrimaryRelease |= primaryDown;
        waitForSecondaryRelease |= secondaryDown;
        reset();
    }

    private static void onClientTick(MinecraftClient client) {
        var player = client.player;
        var form = FormIdentifiers.SNOW_FOX_FROSTSPINE;
        if (player == null || client.world == null || !FormUtils.isForm(player, form)) {
            reset();
            return;
        }
        // 切换世界的加载界面会让 slotPressed 返回 false，此时尚不能认定已松键。
        if ((waitForPrimaryRelease || waitForSecondaryRelease)
                && (client.currentScreen != null || AbilityUseGuard.blocked(player))) return;
        var pair = FormSkills.LOADOUT.get(player).equipped(form);
        boolean primary = SscAddonKeybindings.slotPressed(form.getPath(), true);
        boolean secondary = SscAddonKeybindings.slotPressed(form.getPath(), false);
        if (waitForPrimaryRelease) {
            waitForPrimaryRelease = primary;
            primary = false;
        }
        if (waitForSecondaryRelease) {
            waitForSecondaryRelease = secondary;
            secondary = false;
        }
        if (primary && !primaryDown) press(pair.primary(), true);
        if (secondary && !secondaryDown) press(pair.secondary(), false);
        // 只由起手的物理按键结束凝棘，另一槽的点按及松开都不应提前发射。
        if (holdingForge && !(forgeOnPrimary ? primary : secondary)) {
            var sample = FrostForgeReticle.displayedSample();
            var buf = PacketByteBufs.create();
            if (sample != null) {
                buf.writeInt(sample.arrayId());
                buf.writeInt(sample.previousTick());
                buf.writeInt(sample.tick());
                buf.writeFloat(sample.delta());
            }
            ClientPlayNetworking.send(SscAddonNetworking.PACKET_FROST_FORGE_RELEASE, buf);
            FrostForgeReticle.clear();
            holdingForge = false;
        }
        primaryDown = primary;
        secondaryDown = secondary;
    }

    private static void press(String skill, boolean primary) {
        switch (skill) {
            case FormSkillLoadout.FROST_FORGE -> {
                if (!holdingForge && hasHoverThorn()) {
                    holdingForge = true;
                    forgeOnPrimary = primary;
                    SscAddonNetworking.sendEmpty(SscAddonNetworking.PACKET_FROST_FORGE_START);
                }
            }
            case FormSkillLoadout.FROST_SPIKES -> SscAddonNetworking.sendEmpty(SscAddonNetworking.PACKET_FROST_SPIKE_FIRE);
            case FormSkillLoadout.HUNT_MARK -> SscAddonNetworking.sendEmpty(SscAddonNetworking.PACKET_HUNT_MARK);
            case FormSkillLoadout.SUSPENDED_THORN -> SscAddonNetworking.sendEmpty(SscAddonNetworking.PACKET_SUSPENDED_THORN);
            default -> throw new IllegalStateException("Unexpected Frostspine skill: " + skill);
        }
    }

    public static boolean isForging() {
        return recoveryPaused;
    }
}
