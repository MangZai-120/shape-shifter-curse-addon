package net.jackcooper.shapeShifterCurseAddon.entity;

import net.jackcooper.shapeShifterCurseAddon.item.RegAddonItems;
import net.jackcooper.shapeShifterCurseAddon.util.AbilityUseGuard;
import net.jackcooper.shapeShifterCurseAddon.util.FormIdentifiers;
import net.jackcooper.shapeShifterCurseAddon.util.FormUtils;
import net.jackcooper.shapeShifterCurseAddon.util.TrinketUtils;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.mob.PathAwareEntity;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.core.animatable.GeoAnimatable;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

import java.util.Set;
import java.util.UUID;

/** The decoy is a real, short-lived AI target. A herd shares one hit set for the entire charge. */
public final class MistDeerEntity extends PathAwareEntity implements GeoAnimatable {
    public static final int DECOY_LIFETIME = 130;
    private static final int BELL_LIFETIME = 200;
    private static final int HERD_LIFETIME = 36;
    private static final RawAnimation RUN = RawAnimation.begin().thenLoop("sika_deer_3_walk");
    private static final RawAnimation REST = RawAnimation.begin().thenLoop("sika_deer_3_idle");
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private int lifetime = DECOY_LIFETIME;
    private UUID owner;
    private Vec3d heading = Vec3d.ZERO;
    private Set<UUID> herdHits;

    public MistDeerEntity(EntityType<? extends PathAwareEntity> type, World world) {
        super(type, world);
        setStepHeight(1);
    }

    public int lifetime() {
        return lifetime;
    }

    @Nullable
    public static MistDeerEntity spawn(ServerPlayerEntity player, Vec3d at, Vec3d direction, @Nullable Set<UUID> hits) {
        ServerWorld world = player.getServerWorld();
        MistDeerEntity echo = new MistDeerEntity(RegAddonEntities.MIST_DEER, world);
        echo.owner = player.getUuid();
        echo.heading = direction;
        echo.herdHits = hits;
        // Snapshot once so equipment changes cannot desync the decoy and its HUD timer.
        if (hits != null) echo.lifetime = HERD_LIFETIME;
        else if (TrinketUtils.isWearing(player, RegAddonItems.MISTBOUND_BELL)) echo.lifetime = BELL_LIFETIME;
        float yaw = (float) Math.toDegrees(Math.atan2(-direction.x, direction.z));
        echo.refreshPositionAndAngles(at.x, at.y, at.z, yaw, 0);
        echo.setHeadYaw(yaw);
        echo.setBodyYaw(yaw);
        ChunkPos chunk = echo.getChunkPos();
        if (!world.getChunkManager().isChunkLoaded(chunk.x, chunk.z)
                || !world.getWorldBorder().contains(echo.getBoundingBox())
                || !world.isSpaceEmpty(echo, echo.getBoundingBox()) || !world.spawnEntity(echo)) return null;
        return echo;
    }

    public boolean lure(ServerPlayerEntity player) {
        boolean lured = false;
        for (MobEntity hunter : getWorld().getEntitiesByClass(MobEntity.class, getBoundingBox().expand(12),
                mob -> mob.getTarget() == player && mob.canSee(this) && AbilityUseGuard.enemy(player, mob))) {
            hunter.setTarget(this);
            lured |= hunter.getTarget() == this;
        }
        return lured;
    }

    @Override
    public void tick() {
        if (getWorld() instanceof ServerWorld world) {
            if (owner == null || !(world.getPlayerByUuid(owner) instanceof ServerPlayerEntity player)
                    || !player.isAlive() || player.isSpectator() || !FormUtils.isForm(player, FormIdentifiers.MISTVEIL)
                    || age >= lifetime || isInLava()) {
                discard();
                return;
            }
            double speed = herdHits == null ? 0.27 : 0.54;
            Vec3d motion = heading.multiply(speed);
            setVelocity(motion.x, getVelocity().y, motion.z);
            if (age % 6 == 0 && (age > 0 || herdHits != null)) lure(player);
            if (herdHits != null) {
                for (var target : world.getEntitiesByClass(LivingEntity.class,
                        getBoundingBox().expand(0.62, 0.15, 0.62),
                        e -> !(e instanceof MistDeerEntity) && AbilityUseGuard.enemy(player, e))) {
                    if (!canSee(target) || !herdHits.add(target.getUuid())) continue;
                    if (target.damage(world.getDamageSources().playerAttack(player), 12))
                        target.takeKnockback(0.8, -heading.x, -heading.z);
                }
            }
            if ((age & 3) == 0) world.spawnParticles(ParticleTypes.GLOW, getX(), getY() + 0.85, getZ(),
                    2, 0.22, 0.35, 0.22, 0.01);
        }
        super.tick();
    }

    @Override public boolean damage(DamageSource source, float amount) { return false; }
    @Override protected void pushAway(Entity entity) {}
    @Override public boolean canBeLeashedBy(PlayerEntity player) { return false; }
    @Override public boolean isPushable() { return false; }
    @Override public boolean shouldSave() { return false; }
    @Override public boolean canImmediatelyDespawn(double distanceSquared) { return false; }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<MistDeerEntity>(this, "stride", 2, state ->
                state.setAndContinue(state.getLimbSwingAmount() > 0.01f ? RUN : REST)).setAnimationSpeed(1.75));
    }

    @Override public AnimatableInstanceCache getAnimatableInstanceCache() { return cache; }
    @Override public double getTick(Object object) { return age; }
}
