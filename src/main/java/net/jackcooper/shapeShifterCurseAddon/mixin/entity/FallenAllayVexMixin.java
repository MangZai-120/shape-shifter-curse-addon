package net.jackcooper.shapeShifterCurseAddon.mixin.entity;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.mob.VexEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.raid.RaiderEntity;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.server.network.ServerPlayerEntity;
import net.jackcooper.shapeShifterCurseAddon.util.WhitelistUtils;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.Box;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import net.jackcooper.shapeShifterCurseAddon.ability.FallenAllayVexSkill;
import net.minecraft.entity.passive.TameableEntity;
import net.minecraft.util.math.Vec3d;

@Mixin(VexEntity.class)
public abstract class FallenAllayVexMixin extends MobEntity {

	// These choices are local AI state. Discarding or unloading a vex releases them as well.
	@Unique private UUID ssc_addon$lockedTarget;
	@Unique private Vec3d ssc_addon$wanderDestination;
	@Unique private int ssc_addon$wanderTicks;
	// 标记/owner 解析结果缓存（每 20t 重解析一次；首拍 age/20 变化即初始化）
	@Unique
	private int ssc_addon$vexTagCheckedTick = -1;
	@Unique
	private boolean ssc_addon$isFallenVex;
	@Unique
	private UUID ssc_addon$ownerUuid;

	protected FallenAllayVexMixin(EntityType<? extends MobEntity> entityType, World world) {
		super(entityType, world);
	}

	@Inject(method = "tick", at = @At("HEAD"))
	private void ssc_addon$onVexTick(CallbackInfo ci) {
		if (this.getWorld().isClient()) return;

		// 标记/owner 解析降频到每 20t（tag 遍历 + UUID.fromString 每 tick 重解析同一字符串）：
		// 结果存 @Unique 字段，非采样 tick 直接用缓存；召唤后首拍（字段未初始化）立即解析。
		if (this.ssc_addon$vexTagCheckedTick != this.age / 20) {
			this.ssc_addon$vexTagCheckedTick = this.age / 20;
			Set<String> tags = this.getCommandTags();
			String ownerUuidStr = null;
			boolean isFallenVex = false;
			for (String tag : tags) {
				if (tag.equals("ssc_fallen_allay_vex")) {
					isFallenVex = true;
				} else if (tag.startsWith("owner:")) {
					ownerUuidStr = tag.substring("owner:".length());
				}
			}
			this.ssc_addon$isFallenVex = isFallenVex;
			this.ssc_addon$ownerUuid = (ownerUuidStr == null || !isFallenVex) ? null : UUID.fromString(ownerUuidStr);
		}
		if (!this.ssc_addon$isFallenVex || this.ssc_addon$ownerUuid == null) return;

		ServerWorld serverWorld = (ServerWorld) this.getWorld();
		ServerPlayerEntity owner = serverWorld.getServer().getPlayerManager().getPlayer(this.ssc_addon$ownerUuid);

		// On death, start cooldown if this was the last vex of the current cast.
		if (this.isDead() || this.getHealth() <= 0 || !this.isAlive()) {
			if (owner != null) {
				FallenAllayVexSkill.onVexGone(owner, this);
			}
			return;
		}

        if (owner == null || owner.getWorld() != serverWorld) {
            ssc_addon$lockedTarget = null;
            ssc_addon$wanderDestination = null;
            if (getTarget() != null) setTarget(null);
            return;
        }

        // Validate stored target; clear if dead/gone
        LivingEntity currentTarget = resolveTarget(serverWorld);

		// After a kill (or on first spawn), search around the VEX ITSELF for a new target
		// 无目标搜索降频到每 10t（待机常态下免每 tick 16 格全实体扫描；有目标后每 tick 照常校验目标存活）
		if (currentTarget == null) {
			if (this.age % 10 != 0) {
				this.setTarget(null);
				wanderNearOwner(owner);
				return;
			}
			currentTarget = findBestTarget(owner, serverWorld);
			if (currentTarget != null) {
				ssc_addon$lockedTarget = currentTarget.getUuid();
			}
		}

		if (currentTarget != null) {
			// Has a target: hand off to vanilla ChargeTargetGoal — no position restriction
			this.setTarget(currentTarget);
		} else {
			// No target: manually wander within 10-block sphere around owner
			this.setTarget(null);
			wanderNearOwner(owner);
		}
	}

	/**
	 * Wander within a 10-block sphere around owner.
	 * Picks a new random destination every 40 ticks (or when the current one is reached).
	 * If already beyond 10 blocks, fly back toward owner instead.
	 */
	@Unique
	private void wanderNearOwner(PlayerEntity owner) {
		double dist2ToOwner = this.squaredDistanceTo(owner);

		// If outside the sphere, fly back toward owner
		if (dist2ToOwner > 100.0) {
			Vec3d toOwner = owner.getPos().add(0, 1.0, 0).subtract(this.getPos());
			this.setVelocity(toOwner.normalize().multiply(Math.min(0.35, 0.1 + dist2ToOwner * 0.003)));
			ssc_addon$wanderDestination = null;
			ssc_addon$wanderTicks = 0;
			return;
		}

		Vec3d destination = ssc_addon$wanderDestination;
		if (destination == null || --ssc_addon$wanderTicks <= 0 || squaredDistanceTo(destination) < 1.0) {
			ThreadLocalRandom rand = ThreadLocalRandom.current();
			double ox, oy, oz;
			do {
				ox = (rand.nextDouble() * 2 - 1) * 10.0;
				oy = (rand.nextDouble() * 2 - 1) * 10.0;
				oz = (rand.nextDouble() * 2 - 1) * 10.0;
			} while (ox * ox + oy * oy + oz * oz > 100.0); // reject points outside sphere
			destination = owner.getPos().add(ox, oy, oz);
			ssc_addon$wanderDestination = destination;
			ssc_addon$wanderTicks = 40 + rand.nextInt(20);
		}

		Vec3d delta = destination.subtract(getPos());
		double d2 = delta.lengthSquared();
		if (d2 > 0.25) {
			this.setVelocity(delta.normalize().multiply(Math.min(0.3, 0.1 + d2 * 0.008)));
		}
	}

	/**
	 * Resolve the stored target; clear slot if dead or absent.
	 */
	@Unique
	private LivingEntity resolveTarget(ServerWorld serverWorld) {
		UUID targetId = ssc_addon$lockedTarget;
		if (targetId == null) return null;
		Entity e = serverWorld.getEntity(targetId);
		if (e instanceof LivingEntity le && le.isAlive()) return le;
		ssc_addon$lockedTarget = null;
		return null;
	}

	/**
	 * Find the best target centered on the VEX ITSELF (radius 16).
	 * Priority: marked (glowing) > player > hostile > other
	 */
	@Unique
	private LivingEntity findBestTarget(ServerPlayerEntity owner, ServerWorld serverWorld) {
		Box searchBox = this.getBoundingBox().expand(16.0);
		List<LivingEntity> candidates = serverWorld.getEntitiesByClass(LivingEntity.class, searchBox,
				e -> e != owner && e != this && e.isAlive()
						&& !(e instanceof VexEntity)
						&& !(e instanceof RaiderEntity));

		LivingEntity markedTarget = null;
		LivingEntity playerTarget = null;
		LivingEntity hostileTarget = null;
		LivingEntity otherTarget = null;

		for (LivingEntity e : candidates) {
			// 始终跳过自己的驯服动物
			if (e instanceof TameableEntity tameable
					&& owner.getUuid().equals(tameable.getOwnerUuid())) {
				continue;
			}
			// 统一白名单判定：受服务端总开关控制
			if (WhitelistUtils.isProtected(owner, e)) {
				continue;
			}

			if (e.hasStatusEffect(StatusEffects.GLOWING)) {
				if (markedTarget == null) markedTarget = e;
			} else if (e instanceof PlayerEntity) {
				if (playerTarget == null) playerTarget = e;
			} else if (e instanceof HostileEntity) {
				if (hostileTarget == null) hostileTarget = e;
			} else {
				if (otherTarget == null) otherTarget = e;
			}
		}

		return markedTarget != null ? markedTarget :
				playerTarget != null ? playerTarget :
						hostileTarget != null ? hostileTarget :
								otherTarget;
	}
}

