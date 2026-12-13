package net.jackcooper.shapeShifterCurseAddon.entity;

import net.jackcooper.shapeShifterCurseAddon.sound.AddonSoundRange;
import net.jackcooper.shapeShifterCurseAddon.spell.DomainManager;
import net.jackcooper.shapeShifterCurseAddon.spell.SpellDamageSource;
import net.minecraft.block.Blocks;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityDimensions;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.MovementType;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.entity.data.TrackedData;
import net.minecraft.entity.data.TrackedDataHandlerRegistry;
import net.minecraft.entity.projectile.PersistentProjectileEntity;
import net.minecraft.entity.projectile.ProjectileEntity;
import net.minecraft.entity.projectile.ProjectileUtil;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.particle.BlockStateParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

/** A temporary solid obstacle. It has no living-entity team, loot, hurt cooldown or spell rewards. */
public final class FrostWallPillarEntity extends Entity implements GeoEntity {
    public static final EntityDimensions SIZE = EntityDimensions.fixed(1, 3);
    private static final TrackedData<Integer> CASTER =
            DataTracker.registerData(FrostWallPillarEntity.class, TrackedDataHandlerRegistry.INTEGER);
    private static final TrackedData<Boolean> CRACKED =
            DataTracker.registerData(FrostWallPillarEntity.class, TrackedDataHandlerRegistry.BOOLEAN);
    private static final TrackedData<Byte> COLUMN_OFFSET =
            DataTracker.registerData(FrostWallPillarEntity.class, TrackedDataHandlerRegistry.BYTE);
    private static final RawAnimation RISE = RawAnimation.begin().thenPlayAndHold("rise");
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private float durability;
    private float initialDurability;
    private long expiresAt;

    public FrostWallPillarEntity(EntityType<? extends FrostWallPillarEntity> type, World world) {
        super(type, world);
        intersectionChecked = true;
        setNoGravity(true);
    }

    @Override protected void initDataTracker() {
        dataTracker.startTracking(CASTER, -1);
        dataTracker.startTracking(CRACKED, false);
        dataTracker.startTracking(COLUMN_OFFSET, (byte) 0);
    }

    public void raise(ServerPlayerEntity caster, Vec3d feet, Direction across, int offset, float durability, int duration) {
        dataTracker.set(CASTER, caster.getId());
        dataTracker.set(COLUMN_OFFSET, (byte) offset);
        setYaw(across.rotateYCounterclockwise().asRotation());
        setPosition(feet);
        this.durability = initialDurability = durability;
        expiresAt = getWorld().getTime() + duration;
    }

    public Entity getCaster() { return getWorld().getEntityById(dataTracker.get(CASTER)); }
    public boolean cracked() { return dataTracker.get(CRACKED); }
    public int columnOffset() { return dataTracker.get(COLUMN_OFFSET); }

    public static double surface(World world, BlockPos support) {
        return support.getY() + world.getBlockState(support).getCollisionShape(world, support)
                .getEndingCoord(Direction.Axis.Y, 0.5, 0.5);
    }

    @Override public void tick() {
        super.tick();
        if (!(getWorld() instanceof ServerWorld world) || isRemoved()) return;
        // A paused chunk cannot extend the spell. Unloaded pillars are never serialized.
        if (world.getTime() >= expiresAt || (age % 4 == 0 &&
                (surface(world, BlockPos.ofFloored(getX(), getY() - 1.0e-5, getZ())) != getY()
                        || world.getBlockCollisions(null, getBoundingBox()).iterator().hasNext()))) {
            world.spawnParticles(ParticleTypes.SNOWFLAKE, getX(), getY() + 1.4, getZ(), 12, .34, .82, .34, .025);
            discard();
        }
    }

    @Override public boolean canHit() { return !isRemoved(); }
    @Override public boolean isCollidable() { return canHit(); }
    @Override public boolean canUsePortals() { return false; }
    @Override public boolean isPushedByFluids() { return false; }
    @Override public void move(MovementType type, Vec3d movement) {}

    public void hitBySpell(ProjectileEntity projectile, float amount) {
        damage(SpellDamageSource.of(getDamageSources(), projectile, projectile.getOwner()), amount);
    }

    /** For attacks with a custom trajectory that normally test only terrain. */
    public static boolean intercept(ProjectileEntity shot, Vec3d end, float damage) {
        Vec3d start = shot.getPos();
        EntityHitResult hit = ProjectileUtil.raycast(shot, start, end,
                shot.getBoundingBox().stretch(end.subtract(start)),
                e -> e instanceof FrostWallPillarEntity && e.canHit() && !DomainManager.blocksTargeting(shot, e),
                start.squaredDistanceTo(end));
        if (hit == null) return false;
        shot.setPosition(hit.getPos());
        ((FrostWallPillarEntity) hit.getEntity()).hitBySpell(shot, damage);
        return true;
    }

    @Override public boolean damage(DamageSource source, float amount) {
        if (!(getWorld() instanceof ServerWorld world) || isInvulnerableTo(source)
                || DomainManager.blocksTargeting(source.getSource(), this)) return false;
        // Stop the vanilla piercing loop before it continues to entities behind this pillar.
        if (source.getSource() instanceof PersistentProjectileEntity arrow) arrow.setPierceLevel((byte) 0);
        if (amount <= 0 || !Float.isFinite(amount)) return false;
        durability -= amount;
        boolean broken = durability <= 0;
        world.spawnParticles(new BlockStateParticleEffect(ParticleTypes.BLOCK, Blocks.BLUE_ICE.getDefaultState()),
                getX(), getY() + 1.5, getZ(), broken ? 26 : 7, .39, .75, .39, .08);
        AddonSoundRange.play(world, null, getX(), getY() + 1.5, getZ(),
                broken ? SoundEvents.BLOCK_GLASS_BREAK : SoundEvents.BLOCK_AMETHYST_BLOCK_HIT,
                SoundCategory.BLOCKS, broken ? 0.9f : 0.7f, broken ? 0.85f : 1.25f);
        if (broken) discard();
        else if (durability <= initialDurability * .5f) dataTracker.set(CRACKED, true);
        return true;
    }

    @Override public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "rise", 0, state -> state.setAndContinue(RISE)));
    }

    @Override public AnimatableInstanceCache getAnimatableInstanceCache() { return cache; }
    @Override protected void readCustomDataFromNbt(NbtCompound nbt) {}
    @Override protected void writeCustomDataToNbt(NbtCompound nbt) {}
}
