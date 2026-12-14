package net.jackcooper.shapeShifterCurseAddon.entity;

import net.jackcooper.shapeShifterCurseAddon.ability.fruit.GrudgeVines;
import net.jackcooper.shapeShifterCurseAddon.SscAddon;
import net.jackcooper.shapeShifterCurseAddon.ability.BoughEffectLayers;
import net.jackcooper.shapeShifterCurseAddon.effect.RegAddonEffects;
import net.jackcooper.shapeShifterCurseAddon.sound.AddonSoundRange;
import net.jackcooper.shapeShifterCurseAddon.util.AbilityUseGuard;
import net.jackcooper.shapeShifterCurseAddon.util.ImpactDamageSource;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.boss.WitherEntity;
import net.minecraft.entity.boss.dragon.EnderDragonEntity;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.damage.DamageTypes;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.projectile.thrown.ThrownEntity;
import net.minecraft.particle.DustParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;
import net.minecraft.world.World;
import org.joml.Vector3f;

public final class BloodOrbEntity extends ThrownEntity {
    public static final float RADIUS = .75f;

    public static double heightAboveFeet(Entity caster) {
        // Keep the lower edge above the ears even while aiming straight down.
        return Math.max(1.28, caster.getHeight() + .48) + RADIUS;
    }

    private static final DustParticleEffect DARK = new DustParticleEffect(new Vector3f(.48f,.004f,.058f), 1.55f);
    private static final DustParticleEffect RED = new DustParticleEffect(new Vector3f(1f,.08f,.13f), 1.05f);

    public BloodOrbEntity(EntityType<? extends BloodOrbEntity> type, World world) {
        super(type, world);
    }

    public BloodOrbEntity(ServerWorld world, ServerPlayerEntity player) {
        this(SscAddon.BLOOD_ORB, world);
        setOwner(player);
        Vec3d aim = player.getRotationVec(1);
        double height = heightAboveFeet(player);
        Vec3d origin = player.getPos().add(0, height, 0);
        var ceiling = world.raycast(new RaycastContext(player.getEyePos(), origin, RaycastContext.ShapeType.COLLIDER,
                RaycastContext.FluidHandling.NONE, player));
        if (ceiling.getType() == HitResult.Type.BLOCK) origin = ceiling.getPos().add(0,-.025,0);
        setPosition(origin);
        // Compensate for the higher release so a level throw still lands about 16 blocks away.
        setVelocity(aim.multiply(1.06).add(0, .12 - (origin.y-player.getY()-1.45)/16, 0));
    }

    @Override protected void initDataTracker() {}
    @Override protected float getGravity() { return .027f; }

    @Override protected boolean canHit(Entity entity) {
        return entity instanceof LivingEntity victim && getOwner() instanceof ServerPlayerEntity caster
                && super.canHit(entity) && AbilityUseGuard.enemy(caster, victim);
    }

    @Override public void tick() {
        super.tick();
        if (isRemoved()) return;
        if (getWorld().isClient) {
            Vec3d v = getVelocity();
            for (int i=0;i<6;i++) {
                Vec3d pos = getPos().subtract(v.multiply(.3+random.nextDouble()*1.6));
                getWorld().addParticle(i%3 == 0 ? RED : DARK, pos.x + random.nextGaussian()*.14,
                        pos.y + random.nextGaussian()*.14, pos.z + random.nextGaussian()*.14, 0, -.015, 0);
            }
        } else if (age >= 100 || !(getOwner() instanceof ServerPlayerEntity)) discard();
    }

    @Override protected void onCollision(HitResult hit) {
        if (!(getWorld() instanceof ServerWorld world) || isRemoved() || !(getOwner() instanceof ServerPlayerEntity owner)) return;
        Vec3d center = hit instanceof BlockHitResult block
                ? hit.getPos().add(Vec3d.of(block.getSide().getVector()).multiply(.035)) : hit.getPos();
        discard();
        AddonSoundRange.play(world,null,center.x,center.y,center.z, SoundEvents.ENTITY_GENERIC_EXPLODE,SoundCategory.PLAYERS,.85f,.62f);
        AddonSoundRange.play(world,null,center.x,center.y,center.z, SoundEvents.BLOCK_SLIME_BLOCK_BREAK,SoundCategory.PLAYERS,1.25f,.63f);
        world.spawnParticles(DARK,center.x,center.y,center.z,64,.86,.59,.86,.19);
        world.spawnParticles(RED,center.x,center.y,center.z,52,1.4,.54,1.4,.25);
        world.spawnParticles(ParticleTypes.EXPLOSION,center.x,center.y,center.z,1,0,0,0,0);
        var magic = new DamageSource(world.getRegistryManager().get(RegistryKeys.DAMAGE_TYPE).entryOf(DamageTypes.MAGIC), owner);
        var source = ImpactDamageSource.fromCenter(magic, center);
        GrudgeVines.area(owner,center,4);
        for (var e : world.getEntitiesByClass(LivingEntity.class, new Box(center,center).expand(4), t -> t != owner)) {
            if (!AbilityUseGuard.enemy(owner, e)) continue;
            Vec3d aim = e.getBoundingBox().getCenter();
            if (aim.squaredDistanceTo(center)>16 || world.raycast(new RaycastContext(center,aim,RaycastContext.ShapeType.COLLIDER,
                    RaycastContext.FluidHandling.NONE,owner)).getType()!=HitResult.Type.MISS) continue;
            float hp = e.getHealth()+e.getAbsorptionAmount();
            boolean player = e instanceof PlayerEntity;
            boolean damaged = e instanceof EnderDragonEntity dragon ? dragon.head.damage(source,21)
                    : e.damage(source,player ? 14 : 21);
            if (!damaged || !e.isAlive() || e.getHealth()+e.getAbsorptionAmount() >= hp
                    || e instanceof EnderDragonEntity || e instanceof WitherEntity) continue;
            var effect = player ? RegAddonEffects.BLOOD_SPLASH : StatusEffects.BLINDNESS;
            e.addStatusEffect(BoughEffectLayers.fromAbility(new StatusEffectInstance(effect,50,0,false,false,false)), owner);
        }
    }
}
