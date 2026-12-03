package net.jackcooper.shapeShifterCurseAddon.familiar;

import net.jackcooper.shapeShifterCurseAddon.entity.WitchFamiliarEntity;
import net.jackcooper.shapeShifterCurseAddon.familiar.FamiliarSettings.Combat;
import net.jackcooper.shapeShifterCurseAddon.familiar.FamiliarSettings.Movement;
import net.jackcooper.shapeShifterCurseAddon.familiar.FamiliarSettings.Posture;
import net.jackcooper.shapeShifterCurseAddon.mixin.entity.ItemPickupOwnerAccessor;
import net.jackcooper.shapeShifterCurseAddon.util.WhitelistUtils;
import net.minecraft.block.BedBlock;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.ai.goal.Goal;
import net.minecraft.entity.ai.pathing.MobNavigation;
import net.minecraft.entity.ai.pathing.Path;
import net.minecraft.entity.mob.Monster;
import net.minecraft.entity.passive.TameableEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtList;
import net.minecraft.nbt.NbtString;
import net.minecraft.registry.Registries;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.Identifier;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.GlobalPos;
import net.minecraft.util.math.Vec3d;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Pet-specific orders take priority over ordinary wolf-style following and idle goals. */
public final class FamiliarCompanion extends Goal {
    private final WitchFamiliarEntity fox;
    private final FamiliarRest rest;
    private Movement movement = Movement.FOLLOW;
    private Combat combat = Combat.GUARD_AND_ASSIST;
    private boolean fetch;
    private List<Identifier> items = List.of();
    private GlobalPos home;
    private BlockPos stay;
    private FamiliarHome area;
    private long surveyAt;
    private int sawHit, sawAttack, nextSearch, nextRoam, nextBite, greetUntil;
    private int nextPath;
    private int deliveryStarted = -1;
    private boolean ownerWasHome, announced;
    private ItemEntity fetching;
    private Path pickupPath;
    private final Map<UUID, Integer> unreachableDrops = new HashMap<>();
    private int fetchDeadline;
    private UUID ignoredTarget;
    private int ignoreUntil;

    public FamiliarCompanion(WitchFamiliarEntity fox) {
        this.fox = fox;
        rest = new FamiliarRest(fox, this);
        setControls(EnumSet.of(Control.MOVE, Control.LOOK));
    }

    public boolean wakeFromNest() { return rest.wake(); }
    boolean resting() { return rest.active(); }
    public Movement movement() { return movement; }
    public Combat combat() { return combat; }
    public boolean fetch() { return fetch; }
    public List<Identifier> items() { return items; }
    public GlobalPos home() { return home; }
    private ServerWorld world() { return (ServerWorld)fox.getWorld(); }
    @Nullable public ServerPlayerEntity owner() { return world().getServer().getPlayerManager().getPlayer(fox.getOwnerUuid()); }

    void setMovement(Movement next) {
        if (movement == next) return;
        rest.wake();
        movement = next;
        if (fox.getNavigation() instanceof MobNavigation navigation) navigation.setCanPathThroughDoors(next == Movement.HOME);
        if (next == Movement.STAY) stay = fox.getBlockPos();
        ownerWasHome = false;
        clearAttackTarget();
        resetPath();
    }

    void bindHome(GlobalPos bed) {
        area = null;
        if (bed.equals(home)) return;
        home = bed;
        resetPath();
    }

    boolean hasBed() {
        return home != null && home.getDimension() == world().getRegistryKey() && FamiliarHome.loaded(world(), home.getPos())
                && world().getBlockState(home.getPos()).getBlock() instanceof BedBlock;
    }

    void setCombat(Combat next) {
        if (combat == next) return;
        combat = next;
        stopAttack();
    }

    void setFetch(boolean value) {
        if (fetch == value) return;
        fetch = value;
        if (!value && fetching != null) resetPath();
    }

    void setItems(List<Identifier> filters) {
        if (items.equals(filters)) return;
        items = List.copyOf(filters);
        if (fetching != null) resetPath();
    }

    private void stopAttack() {
        if (fox.getTarget() != null) resetPath();
        clearAttackTarget();
    }

    private void clearAttackTarget() {
        LivingEntity target = fox.getTarget();
        if (target != null) {
            ignoredTarget = target.getUuid();
            ignoreUntil = fox.age + 40;
        }
        fox.setTarget(null);
        ServerPlayerEntity owner = owner();
        if (owner != null) rememberCombatTimes(owner);
    }


    private void resetPath() {
        fetching = null;
        pickupPath = null;
        nextPath = 0;
        fox.getNavigation().stop();
        fox.setPosture(Posture.STANDING);
    }

    private void rememberCombatTimes(ServerPlayerEntity owner) {
        sawHit = owner.getLastAttackedTime();
        sawAttack = owner.getLastAttackTime();
    }

    private boolean protectedTarget(ServerPlayerEntity owner, LivingEntity target) {
        return target == fox || WhitelistUtils.isProtectedByOwner(owner, target)
                || target.isTeammate(owner) || target instanceof PlayerEntity other && !owner.shouldDamagePlayer(other)
                || target instanceof TameableEntity tame && owner.getUuid().equals(tame.getOwnerUuid())
                || target instanceof WitchFamiliarEntity otherFox && otherFox.isPlayerOwned()
                        && owner.getUuid().equals(otherFox.getOwnerUuid());
    }

    private boolean inAttackRange(ServerPlayerEntity owner, LivingEntity target) {
        if (target.getWorld() != fox.getWorld() || fox.squaredDistanceTo(target) > 32 * 32) return false;
        return switch (movement) {
            case FOLLOW -> owner.getWorld() == fox.getWorld() && owner.squaredDistanceTo(target) <= 32 * 32;
            case STAY -> stay != null && Vec3d.ofBottomCenter(stay).squaredDistanceTo(target.getPos()) <= 4
                    && fox.squaredDistanceTo(target) <= 4;
            case HOME -> atHome(target.getBlockPos());
        };
    }

    public boolean mayAttack(LivingEntity target) {
        ServerPlayerEntity owner = owner();
        return owner != null && target.isAlive() && !target.isSpectator() && !protectedTarget(owner, target)
                && inAttackRange(owner, target);
    }

    public boolean fireRingAffects(LivingEntity target) {
        return (target == fox.getTarget() || combat == Combat.HOSTILES && isHostile(target)) && fox.canTarget(target);
    }

    private static boolean isHostile(LivingEntity target) {
        return target instanceof Monster && !(target instanceof WitchFamiliarEntity other && other.isPlayerOwned());
    }

    boolean atHome(BlockPos pos) {
        if (!hasBed()) return false;
        if (area == null || world().getTime() >= surveyAt) {
            area = new FamiliarHome(world(), home.getPos());
            surveyAt = world().getTime() + 600;
        }
        return area.contains(pos);
    }

    @Override
    public boolean canStart() {
        if (rest.active() || movement != Movement.FOLLOW || fox.getTarget() != null) return true;
        boolean carrying = !fox.mouth().isEmpty();
        if (!carrying && (!fetch || items.isEmpty())) return false;
        ServerPlayerEntity owner = owner();
        if (owner == null || owner.getWorld() != world() || !owner.isAlive() || owner.isSpectator()) return carrying;
        if (!carrying) return findFetchTarget(owner);
        double distance = fox.squaredDistanceTo(owner);
        if (fox.hasVehicle() || fox.isLeashed()) return distance <= 9;
        // Close the last few blocks to deliver. At wolf-follow distances the follow goal owns navigation.
        return distance < FamiliarFollowOwnerGoal.START_DISTANCE * FamiliarFollowOwnerGoal.START_DISTANCE;
    }

    @Override
    public void stop() {
        fox.getNavigation().stop();
        nextPath = 0;
    }

    @Override public boolean shouldRunEveryTick() { return true; }

    /** Observe the owner's combat even while another goal has control of movement. */
    public void updateCombatTarget() {
        LivingEntity enemy = fox.getTarget();
        if (enemy != null && !fox.canTarget(enemy)) {
            fox.setTarget(null);
            resetPath();
        }
        ServerPlayerEntity owner = owner();
        if (owner != null) selectTarget(owner);
        rest.observe(owner);
    }

    @Override
    public void tick() {
        if (movement == Movement.HOME && home != null && FamiliarHome.loaded(world(), home.getPos()) && !hasBed()) {
            setMovement(Movement.STAY);
            FamiliarNetworking.refresh(fox);
        }
        ServerPlayerEntity owner = owner();
        LivingEntity enemy = fox.getTarget();
        if (enemy != null) {
            fight(enemy);
            return;
        }
        if (rest.tick(owner)) return;
        if (movement == Movement.STAY) {
            if (stay == null) stay = fox.getBlockPos();
            waitAt(stay);
            if (fox.posture() == Posture.SITTING && owner != null && owner.isAlive() && !owner.isSpectator()
                    && owner.getWorld() == world() && fox.squaredDistanceTo(owner) <= 64 && fox.canSee(owner)) {
                fox.getLookControl().lookAt(owner);
            }
            return;
        }
        boolean ownerNearby = owner != null && owner.isAlive() && owner.getWorld() == fox.getWorld()
                && !owner.isSpectator() && (movement == Movement.FOLLOW || atHome(owner.getBlockPos()));
        if (movement == Movement.HOME) {
            if (!hasBed()) { fox.getNavigation().stop(); return; }
            if (!atHome(fox.getBlockPos())) {
                returnTo(home.getPos());
                return;
            }
            if (ownerNearby && !ownerWasHome) greetUntil = fox.age + 80;
            ownerWasHome = ownerNearby;
        }
        if (!fox.mouth().isEmpty()) {
            if (ownerNearby) deliver(owner);
            else if (movement == Movement.HOME) waitAt(home.getPos());
            else fox.getNavigation().stop();
            return;
        }
        announced = false;
        deliveryStarted = -1;
        if (fetch && !items.isEmpty() && collect(owner)) return;
        if (movement == Movement.HOME && ownerNearby && fox.age < greetUntil) {
            if (fox.squaredDistanceTo(owner) > 6.25) walk(owner.getBlockPos(), 1.15);
            else {
                fox.getNavigation().stop();
                fox.setPosture(Posture.STANDING);
                if (fox.canSee(owner)) fox.getLookControl().lookAt(owner);
            }
        } else if (movement == Movement.HOME) {
            idleAtHome();
        }
    }

    private void selectTarget(ServerPlayerEntity owner) {
        LivingEntity candidate = null;
        if ((combat == Combat.GUARD || combat == Combat.GUARD_AND_ASSIST) && sawHit != owner.getLastAttackedTime()
                && owner.age - owner.getLastAttackedTime() <= 100) candidate = owner.getAttacker();
        if (candidate == null && (combat == Combat.ASSIST || combat == Combat.GUARD_AND_ASSIST)
                && sawAttack != owner.getLastAttackTime() && owner.age - owner.getLastAttackTime() <= 100) {
            candidate = owner.getAttacking();
        }
        rememberCombatTimes(owner);
        if (fox.getTarget() != null) return;
        if (candidate == null && combat == Combat.HOSTILES && fox.age % 10 == 0) {
            candidate = world().getEntitiesByClass(LivingEntity.class, fox.getBoundingBox().expand(16),
                    e -> isHostile(e) && !isIgnored(e) && fox.canSee(e) && fox.canTarget(e)).stream()
                    .min(Comparator.comparingDouble(fox::squaredDistanceTo)).orElse(null);
        }
        if (candidate != null && fox.canTarget(candidate)) {
            fox.setTarget(candidate);
            ignoredTarget = null;
            resetPath();
        }
    }

    private boolean isIgnored(LivingEntity target) {
        return fox.age < ignoreUntil && target.getUuid().equals(ignoredTarget);
    }

    private void fight(LivingEntity enemy) {
        fox.setPosture(Posture.STANDING);
        fox.getLookControl().lookAt(enemy, 30, 30);
        if (fox.squaredDistanceTo(enemy) <= Math.max(2.25, enemy.getWidth() * enemy.getWidth())
                && fox.canSee(enemy)) {
            fox.getNavigation().stop();
            if (fox.age >= nextBite) {
                fox.swingHand(Hand.MAIN_HAND);
                fox.tryAttack(enemy);
                nextBite = fox.age + 20;
            }
        } else if (movement != Movement.STAY) {
            walk(enemy.getBlockPos(), 1.2);
        }
    }

    private boolean findFetchTarget(@Nullable ServerPlayerEntity owner) {
        if (fetching != null && !eligible(fetching, owner)) fetching = null;
        if (fetching != null && fox.age >= fetchDeadline) {
            unreachableDrops.put(fetching.getUuid(), fox.age + 100);
            fetching = null;
        }
        if (fetching == null && fox.age >= nextSearch) {
            nextSearch = fox.age + 20;
            unreachableDrops.values().removeIf(until -> fox.age >= until);
            List<ItemEntity> drops = world().getEntitiesByClass(ItemEntity.class, fox.getBoundingBox().expand(14, 6, 14),
                    drop -> !unreachableDrops.containsKey(drop.getUuid()) && eligible(drop, owner));
            drops.sort(Comparator.comparingDouble(fox::squaredDistanceTo));
            // Bound pathfinding when a pile is on the other side of a wall.
            for (int i = 0; i < Math.min(4, drops.size()); i++) {
                ItemEntity drop = drops.get(i);
                boolean inReach = canPickUpNow(drop);
                pickupPath = inReach ? null : fetchPath(drop);
                if (inReach || pickupPath != null) {
                    fetching = drop;
                    nextPath = 0;
                    fetchDeadline = fox.age + 180;
                    break;
                }
                unreachableDrops.put(drop.getUuid(), fox.age + 100);
            }
        }
        return fetching != null;
    }

    private boolean collect(@Nullable ServerPlayerEntity owner) {
        if (!findFetchTarget(owner)) return false;
        fox.setPosture(Posture.STANDING);
        if (canPickUpNow(fetching)) {
            ItemStack stack = fetching.getStack();
            fox.sendPickup(fetching, stack.getCount());
            fox.setMouth(stack.copy());
            announced = false;
            deliveryStarted = -1;
            fetching.discard();
            resetPath();
        } else if (fox.age >= nextPath) {
            Path path = pickupPath != null ? pickupPath : fetchPath(fetching);
            pickupPath = null;
            nextPath = fox.age + 10;
            if (path == null || !fox.getNavigation().startMovingAlong(path, 1.15)) {
                unreachableDrops.put(fetching.getUuid(), fox.age + 100);
                resetPath();
                return false;
            }
        }
        return true;
    }

    private boolean canPickUpNow(ItemEntity drop) {
        return fox.squaredDistanceTo(drop) <= 1.5 && fox.canSee(drop);
    }

    @Nullable
    private Path fetchPath(ItemEntity drop) {
        Path path = fox.getNavigation().findPathTo(drop.getBlockPos(), 0);
        return path != null && path.reachesTarget() && allowedPath(path) ? path : null;
    }

    private boolean eligible(ItemEntity drop, @Nullable ServerPlayerEntity owner) {
        if (!drop.isAlive() || drop.cannotPickup() || drop.getStack().isEmpty()
                || !items.contains(Registries.ITEM.getId(drop.getStack().getItem()))) return false;
        UUID reserved = ((ItemPickupOwnerAccessor)drop).ssca$getPickupOwner();
        if (reserved != null && !reserved.equals(fox.getOwnerUuid())) return false;
        return movement == Movement.HOME ? atHome(drop.getBlockPos()) : owner != null
                && owner.getWorld() == fox.getWorld() && owner.squaredDistanceTo(drop) <= 24 * 24;
    }

    private void deliver(ServerPlayerEntity owner) {
        double distance = fox.squaredDistanceTo(owner);
        if (distance > 9) {
            deliveryStarted = -1;
            fox.setPosture(Posture.STANDING);
            walk(owner.getBlockPos(), 1.0);
            return;
        }
        if (deliveryStarted < 0) deliveryStarted = fox.age;
        Vec3d facing = Vec3d.fromPolar(0, owner.getYaw());
        BlockPos front = BlockPos.ofFloored(owner.getPos().add(facing.multiply(1.25)));
        if (fox.age - deliveryStarted < 50 && fox.getPos().squaredDistanceTo(Vec3d.ofBottomCenter(front)) > 0.85
                && safeFloor(front) && (movement != Movement.HOME || atHome(front))) {
            walk(front, 1.0);
            return;
        }
        fox.getNavigation().stop();
        fox.getLookControl().lookAt(owner);
        fox.setPosture(Posture.SITTING);
        if (!announced) {
            fox.playSound(SoundEvents.ENTITY_FOX_AMBIENT, 1f, 1.1f);
            announced = true;
        }
    }

    private void waitAt(BlockPos anchor) {
        if (anchor != null && fox.getPos().squaredDistanceTo(Vec3d.ofBottomCenter(anchor)) > 2.25) {
            returnTo(anchor);
        } else {
            fox.getNavigation().stop();
            fox.setPosture(Posture.SITTING);
        }
    }

    private void returnTo(BlockPos anchor) {
        fox.setPosture(Posture.STANDING);
        if (fox.getBlockPos().getSquaredDistance(anchor) > 24 * 24 && teleportNear(anchor)) return;
        walk(anchor, 1.1);
    }

    private void idleAtHome() {
        if (world().isNight() && rest.ordinaryBedtime()) {
            if (fox.getBlockPos().getSquaredDistance(home.getPos()) > 5) returnTo(home.getPos());
            else { fox.getNavigation().stop(); fox.setPosture(Posture.SLEEPING); }
            return;
        }
        fox.setPosture(Posture.STANDING);
        if (fox.age < nextRoam || !fox.getNavigation().isIdle()) return;
        nextRoam = fox.age + 40 + fox.getRandom().nextInt(60);
        BlockPos bed = home.getPos();
        List<BlockPos> indoors = area.destinations();
        for (int i = 0; i < 8; i++) {
            BlockPos pos = indoors.isEmpty() ? bed.add(fox.getRandom().nextBetween(-14, 14),
                    fox.getRandom().nextBetween(-2, 2), fox.getRandom().nextBetween(-14, 14))
                    : indoors.get(fox.getRandom().nextInt(indoors.size()));
            if (atHome(pos) && safeFloor(pos) && walk(pos, 0.8)) break;
        }
    }

    boolean allowedPath(Path path) {
        if (movement != Movement.HOME || !atHome(fox.getBlockPos())) return true;
        for (int i = path.getCurrentNodeIndex(); i < path.getLength(); i++) {
            if (!atHome(path.getNodePos(i))) return false;
        }
        return true;
    }

    private boolean walk(BlockPos to, double speed) {
        if (fox.age < nextPath) return !fox.getNavigation().isIdle();
        nextPath = fox.age + 10;
        Path path = fox.getNavigation().findPathTo(to, 0);
        if (path == null || !allowedPath(path)) {
            fox.getNavigation().stop();
            return false;
        }
        return fox.getNavigation().startMovingAlong(path, speed);
    }

    private boolean teleportNear(BlockPos center) {
        if (fox.age < nextPath || fox.hasVehicle() || fox.isLeashed()) return false;
        for (BlockPos pos : BlockPos.iterateOutwards(center, 3, 1, 3)) {
            if (safeFloor(pos) && (movement != Movement.HOME || atHome(pos))) {
                Vec3d at = Vec3d.ofBottomCenter(pos);
                fox.refreshPositionAndAngles(at.x, at.y, at.z, fox.getYaw(), fox.getPitch());
                fox.getNavigation().stop();
                nextPath = fox.age + 10;
                return true;
            }
        }
        return false;
    }

    private boolean safeFloor(BlockPos pos) {
        return FamiliarHome.loaded(world(), pos) && world().getWorldBorder().contains(pos)
                && world().getBlockState(pos.down()).isSideSolidFullSquare(world(), pos.down(), Direction.UP)
                && world().getFluidState(pos).isEmpty()
                && world().isSpaceEmpty(fox, fox.getBoundingBox().offset(Vec3d.ofBottomCenter(pos).subtract(fox.getPos())));
    }

    public void write(NbtCompound tag) {
        rest.write(tag);
        tag.putString("Movement", movement.name());
        tag.putString("Combat", combat.name());
        tag.putBoolean("Fetch", fetch);
        tag.putBoolean("Announced", announced);
        NbtList filters = new NbtList();
        for (Identifier item : items) filters.add(NbtString.of(item.toString()));
        tag.put("FetchItems", filters);
        if (home != null) {
            tag.putString("HomeDimension", home.getDimension().getValue().toString());
            tag.putLong("HomeBed", home.getPos().asLong());
        }
        if (stay != null) tag.putLong("Stay", stay.asLong());
        if (!fox.mouth().isEmpty()) tag.put("Mouth", fox.mouth().writeNbt(new NbtCompound()));
    }

    public void read(NbtCompound tag) {
        for (Movement mode : Movement.values()) if (mode.name().equals(tag.getString("Movement"))) movement = mode;
        for (Combat mode : Combat.values()) if (mode.name().equals(tag.getString("Combat"))) combat = mode;
        fetch = tag.getBoolean("Fetch");
        announced = tag.getBoolean("Announced");
        List<Identifier> filters = new ArrayList<>(3);
        for (NbtElement entry : tag.getList("FetchItems", NbtElement.STRING_TYPE)) {
            Identifier item = Identifier.tryParse(entry.asString());
            if (item != null && Registries.ITEM.containsId(item) && Registries.ITEM.get(item) != Items.AIR && !filters.contains(item)) filters.add(item);
            if (filters.size() == 3) break;
        }
        items = List.copyOf(filters);
        Identifier dimension = Identifier.tryParse(tag.getString("HomeDimension"));
        if (dimension != null && tag.contains("HomeBed", NbtElement.LONG_TYPE)) {
            home = GlobalPos.create(RegistryKey.of(RegistryKeys.WORLD, dimension), BlockPos.fromLong(tag.getLong("HomeBed")));
        }
        stay = tag.contains("Stay", NbtElement.LONG_TYPE) ? BlockPos.fromLong(tag.getLong("Stay")) : null;
        if (movement == Movement.HOME && home == null) movement = Movement.STAY;
        fox.setMouth(ItemStack.fromNbt(tag.getCompound("Mouth")));
        rest.read(tag.getCompound("NestRest"));
    }
}
