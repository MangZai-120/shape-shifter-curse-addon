package net.jackcooper.shapeShifterCurseAddon.entity;

import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.jackcooper.shapeShifterCurseAddon.familiar.FamiliarCompanion;
import net.jackcooper.shapeShifterCurseAddon.familiar.FamiliarFollowOwnerGoal;
import net.jackcooper.shapeShifterCurseAddon.familiar.FamiliarNetworking;
import net.jackcooper.shapeShifterCurseAddon.familiar.FamiliarSettings.Movement;
import net.jackcooper.shapeShifterCurseAddon.familiar.FamiliarSettings.Posture;
import net.jackcooper.shapeShifterCurseAddon.familiar.FamiliarSouls;
import net.minecraft.block.BlockState;
import net.minecraft.block.SweetBerryBushBlock;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.ai.goal.LongDoorInteractGoal;
import net.minecraft.entity.ai.goal.LookAroundGoal;
import net.minecraft.entity.ai.goal.LookAtEntityGoal;
import net.minecraft.entity.ai.goal.SwimGoal;
import net.minecraft.entity.ai.goal.WanderAroundFarGoal;
import net.minecraft.entity.ai.pathing.MobNavigation;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.entity.data.TrackedData;
import net.minecraft.entity.data.TrackedDataHandlerRegistry;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.passive.PassiveEntity;
import net.minecraft.entity.passive.TameableEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.EntityView;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

/** The player companion uses the vanilla owner, tame flag, sitting order and team rules. */
public final class TamedFamiliarEntity extends TameableEntity implements FamiliarEntity {
    private static final TrackedData<Boolean> SLEEPING = DataTracker.registerData(TamedFamiliarEntity.class, TrackedDataHandlerRegistry.BOOLEAN);
    private static final TrackedData<Boolean> FAST_GAIT = DataTracker.registerData(TamedFamiliarEntity.class, TrackedDataHandlerRegistry.BOOLEAN);
    private static final TrackedData<ItemStack> MOUTH = DataTracker.registerData(TamedFamiliarEntity.class, TrackedDataHandlerRegistry.ITEM_STACK);

    private final FamiliarCompanion companion = new FamiliarCompanion(this);
    private final FamiliarBody<TamedFamiliarEntity> body = new FamiliarBody<>(this, FAST_GAIT);
    private final FamiliarFireRing fireRing = new FamiliarFireRing(this, companion::fireRingAffects);
    @Nullable private BlockPos lastSafeGround;
    private int curedSwirlTicks;

    public TamedFamiliarEntity(EntityType<? extends TamedFamiliarEntity> type, World world) {
        super(type, world);
        if (!world.isClient) {
            goalSelector.add(0, new SwimGoal(this));
            if (getNavigation() instanceof MobNavigation) {
                goalSelector.add(1, new LongDoorInteractGoal(this, true) {
                    @Override public boolean canStart() {
                        return companion.movement() == Movement.HOME && super.canStart();
                    }
                });
            }
            goalSelector.add(2, companion);
            goalSelector.add(6, new FamiliarFollowOwnerGoal(this));
            goalSelector.add(8, new WanderAroundFarGoal(this, 1.0));
            goalSelector.add(10, new LookAtEntityGoal(this, PlayerEntity.class, 8.0f));
            goalSelector.add(10, new LookAroundGoal(this));
        }
    }

    @Override protected void initDataTracker() {
        super.initDataTracker();
        dataTracker.startTracking(SLEEPING, false);
        dataTracker.startTracking(FAST_GAIT, false);
        dataTracker.startTracking(MOUTH, ItemStack.EMPTY);
    }

    @Override public FamiliarBody<?> body() { return body; }
    // Yarn 1.20.1 exposes Tameable's world accessor under its intermediary name.
    @Override public EntityView method_48926() { return getWorld(); }
    public FamiliarCompanion companion() { return companion; }
    @Override public boolean isPlayerOwned() { return isTamed() && getOwnerUuid() != null; }
    @Override public ItemStack mouth() { return dataTracker.get(MOUTH); }
    public void setMouth(ItemStack stack) { dataTracker.set(MOUTH, stack); }

    @Override public Posture posture() {
        if (dataTracker.get(SLEEPING)) return Posture.SLEEPING;
        return isInSittingPose() ? Posture.SITTING : Posture.STANDING;
    }

    public void setPosture(Posture pose) {
        dataTracker.set(SLEEPING, pose == Posture.SLEEPING);
        setInSittingPose(pose == Posture.SITTING);
    }

    public void setMovement(Movement mode) {
        companion.applyMovement(mode);
        super.setSitting(mode == Movement.STAY);
    }

    @Override public void setSitting(boolean sitting) {
        if (!getWorld().isClient && (sitting || companion.movement() == Movement.STAY)) {
            setMovement(sitting ? Movement.STAY : Movement.FOLLOW);
        } else {
            super.setSitting(sitting);
        }
    }

    @Override public void setOwnerUuid(@Nullable UUID owner) {
        UUID previous = getOwnerUuid();
        super.setOwnerUuid(owner);
        // SSC's existing summon whitelist also consumes this tag. Vanilla owns the authoritative UUID.
        if (previous != null && !previous.equals(owner)) removeScoreboardTag("ssc_owner:" + previous);
        if (owner != null) addCommandTag("ssc_owner:" + owner);
    }

    @Override public boolean isBreedingItem(ItemStack stack) { return false; }
    @Override @Nullable public PassiveEntity createChild(ServerWorld world, PassiveEntity mate) { return null; }
    @Override public boolean canBeLeashedBy(PlayerEntity player) { return isOwner(player) && !isLeashed(); }
    @Override public Vec3d getLeashOffset() { return body.leashOffset(super.getLeashOffset()); }

    public static void registerInteractions() {
        // Vanilla detaches the lead before interactMob can handle feeding or empty-hand pet controls.
        UseEntityCallback.EVENT.register((player, world, hand, entity, hit) -> {
            if (player.isSpectator() || !(entity instanceof FamiliarEntity familiar)
                    || !(entity instanceof MobEntity mob) || mob.getHoldingEntity() != player) return ActionResult.PASS;
            ActionResult feeding = familiar.body().feedCatalyst(player, hand);
            if (feeding.isAccepted()) return feeding;
            if (!(entity instanceof TamedFamiliarEntity pet) || !pet.isOwner(player) || !player.getStackInHand(hand).isEmpty()
                    || (!player.isSneaking() && pet.mouth().isEmpty() && pet.posture() != Posture.SLEEPING)) return ActionResult.PASS;
            return pet.interactMob(player, hand);
        });
    }

    @Override public ActionResult interactMob(PlayerEntity player, Hand hand) {
        ActionResult feeding = body.feedCatalyst(player, hand);
        if (feeding.isAccepted()) return feeding;
        if (!isPlayerOwned() || !player.getStackInHand(hand).isEmpty()) return super.interactMob(player, hand);
        if (player instanceof ServerPlayerEntity owner && isOwner(owner)) {
            if (owner.isSneaking()) FamiliarNetworking.open(owner, this);
            else if (!companion.wakeFromNest() && !mouth().isEmpty()) handOver(owner);
        }
        return ActionResult.success(getWorld().isClient);
    }

    private void handOver(ServerPlayerEntity owner) {
        PlayerInventory inventory = owner.getInventory();
        ItemStack remaining = mouth().copy();
        while (!remaining.isEmpty()) {
            int slot = inventory.getOccupiedSlotWithRoomForStack(remaining);
            if (slot < 0) slot = inventory.getEmptySlot();
            if (slot < 0) break;
            int capacity = Math.min(remaining.getMaxCount(), inventory.getMaxCountPerStack()) - inventory.getStack(slot).getCount();
            int offered = Math.min(capacity, remaining.getCount());
            if (offered <= 0) break;
            ItemStack portion = remaining.copyWithCount(offered);
            inventory.insertStack(slot, portion);
            int accepted = offered - portion.getCount();
            if (accepted == 0) break;
            remaining.decrement(accepted);
        }
        setMouth(remaining);
        if (remaining.isEmpty()) setPosture(Posture.STANDING);
        else owner.sendMessage(Text.translatable("familiar.ssc_addon.inventory_full"), true);
    }

    @Override public boolean canTarget(LivingEntity target) {
        return super.canTarget(target) && companion.mayAttack(target);
    }

    @Override public void setTarget(@Nullable LivingEntity target) {
        if (target == null || canTarget(target)) super.setTarget(target);
    }

    @Override public boolean tryAttack(Entity target) {
        if (!(target instanceof LivingEntity living) || !canTarget(living)) return false;
        if (!getWorld().isClient) triggerAnim("movement", "attack");
        return super.tryAttack(target);
    }

    @Override protected void mobTick() {
        super.mobTick();
        companion.updateCombatTarget();
        body.updateGait();
        fireRing.tick();
    }

    @Override public void tick() {
        super.tick();
        if (isAlive() && getWorld() instanceof ServerWorld world) {
            if (isPlayerOwned() && isOnGround() && !getBlockPos().equals(lastSafeGround) && FamiliarSouls.safeForFamiliar(world, this))
                lastSafeGround = getBlockPos();
            if (curedSwirlTicks > 0 && --curedSwirlTicks == 0) updatePotionVisibility();
        }
    }

    @Override protected void updatePotionVisibility() {
        super.updatePotionVisibility();
        if (curedSwirlTicks > 0) FamiliarBody.showCureSwirls(this, StatusEffects.NAUSEA, curedSwirlTicks);
    }

    @Override protected void dropInventory() {
        super.dropInventory();
        if (!mouth().isEmpty()) {
            dropStack(mouth());
            setMouth(ItemStack.EMPTY);
        }
        if (isPlayerOwned() && getWorld() instanceof ServerWorld world) FamiliarSouls.get(world).died(this, world, lastSafeGround);
    }

    @Override public void writeCustomDataToNbt(NbtCompound nbt) {
        super.writeCustomDataToNbt(nbt);
        fireRing.write(nbt);
        if (curedSwirlTicks > 0) nbt.putInt("CuredSwirlTicks", curedSwirlTicks);
        if (lastSafeGround != null) {
            nbt.putLong("LastSafeGround", lastSafeGround.asLong());
            nbt.putString("LastSafeDimension", getWorld().getRegistryKey().getValue().toString());
        }
        NbtCompound settings = new NbtCompound();
        companion.write(settings);
        nbt.put("PlayerFamiliar", settings);
    }

    @Override public void readCustomDataFromNbt(NbtCompound nbt) {
        super.readCustomDataFromNbt(nbt);
        fireRing.read(nbt);
        lastSafeGround = nbt.contains("LastSafeGround", NbtElement.LONG_TYPE)
                && getWorld().getRegistryKey().getValue().toString().equals(nbt.getString("LastSafeDimension"))
                ? BlockPos.fromLong(nbt.getLong("LastSafeGround")) : null;
        curedSwirlTicks = MathHelper.clamp(nbt.getInt("CuredSwirlTicks"), 0, 200);
        companion.read(nbt.getCompound("PlayerFamiliar"));
        super.setSitting(companion.movement() == Movement.STAY);
        if (getNavigation() instanceof MobNavigation navigation) navigation.setCanPathThroughDoors(companion.movement() == Movement.HOME);
        if (isPlayerOwned()) setPersistent();
        if (curedSwirlTicks > 0) updatePotionVisibility();
    }

    @Override protected float turnHead(float yaw, float amount) {
        return hasVehicle() || hasPassengers() ? super.turnHead(yaw, amount) : body.turnHead(yaw, amount);
    }

    @Override public void travel(Vec3d movement) { if (!body.swim(movement)) super.travel(movement); }
    @Override public boolean isFireImmune() { return true; }
    @Override public boolean canHaveStatusEffect(StatusEffectInstance effect) {
        return !FamiliarBody.immuneTo(effect.getEffectType()) && super.canHaveStatusEffect(effect);
    }
    @Override public void slowMovement(BlockState state, Vec3d multiplier) {
        if (!(state.getBlock() instanceof SweetBerryBushBlock)) super.slowMovement(state, multiplier);
    }
    @Override public boolean damage(DamageSource source, float amount) {
        return !"sweetBerryBush".equals(source.getName()) && super.damage(source, amount);
    }

    @Override protected SoundEvent getAmbientSound() { return SoundEvents.ENTITY_FOX_AMBIENT; }
    @Override protected SoundEvent getHurtSound(DamageSource source) { return SoundEvents.ENTITY_FOX_HURT; }
    @Override protected SoundEvent getDeathSound() { return SoundEvents.ENTITY_FOX_DEATH; }
}
