package net.jackcooper.shapeShifterCurseAddon.entity;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import net.jackcooper.shapeShifterCurseAddon.ability.OrcafisIncubation;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.registry.tag.FluidTags;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;

import static net.jackcooper.shapeShifterCurseAddon.entity.OrcafisEntity.Motion;

/** Only adults placed by a wreck or cave nest template own a nursery. */
public final class OrcafisNest {
    public static final int SHALLOWS_DISTANCE = 18, SEA_EXIT_DISTANCE = 27;
    public static final int RANGE = 24;
    public static final int GRIP = 14, GULP = 29;
    private static final int QUIET = 60, LAY_FADE = 12;
    public static final byte GUARD = 1, ASLEEP = 2, LISTENING = 3, RETRIEVING = 4;
    private final OrcafisEntity mother;
    private final boolean cave;
    private BlockPos home;
    private long broodUntil;
    private OrcafisEggRetrieval retrieval;
    private final Set<UUID> captives = new HashSet<>();
    private UUID biteTarget;
    private boolean pursuing;
    private long safeAt;
    private Vec3d patrol;
    private long patrolUntil, nextPatrol, lastIdle;
    private int stuckTicks;

    OrcafisNest(OrcafisEntity mother, NbtCompound tag) {
        this.mother = mother;
        cave = tag.getBoolean("OrcafisCave");
        safeAt = tag.getLong("OrcafisSafeAt");
        if (tag.contains("OrcafisHome")) home = BlockPos.fromLong(tag.getLong("OrcafisHome"));
    }

    void write(NbtCompound tag) {
        tag.putBoolean("OrcafisNest", true);
        if (cave) tag.putBoolean("OrcafisCave", true);
        if (!captives.isEmpty()) tag.putLong("OrcafisSafeAt", safeAt);
        if (home != null) tag.putLong("OrcafisHome", home.asLong());
    }

    public BlockPos home() {
        // StructureTemplate applies its world rotation and translation after reading entity NBT.
        if (home == null) home = mother.getBlockPos().toImmutable();
        return home;
    }

    boolean canSpot(PlayerEntity player) {
        return !cave || mother.canSee(player);
    }

    public OrcafisEntity guardian() { return mother; }

    OrcafisEggRetrieval retrieval() { return retrieval; }

    public boolean canCapture(ServerPlayerEntity p) {
        return p.getWorld() == mother.getWorld() && home().isWithinDistance(p.getPos(), RANGE);
    }

    boolean biting() { return biteTarget != null; }

    boolean caringForEgg() { return retrieval != null || biting() || !captives.isEmpty() || brooding(); }

    public void remember(ServerPlayerEntity p) {
        captives.add(p.getUuid());
        OrcafisIncubation state = OrcafisIncubation.KEY.get(p);
        if (state.inJaws() && !p.getUuid().equals(biteTarget)) state.gulp();
    }

    public void releaseAll() {
        cancelRetrieval();
        for (UUID id : captives) {
            if (mother.getWorld().getPlayerByUuid(id) instanceof ServerPlayerEntity p) {
                OrcafisIncubation state = OrcafisIncubation.KEY.get(p);
                if (state.heldBy(mother)) state.release(this);
            }
        }
        captives.clear();
        biteTarget = null;
    }

    void disturbed() {
        safeAt = mother.getWorld().getTime() + QUIET;
    }

    public boolean laying() {
        return !mother.isDowned() && mother.motion() == Motion.LAY && mother.getWorld().getTime() >= safeAt;
    }

    ServerPlayerEntity prey() {
        if (retrieval != null || biteTarget != null || !pursuing && captives.isEmpty() && mother.age != 1 && mother.age % 5 != 0) return null;
        ServerPlayerEntity best = null;
        boolean ready = false;
        double score = Double.MAX_VALUE;
        for (ServerPlayerEntity player : ((ServerWorld)mother.getWorld()).getPlayers()) {
            if (!canCapture(player) || !mother.canPursue(player) || !OrcafisIncubation.eligible(player) || !canSpot(player)) continue;
            double distance = mother.squaredDistanceTo(player);
            boolean weak = OrcafisIncubation.KEY.get(player).weakened(mother);
            if (best == null || (weak && !ready) || (weak == ready && distance < score)) {
                best = player;
                ready = weak;
                score = distance;
            }
        }
        pursuing = best != null;
        return best;
    }

    boolean tick(ServerPlayerEntity prey, OrcafisEncounter encounter, boolean frozen) {
        if (retrieval != null) {
            if (!retrieval.tick(encounter, frozen)) {
                cancelRetrieval();
                mother.idleMotion(mother.waterAtFeet() ? Motion.SWIM : Motion.REST);
            }
            return true;
        }
        if (biteTarget != null) {
            if (!frozen) swallow();
            return true;
        }
        if (!captives.isEmpty()) {
            captives.removeIf(id -> !(mother.getWorld().getPlayerByUuid(id) instanceof ServerPlayerEntity player)
                    || !OrcafisIncubation.KEY.get(player).heldBy(mother));
        }
        if (prey != null) {
            disturbed();
            if (!OrcafisIncubation.KEY.get(prey).weakened(mother)) return false;
            if (!frozen) approach(prey, encounter);
            return true;
        }
        if (captives.isEmpty()) return mother.motion() == Motion.LAY && mother.motionTick(0) < Motion.LAY.ticks;
        if (frozen) return true;
        if (mother.getWorld().getTime() < safeAt) {
            if (mother.getAttacker() instanceof PlayerEntity attacker && mother.canPursue(attacker)
                    && mother.getTarget() == attacker) return false;
            mother.idleMotion(Motion.REST);
            return true;
        }
        Vec3d toHome = Vec3d.ofBottomCenter(home()).subtract(mother.getPos());
        if (toHome.horizontalLengthSquared() > .36 || Math.abs(toHome.y) > 1) {
            walk(encounter, toHome);
        } else if (mother.motion() != Motion.LAY) {
            mother.begin(Motion.LAY);
            mother.playSound(SoundEvents.ENTITY_TURTLE_LAY_EGG, 1.15f, .72f);
        } else if (mother.motionTick(0) >= LAY_FADE) {
            for (UUID id : captives) {
                if (mother.getWorld().getPlayerByUuid(id) instanceof ServerPlayerEntity p) {
                    OrcafisIncubation state = OrcafisIncubation.KEY.get(p);
                    if (!state.swallowing()) state.lay();
                }
            }
        }
        return true;
    }

    private void walk(OrcafisEncounter encounter, Vec3d delta) {
        boolean wet = mother.waterAtFeet();
        mother.idleMotion(wet ? Motion.SWIM : Motion.WALK);
        Vec3d old = mother.getPos();
        encounter.followFamily(old.add(delta), delta, Math.min(.27, delta.length()), wet);
        stuckTicks = mother.squaredDistanceTo(old) < .001 ? stuckTicks + 1 : 0;
        if (stuckTicks >= 40) mother.burrowTowards(old.add(delta), .25);
        if (!wet) OrcafisSounds.tick(mother, Motion.WALK, (int)mother.motionTick(0), stuckTicks == 0);
    }

    private void approach(ServerPlayerEntity prey, OrcafisEncounter encounter) {
        mother.setNestState(GUARD);
        Vec3d delta = prey.getPos().subtract(mother.getPos());
        if (delta.horizontalLengthSquared() > 3.6 * 3.6 || Math.abs(delta.y) > 1.6) {
            walk(encounter, delta);
            return;
        }
        mother.face(delta, 35);
        if (delta.horizontalLengthSquared() > .25
                && Vec3d.fromPolar(0, mother.getYaw()).dotProduct(delta.multiply(1,0,1).normalize()) < .94) return;
        biteTarget = prey.getUuid();
        mother.begin(Motion.SWALLOW);
        mother.playSound(SoundEvents.ENTITY_RAVAGER_ATTACK, .85f, .68f);
    }

    private void swallow() {
        int t = (int)mother.motionTick(0);
        if (mother.motion() != Motion.SWALLOW || t >= Motion.SWALLOW.ticks) {
            finishBite();
            return;
        }
        if (!(mother.getWorld().getPlayerByUuid(biteTarget) instanceof ServerPlayerEntity player)) {
            finishBite();
            return;
        }
        OrcafisIncubation state = OrcafisIncubation.KEY.get(player);
        if (t < GRIP) {
            mother.face(player.getPos().subtract(mother.getPos()), 14);
        } else if (!state.heldBy(mother)) {
            // The target can become a protected passenger, friend or enemy during the wind-up.
            if (t != GRIP || !canCapture(player) || !mother.canPursue(player) || !OrcafisIncubation.eligible(player)
                    || mother.squaredDistanceTo(player) > 25 || !mother.canSee(player)) {
                finishBite();
                return;
            }
            state.seize(mother);
            captives.add(biteTarget);
            mother.playSound(OrcafisSounds.UNDERTOW_BITE, 1f, .8f);
        } else if (t >= GULP && state.inJaws()) {
            state.gulp();
            disturbed();
            mother.playSound(SoundEvents.ENTITY_GENERIC_DRINK, 1.25f, .54f);
        }
    }

    private void finishBite() {
        biteTarget = null;
        mother.begin(Motion.REST);
    }

    boolean inTerritory(Vec3d pos) {
        return home().isWithinDistance(pos, RANGE + 4);
    }

    public boolean inRange(Vec3d pos) {
        // Chasing one shell must not move the escape boundary or cool the other eggs in the nest.
        return home().isWithinDistance(pos, RANGE) && (retrieval != null || mother.squaredDistanceTo(pos) <= RANGE * RANGE);
    }

    public void brood() {
        broodUntil = mother.getWorld().getTime() + 5;
    }

    public void retrieve(ServerPlayerEntity egg) {
        if (!listening() || retrieval != null || biting() || !captives.isEmpty() || mother.isDowned()
                || mother.isAiDisabled() || !canCapture(egg)) return;
        retrieval = new OrcafisEggRetrieval(this, egg);
        mother.retrieveEgg(egg);
        mother.setNestState(RETRIEVING);
    }

    public void cancelRetrieval() {
        if (retrieval == null) return;
        retrieval.release();
        retrieval = null;
        mother.retrieveEgg(null);
        mother.setNestState(GUARD);
    }

    boolean brooding() {
        return mother.getWorld().getTime() < broodUntil;
    }

    public boolean listening() {
        return mother.nestState() == LISTENING;
    }

    static double eggOffset(float width) { return .30 * width; }

    public static Vec3d carriedCenter(Vec3d mouth, float yaw, float width) {
        return mouth.add(Vec3d.fromPolar(0, yaw).multiply(eggOffset(width))).add(0, Math.max(-.28, width * .5 - 1), 0);
    }

    /** Recheck the ground and headroom in case terrain or player builds changed the nest. */
    public Vec3d bed(ServerPlayerEntity player) {
        return freeSpot(player, home(), true);
    }

    public Vec3d releaseSpot(ServerPlayerEntity player) {
        Vec3d spot = freeSpot(player, mother.getBlockPos(), false);
        return spot != null ? spot : bed(player);
    }

    private Vec3d freeSpot(ServerPlayerEntity player, BlockPos center, boolean egg) {
        ServerWorld world = player.getServerWorld();
        Box[] parts = mother.bodyPose().boxes();
        Vec3d fallback = null;
        for (int ring = 3; ring <= 7; ring++) {
            for (int i = 0; i < 12; i++) {
                double angle = Math.toRadians(mother.getYaw() + i * 30);
                BlockPos column = center.add((int)Math.round(-ring * Math.sin(angle)), 0, (int)Math.round(ring * Math.cos(angle)));
                if (!world.isChunkLoaded(column)) continue;
                for (int dy = 1; dy >= -2; dy--) {
                    BlockPos foot = column.up(dy);
                    if (!world.getBlockState(foot.down()).isSolidBlock(world, foot.down())) continue;
                    Vec3d at = Vec3d.ofBottomCenter(foot);
                    // The long axis of the small shell can turn across the player's square hitbox.
                    Box space = new Box(at.x - 1.25, at.y, at.z - 1.25, at.x + 1.25, at.y + 3.1, at.z + 1.25);
                    if (mother.getBoundingBox().intersects(space) || overlapsBody(parts, space)
                            || !world.isSpaceEmpty(player, space)) continue;
                    // A second egg must be able to grow beside the first, not just fit when newly laid.
                    if (world.getPlayers().stream().anyMatch(other -> other != player && !other.isSpectator()
                            && space.intersects(other.getBoundingBox().expand(.45)))) continue;
                    if (!egg) return at;
                    // A newly laid egg faces its mother. Prefer a clear strip behind it for
                    // the calf's tail and fluke, but keep a usable bed in a rebuilt nest.
                    Vec3d behind = at.subtract(mother.getPos()).multiply(1, 0, 1).normalize();
                    Box tail = new Box(at, at.add(behind.multiply(2.65)).add(0, 1.2, 0)).expand(1, 0, 1);
                    if (!overlapsBody(parts, tail) && world.isSpaceEmpty(player, tail)) return at;
                    if (fallback == null) fallback = at;
                }
            }
        }
        return fallback;
    }

    private static boolean overlapsBody(Box[] parts, Box space) {
        // These hit volumes include the animated tail and neck. They are not solid terrain.
        for (Box part : parts) if (part != null && part.intersects(space)) return true;
        return false;
    }

    // Use the nest floor as the reference, including in caves where the heightmap is the roof.
    private Vec3d patrolPoint() {
        ServerWorld world = (ServerWorld)mother.getWorld();
        var random = mother.getRandom();
        double start = random.nextDouble() * Math.PI * 2;
        for (int i = 0; i < 8; i++) {
            double angle = start + i * Math.PI / 4;
            int distance = random.nextBetween(6, 12);
            BlockPos column = home().add((int)Math.round(Math.cos(angle) * distance), 0,
                    (int)Math.round(Math.sin(angle) * distance));
            if (!world.shouldTickEntity(column)) continue;
            for (int dy = 2; dy >= -2; dy--) {
                BlockPos pos = column.up(dy);
                var state = world.getBlockState(pos);
                if (!state.isAir() && !state.getFluidState().isIn(FluidTags.WATER)) continue;
                if (state.isAir() && !world.getBlockState(pos.down()).isSolidBlock(world, pos.down())) continue;
                Vec3d point = Vec3d.ofBottomCenter(pos);
                Box body = mother.getDimensions(mother.getPose()).getBoxAt(point);
                if (world.getWorldBorder().contains(body) && world.isSpaceEmpty(mother, body)) return point;
            }
        }
        return null;
    }

    boolean rest(OrcafisEncounter movement, boolean frozen) {
        long now = mother.getWorld().getTime();
        Vec3d center = Vec3d.ofBottomCenter(home());
        boolean homeward = !OrcafisFamily.reached(mother.squaredDistanceTo(center), 2.5);
        boolean asleep = brooding() && !homeward && now % 200 < 145;
        mother.setNestState(asleep ? ASLEEP : brooding() && !homeward ? LISTENING : GUARD);
        if (lastIdle + 1 != now || caringForEgg() || frozen || movement.returning()) {
            patrol = null;
            nextPatrol = now + 60;
        }
        lastIdle = now;
        if (frozen) return !homeward;
        if (patrol == null && !homeward && now >= nextPatrol) {
            patrol = patrolPoint();
            patrolUntil = now + 150;
            nextPatrol = now + 100;
        }
        if (patrol != null) {
            if (now < patrolUntil && mother.squaredDistanceTo(center) < 14 * 14
                    && !mother.family.patrol(movement, patrol)) return false;
            patrol = null;
            nextPatrol = now + mother.getRandom().nextBetween(140, 240);
        }
        if (homeward || mother.motion() == Motion.BURROW_EXIT || mother.motion() == Motion.BURROW) {
            mother.family.followHome(movement, center, 2.5);
            return false;
        }
        mother.idleMotion(mother.waterAtFeet() && !brooding() ? Motion.SWIM : Motion.REST);
        if (asleep && now >= safeAt && now % 50 == 12) mother.playSound(OrcafisSounds.SNORE, 1.15f, 1f);
        return true;
    }
}
