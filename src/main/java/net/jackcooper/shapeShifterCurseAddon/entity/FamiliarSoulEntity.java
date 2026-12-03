package net.jackcooper.shapeShifterCurseAddon.entity;

import net.jackcooper.shapeShifterCurseAddon.familiar.FamiliarSouls;
import net.jackcooper.shapeShifterCurseAddon.item.RegAddonItems;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.FlyingItemEntity;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.entity.data.TrackedData;
import net.minecraft.entity.data.TrackedDataHandlerRegistry;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

import java.util.UUID;

public final class FamiliarSoulEntity extends Entity implements FlyingItemEntity, GeoEntity {
    private static final TrackedData<Boolean> RETURNING = DataTracker.registerData(FamiliarSoulEntity.class, TrackedDataHandlerRegistry.BOOLEAN);
    private static final RawAnimation HOVER = RawAnimation.begin().thenLoop("animation.familiar_spirit.hover");
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private UUID soul, owner;
    private Vec3d origin = Vec3d.ZERO;
    private int elapsed;

    public FamiliarSoulEntity(EntityType<? extends FamiliarSoulEntity> type, World world) {
        super(type, world);
        noClip = true;
        setNoGravity(true);
    }

    public void start(UUID soul, UUID owner, Vec3d at, boolean returning) {
        this.soul = soul;
        this.owner = owner;
        dataTracker.set(RETURNING, returning);
        origin = at;
        setPosition(at);
    }

    /** Vanilla checks this before sending the spawn packet to each individual observer. */
    @Override public boolean canBeSpectated(ServerPlayerEntity player) { return isReturning() || player.getUuid().equals(owner); }
    @Override public boolean canHit() { return !isReturning(); }
    @Override public boolean isAttackable() { return false; }
    @Override public boolean isFireImmune() { return true; }
    @Override public ItemStack getStack() { return RegAddonItems.FAMILIAR_SOUL.getDefaultStack(); }
    @Override protected void initDataTracker() { dataTracker.startTracking(RETURNING, false); }
    public boolean isReturning() { return dataTracker.get(RETURNING); }

    @Override public AnimatableInstanceCache getAnimatableInstanceCache() { return cache; }
    @Override public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "hover", 0, state -> state.setAndContinue(HOVER)));
    }

    @Override public void tick() {
        super.tick();
        if (getWorld().isClient) {
            if (isReturning() && age % 5 == 0) getWorld().addParticle(ParticleTypes.END_ROD, getX(), getY() + 0.17, getZ(), 0, 0.015, 0);
            return;
        }
        ServerWorld world = (ServerWorld)getWorld();
        FamiliarSouls souls = FamiliarSouls.get(world);
        if (soul == null || !souls.currentEntity(soul, getUuid(), isReturning(), world)) { discard(); return; }
        if (isReturning()) {
            if (!(world.getPlayerByUuid(owner) instanceof ServerPlayerEntity player)) { discard(); return; }
            Vec3d end = FamiliarSouls.landing(player);
            if (end == null) { discard(); return; }
            double t = Math.min(1.0, ++elapsed / 42.0);
            double progress = t * t;
            Vec3d sideways = end.subtract(origin).crossProduct(new Vec3d(0, 1, 0)).normalize();
            Vec3d arc = sideways.multiply(1.6).add(0, 2.6, 0).multiply(Math.sin(Math.PI * progress));
            setPosition(origin.lerp(end.add(0, 0.25, 0), progress).add(arc));
            if (t >= 1.0) {
                souls.finishFlight(world, soul, getUuid(), end);
                discard();
            }
        } else {
            double angle = ++elapsed * 0.027 + (soul.getLeastSignificantBits() & 255);
            Vec3d desired = origin.add(Math.cos(angle) * 0.83, Math.sin(angle * 1.7) * 0.18, Math.sin(angle) * 0.83);
            Vec3d step = getPos().lerp(desired, 0.12);
            if (world.isSpaceEmpty(this, getBoundingBox().offset(step.subtract(getPos())))
                    && world.getFluidState(BlockPos.ofFloored(step)).isEmpty()) setPosition(step);
            else setPosition(getPos().lerp(origin, 0.12));
        }
    }

    @Override public ActionResult interact(PlayerEntity player, Hand hand) {
        if (isReturning() || !player.getStackInHand(hand).isOf(Items.GLASS_BOTTLE)) return ActionResult.PASS;
        if (getWorld().isClient) return ActionResult.SUCCESS;
        if (player instanceof ServerPlayerEntity serverPlayer && FamiliarSouls.get(serverPlayer.getServerWorld()).bottle(serverPlayer, soul, hand)) {
            discard();
            return ActionResult.CONSUME;
        }
        return ActionResult.FAIL;
    }

    @Override protected void writeCustomDataToNbt(NbtCompound nbt) {
        if (soul != null) nbt.putUuid("Soul", soul);
        if (owner != null) nbt.putUuid("Owner", owner);
        nbt.putDouble("OriginX", origin.x); nbt.putDouble("OriginY", origin.y); nbt.putDouble("OriginZ", origin.z);
        nbt.putBoolean("Returning", isReturning());
        nbt.putInt("Elapsed", elapsed);
    }

    @Override protected void readCustomDataFromNbt(NbtCompound nbt) {
        soul = nbt.containsUuid("Soul") ? nbt.getUuid("Soul") : null;
        owner = nbt.containsUuid("Owner") ? nbt.getUuid("Owner") : null;
        origin = new Vec3d(nbt.getDouble("OriginX"), nbt.getDouble("OriginY"), nbt.getDouble("OriginZ"));
        dataTracker.set(RETURNING, nbt.getBoolean("Returning"));
        elapsed = nbt.getInt("Elapsed");
    }
}
