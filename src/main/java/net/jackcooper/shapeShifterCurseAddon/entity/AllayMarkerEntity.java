package net.jackcooper.shapeShifterCurseAddon.entity;

import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.projectile.thrown.ThrownItemEntity;
import net.minecraft.particle.ItemStackParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.util.hit.HitResult;
import net.minecraft.world.World;

/** 两种标记共用寿命与命中粒子。白名单的增删由各自的命中处理决定。 */
abstract class AllayMarkerEntity extends ThrownItemEntity {
	AllayMarkerEntity(EntityType<? extends ThrownItemEntity> type, World world) {
		super(type, world);
	}

	AllayMarkerEntity(EntityType<? extends ThrownItemEntity> type, LivingEntity owner, World world) {
		super(type, owner, world);
	}

	AllayMarkerEntity(EntityType<? extends ThrownItemEntity> type, double x, double y, double z, World world) {
		super(type, x, y, z, world);
	}

	@Override
	public void tick() {
		super.tick();
		if (this.age > 40) {
			this.discard();
		}
	}

	@Override
	public void handleStatus(byte status) {
		if (status == 3) {
			for (int i = 0; i < 8; ++i) {
				this.getWorld().addParticle(new ItemStackParticleEffect(ParticleTypes.ITEM, this.getStack()),
						this.getX(), this.getY(), this.getZ(),
						((double) this.random.nextFloat() - 0.5D) * 0.08D,
						((double) this.random.nextFloat() - 0.5D) * 0.08D,
						((double) this.random.nextFloat() - 0.5D) * 0.08D);
			}
		}
	}

	@Override
	protected void onCollision(HitResult hitResult) {
		super.onCollision(hitResult);
		if (!this.getWorld().isClient) {
			this.getWorld().sendEntityStatus(this, (byte) 3);
			this.discard();
		}
	}
}
