package net.jackcooper.shapeShifterCurseAddon.ability.snowfox;

import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.jackcooper.shapeShifterCurseAddon.SscAddon;
import net.jackcooper.shapeShifterCurseAddon.network.SkillBarSync;
import net.jackcooper.shapeShifterCurseAddon.cooldown.SkillCooldowns;
import net.jackcooper.shapeShifterCurseAddon.mixin.entity.BoughEffectInstanceAccessor;
import net.jackcooper.shapeShifterCurseAddon.resource.BarKeys;
import net.jackcooper.shapeShifterCurseAddon.resource.ResourceBars;
import net.jackcooper.shapeShifterCurseAddon.skill.FormSkillLoadout;
import net.jackcooper.shapeShifterCurseAddon.spell.FrostSpellLink;
import net.jackcooper.shapeShifterCurseAddon.util.AbilityUseGuard;
import net.jackcooper.shapeShifterCurseAddon.util.FormUtils;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.jackcooper.shapeShifterCurseAddon.util.SkillAim;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.Vec3d;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** 回雪与衔霜的二段按键共用原施放，结束时才开始冷却。 */
public final class SnowRangedSkills {
    public static final Identifier PARTICLES = new Identifier("ssc_addon", "snow_blade");
    public static final byte FLIGHT = 0, HOVER = 1, SIPHON_TRAIL = 2;
    static final int RANGE = 16;
    public static final int RECALL_COST = 20;
    static final String RECALL = "ssc_addon:" + FormSkillLoadout.SNOW_RECALL;
    private static final String SIPHON = "ssc_addon:" + FormSkillLoadout.SNOW_SIPHON;
    private static final int SIPHON_DELAY = 20, SIPHON_WINDOW = 80;
    private static final Map<UUID, SnowBlade> BLADES = new HashMap<>();
    private static final Map<UUID, Siphon> SIPHONS = new HashMap<>();

    private SnowRangedSkills() {}

    public interface FrostOwner {
        UUID ssca$frostOwner();
        void ssca$setFrostOwner(UUID owner);
    }

    private record Siphon(long castId, LivingEntity target, long start) {}

    public static boolean blade(ServerPlayerEntity player) { return BLADES.containsKey(player.getUuid()); }
    public static boolean siphoning(ServerPlayerEntity player) { return SIPHONS.containsKey(player.getUuid()); }

    public static boolean ownsFrost(ServerPlayerEntity player, LivingEntity victim, StatusEffect type) {
        StatusEffectInstance effect = victim.getStatusEffect(type);
        return effect != null && !effect.isDurationBelow(0)
                && player.getUuid().equals(((FrostOwner) effect).ssca$frostOwner());
    }

    public static void press(ServerPlayerEntity player, int index) {
        if (!player.isAlive() || player.isSpectator() || AbilityUseGuard.blocked(player)
                || !FormUtils.isSnowFoxSP(player) || !FormSkillLoadout.snowRanged(player)) return;
        if (index == 2) {
            if (blade(player)) {
                recall(player);
                return;
            }
            if (!SkillCooldowns.begin(player, RECALL)) return;
            long castId = SkillCooldowns.currentCastId(player, RECALL);
            if (!SnowMemorySkills.spend(player, RECALL_COST)) {
                SkillCooldowns.aborted(player, RECALL, castId);
                return;
            }
            SkillCooldowns.released(player, RECALL, castId);
            BLADES.put(player.getUuid(), new SnowBlade(player, castId));
        } else if (index == 3) {
            siphon(player);
        }
    }

    public static void recall(ServerPlayerEntity player) {
        SnowBlade blade = BLADES.get(player.getUuid());
        if (blade != null && blade.castId == SkillCooldowns.currentCastId(player, RECALL)) blade.recall(player);
    }

    public static void tick(ServerPlayerEntity player) {
        UUID id = player.getUuid();
        SnowBlade blade = BLADES.get(id);
        if (blade != null && (blade.castId != SkillCooldowns.currentCastId(player, RECALL) || !blade.tick(player))
                && BLADES.remove(id, blade)) {
            if (blade.hovering()) SkillBarSync.clear(player, RECALL);
            SkillCooldowns.ended(player, RECALL, blade.castId);
        }
        Siphon siphon = SIPHONS.get(id);
        if (siphon != null && (siphon.castId != SkillCooldowns.currentCastId(player, SIPHON)
                || player.getWorld().getTime() - siphon.start >= SIPHON_WINDOW)) endSiphon(player, siphon);
    }

    public static void clear(ServerPlayerEntity player) {
        SnowBlade blade = BLADES.remove(player.getUuid());
        if (blade != null) {
            SkillBarSync.clear(player, RECALL);
            SkillCooldowns.cancelled(player, RECALL, blade.castId);
        }
        Siphon siphon = SIPHONS.remove(player.getUuid());
        if (siphon != null) {
            SkillBarSync.clear(player, SIPHON);
            SkillCooldowns.cancelled(player, SIPHON, siphon.castId);
        }
    }

    private static void endSiphon(ServerPlayerEntity player, Siphon siphon) {
        if (SIPHONS.remove(player.getUuid(), siphon)) {
            SkillBarSync.clear(player, SIPHON);
            SkillCooldowns.ended(player, SIPHON, siphon.castId);
        }
    }

    private static LivingEntity aimedTarget(ServerPlayerEntity player) {
        HitResult hit = aim(player, RANGE, true);
        return hit instanceof EntityHitResult entityHit && entityHit.getEntity() instanceof LivingEntity target
                && player.canSee(target) ? target : null;
    }

    /** 选取敌人与瞄准落点均以最近的墙面为界。 */
    public static HitResult aim(ServerPlayerEntity player, double range, boolean enemiesOnly) {
        return SkillAim.raycast(player, range, living -> enemiesOnly
                ? SnowMemorySkills.enemy(player, living) : living.isAlive() && !living.isSpectator());
    }

    private static void siphon(ServerPlayerEntity player) {
        Siphon pending = SIPHONS.get(player.getUuid());
        long now = player.getWorld().getTime();
        if (pending != null) {
            if (pending.castId != SkillCooldowns.currentCastId(player, SIPHON) || now - pending.start >= SIPHON_WINDOW) {
                endSiphon(player, pending);
                return;
            }
            if (now - pending.start < SIPHON_DELAY) {
                player.sendMessage(Text.translatable("message.ssc_addon.snow_siphon.waiting"), true);
                return;
            }
        } else if (!SkillCooldowns.ready(player, SIPHON)) return;

        LivingEntity target = aimedTarget(player);
        if (target == null || pending != null && target != pending.target) {
            player.sendMessage(Text.translatable("message.ssc_addon.snow_siphon.no_target"), true);
            return;
        }
        StatusEffect type = ownsFrost(player, target, SscAddon.FROST_FALL) ? SscAddon.FROST_FALL
                : ownsFrost(player, target, SscAddon.FROST_FREEZE) ? SscAddon.FROST_FREEZE : null;
        // 不用一次免费补霜覆盖别人已经生效的霜降，二段也不能重新挂霜延长窗口。
        if (type == null && (pending != null || target.hasStatusEffect(SscAddon.FROST_FALL))) {
            player.sendMessage(Text.translatable(target.hasStatusEffect(SscAddon.FROST_FALL)
                    ? "message.ssc_addon.snow_siphon.other" : "message.ssc_addon.snow_siphon.no_target"), true);
            return;
        }
        if (pending == null && !SkillCooldowns.begin(player, SIPHON)) return;
        long castId = pending == null ? SkillCooldowns.currentCastId(player, SIPHON) : pending.castId;
        Vec3d center = target.getBoundingBox().getCenter();
        if (type == null) {
            if (!SnowMemorySkills.frost(player, target, SscAddon.FROST_FALL, SIPHON_WINDOW)
                    || !ownsFrost(player, target, SscAddon.FROST_FALL)) {
                SkillCooldowns.aborted(player, SIPHON, castId);
                return;
            }
            SkillCooldowns.released(player, SIPHON, castId);
            SIPHONS.put(player.getUuid(), new Siphon(castId, target, now));
            SkillBarSync.send(player, SIPHON, SIPHON_WINDOW, SIPHON_DELAY);
            player.getServerWorld().spawnParticles(ParticleTypes.SNOWFLAKE, center.x, center.y, center.z, 14, .3, .35, .3, .02);
            SnowFoxSounds.play(player, center, SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME, .65f, 1.3f);
            return;
        }

        if (!takeLayer(target, type)) {
            if (pending == null) SkillCooldowns.aborted(player, SIPHON, castId);
            return;
        }
        if (pending != null) endSiphon(player, pending);
        else SkillCooldowns.completed(player, SIPHON, castId);
        ResourceBars.gain(player, BarKeys.SNOW_FOX, type == SscAddon.FROST_FALL ? 20 : 30);
        FrostSpellLink.onNativeHit(player, target);
        particles(player, SIPHON_TRAIL, center, player.getBoundingBox().getCenter().subtract(center));
        SnowFoxSounds.play(player, center, SoundEvents.BLOCK_GLASS_BREAK, .55f, 1.55f);
        SnowFoxSounds.play(player, player.getPos(), SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME, .8f, 1.8f);
    }

    static boolean takeLayer(LivingEntity target, StatusEffect type) {
        StatusEffectInstance active = target.getStatusEffect(type);
        if (active == null) return false;
        StatusEffectInstance hidden = ((BoughEffectInstanceAccessor) active).ssca$hiddenEffect();
        if (!target.removeStatusEffect(type)) return false;
        while (hidden != null && hidden.isDurationBelow(0)) hidden = ((BoughEffectInstanceAccessor) hidden).ssca$hiddenEffect();
        if (hidden != null && !target.hasStatusEffect(type)) target.setStatusEffect(hidden, null);
        return true;
    }

    static void particles(ServerPlayerEntity player, byte kind, Vec3d center, Vec3d vector) {
        var packet = PacketByteBufs.create();
        packet.writeByte(kind);
        packet.writeDouble(center.x).writeDouble(center.y).writeDouble(center.z);
        packet.writeFloat((float) vector.x).writeFloat((float) vector.y).writeFloat((float) vector.z);
        for (var viewer : PlayerLookup.around(player.getServerWorld(), center, 48)) {
            if (ServerPlayNetworking.canSend(viewer, PARTICLES))
                ServerPlayNetworking.send(viewer, PARTICLES, PacketByteBufs.copy(packet));
        }
    }
}
