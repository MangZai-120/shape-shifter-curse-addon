package net.jackcooper.shapeShifterCurseAddon.entity;

import net.jackcooper.shapeShifterCurseAddon.ability.DreamSpirit;
import net.jackcooper.shapeShifterCurseAddon.sound.AddonSoundRange;
import net.jackcooper.shapeShifterCurseAddon.sound.RegAddonSounds;
import net.jackcooper.shapeShifterCurseAddon.spell.DomainManager;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.projectile.thrown.ThrownEntity;
import net.minecraft.particle.DustParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.ChunkSectionPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;

/** A short-lived projectile with no gravity. The server owns the cast and the impact. */
public final class DreamOrbEntity extends ThrownEntity {
    private static final DustParticleEffect LILAC = new DustParticleEffect(new Vector3f(.65f, .49f, 1), .72f);
    private static final DustParticleEffect TRAIL = new DustParticleEffect(new Vector3f(.55f, .8f, 1), .38f);
    private DreamSpirit spirit;

    public DreamOrbEntity(EntityType<? extends DreamOrbEntity> type, World world) {
        super(type, world);
    }

    public DreamOrbEntity(ServerPlayerEntity owner, DreamSpirit spirit) {
        this(RegAddonEntities.DREAM_ORB, owner.getServerWorld());
        this.spirit = spirit;
        setOwner(owner);
        setPosition(owner.getEyePos());
        setVelocity(owner.getRotationVec(1).normalize());
    }

    @Override protected void initDataTracker() {}
    @Override protected float getGravity() { return 0; }

    @Override protected boolean canHit(Entity entity) {
        return spirit != null && entity instanceof LivingEntity target && super.canHit(entity) && spirit.enemy(target);
    }

    @Override public void tick() {
        // ThrownEntity applies drag after collision. Keep the next swept segment one block long.
        Vec3d velocity = getVelocity().normalize();
        setVelocity(velocity);
        if (getWorld() instanceof ServerWorld world) {
            Vec3d end = getPos().add(velocity);
            if (spirit == null || !(getOwner() instanceof ServerPlayerEntity caster) || !caster.isAlive()
                    || caster.getWorld() != world || !world.getChunkManager().isChunkLoaded(
                    ChunkSectionPos.getSectionCoord(end.x), ChunkSectionPos.getSectionCoord(end.z))
                    || DomainManager.blocksPath(world, getPos(), end, .35)) {
                discard();
                return;
            }
        }
        super.tick();
        if (isRemoved()) return;
        if (getWorld().isClient) {
            if (age > 2) {
                Vec3d tail = getPos().subtract(velocity.multiply(.4));
                getWorld().addParticle(TRAIL, tail.x, tail.y - .18, tail.z, 0, -.01, 0);
            }
        } else if (age >= DreamSpirit.RANGE) {
            burst(getPos(), null);
        }
    }

    @Override protected void onCollision(HitResult hit) {
        if (getWorld().isClient || isRemoved()) return;
        Vec3d point = hit instanceof BlockHitResult block
                ? hit.getPos().add(Vec3d.of(block.getSide().getVector()).multiply(.02)) : hit.getPos();
        burst(point, hit instanceof EntityHitResult entity && entity.getEntity() instanceof LivingEntity living
                ? living : null);
    }

    private void burst(Vec3d point, @Nullable LivingEntity direct) {
        ServerWorld world = (ServerWorld) getWorld();
        discard();
        world.spawnParticles(LILAC, point.x, point.y, point.z, 22, .3, .3, .3, .08);
        world.spawnParticles(ParticleTypes.END_ROD, point.x, point.y, point.z, 8, .15, .15, .15, .07);
        AddonSoundRange.play(world, null, point.x, point.y, point.z, RegAddonSounds.DREAM_ORB_BURST,
                SoundCategory.PLAYERS, .65f, 1f);
        spirit.burst(point, direct);
    }
}
