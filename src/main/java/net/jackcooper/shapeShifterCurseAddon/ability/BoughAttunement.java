package net.jackcooper.shapeShifterCurseAddon.ability;

import com.google.common.collect.MapMaker;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.jackcooper.shapeShifterCurseAddon.compat.FormPerks;
import net.jackcooper.shapeShifterCurseAddon.cooldown.SkillCooldowns;
import net.jackcooper.shapeShifterCurseAddon.forms.BoughForm;
import net.jackcooper.shapeShifterCurseAddon.spell.DomainManager;
import net.jackcooper.shapeShifterCurseAddon.spell.banishment.BanishmentInteractions;
import net.jackcooper.shapeShifterCurseAddon.util.AbilityUseGuard;
import net.jackcooper.shapeShifterCurseAddon.util.WhitelistUtils;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.damage.DamageTypes;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.projectile.ArrowEntity;
import net.minecraft.entity.projectile.ProjectileEntity;
import net.minecraft.entity.projectile.SpectralArrowEntity;
import net.minecraft.entity.projectile.TridentEntity;
import net.minecraft.item.BowItem;
import net.minecraft.item.CrossbowItem;
import net.minecraft.item.ItemStack;
import net.minecraft.item.TridentItem;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.onixary.shapeShifterCurseFabric.additional_power.ActionOnCombatHitPower;

import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** Combat opportunities belong to one live player. SkillCooldowns owns the persistent timers. */
public final class BoughAttunement {
    private static final int SEED_TICKS = 100, PREPARE_TICKS = 80, COUNTER_TICKS = 60;
    private static final int SEED_COOLDOWN = 200, BLOOM_COOLDOWN = 200, RIPOSTE_COOLDOWN = 160;
    private static final Map<ServerPlayerEntity, BoughAttunement> ACTIVE = new MapMaker().weakKeys().makeMap();

    private record Mark(UUID target, long until) {}

    private Mark seed, preparation, riposte;
    private long bloomUntil;
    private Volley volley;

    private BoughAttunement() {}

    public static void clear(ServerPlayerEntity player) {
        ACTIVE.remove(player);
    }

    private static boolean enemy(ServerPlayerEntity player, LivingEntity target) {
        return player.isAlive() && !player.isSpectator() && player.getWorld() == target.getWorld()
                && !player.isTeammate(target) && !player.isConnectedThroughVehicle(target)
                && AbilityUseGuard.enemy(player, target) && !NightmareDreamManager.isBlocked(player, target);
    }

    private static float bonus(ServerPlayerEntity player, Entity target, Mark counter) {
        return target.getUuid().equals(counter.target) && FormPerks.has(player, FormPerks.BARB) ? 4 : 2;
    }

    /** Check eligibility before damage so a killing blow can count. Commit only on a successful hit. */
    public record Impact(float bonus, float healthBefore, Runnable onHit) {
        private Impact(float bonus, LivingEntity target, Runnable onHit) {
            this(bonus, ActionOnCombatHitPower.health(target), onHit);
        }

        public void confirm(Entity target) {
            if (ActionOnCombatHitPower.health(target) < healthBefore) onHit.run();
        }
    }

    public static Impact melee(PlayerEntity attacker, Entity target, DamageSource source, boolean tail) {
        if (!(attacker instanceof ServerPlayerEntity player) || !(target instanceof LivingEntity victim)
                || !source.isOf(DamageTypes.PLAYER_ATTACK) || source.getSource() != player || source.getAttacker() != player
                || !BoughStance.isBough(player)) return null;
        boolean seeds = (tail || BoughForm.isStanding(player)) && FormPerks.has(player, FormPerks.SEED);
        boolean counters = FormPerks.has(player, FormPerks.RIPOSTE);
        if ((!seeds && !counters) || !enemy(player, victim)) return null;
        var state = ACTIVE.computeIfAbsent(player, ignored -> new BoughAttunement());
        long now = player.getWorld().getTime();
        Mark ready = counters && state.riposte != null && now < state.riposte.until ? state.riposte : null;
        if (!tail && !seeds && ready == null) return null;
        return new Impact(ready == null ? 0 : bonus(player, victim, ready), victim, () -> {
            if (ACTIVE.get(player) != state || !player.isAlive()) return;
            if (ready != null && state.riposte == ready) state.riposte = null;
            if (tail && counters && BoughStance.recordFirstEnemyHit(player)) {
                state.preparation = new Mark(victim.getUuid(), now + PREPARE_TICKS);
            }
            if (!seeds || SkillCooldowns.remaining(player, FormPerks.SEED.toString()) > 0) return;
            if (!tail) {
                state.seed = new Mark(victim.getUuid(), now + SEED_TICKS);
                player.sendMessage(Text.translatable("ssc_addon.bough.seeded"), true);
            } else if (state.seed != null && now < state.seed.until && victim.getUuid().equals(state.seed.target)) {
                state.seed = null;
                SkillCooldowns.force(player, FormPerks.SEED.toString(), SEED_COOLDOWN);
                BoughWoodFood.restoreWoodHearts(player, 2);
                if (FormPerks.has(player, FormPerks.BLOOM)) state.bloomUntil = now + PREPARE_TICKS;
                player.sendMessage(Text.translatable("ssc_addon.bough.harvested"), true);
            }
        });
    }

    static void parried(ServerPlayerEntity player, ProjectileEntity shot, long contactTick) {
        if (!FormPerks.has(player, FormPerks.RIPOSTE) || DomainManager.blocksTargeting(player, shot)) return;
        Entity shooter = shot.getOwner();
        if (shooter instanceof LivingEntity living && !enemy(player, living)) return;
        var state = ACTIVE.computeIfAbsent(player, ignored -> new BoughAttunement());
        state.preparation = new Mark(shooter instanceof LivingEntity ? shooter.getUuid() : null,
                contactTick + PREPARE_TICKS);
    }

    /** Called only after the server accepts a manual switch from prone to standing. */
    public static void rise(ServerPlayerEntity player) {
        var state = ACTIVE.get(player);
        if (state == null) return;
        long now = player.getWorld().getTime();
        Mark prepared = state.preparation;
        state.preparation = null;
        boolean flowers = now < state.bloomUntil && FormPerks.has(player, FormPerks.BLOOM);
        state.bloomUntil = 0;
        if (flowers) bloom(player);
        if (prepared == null || now >= prepared.until || !FormPerks.has(player, FormPerks.RIPOSTE)
                || SkillCooldowns.remaining(player, FormPerks.RIPOSTE.toString()) > 0) return;
        state.riposte = new Mark(prepared.target, now + COUNTER_TICKS);
        SkillCooldowns.force(player, FormPerks.RIPOSTE.toString(), RIPOSTE_COOLDOWN);
        player.sendMessage(Text.translatable(flowers ? "ssc_addon.bough.riposte_bloom" : "ssc_addon.bough.riposte"), true);
    }

    private static void bloom(ServerPlayerEntity player) {
        flowerParticles(player, player);
        for (ServerPlayerEntity viewer : PlayerLookup.tracking(player)) {
            if (viewer != player && !player.isInvisibleTo(viewer) && !DomainManager.blocksTargeting(viewer, player))
                flowerParticles(player, viewer);
        }
        for (ServerPlayerEntity recipient : player.getServerWorld().getPlayers()) {
            if (!recipient.isAlive() || recipient.isSpectator() || player.squaredDistanceTo(recipient) > 25
                    || recipient.getHealth() >= recipient.getMaxHealth() || !WhitelistUtils.isBuffTarget(player, recipient)
                    || DomainManager.blocksTargeting(player, recipient)
                    || SkillCooldowns.remaining(recipient, FormPerks.BLOOM.toString()) > 0) continue;
            float before = recipient.getHealth();
            BanishmentInteractions.withActor(player, () -> recipient.heal(2));
            if (recipient.getHealth() > before)
                SkillCooldowns.force(recipient, FormPerks.BLOOM.toString(), BLOOM_COOLDOWN);
        }
    }

    private static void flowerParticles(ServerPlayerEntity player, ServerPlayerEntity viewer) {
        var world = player.getServerWorld();
        world.spawnParticles(viewer, ParticleTypes.CHERRY_LEAVES, false, player.getX(), player.getY() + .4,
                player.getZ(), 22, .58, .19, .58, .04);
        world.spawnParticles(viewer, ParticleTypes.HAPPY_VILLAGER, false, player.getX(), player.getY() + .2,
                player.getZ(), 12, .42, .12, .42, .025);
    }

    /** All arrows emitted by one use of the weapon share a single counter, including Multishot. */
    public static final class Volley {
        private final Mark counter;
        private final boolean trident;
        private final Set<UUID> projectiles = new HashSet<>();
        private long until;

        private Volley(Mark counter, boolean trident) {
            this.counter = counter;
            this.trident = trident;
        }
    }

    static Volley beginVolley(LivingEntity user, ItemStack weapon) {
        if (!(user instanceof ServerPlayerEntity player)) return null;
        var state = ACTIVE.get(player);
        if (state == null || state.riposte == null || player.getWorld().getTime() >= state.riposte.until
                || !FormPerks.has(player, FormPerks.BOWSTRING)) return null;
        boolean trident = weapon.getItem() instanceof TridentItem;
        return trident || weapon.getItem() instanceof BowItem || weapon.getItem() instanceof CrossbowItem
                ? new Volley(state.riposte, trident) : null;
    }

    public static void launched(BoughWeapons.Launch launch, ProjectileEntity shot) {
        Volley group = launch.volley();
        if (group == null || !(launch.shooter() instanceof ServerPlayerEntity player) || shot.getOwner() != player) return;
        if (group.trident ? !(shot instanceof TridentEntity)
                : !(shot instanceof ArrowEntity || shot instanceof SpectralArrowEntity)) return;
        var state = ACTIVE.get(player);
        if (state == null) return;
        if (state.riposte == group.counter) {
            state.riposte = null;
            group.until = player.getWorld().getTime() + COUNTER_TICKS;
            state.volley = group;
        }
        if (state.volley == group) group.projectiles.add(shot.getUuid());
    }

    public static Impact projectile(DamageSource source, LivingEntity target) {
        if (!(source.getAttacker() instanceof ServerPlayerEntity player)
                || !(source.getSource() instanceof ProjectileEntity shot)
                || !(source.isOf(DamageTypes.ARROW) || source.isOf(DamageTypes.TRIDENT))) return null;
        var state = ACTIVE.get(player);
        if (state == null || state.volley == null) return null;
        Volley group = state.volley;
        if (player.getWorld().getTime() >= group.until || !group.projectiles.contains(shot.getUuid())
                || shot.getOwner() != player || !FormPerks.has(player, FormPerks.BOWSTRING) || !enemy(player, target)) return null;
        return new Impact(bonus(player, target, group.counter), target, () -> {
            if (state.volley == group) state.volley = null;
        });
    }
}
