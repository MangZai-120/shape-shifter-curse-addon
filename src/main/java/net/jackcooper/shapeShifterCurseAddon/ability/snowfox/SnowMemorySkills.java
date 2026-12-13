package net.jackcooper.shapeShifterCurseAddon.ability.snowfox;

import static net.jackcooper.shapeShifterCurseAddon.ability.BoughEffectLayers.fromAbility;

import net.fabricmc.fabric.api.entity.event.v1.ServerEntityWorldChangeEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.jackcooper.shapeShifterCurseAddon.event.PlayerSessionCleanup;
import net.jackcooper.shapeShifterCurseAddon.resource.BarKeys;
import net.jackcooper.shapeShifterCurseAddon.resource.ResourceBars;
import net.jackcooper.shapeShifterCurseAddon.skill.FormSkillLoadout;
import net.jackcooper.shapeShifterCurseAddon.spell.DomainManager;
import net.jackcooper.shapeShifterCurseAddon.spell.FrostSpellLink;
import net.jackcooper.shapeShifterCurseAddon.util.AbilityUseGuard;
import net.jackcooper.shapeShifterCurseAddon.util.FormIdentifiers;
import net.jackcooper.shapeShifterCurseAddon.util.FormUtils;
import net.jackcooper.shapeShifterCurseAddon.util.PowerUtils;
import net.jackcooper.shapeShifterCurseAddon.util.WhitelistUtils;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.decoration.ArmorStandEntity;
import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.onixary.shapeShifterCurseFabric.event.SSCEvent;

import java.util.HashSet;
import java.util.Set;

public final class SnowMemorySkills {
    public static final Identifier INPUT = new Identifier("ssc_addon", "snow_memory_input");
    public static final int STOP_BREATH = 0;
    private static final Identifier STATE = new Identifier("ssc_addon", "snow_memory_state");
    private static final Set<ServerPlayerEntity> CASTERS = new HashSet<>();
    // One synced resource carries armor points in the low four bits and three active flags.
    private static final int MANTLE = 15, BREATH = 16, BLADE = 32, SIPHON = 64;

    private SnowMemorySkills() {}

    public static void register() {
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            if (CASTERS.isEmpty()) return;
            for (var player : Set.copyOf(CASTERS)) {
                if (player.isRemoved() || !player.isAlive() || player.isSpectator() || !FormUtils.isSnowFoxSP(player)) {
                    clear(player);
                    continue;
                }
                if (SnowRangedSkills.blade(player) && !FormSkillLoadout.snowRanged(player)) SnowRangedSkills.recall(player);
                SnowMeleeSkills.tick(player);
                SnowRangedSkills.tick(player);
                sync(player);
            }
        });
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
            if (FormUtils.isSnowFoxSP(handler.player)) sync(handler.player);
        });
        ServerEntityWorldChangeEvents.AFTER_PLAYER_CHANGE_WORLD.register((player, from, to) -> clear(player));
        PlayerSessionCleanup.register((handler, server) -> clear(handler.player));
        SSCEvent.FORM_CHANGE_END.register((player, before, after) -> {
            if (player instanceof ServerPlayerEntity serverPlayer
                    && !FormIdentifiers.SNOW_FOX_SP.equals(after.getFormID())) clear(serverPlayer);
        });
        ServerLifecycleEvents.SERVER_STOPPING.register(server -> Set.copyOf(CASTERS).forEach(SnowMemorySkills::clear));
    }

    public static void press(ServerPlayerEntity player, int key) {
        if (!player.isAlive() || player.isSpectator() || player.isSneaking() || AbilityUseGuard.blocked(player)
                || player.currentScreenHandler != player.playerScreenHandler || !FormUtils.isSnowFoxSP(player)) return;
        boolean ranged = FormSkillLoadout.snowRanged(player);
        int index = ranged ? key - FormSkillLoadout.RANGED_START : key;
        if ((index != 2 && index != 3)
                || FormSkillLoadout.slotOf(player, FormIdentifiers.SNOW_FOX_SP, index, ranged) < 0) return;
        if (ranged) SnowRangedSkills.press(player, index);
        else SnowMeleeSkills.press(player, index);
        sync(player);
    }

    public static void stopBreath(ServerPlayerEntity player) {
        if (!SnowMeleeSkills.breathing(player)) return;
        SnowMeleeSkills.releaseBreath(player);
        sync(player);
    }

    private static void clear(ServerPlayerEntity player) {
        if (!CASTERS.remove(player)) return;
        SnowMeleeSkills.clear(player);
        SnowRangedSkills.clear(player);
        if (FormUtils.isSnowFoxSP(player)) PowerUtils.setResourceValueAndSync(player, STATE, 0);
    }

    public static boolean hasActiveCast(ServerPlayerEntity player) {
        return CASTERS.contains(player);
    }

    private static void sync(ServerPlayerEntity player) {
        int state = (int) Math.ceil(SnowMeleeSkills.mantle(player));
        if (SnowMeleeSkills.breathing(player)) state |= BREATH;
        if (SnowRangedSkills.blade(player)) state |= BLADE;
        if (SnowRangedSkills.siphoning(player)) state |= SIPHON;
        if (state == 0) CASTERS.remove(player);
        else CASTERS.add(player);
        PowerUtils.setResourceValueAndSync(player, STATE, state);
    }

    public static int mantlePoints(PlayerEntity player) {
        return PowerUtils.getClientResourceValue(player, STATE) & MANTLE;
    }

    public static boolean active(PlayerEntity player, String skill) {
        int mask = switch (skill) {
            case FormSkillLoadout.SNOW_MANTLE -> MANTLE;
            case FormSkillLoadout.SNOW_BREATH -> BREATH;
            case FormSkillLoadout.SNOW_RECALL -> BLADE;
            case FormSkillLoadout.SNOW_SIPHON -> SIPHON;
            default -> 0;
        };
        return (PowerUtils.getClientResourceValue(player, STATE) & mask) != 0;
    }

    static boolean spend(ServerPlayerEntity player, int cost) {
        if (!ResourceBars.consume(player, BarKeys.SNOW_FOX, cost)) {
            player.sendMessage(Text.translatable("gui.ssc_addon.form_skills.need_frost", cost), true);
            return false;
        }
        PowerUtils.setResourceValueAndSync(player, FormIdentifiers.SNOW_FOX_REGEN_COOLDOWN, 100);
        return true;
    }

    public static boolean enemy(ServerPlayerEntity player, LivingEntity target) {
        return !(target instanceof ArmorStandEntity) && SnowFoxRoll.enemy(player, target)
                && !WhitelistUtils.isProtected(player, target) && !DomainManager.blocksTargeting(player, target);
    }

    static boolean frost(ServerPlayerEntity player, LivingEntity target, StatusEffect effect, int ticks) {
        if (!target.addStatusEffect(fromAbility(new StatusEffectInstance(effect, ticks, 0, false, true, true)), player))
            return false;
        FrostSpellLink.onNativeHit(player, target);
        return true;
    }

    static boolean ownsFrost(ServerPlayerEntity player, LivingEntity target, StatusEffect effect) {
        return SnowRangedSkills.ownsFrost(player, target, effect);
    }
}
