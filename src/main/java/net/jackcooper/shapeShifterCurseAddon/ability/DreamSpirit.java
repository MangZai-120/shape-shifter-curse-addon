package net.jackcooper.shapeShifterCurseAddon.ability;

import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.Comparator;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.fabricmc.fabric.api.entity.event.v1.ServerEntityWorldChangeEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.EntityTrackingEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.jackcooper.shapeShifterCurseAddon.SscAddon;
import net.jackcooper.shapeShifterCurseAddon.cooldown.SkillCooldowns;
import net.jackcooper.shapeShifterCurseAddon.entity.DreamOrbEntity;
import net.jackcooper.shapeShifterCurseAddon.event.PlayerSessionCleanup;
import net.jackcooper.shapeShifterCurseAddon.network.DreamSync;
import net.jackcooper.shapeShifterCurseAddon.power.FailAwareActiveSelfPower;
import net.jackcooper.shapeShifterCurseAddon.skill.FormSkillLoadout;
import net.jackcooper.shapeShifterCurseAddon.sound.AddonSoundRange;
import net.jackcooper.shapeShifterCurseAddon.sound.RegAddonSounds;
import net.jackcooper.shapeShifterCurseAddon.spell.DomainManager;
import net.jackcooper.shapeShifterCurseAddon.spell.SpellDamageSource;
import net.jackcooper.shapeShifterCurseAddon.spell.SpellHitHelper;
import net.jackcooper.shapeShifterCurseAddon.util.AbilityUseGuard;
import net.jackcooper.shapeShifterCurseAddon.util.FormIdentifiers;
import net.jackcooper.shapeShifterCurseAddon.util.FormUtils;
import net.jackcooper.shapeShifterCurseAddon.util.SkillBlocker;
import net.jackcooper.shapeShifterCurseAddon.util.WhitelistUtils;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.damage.DamageTypes;
import net.minecraft.entity.projectile.ProjectileEntity;
import net.minecraft.entity.projectile.ProjectileUtil;
import net.minecraft.registry.tag.DamageTypeTags;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;
import net.onixary.shapeShifterCurseFabric.event.SSCEvent;
import org.jetbrains.annotations.Nullable;

/** A target carries one moth. Only the spirit that placed it can refresh or recall it. */
public final class DreamSpirit {
    public static final int RECALL_LIMIT = 3, LIFETIME = 240, RANGE = 16, FLIGHT_TICKS = 7;
    private static final int PULSE = 60, ORB_RADIUS = 4, ORB_TARGETS = 3;
    private static final String STAR = "ssc_addon:dream_star";
    private static final String CHASE = "ssc_addon:" + FormSkillLoadout.DREAM_CHASE;
    private static final String WAKE = "ssc_addon:" + FormSkillLoadout.DREAM_WAKE;
    private static final Map<ServerPlayerEntity, DreamSpirit> ACTIVE = new IdentityHashMap<>();

    private static final Map<LivingEntity, Opponent> ATTACHED = new IdentityHashMap<>();

    private static final class Opponent {
        long expiresAt;
        long combatUntil;
        float remainder;
    }

    private record ReturnFlight(long arrival, float healing, boolean automatic) {}

    private final ServerPlayerEntity owner;
    private final ServerWorld world;
    private final Map<LivingEntity, Opponent> opponents = new LinkedHashMap<>();
    private final ArrayDeque<ReturnFlight> returns = new ArrayDeque<>();
    private long nextPulse, combatUntil, arrival;
    private long lastMothHitSound = Long.MIN_VALUE;
    private LivingEntity seekerTarget;
    private DreamOrbEntity orb;
    private final LivingEntity[] nearest = new LivingEntity[RECALL_LIMIT];
    private final double[] distances = new double[RECALL_LIMIT];
    private final long[] bar = new long[RECALL_LIMIT];
    private int available;
    private boolean dirty = true;

    private DreamSpirit(ServerPlayerEntity player) {
        owner = player;
        world = player.getServerWorld();
    }

    public static void register() {
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            if (ACTIVE.size() == 1) {
                ACTIVE.values().iterator().next().tick();
            } else if (!ACTIVE.isEmpty()) {
                // Damage and form callbacks can remove spirits while another spirit ticks.
                for (DreamSpirit spirit : List.copyOf(ACTIVE.values())) spirit.tick();
            }
        });
        SSCEvent.FORM_CHANGE_END.register((actor, previous, current) -> {
            if (actor instanceof ServerPlayerEntity p) {
                if (current != null && FormIdentifiers.DREAM_SPIRIT.equals(current.getFormID())) restore(p);
                else clear(p);
            }
        });
        ServerLivingEntityEvents.AFTER_DEATH.register((victim, source) -> {
            if (victim instanceof ServerPlayerEntity p) clear(p);
        });
        PlayerSessionCleanup.register((handler, server) -> clear(handler.player));
        ServerEntityWorldChangeEvents.AFTER_PLAYER_CHANGE_WORLD.register((player, from, to) -> {
            clear(player);
            restore(player);
        });
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> restore(handler.player));
        ServerPlayerEvents.AFTER_RESPAWN.register((previous, player, alive) -> restore(player));
        EntityTrackingEvents.START_TRACKING.register((entity, viewer) -> {
            if (entity instanceof ServerPlayerEntity player) {
                DreamSpirit spirit = ACTIVE.get(player);
                if (spirit != null) spirit.sync(viewer);
            }
        });
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
            ATTACHED.clear();
            ACTIVE.clear();
        });
    }

    private static DreamSpirit get(ServerPlayerEntity p) {
        return ACTIVE.computeIfAbsent(p, DreamSpirit::new);
    }

    private static void restore(ServerPlayerEntity p) {
        if (FormUtils.isForm(p, FormIdentifiers.DREAM_SPIRIT)) get(p).dirty = true;
    }

    private static void clear(ServerPlayerEntity p) {
        DreamSpirit spirit = ACTIVE.remove(p);
        if (spirit == null) return;
        spirit.opponents.forEach((target, foe) -> ATTACHED.remove(target, foe));
        if (spirit.orb != null) spirit.orb.discard();
        if (!p.isRemoved() && p.getWorld() == spirit.world) DreamSync.clear(p);
    }

    /** Called after damage reduction, just before vanilla subtracts absorption. */
    public static float guard(ServerPlayerEntity player, DamageSource source, float mitigated) {
        float limit = player.getAbsorptionAmount() + 4;
        if (mitigated <= limit || !(source.getAttacker() instanceof LivingEntity attacker)
                || !FormUtils.isForm(player, FormIdentifiers.DREAM_SPIRIT)
                || !AbilityUseGuard.enemy(player, attacker) || SkillCooldowns.remaining(player, STAR) > 0)
            return mitigated;
        SkillCooldowns.force(player, STAR, 300);
        get(player).dirty = true;
        AddonSoundRange.playIncludingSource(player, SoundEvents.BLOCK_AMETHYST_CLUSTER_BREAK, .7f, 1.4f);
        return limit;
    }

    private static final class Strike extends DamageSource {
        final boolean automatic;
        float lost;

        Strike(ServerPlayerEntity owner, boolean automatic) {
            super(owner.getDamageSources().create(SpellDamageSource.SPELL_DAMAGE).getTypeRegistryEntry(), owner, owner);
            this.automatic = automatic;
        }
    }

    public static @Nullable DreamSpirit capture(DamageSource source, LivingEntity victim) {
        if (!(source.getAttacker() instanceof ServerPlayerEntity p) || p == victim
                || !FormUtils.isForm(p, FormIdentifiers.DREAM_SPIRIT)) return null;
        if (source instanceof Strike) return ACTIVE.get(p);
        if (!(source.getSource() == p && (source.isOf(DamageTypes.PLAYER_ATTACK)
                || source.isOf(SpellDamageSource.SPELL_DAMAGE)))
                && !(source.isIn(DamageTypeTags.IS_PROJECTILE)
                && source.getSource() instanceof ProjectileEntity projectile && projectile.getOwner() == p)) return null;
        return p.isAlive() && p.getWorld() == victim.getWorld() && AbilityUseGuard.enemy(p, victim) ? get(p) : null;
    }

    public void afterHit(LivingEntity target, DamageSource source, float before) {
        float lost = before - Math.max(0, target.getHealth());
        if (!Float.isFinite(lost) || lost <= 0) return;
        if (source instanceof Strike hit) {
            hit.lost = lost;
            return;
        }
        if (!enemy(target)) return;
        Opponent foe = engage(target);
        foe.remainder += lost;
        if (foe.remainder >= 2) {
            foe.remainder %= 2;
            mark(target, foe);
        }
    }

    /** Only real exchanges renew combat. Two spirits' automatic moths cannot sustain each other. */
    public static void hurt(ServerPlayerEntity player, DamageSource source) {
        if ((source instanceof Strike hit && hit.automatic) || !(source.getAttacker() instanceof LivingEntity attacker)
                || !player.isAlive() || !FormUtils.isForm(player, FormIdentifiers.DREAM_SPIRIT)) return;
        DreamSpirit spirit = get(player);
        if (spirit.enemy(attacker)) spirit.engage(attacker);
    }

    private Opponent engage(LivingEntity target) {
        long now = world.getTime();
        if (now >= combatUntil) nextPulse = now + PULSE;
        combatUntil = now + ParasiticCombatTracker.combatTicks();
        Opponent foe = opponents.computeIfAbsent(target, ignored -> new Opponent());
        foe.combatUntil = combatUntil;
        return foe;
    }

    private void mark(LivingEntity target, Opponent foe) {
        long now = world.getTime();
        Opponent attached = ATTACHED.get(target);
        if (attached != null && attached != foe && attached.expiresAt > now) return;
        ATTACHED.put(target, foe);
        foe.expiresAt = now + LIFETIME;
        DreamSync.mark(owner, null, target, foe.expiresAt);
    }

    private void detach(LivingEntity target, Opponent foe) {
        if (foe.expiresAt == 0) return;
        ATTACHED.remove(target, foe);
        foe.expiresAt = 0;
        DreamSync.mark(owner, null, target, 0);
    }

    public static void use(Entity entity, String skill) {
        if (!(entity instanceof ServerPlayerEntity p) || !p.isAlive() || p.isSpectator() || p.hasVehicle()
                || p.isSleeping() || p.hasStatusEffect(SscAddon.PURIFIED) || AbilityUseGuard.cannotStart(p)
                || !FormUtils.isForm(p, FormIdentifiers.DREAM_SPIRIT)
                || SkillBlocker.isSkillBlocked(p, FormIdentifiers.DREAM_SPIRIT.getPath(), skill)) {
            FailAwareActiveSelfPower.markFail();
            return;
        }
        DreamSpirit spirit = get(p);
        boolean used = FormSkillLoadout.DREAM_CHASE.equals(skill) ? spirit.throwOrb() : spirit.wake();
        if (!used) FailAwareActiveSelfPower.markFail();
    }

    public boolean enemy(LivingEntity target) {
        return target.getWorld() == world && target.canHit() && target.isAttackable()
                && AbilityUseGuard.enemy(owner, target) && !NightmareDreamManager.isBlocked(owner, target);
    }

    private boolean clearLine(Vec3d from, Vec3d to) {
        return !DomainManager.blocksPath(world, from, to, 0)
                && world.raycast(new RaycastContext(from, to, RaycastContext.ShapeType.COLLIDER,
                RaycastContext.FluidHandling.NONE, owner)).getType() == HitResult.Type.MISS;
    }

    private float strike(LivingEntity target, float amount, boolean automatic) {
        if (!enemy(target)) return 0;
        Strike source = new Strike(owner, automatic);
        ((SpellHitHelper.BonusTarget) target).ssca$applySpellBonus(source, amount);
        return source.lost;
    }

    private boolean throwOrb() {
        if ((orb != null && !orb.isRemoved()) || !SkillCooldowns.begin(owner, CHASE)) return false;
        long cast = SkillCooldowns.currentCastId(owner, CHASE);
        orb = new DreamOrbEntity(owner, this);
        if (!world.spawnEntity(orb)) {
            orb = null;
            SkillCooldowns.failed(owner, CHASE, cast);
            return false;
        }
        SkillCooldowns.completed(owner, CHASE, cast);
        owner.swingHand(Hand.MAIN_HAND, true);
        AddonSoundRange.playIncludingSource(owner, RegAddonSounds.DREAM_ORB_LAUNCH, .85f, 1f);
        return true;
    }

    public void burst(Vec3d point, @Nullable LivingEntity direct) {
        var nearby = world.getEntitiesByClass(LivingEntity.class, new Box(point, point).expand(ORB_RADIUS),
                e -> e.getBoundingBox().squaredMagnitude(point) <= ORB_RADIUS * ORB_RADIUS && enemy(e));
        nearby.sort(Comparator.comparingDouble((LivingEntity e) ->
                e == direct ? -1 : e.getBoundingBox().squaredMagnitude(point)).thenComparingInt(Entity::getId));
        int selected = 0;
        for (LivingEntity target : nearby) {
            if (ACTIVE.get(owner) != this || selected == ORB_TARGETS) break;
            if (target != direct && !clearLine(point, target.getBoundingBox().getCenter())) continue;
            selected++;
            if (strike(target, 4, false) <= 0) continue;
            if (target.isAlive()) mark(target, engage(target));
            DreamSync.flight(owner, point, target, false);
        }
    }

    private @Nullable LivingEntity aim() {
        Vec3d from = owner.getEyePos(), look = owner.getRotationVec(1).multiply(RANGE);
        var hit = ProjectileUtil.raycast(owner, from, from.add(look), owner.getBoundingBox().stretch(look).expand(1),
                e -> e instanceof LivingEntity target && enemy(target), RANGE * RANGE);
        if (hit != null && clearLine(from, hit.getPos())) return (LivingEntity) hit.getEntity();
        return MancianimaPrimary.raycastLiving(owner, RANGE, t -> enemy(t)
                && clearLine(from, t.getBoundingBox().getCenter()));
    }

    private boolean wake() {
        int count = selectMoths(world.getTime());
        if (count == 0 || !SkillCooldowns.begin(owner, WAKE)) return false;
        long cast = SkillCooldowns.currentCastId(owner, WAKE);
        for (int i = 0; i < count && ACTIVE.get(owner) == this; i++) {
            LivingEntity target = nearest[i];
            detach(target, opponents.get(target));
            float actual = strike(target, 4, false);
            if (actual > 0 && target.isAlive()) engage(target);
            bringHome(target, actual * .25f, false);
        }
        SkillCooldowns.completed(owner, WAKE, cast);
        return true;
    }

    private boolean reachable(LivingEntity target) {
        return enemy(target) && owner.squaredDistanceTo(target) <= RANGE * RANGE
                && clearLine(owner.getEyePos(), target.getBoundingBox().getCenter());
    }

    private void landMoth() {
        LivingEntity target = seekerTarget;
        seekerTarget = null;
        Opponent foe = opponents.get(target);
        if (foe != null && reachable(target) && strike(target, 2, true) > 0) {
            if (target.isAlive()) mark(target, foe);
            bringHome(target, 2, true);
        }
    }

    private void pulse(long now, @Nullable LivingEntity aimedAt) {
        nextPulse = now + PULSE;
        if (opponents.isEmpty() || AbilityUseGuard.fullyControlled(owner) || owner.hasStatusEffect(SscAddon.PURIFIED)) return;
        Vec3d eye = owner.getEyePos();
        LivingEntity best = null;
        double bestDistance = Double.POSITIVE_INFINITY;
        long latest = now;
        for (var entry : opponents.entrySet()) {
            LivingEntity target = entry.getKey();
            long until = entry.getValue().combatUntil;
            if (until <= now || (target != aimedAt && until < latest)) continue;
            double distance = owner.squaredDistanceTo(target);
            if (distance > RANGE * RANGE || (target != aimedAt && until == latest && distance >= bestDistance)) continue;
            // Only raycast candidates that can beat the current visible target. A blocked one never wins.
            if (!enemy(target) || !clearLine(eye, target.getBoundingBox().getCenter())) continue;
            best = target;
            if (target == aimedAt) break;
            bestDistance = distance;
            latest = until;
        }
        if (best == null) return;
        seekerTarget = best;
        arrival = now + FLIGHT_TICKS;
        DreamSync.flight(owner, eye, best, false);
    }

    private void bringHome(LivingEntity target, float heal, boolean automatic) {
        Vec3d from = target.getBoundingBox().getCenter();
        long now = world.getTime();
        // A simultaneous recall sounds once at the nearest successful hit.
        if (heal > 0 && lastMothHitSound != now) {
            AddonSoundRange.play(world, null, from.x, from.y, from.z, RegAddonSounds.DREAM_MOTH_HIT,
                    SoundCategory.PLAYERS, .68f, 1f);
            lastMothHitSound = now;
        }
        returns.addLast(new ReturnFlight(now + FLIGHT_TICKS, heal, automatic));
        DreamSync.flight(owner, from, owner, true);
    }

    private void receive(ReturnFlight flight) {
        if (flight.healing <= 0) return;
        float excess = flight.healing - Math.max(0, owner.getMaxHealth() - owner.getHealth());
        owner.heal(flight.healing);
        if (!flight.automatic || excess <= 0 || owner.getHealth() < owner.getMaxHealth()) return;
        ServerPlayerEntity best = null;
        for (var friend : world.getPlayers()) {
            if (friend == owner || !friend.isAlive() || friend.isSpectator() || friend.getHealth() >= friend.getMaxHealth()
                    || friend.squaredDistanceTo(owner) > 144 || !WhitelistUtils.isBuffTarget(owner, friend)
                    || DomainManager.blocksTargeting(owner, friend)) continue;
            if (best == null || friend.getHealth()/friend.getMaxHealth() < best.getHealth()/best.getMaxHealth()) best = friend;
        }
        if (best != null) {
            best.heal(excess);
            DreamSync.flight(owner, owner.getEyePos(), best, true);
        }
    }

    /** The HUD and the cast share the nearest three. A carried moth needs range, not a new aim ray. */
    private int selectMoths(long now) {
        Arrays.fill(nearest, null);
        var it = opponents.entrySet().iterator();
        while (it.hasNext()) {
            var entry = it.next();
            LivingEntity target = entry.getKey();
            Opponent foe = entry.getValue();
            if (!enemy(target)) {
                detach(target, foe);
                it.remove();
                continue;
            }
            if (foe.expiresAt <= now) {
                detach(target, foe);
                if (now >= foe.combatUntil && target != seekerTarget) it.remove();
                continue;
            }
            double distance = owner.squaredDistanceTo(target);
            if (nearest[RECALL_LIMIT - 1] != null && distance > distances[RECALL_LIMIT - 1]) continue;
            int slot = 0;
            while (slot < RECALL_LIMIT && nearest[slot] != null) {
                double other = distances[slot];
                if (distance < other || distance == other && target.getId() < nearest[slot].getId()) break;
                slot++;
            }
            if (slot == RECALL_LIMIT) continue;
            for (int i = RECALL_LIMIT - 1; i > slot; i--) {
                nearest[i] = nearest[i - 1];
                distances[i] = distances[i - 1];
            }
            nearest[slot] = target;
            distances[slot] = distance;
        }
        int count = 0;
        while (count < RECALL_LIMIT && nearest[count] != null && distances[count] <= RANGE * RANGE) count++;
        return count;
    }

    private void tick() {
        if (ACTIVE.get(owner) != this) return;
        if (!owner.isAlive() || owner.isRemoved() || owner.isSpectator() || owner.getWorld() != world
                || !FormUtils.isForm(owner, FormIdentifiers.DREAM_SPIRIT)) {
            clear(owner);
            return;
        }
        long now = world.getTime();
        if (orb != null && orb.isRemoved()) orb = null;
        if (!returns.isEmpty() && returns.getFirst().arrival <= now) {
            // All golden moths arriving together share the chord, but heal individually.
            AddonSoundRange.playIncludingSource(owner, RegAddonSounds.DREAM_MOTH_RETURN, .58f, 1f);
            while (!returns.isEmpty() && returns.getFirst().arrival <= now) receive(returns.removeFirst());
        }
        if (seekerTarget != null && now >= arrival) landMoth();
        if (ACTIVE.get(owner) != this) return;
        int count = selectMoths(now);
        if (now >= nextPulse && now < combatUntil) pulse(now, opponents.size() > 1 ? aim() : null);
        boolean changed = available != count;
        available = count;
        for (int i = 0; i < RECALL_LIMIT; i++) {
            long expires = nearest[i] == null ? 0 : opponents.get(nearest[i]).expiresAt;
            changed |= bar[i] != expires;
            bar[i] = expires;
        }
        if (dirty || changed) {
            DreamSync.status(owner, dirty ? null : owner, SkillCooldowns.remaining(owner, STAR), available, bar);
            dirty = false;
        }
        if (orb == null && opponents.isEmpty() && returns.isEmpty() && seekerTarget == null
                && SkillCooldowns.remaining(owner, STAR) == 0) ACTIVE.remove(owner);
    }

    private void sync(ServerPlayerEntity viewer) {
        DreamSync.status(owner, viewer, SkillCooldowns.remaining(owner, STAR), available, bar);
        opponents.forEach((target, foe) -> {
            if (foe.expiresAt > world.getTime()) DreamSync.mark(owner, viewer, target, foe.expiresAt);
        });
    }
}
