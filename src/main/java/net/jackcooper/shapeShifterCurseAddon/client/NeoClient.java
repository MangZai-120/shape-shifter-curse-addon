package net.jackcooper.shapeShifterCurseAddon.client;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.jackcooper.shapeShifterCurseAddon.client.hud.NeoStabilityBar;
import net.jackcooper.shapeShifterCurseAddon.client.hud.NeoStabilityHud;
import net.jackcooper.shapeShifterCurseAddon.client.tutorial.SpellTutorialClient;
import net.jackcooper.shapeShifterCurseAddon.spell.FrostSpellLink;
import net.jackcooper.shapeShifterCurseAddon.spell.NeoModel.Blueprint;
import net.jackcooper.shapeShifterCurseAddon.spell.NeoModel.Coefficients;
import net.jackcooper.shapeShifterCurseAddon.spell.NeoModel.Core;
import net.jackcooper.shapeShifterCurseAddon.spell.NeoModel.Profile;
import net.jackcooper.shapeShifterCurseAddon.spell.NeoModel.Quote;
import net.jackcooper.shapeShifterCurseAddon.spell.NeoModel.Tuning;
import net.jackcooper.shapeShifterCurseAddon.spell.NeoState;
import net.jackcooper.shapeShifterCurseAddon.spell.OcelotSpellLink;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.nbt.NbtCompound;

import java.util.EnumMap;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

public final class NeoClient implements ClientModInitializer {
    // Existing screens and integrations read these published values between client callbacks.
    public static NeoState.PlayerData data = new NeoState.PlayerData();
    public static Profile profile = new Profile(100, 1, 1, 1, 1, true);
    public static final Map<Core, Coefficients> COSTS = new EnumMap<>(Core.class);
    public static final Map<String, Tuning> TUNINGS = new HashMap<>();
    public static final Map<Core, double[]> BOOK_EFFECTS = new EnumMap<>(Core.class);
    public static NbtCompound hud = new NbtCompound();
    public static UUID token;
    public static boolean table;
    public static String rules = "";

    @Override
    public void onInitializeClient() {
        SpellTutorialClient.register();
        AddonItemRendering.registerPotionColors();
        FrostSpellLink.clientMultiplier = NeoHudSync::frostMultiplier;
        OcelotSpellLink.clientQuickUntil = NeoHudSync::novaQuickUntil;
        NeoHudSync.registerReceivers();
        NeoStabilityBar.registerResources();
        ClientTickEvents.END_CLIENT_TICK.register(NeoHudSync::tick);
        HudRenderCallback.EVENT.register(NeoStabilityHud::render);
    }

    public static Tuning tuning(Blueprint blueprint) {
        return NeoResearchClient.tuning(blueprint);
    }

    public static double bodyMastery(Blueprint blueprint) {
        return NeoResearchClient.bodyMastery(blueprint);
    }

    public static double bookPower(Blueprint blueprint) {
        return NeoResearchClient.bookPower(blueprint);
    }

    public static Quote preview(Blueprint blueprint) {
        return NeoResearchClient.preview(blueprint);
    }

    public static void acceptSnapshot(MinecraftClient client, NbtCompound snapshot) {
        NeoResearchClient.acceptSnapshot(snapshot);
    }

    public static void renderPixelBarBeforeChat(DrawContext context, float tickDelta) {
        NeoStabilityBar.renderBeforeChat(context, tickDelta);
    }

    public static String f(double value) {
        return String.format(Locale.ROOT, "%.1f", value);
    }

    public static String pc(double value) {
        return String.format(Locale.ROOT, "%.1f%%", value * 100);
    }
}
