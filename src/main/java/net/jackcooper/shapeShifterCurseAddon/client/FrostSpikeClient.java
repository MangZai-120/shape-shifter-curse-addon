package net.jackcooper.shapeShifterCurseAddon.client;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.jackcooper.shapeShifterCurseAddon.network.SscAddonNetworking;
import net.jackcooper.shapeShifterCurseAddon.skill.FormSkillLoadout;
import net.jackcooper.shapeShifterCurseAddon.skill.FormSkills;
import net.jackcooper.shapeShifterCurseAddon.util.AbilityUseGuard;
import net.jackcooper.shapeShifterCurseAddon.util.FormIdentifiers;
import net.jackcooper.shapeShifterCurseAddon.util.FormUtils;
import net.minecraft.client.MinecraftClient;
import net.minecraft.util.Util;

@Environment(EnvType.CLIENT)
public final class FrostSpikeClient {
    private static final long HOLD_MS = 250L;
    private static long pressedAt;
    private static String primaryDown;
    private static boolean charging;
    private static boolean secondaryDown;
    private static boolean secondaryCharging;

    private FrostSpikeClient() {}

    public static void register() {
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> reset());
        ClientTickEvents.END_CLIENT_TICK.register(FrostSpikeClient::onClientTick);
    }

    private static void reset() {
        primaryDown = null;
        charging = secondaryDown = secondaryCharging = false;
    }

    private static void onClientTick(MinecraftClient client) {
        var player = client.player;
        var form = FormIdentifiers.SNOW_FOX_FROSTSPINE;
        if (player == null || client.world == null || !FormUtils.isForm(player, form)) {
            reset();
            return;
        }
        var pair = FormSkills.LOADOUT.get(player).equipped(form);
        boolean primary = SscAddonKeybindings.slotPressed(form.getPath(), true);
        boolean secondary = SscAddonKeybindings.slotPressed(form.getPath(), false);
        long now = Util.getMeasuringTimeMs();

        // 长按始终属于物理主槽。短按才按配装分发，长按松手不能误触发第二段。
        if (primary && primaryDown == null) {
            primaryDown = pair.primary();
            pressedAt = now;
        } else if (primary && !charging && now - pressedAt >= HOLD_MS) {
            SscAddonNetworking.sendEmpty(SscAddonNetworking.PACKET_FROST_SPIKE_CHARGE_START);
            charging = true;
        } else if (!primary && primaryDown != null) {
            if (charging) {
                SscAddonNetworking.sendEmpty(SscAddonNetworking.PACKET_FROST_SPIKE_CHARGE_RELEASE);
            } else if (now - pressedAt < HOLD_MS && client.currentScreen == null
                    && !AbilityUseGuard.blocked(player) && primaryDown.equals(pair.primary())) {
                tap(primaryDown);
            }
            primaryDown = null;
            charging = false;
        }

        if (secondary && !secondaryDown) {
            if (FormSkillLoadout.FROST_FORGE.equals(pair.secondary())) {
                if (ClientTickCache.hasHoverThorn()) {
                    secondaryCharging = true;
                    SscAddonNetworking.sendEmpty(SscAddonNetworking.PACKET_FROST_SPIKE_SECONDARY_START);
                }
            } else {
                tap(pair.secondary());
            }
        } else if (!secondary && secondaryCharging) {
            SscAddonNetworking.sendEmpty(SscAddonNetworking.PACKET_FROST_SPIKE_SECONDARY_RELEASE);
            secondaryCharging = false;
        }
        secondaryDown = secondary;
    }

    private static void tap(String skill) {
        switch (skill) {
            case FormSkillLoadout.FROST_SPIKES -> SscAddonNetworking.sendEmpty(SscAddonNetworking.PACKET_FROST_SPIKE_FIRE);
            case FormSkillLoadout.HUNT_MARK -> SscAddonNetworking.sendEmpty(SscAddonNetworking.PACKET_HUNT_MARK);
            case FormSkillLoadout.SUSPENDED_THORN -> SscAddonNetworking.sendEmpty(SscAddonNetworking.PACKET_SUSPENDED_THORN);
            default -> throw new IllegalStateException("Unexpected Frostspine tap: " + skill);
        }
    }

    public static boolean isSecondaryCharging() {
        return secondaryCharging;
    }
}
