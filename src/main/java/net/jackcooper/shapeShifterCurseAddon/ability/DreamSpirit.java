package net.jackcooper.shapeShifterCurseAddon.ability;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.entity.event.v1.ServerEntityWorldChangeEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.EntityTrackingEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.jackcooper.shapeShifterCurseAddon.SscAddon;
import net.jackcooper.shapeShifterCurseAddon.cooldown.SkillCooldowns;
import net.jackcooper.shapeShifterCurseAddon.event.PlayerSessionCleanup;
import net.jackcooper.shapeShifterCurseAddon.network.DreamSync;
import net.jackcooper.shapeShifterCurseAddon.power.FailAwareActiveSelfPower;
import net.jackcooper.shapeShifterCurseAddon.skill.FormSkillLoadout;
import net.jackcooper.shapeShifterCurseAddon.sound.AddonSoundRange;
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
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;
import net.onixary.shapeShifterCurseFabric.event.SSCEvent;
import org.jetbrains.annotations.Nullable;

/** A moth belongs to its creator and stays at the hit location, even when the victim dies. */
public final class DreamSpirit {
    public static final int LIMIT = 3, SETTLE = 8, LIFETIME = 120, RANGE = 16;
    private static final String STAR = "ssc_addon:dream_star";
    private static final String WAKE = "ssc_addon:" + FormSkillLoadout.DREAM_WAKE;
    private static final Map<ServerPlayerEntity, DreamSpirit> ACTIVE = new IdentityHashMap<>();

    public record Moth(UUID target, Vec3d pos, long born, float lift) {
        public Vec3d hover() { return pos.add(0, lift, 0); }
    }

    final ServerPlayerEntity owner;
    final ServerWorld world;
    private final List<Moth> moths = new ArrayList<>(LIMIT);
    private final Map<LivingEntity, Integer> contactBites = new HashMap<>();
    private float remainder;
    private long lastHit;
    private DreamChase chase;
    private boolean dirty = true;
    private int aimed = -1;

    private DreamSpirit(ServerPlayerEntity player) {
        owner = player;
        world = player.getServerWorld();
    }

    public static void register() {
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            if (!ACTIVE.isEmpty()) {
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
                if (spirit != null) spirit.sync(viewer, 0);
            }
        });
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> ACTIVE.clear());
    }

    private static DreamSpirit get(ServerPlayerEntity p) {
        return ACTIVE.computeIfAbsent(p, DreamSpirit::new);
    }

    private static void restore(ServerPlayerEntity p) {
        if (FormUtils.isForm(p, FormIdentifiers.DREAM_SPIRIT)) get(p).dirty = true;
    }

    private static void clear(ServerPlayerEntity p) {
        var spirit = ACTIVE.remove(p);
        if (spirit == null) return;
        if (spirit.chase != null) spirit.chase.finish();
        if (!p.isRemoved() && p.getWorld() == spirit.world)
            DreamSync.state(p, null, List.of(), 0, 0, null);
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

    // Identify the exact damage invocation, so retaliations and chained effects cannot mint more moths.
    private static final class Strike extends DamageSource {
        final boolean outbound;
        float lost;

        Strike(ServerPlayerEntity owner, boolean outbound) {
            super(owner.getDamageSources().create(SpellDamageSource.SPELL_DAMAGE).getTypeRegistryEntry(), owner, owner);
            this.outbound = outbound;
        }
    }

    /** Called before applyDamage while a killing blow's victim is still a valid target. */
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
        float lost = Math.max(0, before - Math.max(0, target.getHealth()));
        if (!Float.isFinite(lost) || lost <= 0) return;
        if (source instanceof Strike hit) {
            hit.lost = lost;
            if (!hit.outbound) return;
        }
        spawn(target, lost);
    }

    private void spawn(LivingEntity target, float lost) {
        expire();
        if (moths.size() >= LIMIT) return;
        lastHit = world.getTime();
        remainder += lost;
        if (remainder < 4) return;
        // The pickup stays at the impact. Float the model above the victim, respecting low ceilings.
        Vec3d point = target.getBoundingBox().getCenter();
        Vec3d top = point.add(0, Math.min(1.55, target.getHeight() * .5 + .67), 0);
        var ceiling = world.raycast(new RaycastContext(point, top, RaycastContext.ShapeType.COLLIDER,
                RaycastContext.FluidHandling.NONE, owner));
        float lift = (float) Math.max(0, ceiling.getPos().y - point.y - .25);
        while (remainder >= 4 && moths.size() < LIMIT) {
            remainder -= 4;
            moths.add(new Moth(target.getUuid(), point, lastHit, lift));
            dirty = true;
        }
        if (moths.size() == LIMIT) remainder = 0;
    }

    private void expire() {
        long now = world.getTime();
        if (now - lastHit >= LIFETIME) remainder = 0;
        dirty |= moths.removeIf(m -> now - m.born >= LIFETIME);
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
        if (FormSkillLoadout.DREAM_CHASE.equals(skill)) {
            if (spirit.chase == null) spirit.chase = DreamChase.start(spirit);
            if (spirit.chase == null) FailAwareActiveSelfPower.markFail();
        } else if (!spirit.wake()) {
            FailAwareActiveSelfPower.markFail();
        }
    }

    boolean enemy(LivingEntity target) {
        return target.getWorld() == world && target.canHit() && target.isAttackable()
                && AbilityUseGuard.enemy(owner, target) && !NightmareDreamManager.isBlocked(owner, target);
    }

    boolean clearLine(Vec3d from, Vec3d to) {
        return !DomainManager.blocksPath(world, from, to, 0)
                && world.raycast(new RaycastContext(from, to, RaycastContext.ShapeType.COLLIDER,
                RaycastContext.FluidHandling.NONE, owner)).getType() == HitResult.Type.MISS;
    }

    float strike(LivingEntity target, float amount, boolean outbound) {
        if (!enemy(target)) return 0;
        Strike source = new Strike(owner, outbound);
        // A second strike must neither consume nor extend another attacker's vanilla hurt window.
        ((SpellHitHelper.BonusTarget) target).ssca$applySpellBonus(source, amount);
        return source.lost;
    }

    private @Nullable LivingEntity aim() {
        Vec3d from = owner.getEyePos(), look = owner.getRotationVec(1).multiply(RANGE);
        var hit = ProjectileUtil.raycast(owner, from, from.add(look), owner.getBoundingBox().stretch(look).expand(1),
                e -> e instanceof LivingEntity target && enemy(target), RANGE * RANGE);
        if (hit != null && clearLine(from, hit.getPos())) return (LivingEntity) hit.getEntity();
        return MancianimaPrimary.raycastLiving(owner, RANGE, t -> enemy(t)
                && clearLine(from, t.getBoundingBox().getCenter()));
    }

    private int available(@Nullable LivingEntity target) {
        if (target == null) return 0;
        int mask = 0;
        for (int i = 0; i < moths.size(); i++) {
            Vec3d pos = moths.get(i).pos;
            if (owner.getEyePos().squaredDistanceTo(pos) <= RANGE * RANGE
                    && clearLine(pos, target.getBoundingBox().getCenter())) mask |= 1 << i;
        }
        return mask;
    }

    private boolean wake() {
        expire();
        if (moths.isEmpty()) return false;
        LivingEntity target = aim();
        int mask = available(target);
        if (target == null || mask == 0 || !SkillCooldowns.begin(owner, WAKE)) return false;
        long cast = SkillCooldowns.currentCastId(owner, WAKE);
        Vec3d center = target.getBoundingBox().getCenter();
        for (int i = moths.size()-1; i >= 0; i--) {
            if ((mask & (1 << i)) == 0) continue;
            Moth m = moths.remove(i);
            DreamSync.flight(owner, m.hover(), center, false);
        }
        dirty = true;
        float actual = strike(target, 4 * Integer.bitCount(mask), false);
        if (actual > 0 && owner.isAlive()) {
            owner.heal(actual * .25f);
            DreamSync.flight(owner, center, owner.getBoundingBox().getCenter(), true);
        }
        AddonSoundRange.playIncludingSource(owner, SoundEvents.BLOCK_AMETHYST_BLOCK_RESONATE, .85f, 1.5f);
        SkillCooldowns.completed(owner, WAKE, cast);
        return true;
    }

    int collect(Vec3d from, Vec3d to, Map<LivingEntity, Integer> bites) {
        if (moths.isEmpty()) return 0;
        Vec3d travel = to.subtract(from);
        int count = 0;
        for (Iterator<Moth> it = moths.iterator(); it.hasNext();) {
            Moth m = it.next();
            if (world.getTime() - m.born < SETTLE) continue;
            double t = travel.lengthSquared() == 0 ? 0 :
                    MathHelper.clamp(m.pos.subtract(from).dotProduct(travel) / travel.lengthSquared(), 0, 1);
            Vec3d closest = from.lerp(to, t);
            if (closest.squaredDistanceTo(m.pos) > 2.25 || !clearLine(closest, m.pos)) continue;
            it.remove();
            dirty = true;
            count++;
            heal(m.hover());
            if (world.getEntity(m.target) instanceof LivingEntity target && enemy(target)
                    && target.getBoundingBox().getCenter().squaredDistanceTo(m.pos) <= RANGE * RANGE
                    && clearLine(m.pos, target.getBoundingBox().getCenter())) {
                bites.merge(target, 1, Integer::sum);
                DreamSync.flight(owner, m.hover(), target.getBoundingBox().getCenter(), false);
            }
        }
        return count;
    }

    private void heal(Vec3d pos) {
        float excess = 2 - Math.max(0, owner.getMaxHealth() - owner.getHealth());
        owner.heal(2);
        DreamSync.flight(owner, pos, owner.getBoundingBox().getCenter(), true);
        if (excess <= 0 || owner.getHealth() < owner.getMaxHealth()) return;
        ServerPlayerEntity best = null;
        for (var friend : world.getPlayers()) {
            if (friend == owner || !friend.isAlive() || friend.isSpectator() || friend.getHealth() >= friend.getMaxHealth()
                    || friend.squaredDistanceTo(owner) > 144 || !WhitelistUtils.isBuffTarget(owner, friend)
                    || DomainManager.blocksTargeting(owner, friend)) continue;
            if (best == null || friend.getHealth()/friend.getMaxHealth() < best.getHealth()/best.getMaxHealth()) best = friend;
        }
        if (best != null) {
            best.heal(excess);
            DreamSync.flight(owner, owner.getBoundingBox().getCenter(), best.getBoundingBox().getCenter(), true);
        }
    }

    private void tick() {
        if (!owner.isAlive() || owner.isRemoved() || owner.isSpectator() || owner.getWorld() != world
                || !FormUtils.isForm(owner, FormIdentifiers.DREAM_SPIRIT)) {
            clear(owner);
            return;
        }
        expire();
        if (chase != null && !chase.tick()) {
            chase.finish();
            chase = null;
            dirty = true;
        }
        if (!moths.isEmpty() && (chase == null || !chase.moving())) {
            var pos = owner.getBoundingBox().getCenter();
            collect(pos, pos, contactBites);
            contactBites.forEach((target, amount) -> strike(target, amount, false));
            contactBites.clear();
        }
        if (ACTIVE.get(owner) != this) return;
        int available = moths.isEmpty() ? 0 : available(aim());
        if (dirty) sync(null, available);
        else if (available != aimed) sync(owner, available);
        aimed = available;
        dirty = false;
        if (chase == null && moths.isEmpty() && remainder == 0 && SkillCooldowns.remaining(owner, STAR) == 0)
            ACTIVE.remove(owner);
    }

    void changed() {
        dirty = true;
    }

    private void sync(@Nullable ServerPlayerEntity viewer, int mask) {
        DreamSync.state(owner, viewer, moths, SkillCooldowns.remaining(owner, STAR),
                mask, chase == null ? null : chase.echo());
    }
}
