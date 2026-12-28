package net.jackcooper.shapeShifterCurseAddon.entity;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.UUID;
import net.jackcooper.shapeShifterCurseAddon.config.SSCAddonConfig;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.MovementType;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.registry.tag.FluidTags;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ChunkTicketType;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;

import static net.jackcooper.shapeShifterCurseAddon.entity.OrcafisEntity.Motion;

/** Only locomotion tracks the target. Each attack owns its aim until its recovery ends. */
final class OrcafisEncounter {
    private static final double INLAND_RANGE_SQUARED = 72 * 72;
    private static final int ATTACK_COOLDOWN = 8 * 20;
    private static final int ENRAGED_COOLDOWN = 5 * 20;
    private static final ChunkTicketType<UUID> APPROACH = ChunkTicketType.create("ssc_addon:orcafis_approach", UUID::compareTo, 60);
    private final EnumMap<Motion,Long> lastAttack = new EnumMap<>(Motion.class);
    private final ArrayList<Motion> choices = new ArrayList<>(6);
    private final Comparator<Motion> byLastUse = Comparator.comparingLong(this::lastUse);
    private final OrcafisEntity boss;
    private final OrcafisHabitat habitat = new OrcafisHabitat();
    private UUID opponent;
    private UUID threat;
    private Vec3d creativeBait;
    private long approachUntil;
    private boolean retreat, inland, surfacingForJet, tideAfterUndertow;
    private int healIn;

    OrcafisEncounter(OrcafisEntity boss) { this.boss = boss; }

    boolean returning() { return retreat; }
    boolean defending() { return threat != null; }
    UUID threatId() { return threat; }

    boolean idle() {
        return !retreat && opponent == null && threat == null && creativeBait == null;
    }

    boolean followBait(PlayerEntity player, Vec3d bait) {
        if (player.isCreative()) {
            creativeBait = bait.add(0, -1, 0);
            habitat.clearRoute();
            boss.begin(boss.waterAtFeet() ? Motion.SWIM : Motion.BURROW);
        } else {
            if (!boss.canPursue(player) || !onCoast(player)) return false;
            engage(player, false);
            if (boss.getTarget() != player) return false;
        }
        approachUntil = boss.getWorld().getTime() + 400;
        keepApproaching(bait);
        return true;
    }

    // A loaded boss at the edge of the search radius can be outside simulation distance.
    private void keepApproaching(Vec3d goal) {
        if (boss.squaredDistanceTo(goal) <= 24 * 24) return;
        keepActive((ServerWorld)boss.getWorld(), boss.getBlockPos(), boss.getUuid());
    }

    static void keepActive(ServerWorld world, BlockPos position, UUID adult) {
        world.getChunkManager().addTicket(APPROACH, new ChunkPos(position), 2, adult);
    }

    private boolean onCoast(PlayerEntity player) {
        return habitat.withinCoast((ServerWorld)boss.getWorld(), player.getBlockPos());
    }

    private static boolean isWaterTarget(LivingEntity target) {
        // Forms that stand on the water surface can have zero fluid intersection.
        return target.isTouchingWater() || target.getWorld().getFluidState(
                BlockPos.ofFloored(target.getX(),target.getY()-.25,target.getZ())).isIn(FluidTags.WATER);
    }

    void retaliate(PlayerEntity player) {
        if (retreat || opponent != null || (boss.nest() != null && boss.nest().biting())
                || boss.nestState() == OrcafisNest.RETRIEVING || !boss.canPursue(player)) return;
        if (onCoast(player)) {
            engage(player, false);
        } else if (withinInlandRange(player)) {
            engage(player, true);
        }
    }

    private boolean withinInlandRange(PlayerEntity player) {
        double dx = player.getX() - boss.getX();
        double dz = player.getZ() - boss.getZ();
        return dx * dx + dz * dz <= INLAND_RANGE_SQUARED;
    }

    private void engage(PlayerEntity player, boolean inland) {
        if (boss.nest() != null) boss.setNestState(OrcafisNest.GUARD);
        boss.setTarget(player);
        if (boss.getTarget() != player) return;
        if (boss.nest() != null) player.sendMessage(Text.translatable(SSCAddonConfig.server().orcafisHumanOnly
                ? "message.ssc_addon.egg.guardian" : "message.ssc_addon.egg.guardian_all"), true);
        creativeBait = null;
        this.inland = inland;
        tideAfterUndertow = false;
        opponent = player.getUuid();
        habitat.clearRoute();
        boss.begin(travel(player));
    }

    private long lastUse(Motion skill) {
        Long used = lastAttack.get(skill);
        return used == null ? Long.MIN_VALUE : used;
    }

    boolean ready(Motion motion) {
        Motion skill = motion.attackSkill();
        return skill == null || lastUse(skill) <= boss.getWorld().getTime()
                - (boss.family.enraged() ? ENRAGED_COOLDOWN : ATTACK_COOLDOWN);
    }

    void recordAttack(Motion motion,long start) {
        Motion skill = motion.attackSkill();
        if (skill != null) lastAttack.put(skill,start);
    }

    NbtCompound saveAttackUses() {
        NbtCompound uses = new NbtCompound();
        lastAttack.forEach((skill,start) -> uses.putLong(skill.clip,start));
        return uses;
    }

    void loadAttackUses(NbtCompound uses) {
        lastAttack.clear();
        for (Motion skill : Motion.values()) {
            if (skill.attackSkill() == skill && uses.contains(skill.clip))
                lastAttack.put(skill,Math.min(uses.getLong(skill.clip),boss.getWorld().getTime()));
        }
    }

    private Motion travel(LivingEntity target) {
        boolean wet = isWaterTarget(target);
        if (boss.waterAtFeet() && (wet || !boss.approachingBank(target.getPos()))) return Motion.SWIM;
        return !boss.waterAtFeet() && !wet && (boss.squaredDistanceTo(target) <= 49
                || ready(Motion.ROCK_TOSS) && rockRange(target))
                ? Motion.WALK : Motion.BURROW;
    }

    private void leaveCombat() {
        approachUntil = 0;
        tideAfterUndertow = false;
        surfacingForJet = false;
        creativeBait = null;
        opponent = null;
        threat = null;
        boss.setTarget(null);
        retreat = false;
        habitat.clearRoute();
    }

    private void disengage() {
        leaveCombat();
        retreat = true;
        healIn = 0;
        habitat.startRetreat();
    }

    // A threat has already passed the family's range and priority checks. No coastal search,
    // egg capture, invulnerable retreat or reset healing applies to this part of the encounter.
    private boolean defend(LivingEntity enemy, boolean frozen) {
        if (frozen) return true;
        if (!enemy.getUuid().equals(threat)) {
            if (!idle()) leaveCombat();
            threat = enemy.getUuid();
            if (boss.nest() != null) boss.setNestState(OrcafisNest.GUARD);
            boss.begin(travel(enemy));
        }
        if (boss.getTarget() != enemy) boss.setTarget(enemy);
        if (boss.getTarget() != enemy) {
            leaveCombat();
            boss.idleMotion(Motion.REST);
            return true;
        }
        return fight(enemy);
    }

    private boolean fight(LivingEntity target) {
        Motion motion = boss.motion();
        if (motion == Motion.WALK || motion == Motion.BURROW || motion == Motion.SWIM) pursue(target, motion);
        return false;
    }

    /** Returns true when idle/retreat owns this tick, including its animation and footsteps. */
    boolean tick(boolean frozen) {
        // The other parent can finish the same enemy mid-leap. Let the airborne parent land
        // on its locked course before a new target or the interrupted family task takes over.
        boolean landing = defending() && (boss.motion() == Motion.BREACH || boss.motion() == Motion.POUNCE)
                && boss.motionTick(0) > OrcafisLandAttacks.LIFT && boss.motionTick(0) <= OrcafisLandAttacks.IMPACT;
        boolean familyBusy = boss.family.tick(this, frozen || landing || boss.risingFromRescue());
        // Delay movement only. Incoming damage, threat attribution and rescue timers remain live.
        if (boss.risingFromRescue()) return true;
        if (landing && !boss.isDowned()) return frozen;
        if (familyBusy || boss.isDowned()) {
            if (!idle()) leaveCombat();
            if (boss.attacking()) boss.idleMotion(Motion.REST);
            return true;
        }
        if (boss.getTarget() instanceof SoulLanternEntity lamp) {
            if (!frozen) boss.attackLantern(lamp);
            return true;
        }
        LivingEntity enemy = boss.family.target();
        if (enemy != null && boss.canDefendAgainst(enemy)) return defend(enemy, frozen);
        if (defending()) {
            leaveCombat();
            boss.begin(Motion.REST);
        }
        OrcafisNest nest = boss.nest();
        if (nest != null) {
            ServerPlayerEntity prey = nest.prey();
            if (nest.tick(prey, this, frozen)) {
                if (opponent != null) disengage();
                retreat = false;
                return true;
            }
            if (prey != null && !prey.getUuid().equals(opponent) && !frozen) {
                retreat = false;
                approachUntil = 0;
                engage(prey, !onCoast(prey));
            }
        }
        if (nest != null && nest.brooding()
                && (!(boss.getTarget() instanceof PlayerEntity current) || !boss.canPursue(current))) {
            if (opponent != null) disengage();
            retreat = false;
            nest.rest(this, frozen);
            return true;
        }
        if (retreat) return reset(frozen);
        ServerWorld world = (ServerWorld)boss.getWorld();
        PlayerEntity target = opponent == null ? null : world.getPlayerByUuid(opponent);
        if (creativeBait != null) {
            if (world.getTime() >= approachUntil || boss.squaredDistanceTo(creativeBait) <= 16) {
                creativeBait = null;
                habitat.clearRoute();
            } else {
                if (frozen) return true;
                if (boss.age % 20 == 0) keepApproaching(creativeBait);
                boss.idleMotion(boss.waterAtFeet() ? Motion.SWIM : Motion.BURROW);
                if (boss.waterAtFeet()) habitat.chaseSwimmer(boss, creativeBait);
                else if (boss.motion() == Motion.BURROW) boss.burrowTowards(creativeBait, .58);
                return true;
            }
        }
        if (target != null && world.getTime() < approachUntil && boss.age % 20 == 0) keepApproaching(target.getPos());
        if (opponent != null && (target == null || !boss.canPursue(target))) {
            if (frozen) {
                disengage();
                return reset(true);
            }
            target = boss.nearbyTarget();
            if (target == null) { disengage(); return reset(false); }
            engage(target, !onCoast(target));
        }
        if (target == null) {
            if (frozen) return true;
            if ((boss.age == 1 || boss.age % 5 == 0) && (target = boss.nearbyTarget()) != null) engage(target, !onCoast(target));
            else {
                if (nest != null) {
                    nest.rest(this, false);
                    return true;
                }
                boolean moved = habitat.move(boss, false);
                Motion idle = boss.waterAtFeet() ? Motion.SWIM : moved ? Motion.WALK : Motion.REST;
                boss.idleMotion(idle);
                OrcafisSounds.tick(boss, idle, (int)boss.motionTick(0), moved);
                return true;
            }
        }
        if (inland ? !withinInlandRange(target) : !onCoast(target)) {
            disengage();
            return reset(frozen);
        }
        if (frozen) return true;
        if (boss.getTarget() != target) boss.setTarget(target);
        if (boss.getTarget() != target) {
            disengage();
            return reset(false);
        }
        return fight(target);
    }

    private boolean reset(boolean frozen) {
        if (healIn-- <= 0) {
            boss.heal(boss.getMaxHealth() * .2f);
            healIn = 19;
        }
        if (frozen || (boss.motion() == Motion.BREACH && boss.motionTick(0) >= 66 && boss.motionTick(0) < 166)) return true;
        if (boss.nest() != null) {
            if (boss.nest().rest(this, false) && boss.getHealth() >= boss.getMaxHealth()) retreat = false;
            return true;
        }
        if (inland) {
            // An inland encounter may be beyond any reachable ocean. Recover locally and resume normal idle movement.
            boss.idleMotion(boss.waterAtFeet() ? Motion.SWIM : Motion.REST);
            if (boss.getHealth() >= boss.getMaxHealth()) {
                retreat = false;
                inland = false;
            }
            return true;
        }
        boss.idleMotion(boss.waterAtFeet() ? Motion.SWIM : Motion.BURROW);
        if (boss.motion() == Motion.BURROW_ENTER) return true;
        boolean moved = habitat.move(boss, true);
        if (habitat.atRefuge(boss) && boss.getHealth() >= boss.getMaxHealth()) {
            retreat = false;
            habitat.clearRoute();
        }
        OrcafisSounds.tick(boss, boss.motion(), (int)boss.motionTick(0), moved);
        return true;
    }

    private void pursue(LivingEntity target, Motion motion) {
        Vec3d goal = target.getPos(), delta = goal.subtract(boss.getPos());
        double range = delta.horizontalLength();
        boolean wet = isWaterTarget(target), swimming = motion == Motion.SWIM && boss.waterAtFeet();
        boolean visible = range <= 24 && clearAttackLine(target);
        findAttacks(target,swimming,wet,visible,range,Math.abs(delta.y));
        // Reserve the second offensive cast before movement or another ranged skill can consume this window.
        int tideSlot = choices.indexOf(Motion.TIDE);
        if (tideSlot >= 0 && tideSlot < 2 && rangedTarget(target,OrcafisTidePulse.RANGE * OrcafisTidePulse.RANGE)
                && OrcafisShoreAttack.wetTarget(boss.getWorld(),target) != null && boss.begin(Motion.UNDERTOW)) {
            tideAfterUndertow = true;
            return;
        }
        int age = (int)boss.motionTick(0);
        long nextUse = choices.isEmpty() ? Long.MAX_VALUE : lastUse(choices.get(0));
        boolean wantsRange = swimming
                ? olderAndReady(Motion.WATER_JET,nextUse) || target.isTouchingWater() && olderAndReady(Motion.UNDERTOW,nextUse)
                : !boss.waterAtFeet() && !wet && olderAndReady(Motion.ROCK_TOSS,nextUse);
        if (visible && range < 8 && Math.abs(delta.y) < 4 && age < 32 && wantsRange
                && makeSpace(delta,motion)) return;

        // Approach a firing window before committing to a longer charge as the target comes into view.
        if (visible && Math.abs(delta.y) < 4 && age < 32) {
            Motion ranged = swimming && wet && range > 12 && range <= 18 && target.isTouchingWater()
                    ? Motion.UNDERTOW : swimming ? Motion.WATER_JET : Motion.ROCK_TOSS;
            double reach = ranged == Motion.UNDERTOW ? 12 : 18;
            if (range > reach && ready(ranged) && lastUse(ranged) <= nextUse
                    && (swimming || !wet && !boss.waterAtFeet())
                    && (choices.isEmpty() || choices.get(0) != Motion.WATER_JET)) {
                if (swimming) chaseFromWater(target,goal,wet);
                else if (motion == Motion.BURROW) boss.burrowTowards(goal,.58);
                else { boss.face(delta,10); walk(delta,.2); }
                return;
            }
        }

        for (Motion skill : choices) {
            if (skill == Motion.BREACH || skill == Motion.PLOW) {
                if (motion != Motion.BURROW) { boss.begin(Motion.BURROW); return; }
                if (age < 18) { boss.face(delta,14); return; }
            } else if (motion == Motion.BURROW) {
                boss.begin(Motion.WALK);
                return;
            }
            boss.face(delta,16);
            if (boss.begin(skill == Motion.WAVE ? Motion.SURFACE : skill)) return;
        }
        Motion terrain = travel(target);
        if ((terrain == Motion.SWIM) != (motion == Motion.SWIM)) { boss.begin(terrain); return; }
        if (swimming) chaseFromWater(target,goal,wet);
        else if (motion == Motion.BURROW) boss.burrowTowards(goal,.58);
        else if (range > 10 || age >= 59 || wet) boss.begin(Motion.BURROW);
        else {
            boss.face(delta,7);
            if (range > 3.5) walk(delta,.115);
        }
    }

    private void findAttacks(LivingEntity target,boolean swimming,boolean wet,
                             boolean visible,double range,double height) {
        // Narrow firing windows win ties. A used skill goes behind every older eligible skill.
        choices.clear();
        double scale = boss.bodyScale();
        if (swimming && visible) {
            boolean surfaceTarget = wet && target.getWorld().getFluidState(target.getBlockPos().up(2)).isEmpty();
            if (!surfaceTarget && rangedTarget(target,12*12) && OrcafisShoreAttack.wetTarget(boss.getWorld(),target) != null)
                choices.add(Motion.UNDERTOW);
            if (rangedTarget(target,OrcafisEntity.JET_RANGE_SQUARED)) choices.add(Motion.WATER_JET);
            if (range <= OrcafisHuntingAttack.BITE_REACH * scale && height <= 2.8 * scale) choices.add(Motion.WATER_BITE);
            if (wet && height < 12) {
                if (surfaceTarget) {
                    if (range >= 8) choices.add(Motion.TIDE);
                    choices.add(Motion.POUNCE);
                    if (range <= 20) choices.add(Motion.WAVE);
                    if (range < 8) choices.add(Motion.TIDE);
                }
                choices.add(Motion.DASH);
            }
        } else if (!boss.waterAtFeet()) {
            if (!wet && visible && rockRange(target)) choices.add(Motion.ROCK_TOSS);
            if (!wet && visible && range <= OrcafisHuntingAttack.BITE_REACH * scale && height <= 2.2 * scale) choices.add(Motion.LAND_BITE);
            if (range <= 6.5 * scale && height < 4 * scale) choices.add(Motion.SWEEP);
            if (!wet && range <= 19) {
                choices.add(Motion.BREACH);
                choices.add(Motion.PLOW);
            }
        }
        for (int i = choices.size() - 1; i >= 0; i--) {
            if (!ready(choices.get(i))) choices.remove(i);
        }
        choices.sort(byLastUse);
    }

    private boolean rockRange(LivingEntity target) {
        double distance = boss.squaredDistanceTo(target);
        return distance >= 8*8 && distance <= 18*18;
    }

    private boolean olderAndReady(Motion skill,long nextUse) {
        return ready(skill) && lastUse(skill) < nextUse;
    }

    private boolean makeSpace(Vec3d delta,Motion motion) {
        Vec3d away = delta.horizontalLengthSquared() < .001 ? Vec3d.fromPolar(0,boss.getYaw()).negate()
                : delta.multiply(-1,0,-1).normalize();
        Vec3d before = boss.getPos();
        if (motion == Motion.SWIM) {
            Vec3d step = away.multiply(boss.travelSpeed(.4));
            BlockPos feet = BlockPos.ofFloored(before.add(step).add(0,-.1,0));
            if (!boss.getWorld().getFluidState(feet).isIn(FluidTags.WATER)) return false;
            boss.face(delta,12);
            boss.move(MovementType.SELF,step);
        } else if (motion == Motion.BURROW) boss.burrowTowards(before.add(away),.55);
        else {
            boss.face(delta,12);
            walk(away,.32);
        }
        return boss.getPos().squaredDistanceTo(before) > .005;
    }

    void walk(Vec3d delta,double speed) {
        OrcafisHabitat.walk(boss, delta, boss.travelSpeed(speed));
    }

    void swimTo(Vec3d goal) {
        habitat.chaseSwimmer(boss,goal);
    }

    void followFamily(Vec3d goal, Vec3d delta, double speed, boolean wet) {
        habitat.approach(boss, goal, delta, boss.travelSpeed(speed), wet);
    }

    Vec3d planEggRoute(Vec3d destination, boolean returning) {
        habitat.clearRoute();
        // The jaws are several blocks ahead of the feet. Plan before reaching a wall or a wreck.
        if (!boss.waterAtFeet() && !clearPathTo(destination.add(0, 1, 0)))
            return habitat.findEggRoute(boss, destination, returning);
        return destination.subtract(boss.getPos());
    }

    private void chaseFromWater(LivingEntity target,Vec3d goal,boolean wet) {
        if (!wet) {
            swimTo(new Vec3d(goal.x,Math.min(goal.y-.25,boss.swimmingSurface()-.25),goal.z));
        } else {
            // Keep the pursuit point above the seabed. A one-block pool has no place to dive.
            double bottom = OrcafisLandAttacks.groundY(boss.getWorld(),goal.x,goal.z,goal.y);
            double depth = Math.min(goal.y,Math.max(bottom+.04,goal.y-(target.isSubmergedInWater() ? 0 : 1.35)));
            swimTo(new Vec3d(goal.x,depth,goal.z));
        }
    }

    boolean rangedTarget(LivingEntity target,double maxSquared) {
        Vec3d delta = target.getPos().subtract(boss.getPos());
        return delta.horizontalLengthSquared() >= 64 && delta.lengthSquared() <= maxSquared;
    }

    private boolean clearAttackLine(LivingEntity target) {
        return clearPathTo(target.getBoundingBox().getCenter());
    }

    boolean clearPathTo(Vec3d end) {
        return clearAttackLine(boss.getPos().add(0,.65,0),end) || clearAttackLine(boss.getPos().add(0,1.45,0),end);
    }

    boolean clearAttackLine(Vec3d start, Vec3d end) {
        return boss.getWorld().raycast(new RaycastContext(start,end,RaycastContext.ShapeType.COLLIDER,
                RaycastContext.FluidHandling.NONE,boss)).getType() == HitResult.Type.MISS;
    }

    Motion after(Motion motion) {
        LivingEntity target = boss.getTarget();
        if (defending()) {
            if (target == null || !target.isAlive() || !boss.family.canHit(target)) {
                leaveCombat();
                return Motion.REST;
            }
        } else if (!(target instanceof PlayerEntity player) || !boss.canPursue(player)) {
            disengage();
            return boss.waterAtFeet() ? Motion.SWIM : Motion.REST;
        }
        return switch (motion) {
            case UNDERTOW -> {
                boolean followUp = tideAfterUndertow;
                tideAfterUndertow = false;
                yield followUp && boss.waterAtFeet() && isWaterTarget(target)
                        && boss.squaredDistanceTo(target) <= OrcafisTidePulse.RANGE * OrcafisTidePulse.RANGE
                        && clearAttackLine(target) ? Motion.TIDE : travel(target);
            }
            case BREACH -> OrcafisShoreAttack.afterProne(boss);
            case ROCK_TOSS -> travel(target);
            case DASH -> Motion.RETURN;
            case WAVE, TIDE -> Motion.DIVE;
            case SURFACE -> {
                boolean jet = surfacingForJet;
                surfacingForJet = false;
                if (jet) yield boss.waterAtFeet() && rangedTarget(target,OrcafisEntity.JET_RANGE_SQUARED)
                        ? Motion.WATER_JET : travel(target);
                yield isWaterTarget(target) ? Motion.WAVE : travel(target);
            }
            case SWEEP -> Motion.BURROW;
            case PLOW, BURROW -> isWaterTarget(target) ? travel(target) : Motion.WALK;
            default -> travel(target);
        };
    }

    NbtCompound save() {
        NbtCompound nbt = new NbtCompound();
        if (opponent != null) nbt.putUuid("Opponent",opponent);
        if (threat != null) nbt.putUuid("Threat",threat);
        nbt.putBoolean("Retreat",retreat);
        nbt.putBoolean("Inland",inland);
        nbt.putBoolean("SurfacingForJet",surfacingForJet);
        if (tideAfterUndertow) nbt.putBoolean("TideAfterUndertow",true);
        nbt.putInt("HealIn",healIn);
        habitat.write(nbt);
        return nbt;
    }

    void load(NbtCompound nbt) {
        opponent = nbt.containsUuid("Opponent") ? nbt.getUuid("Opponent") : null;
        threat = nbt.containsUuid("Threat") ? nbt.getUuid("Threat") : null;
        retreat = nbt.getBoolean("Retreat");
        inland = nbt.getBoolean("Inland");
        surfacingForJet = nbt.getBoolean("SurfacingForJet");
        tideAfterUndertow = nbt.getBoolean("TideAfterUndertow");
        healIn = nbt.getInt("HealIn");
        habitat.read(nbt);
    }
}
