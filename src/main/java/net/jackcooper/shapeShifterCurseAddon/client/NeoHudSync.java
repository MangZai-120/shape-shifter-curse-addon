package net.jackcooper.shapeShifterCurseAddon.client;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.jackcooper.shapeShifterCurseAddon.client.hud.CollapsePenaltyClient;
import net.jackcooper.shapeShifterCurseAddon.network.NeoHudPacket;
import net.jackcooper.shapeShifterCurseAddon.network.NeoNetwork;
import net.jackcooper.shapeShifterCurseAddon.spell.NeoModel.Profile;
import net.jackcooper.shapeShifterCurseAddon.spell.NeoState;
import net.jackcooper.shapeShifterCurseAddon.spell.PlayerSpellMastery;
import net.jackcooper.shapeShifterCurseAddon.util.FormIdentifiers;
import net.jackcooper.shapeShifterCurseAddon.util.FormUtils;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.util.Identifier;

import java.util.Objects;

/** Maintains the client's HUD baseline for the current world and player instance. */
final class NeoHudSync {
    private static final NeoHudPacket.Receiver RECEIVER = new NeoHudPacket.Receiver();
    private static ClientWorld hudWorld;
    private static ClientPlayerEntity hudPlayer;
    private static long lastResync = Long.MIN_VALUE;
    private static int failureFlash;
    private static int resetFlash;

    private NeoHudSync() {}

    static void registerReceivers() {
        ClientPlayNetworking.registerGlobalReceiver(NeoNetwork.HUD, (client, handler, buf, sender) -> {
            NbtCompound state = buf.readNbt();
            client.execute(() -> {
                if (client.getNetworkHandler() != handler) return;
                ensureWorld(client);
                accept(state);
            });
        });
        ClientPlayNetworking.registerGlobalReceiver(NeoNetwork.HUD_V2, (client, handler, buf, sender) -> {
            NeoHudPacket.Update update = NeoHudPacket.read(buf);
            client.execute(() -> {
                if (client.getNetworkHandler() != handler) return;
                ensureWorld(client);
                if (update.full() && client.world != null && client.player != null
                        && (!client.world.getRegistryKey().getValue().toString().equals(update.values().getString("Dimension"))
                        || client.player.getId() != update.values().getInt("PlayerId"))) return;

                var result = RECEIVER.accept(update);
                if (result == NeoHudPacket.Receiver.Result.APPLIED) {
                    accept(RECEIVER.state());
                } else if (result == NeoHudPacket.Receiver.Result.MISSING_BASE) {
                    long now = System.nanoTime();
                    if ((lastResync == Long.MIN_VALUE || now - lastResync >= 1_000_000_000L)
                            && ClientPlayNetworking.canSend(NeoNetwork.HUD_RESYNC_V2)) {
                        lastResync = now;
                        ClientPlayNetworking.send(NeoNetwork.HUD_RESYNC_V2, PacketByteBufs.empty());
                    }
                }
            });
        });
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> {
            CollapsePenaltyClient.clear();
            reset(null, null);
            NeoResearchClient.disconnect();
        });
    }

    private static void ensureWorld(MinecraftClient client) {
        if (hudWorld != client.world || hudPlayer != client.player) {
            reset(client.world, client.player);
        }
    }

    private static void reset(ClientWorld world, ClientPlayerEntity player) {
        hudWorld = world;
        hudPlayer = player;
        RECEIVER.clear();
        NeoClient.hud = new NbtCompound();
        failureFlash = 0;
        resetFlash = 0;
        lastResync = Long.MIN_VALUE;
    }

    private static void accept(NbtCompound state) {
        if (state == null) {
            NeoClient.hud = new NbtCompound();
            return;
        }
        NbtCompound previous = NeoClient.hud;
        if (previous.contains("Form")) {
            boolean newResult = !state.getString("ResultId").equals(previous.getString("ResultId"))
                    || !state.getString("Result").equals(previous.getString("Result"));
            if (newResult && state.getString("Result").equals("failed")) failureFlash = 20;
            if (!state.getString("Form").equals(previous.getString("Form")) && state.getDouble("C") == 0) resetFlash = 20;
        }
        NeoClient.data.burden = state.getDouble("C");
        NeoClient.data.recovery = state.getInt("Recovery");
        NeoClient.data.spellbookMasteryExpTen = state.getInt("MasteryExpTen");
        PlayerSpellMastery.acceptClientExperience(NeoClient.data.spellbookMasteryExpTen);
        NeoClient.data.form = state.getString("Form");
        if (!Objects.equals(previous.get("Profile"), state.get("Profile"))) {
            NeoClient.profile = NeoState.JSON.fromJson(state.getString("Profile"), Profile.class);
        }
        NeoClient.hud = state;
    }

    static void tick(MinecraftClient client) {
        ensureWorld(client);
        CollapsePenaltyClient.tick(client);
        NeoClient.hud.putBoolean("RecentFailure", failureFlash > 0);
        NeoClient.hud.putBoolean("RecentReset", resetFlash > 0);
        if (failureFlash > 0) failureFlash--;
        if (resetFlash > 0) resetFlash--;
    }

    static double frostMultiplier(PlayerEntity player) {
        Identifier form = FormUtils.getCurrentFormId(player);
        NbtCompound state = NeoClient.hud;
        if (form == null || !form.toString().equals(state.getString("Form"))) return 1;
        double multiplier = state.contains("FrostSpellMultiplier") ? state.getDouble("FrostSpellMultiplier") : 1;
        if (!Double.isFinite(multiplier) || multiplier < 0 || multiplier > 1) return 1;
        if (FormIdentifiers.SNOW_FOX_FROSTSPINE.equals(form)) return multiplier;
        if (FormIdentifiers.SNOW_FOX_SP.equals(form) && player.getWorld().getTime() < state.getLong("FrostReadyUntil")) {
            return multiplier;
        }
        return 1;
    }

    static long novaQuickUntil(PlayerEntity player) {
        Identifier form = FormUtils.getCurrentFormId(player);
        NbtCompound state = NeoClient.hud;
        if (!FormIdentifiers.OCELOT_NOVA.equals(form) || !form.toString().equals(state.getString("Form"))) return 0;
        long until = state.getLong("NovaQuickCastUntil");
        return player.getWorld().getTime() < until ? until : 0;
    }
}
