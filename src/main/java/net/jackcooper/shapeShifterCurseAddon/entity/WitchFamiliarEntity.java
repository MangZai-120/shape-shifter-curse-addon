package net.jackcooper.shapeShifterCurseAddon.entity;

import java.util.EnumSet;
import java.util.List;
import java.util.UUID;
import net.jackcooper.shapeShifterCurseAddon.SscAddon;
import net.jackcooper.shapeShifterCurseAddon.sound.AddonSoundRange;
import net.jackcooper.shapeShifterCurseAddon.util.FormIdentifiers;
import net.jackcooper.shapeShifterCurseAddon.util.FormUtils;
import net.jackcooper.shapeShifterCurseAddon.util.ParticleUtils;
import net.minecraft.block.BlockState;
import net.minecraft.block.SweetBerryBushBlock;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityGroup;
import net.minecraft.entity.EntityStatuses;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.ai.goal.ActiveTargetGoal;
import net.minecraft.entity.ai.goal.Goal;
import net.minecraft.entity.ai.goal.LookAroundGoal;
import net.minecraft.entity.ai.goal.LookAtEntityGoal;
import net.minecraft.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.entity.ai.goal.PrioritizedGoal;
import net.minecraft.entity.ai.goal.RevengeGoal;
import net.minecraft.entity.ai.goal.SwimGoal;
import net.minecraft.entity.ai.goal.TrackTargetGoal;
import net.minecraft.entity.ai.goal.WanderAroundFarGoal;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.entity.data.TrackedData;
import net.minecraft.entity.data.TrackedDataHandlerRegistry;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.entity.mob.VexEntity;
import net.minecraft.entity.mob.WitchEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.raid.RaiderEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.minecraft.world.WorldEvents;
import net.onixary.shapeShifterCurseFabric.items.RegCustomItem;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.animatable.GeoEntity;

/** Hostile wild or witch-bound familiar, including the 15-second conversion. */
public class WitchFamiliarEntity extends HostileEntity implements FamiliarEntity {
    private static final Identifier VANILLA_FAMILIAR_FOX_3 = new Identifier("shape-shifter-curse", "familiar_fox_3");
    private enum Bond { WILD, WITCH, CONVERTING }
    private static final TrackedData<Byte> BOND = DataTracker.registerData(WitchFamiliarEntity.class, TrackedDataHandlerRegistry.BYTE);
    private static final TrackedData<Boolean> FAST_GAIT = DataTracker.registerData(WitchFamiliarEntity.class, TrackedDataHandlerRegistry.BOOLEAN);
    private final FamiliarBody<WitchFamiliarEntity> body = new FamiliarBody<>(this, FAST_GAIT);
    private final FamiliarFireRing fireRing = new FamiliarFireRing(this, this::shouldFireRingAffect);
    @Nullable private UUID witchOwner;
    @Nullable private UUID adopter;
    private int conversionTicks;

    public WitchFamiliarEntity(EntityType<? extends HostileEntity> type, World world) { super(type, world); }

	public static DefaultAttributeContainer.Builder createWitchFamiliarAttributes() {
		return HostileEntity.createHostileAttributes()
				.add(EntityAttributes.GENERIC_MAX_HEALTH, 14.0)       // 7颗心（与使魔形态一致）
				.add(EntityAttributes.GENERIC_ATTACK_DAMAGE, 4.0)     // 2颗心近战伤害
				.add(EntityAttributes.GENERIC_MOVEMENT_SPEED, 0.35)   // 与狼相近的移速
				.add(EntityAttributes.GENERIC_FOLLOW_RANGE, 20.0);    // 追踪范围
	}

    @Override public FamiliarBody<?> body() { return body; }
    @Override public boolean hasWitchCollar() { return dataTracker.get(BOND) == Bond.WITCH.ordinal(); }
    @Override public boolean isConverting() { return dataTracker.get(BOND) == Bond.CONVERTING.ordinal(); }

    public void bindToWitch(UUID witch) {
        if (witchOwner != null || adopter != null) return;
        witchOwner = witch;
        dataTracker.set(BOND, (byte)Bond.WITCH.ordinal());
    }

    @Override
    protected void initDataTracker() {
        super.initDataTracker();
        dataTracker.startTracking(BOND, (byte)Bond.WILD.ordinal());
        dataTracker.startTracking(FAST_GAIT, false);
    }

    @Override public Vec3d getLeashOffset() { return body.leashOffset(super.getLeashOffset()); }

    @Override
    protected ActionResult interactMob(PlayerEntity player, Hand hand) {
        ActionResult feeding = body.feedCatalyst(player, hand);
        if (feeding.isAccepted()) return feeding;
        ItemStack stack = player.getStackInHand(hand);
        if (!stack.isOf(RegCustomItem.POWERFUL_INHIBITOR)) return super.interactMob(player, hand);
        if (getWorld().isClient) return ActionResult.SUCCESS;
        if (witchOwner != null || adopter != null || !hasStatusEffect(StatusEffects.WEAKNESS)) return ActionResult.CONSUME;
        if (!player.getAbilities().creativeMode) stack.decrement(1);
        adopter = player.getUuid();
        conversionTicks = 300;
        dataTracker.set(BOND, (byte)Bond.CONVERTING.ordinal());
        removeStatusEffect(StatusEffects.WEAKNESS);
        updatePotionVisibility();
        getWorld().sendEntityStatus(this, EntityStatuses.PLAY_CURE_ZOMBIE_VILLAGER_SOUND);
        setPersistent();
        resetGoals();
        return ActionResult.CONSUME;
    }

    private void resetGoals() {
        goalSelector.getRunningGoals().forEach(PrioritizedGoal::stop);
        targetSelector.getRunningGoals().forEach(PrioritizedGoal::stop);
        goalSelector.clear(goal -> true);
        targetSelector.clear(goal -> true);
        getNavigation().stop();
        setTarget(null);
        setAttacker(null);
        if (!isConverting()) initGoals();
    }

    private void finishConversion(ServerWorld world) {
        TamedFamiliarEntity pet = SscAddon.TAMED_FAMILIAR_ENTITY.create(world);
        if (pet == null) return;
        // Initialise vanilla ownership before entity-load listeners examine the replacement.
        NbtCompound data = writeNbt(new NbtCompound());
        data.remove("UUID");
        data.remove("Passengers");
        data.putUuid("Owner", adopter);
        data.putInt("CuredSwirlTicks", 200);
        pet.readNbt(data);
        if (!world.spawnEntity(pet)) return;
        Entity vehicle = getVehicle();
        if (vehicle != null) {
            stopRiding();
            pet.startRiding(vehicle, true);
        }
        for (Entity passenger : List.copyOf(getPassengerList())) passenger.startRiding(pet, true);
        Entity holder = getHoldingEntity();
        if (holder != null) {
            detachLeash(true, false);
            pet.attachLeash(holder, true);
        }
        discard();
        ServerPlayerEntity owner = world.getServer().getPlayerManager().getPlayer(adopter);
        // Use vanilla's completion hook (including its advancement) only after the spawn succeeded.
        if (owner != null) pet.setOwner(owner);
        if (!pet.isSilent()) world.syncWorldEvent(null, WorldEvents.ZOMBIE_VILLAGER_CURED, pet.getBlockPos(), 0);
    }

	@Override
	public void handleStatus(byte status) {
		if (status != EntityStatuses.PLAY_CURE_ZOMBIE_VILLAGER_SOUND) {
			super.handleStatus(status);
		} else if (!isSilent()) {
			getWorld().playSound(getX(), getEyeY(), getZ(), SoundEvents.ENTITY_ZOMBIE_VILLAGER_CURE,
					getSoundCategory(), 1.0f + random.nextFloat(), random.nextFloat() * 0.7f + 0.3f, false);
		}
	}

    @Override
    protected void updatePotionVisibility() {
        super.updatePotionVisibility();
        if (isConverting()) FamiliarBody.showCureSwirls(this, StatusEffects.STRENGTH, conversionTicks);
    }

    @Override protected boolean isDisallowedInPeaceful() { return !isConverting() && super.isDisallowedInPeaceful(); }
    @Override public boolean isAngryAt(PlayerEntity player) { return !isConverting() && super.isAngryAt(player); }

	/**
	 * 从世界中获取主人女巫实体
	 */
	public WitchEntity getOwnerWitch() {
		if (!hasWitchCollar() || witchOwner == null) return null;
		if (!(this.getWorld() instanceof ServerWorld serverWorld)) return null;
		var entity = serverWorld.getEntity(witchOwner);
		if (entity instanceof WitchEntity witch && witch.isAlive()) return witch;
		return null;
	}

	@Override
	protected void initGoals() {
		// 移动/战斗目标
		this.goalSelector.add(0, new SwimGoal(this));
		this.goalSelector.add(1, new MeleeAttackGoal(this, 1.2, false));
		this.goalSelector.add(2, new FollowOwnerWitchGoal(this, 1.0, 10.0f, 3.0f, 16.0f));
		this.goalSelector.add(3, new WanderAroundFarGoal(this, 0.8));
		this.goalSelector.add(4, new LookAtEntityGoal(this, PlayerEntity.class, 8.0f));
		this.goalSelector.add(5, new LookAroundGoal(this));

		// 索敌目标（排除友军）
		this.targetSelector.add(1, new CopyOwnerTargetGoal(this));
		this.targetSelector.add(2, new RevengeGoal(this, RaiderEntity.class, WitchFamiliarEntity.class));
		this.targetSelector.add(3, new ActiveTargetGoal<>(this, PlayerEntity.class, true, this::shouldAttackPlayer));
	}

	/**
	 * 判断是否应该攻击该玩家
	 * 不攻击：原版使魔、堕落悦灵形态的玩家（劫掠阵营友军）
	 */
	private boolean shouldAttackPlayer(LivingEntity target) {
		if (!(target instanceof PlayerEntity player)) return false;
		return !FormUtils.isAnyForm(player,
				FormIdentifiers.FALLEN_ALLAY_SP,
				VANILLA_FAMILIAR_FOX_3
		);
	}

	@Override
	public boolean canTarget(LivingEntity target) {
		if (isConverting()) return false;
		// 不攻击劫掠阵营、恼鬼、女巫、其他女巫使魔
		if (target instanceof RaiderEntity) return false;
		if (target instanceof VexEntity) return false;
		if (target instanceof WitchEntity) return false;
		if (target instanceof WitchFamiliarEntity) return false;
		return super.canTarget(target);
	}

	@Override
	public void setTarget(LivingEntity target) {
		if (target != null && isConverting()) return;
		super.setTarget(target);
	}

	@Override
	public boolean tryAttack(Entity target) {
		if (isConverting()) return false;
		if (!getWorld().isClient) triggerAnim("movement", "attack");
		return super.tryAttack(target);
	}

    @Override
    public void tick() {
        super.tick();
        if (isAlive() && isConverting() && getWorld() instanceof ServerWorld world && --conversionTicks <= 0) {
            // A cancelled spawn keeps the converting wild entity and its original inventory.
            conversionTicks = 20;
            finishConversion(world);
        }
    }

    @Override
    protected float turnHead(float yaw, float amount) {
        return hasVehicle() || hasPassengers() ? super.turnHead(yaw, amount) : body.turnHead(yaw, amount);
    }

    @Override
    public void mobTick() {
        if (isConverting()) return;
        super.mobTick();
        body.updateGait();
        fireRing.tick();
        if (age % 10 == 0 && getWorld() instanceof ServerWorld world) {
            ParticleUtils.spawnParticles(world, ParticleTypes.SOUL_FIRE_FLAME, getX(), getY() + 0.5, getZ(), 1, 0.2, 0.3, 0.2, 0.0);
        }
        if (witchOwner == null && age % 20 == 0) tryBondWithNearbyWitch();
    }

	/**
	 * 无主使魔认主逻辑：扫描视线范围内的女巫，认最近的为主
	 * 认主后会自动被 FollowOwnerWitchGoal 和 CopyOwnerTargetGoal 管理
	 */
	private void tryBondWithNearbyWitch() {
		if (!(this.getWorld() instanceof ServerWorld serverWorld)) return;

		double searchRange = 16.0; // 16格搜索范围
		List<WitchEntity> witches = serverWorld.getEntitiesByClass(
				WitchEntity.class,
				this.getBoundingBox().expand(searchRange),
				witch -> witch.isAlive() && this.canSee(witch)
		);

		if (witches.isEmpty()) return;

		// 找最近的女巫
		WitchEntity nearest = null;
		double nearestDistSq = Double.MAX_VALUE;
		for (WitchEntity witch : witches) {
			double distSq = this.squaredDistanceTo(witch);
			if (distSq < nearestDistSq) {
				nearestDistSq = distSq;
				nearest = witch;
			}
		}

		if (nearest != null) {
			bindToWitch(nearest.getUuid());
			// 产生爱心粒子表示认主成功
			ParticleUtils.spawnParticles(serverWorld, ParticleTypes.HEART,
					this.getX(), this.getY() + 0.8, this.getZ(), 3, 0.3, 0.3, 0.3, 0.0);
		}
	}

	/**
	 * 火环伤害的目标筛选
	 */
	private boolean shouldFireRingAffect(LivingEntity entity) {
		if (!entity.isAlive()) return false;
		// 不影响劫掠阵营
		if (entity instanceof RaiderEntity) return false;
		if (entity instanceof VexEntity) return false;
		if (entity instanceof WitchEntity) return false;
		if (entity instanceof WitchFamiliarEntity) return false;
		// 不影响原版使魔/堕落悦灵形态的玩家（劫掠阵营友军）
		if (entity instanceof PlayerEntity player) {
			return !FormUtils.isAnyForm(player,
					FormIdentifiers.FALLEN_ALLAY_SP,
					VANILLA_FAMILIAR_FOX_3);
		}
		return true;
	}

    @Override
    public void writeCustomDataToNbt(NbtCompound nbt) {
        super.writeCustomDataToNbt(nbt);
        fireRing.write(nbt);
        if (witchOwner != null) nbt.putUuid("WitchOwner", witchOwner);
        if (adopter != null) {
            nbt.putUuid("TamingPlayer", adopter);
            nbt.putInt("FamiliarConversion", conversionTicks);
        }
    }

    @Override
    public void readCustomDataFromNbt(NbtCompound nbt) {
        super.readCustomDataFromNbt(nbt);
        fireRing.read(nbt);
        witchOwner = nbt.containsUuid("WitchOwner") ? nbt.getUuid("WitchOwner") : null;
        adopter = witchOwner == null && nbt.containsUuid("TamingPlayer") ? nbt.getUuid("TamingPlayer") : null;
        conversionTicks = MathHelper.clamp(nbt.getInt("FamiliarConversion"), 0, 300);
        Bond bond = witchOwner != null ? Bond.WITCH : adopter != null ? Bond.CONVERTING : Bond.WILD;
        dataTracker.set(BOND, (byte)bond.ordinal());
        if (isConverting()) {
            setPersistent();
            removeStatusEffect(StatusEffects.WEAKNESS);
            updatePotionVisibility();
        }
        resetGoals();
    }

	// ========== 音效 ==========

	@Override
	protected SoundEvent getAmbientSound() {
		return SoundEvents.ENTITY_FOX_AMBIENT;
	}

	@Override
	protected SoundEvent getHurtSound(DamageSource source) {
		return SoundEvents.ENTITY_FOX_HURT;
	}

	@Override
	protected SoundEvent getDeathSound() {
		return SoundEvents.ENTITY_FOX_DEATH;
	}

	// ========== GeoEntity 实现 ==========

	@Override
	public boolean isFireImmune() {
		return true;
	}

	/**
	 * 归属劫掠阵营（ILLAGER组）
	 * 使 SSC 的 MobEntityTeamMixin 能正确识别女巫使魔为劫掠阵营成员，
	 * 从而让拥有 PillagerFriendlyPower 的使魔形态玩家被视为队友
	 */
	@Override
	public EntityGroup getGroup() {
		return EntityGroup.ILLAGER;
	}

    @Override
    public boolean canHaveStatusEffect(StatusEffectInstance effect) {
        return !FamiliarBody.immuneTo(effect.getEffectType()) && super.canHaveStatusEffect(effect);
    }

	/**
	 * 免疫浆果丛减速效果
	 */
	@Override
	public void slowMovement(BlockState state, Vec3d multiplier) {
		if (state.getBlock() instanceof SweetBerryBushBlock) {
			return; // 浆果丛不对女巫使魔产生减速
		}
		super.slowMovement(state, multiplier);
	}

	/**
	 * 免疫浆果丛伤害 + 使魔玩家攻击时复刻SSC原版劫掠阵营交互效果
	 * （对应 form_familiar_fox_3_no_attack_witch.json + hurt_when_attack_witch.json）
	 */
	@Override
	public boolean damage(DamageSource source, float amount) {
		// 浆果丛免疫
		if ("sweetBerryBush".equals(source.getName())) {
			return false;
		}

		// 原版使魔/堕落悦灵形态玩家攻击女巫使魔 → 和SSC原版攻击劫掠阵营效果一致
		if (source.getAttacker() instanceof PlayerEntity player) {
			if (FormUtils.isAnyForm(player,
					FormIdentifiers.FALLEN_ALLAY_SP,
					VANILLA_FAMILIAR_FOX_3)) {
				handleFamiliarPlayerAttack(player);
				return false; // 不受伤害
			}
		}

		return super.damage(source, amount);
	}

	/**
	 * 处理使魔玩家攻击女巫使魔的效果（复刻SSC原版机制）
	 * - 治疗女巫使魔20HP（no_attack_witch）
	 * - 玩家自伤1HP + 击退（hurt_when_attack_witch）
	 * - 播放末影之眼消散音效
	 */
	private void handleFamiliarPlayerAttack(PlayerEntity player) {
		if (!(this.getWorld() instanceof ServerWorld serverWorld)) return;

		// 治疗女巫使魔20HP
		this.heal(20.0f);

		// 播放音效
		AddonSoundRange.play(serverWorld, null, this.getX(), this.getY(), this.getZ(),
				SoundEvents.ENTITY_ENDER_EYE_DEATH, SoundCategory.NEUTRAL, 1.0f, 1.0f);

		// 玩家自伤1HP
		player.damage(player.getDamageSources().generic(), 1.0f);

		// 玩家击退（向后 z:-0.5，向上 y:0.5，local_horizontal_normalized空间）
		Vec3d lookDir = player.getRotationVector();
		double horizontalLen = Math.sqrt(lookDir.x * lookDir.x + lookDir.z * lookDir.z);
		if (horizontalLen > 0.001) {
			// 归一化水平方向后施加击退
			player.addVelocity(
					-lookDir.x / horizontalLen * 0.5,
					0.5,
					-lookDir.z / horizontalLen * 0.5
			);
		} else {
			player.addVelocity(0, 0.5, 0);
		}
		player.velocityModified = true;
	}

    @Override
    public void travel(Vec3d movement) {
        if (isConverting()) {
            setVelocity(0, getVelocity().y, 0);
            super.travel(Vec3d.ZERO);
        } else if (!body.swim(movement)) {
            super.travel(movement);
        }
    }

	// ========== 自定义AI目标 ==========

	/**
	 * 跟随主人女巫目标（类似狼的跟随主人逻辑）
	 * 当距离超过 maxDistance 时传送到主人身边
	 * 在 minDistance 以内时停止移动
	 */
	static class FollowOwnerWitchGoal extends Goal {
		private final WitchFamiliarEntity familiar;
		private final double speed;
		private final float maxDistance;      // 超过此距离传送
		private final float minDistance;      // 靠近到此距离停止
		private final float startDistance;    // 距离超过此值开始跟随
		private WitchEntity owner;
		private int updateCountdown;

		public FollowOwnerWitchGoal(WitchFamiliarEntity familiar, double speed, float maxDistance, float minDistance, float startDistance) {
			this.familiar = familiar;
			this.speed = speed;
			this.maxDistance = maxDistance;
			this.minDistance = minDistance;
			this.startDistance = startDistance;
			this.setControls(EnumSet.of(Control.MOVE, Control.LOOK));
		}

		@Override
		public boolean canStart() {
			WitchEntity witch = this.familiar.getOwnerWitch();
			if (witch == null) return false;
			// 正在攻击时不跟随（让战斗目标优先）
			if (this.familiar.getTarget() != null) return false;
			if (this.familiar.squaredDistanceTo(witch) < (double) this.startDistance * this.startDistance) return false;
			this.owner = witch;
			return true;
		}

		@Override
		public boolean shouldContinue() {
			if (this.familiar.getNavigation().isIdle()) return false;
			if (this.familiar.getTarget() != null) return false;
			return this.familiar.squaredDistanceTo(this.owner) > (double) this.minDistance * this.minDistance;
		}

		@Override
		public void start() {
			this.updateCountdown = 0;
		}

		@Override
		public void stop() {
			this.owner = null;
			this.familiar.getNavigation().stop();
		}

		@Override
		public void tick() {
			this.familiar.getLookControl().lookAt(this.owner, 10.0f, (float) this.familiar.getMaxLookPitchChange());

			if (--this.updateCountdown <= 0) {
				this.updateCountdown = 10;  // 每10 tick更新一次路径

				double distSq = this.familiar.squaredDistanceTo(this.owner);

				// 距离过远：传送到主人身边
				if (distSq >= (double) this.maxDistance * this.maxDistance) {
					tryTeleportToOwner();
				} else {
					this.familiar.getNavigation().startMovingTo(this.owner, this.speed);
				}
			}
		}

		/**
		 * 传送到主人身边（类似狼传送逻辑）
		 */
		private void tryTeleportToOwner() {
			BlockPos ownerPos = this.owner.getBlockPos();
			for (int i = 0; i < 10; i++) {
				int dx = this.familiar.getRandom().nextBetween(-3, 3);
				int dz = this.familiar.getRandom().nextBetween(-3, 3);
				BlockPos target = ownerPos.add(dx, 0, dz);
				// 简单检查：非固体方块（脚下）且站立位也非固体
				if (this.familiar.getWorld().getBlockState(target).isAir()
						|| !this.familiar.getWorld().getBlockState(target).isSolidBlock(this.familiar.getWorld(), target)) {
					this.familiar.refreshPositionAndAngles(
							target.getX() + 0.5, ownerPos.getY(), target.getZ() + 0.5,
							this.familiar.getYaw(), this.familiar.getPitch());
					this.familiar.getNavigation().stop();
					return;
				}
			}
		}
	}

	/**
	 * 复制主人女巫的攻击目标（类似狼跟随主人攻击逻辑）
	 */
	static class CopyOwnerTargetGoal extends TrackTargetGoal {
		private final WitchFamiliarEntity familiar;
		private LivingEntity ownerTarget;
		private int lastCheckTime;

		public CopyOwnerTargetGoal(WitchFamiliarEntity familiar) {
			super(familiar, false);
			this.familiar = familiar;
		}

		@Override
		public boolean canStart() {
			WitchEntity owner = this.familiar.getOwnerWitch();
			if (owner == null) return false;
			this.ownerTarget = owner.getTarget();
			if (this.ownerTarget == null) return false;
			// 不能攻击友军
			return this.familiar.canTarget(this.ownerTarget);
		}

		@Override
		public void start() {
			this.familiar.setTarget(this.ownerTarget);
			super.start();
			this.lastCheckTime = this.familiar.age;
		}

		@Override
		public boolean shouldContinue() {
			// 每40 tick检查一次主人的目标是否变化
			if (this.familiar.age - this.lastCheckTime > 40) {
				WitchEntity owner = this.familiar.getOwnerWitch();
				if (owner != null) {
					LivingEntity newTarget = owner.getTarget();
					if (newTarget != null && newTarget != this.familiar.getTarget() && this.familiar.canTarget(newTarget)) {
						this.familiar.setTarget(newTarget);
					}
				}
				this.lastCheckTime = this.familiar.age;
			}
			return super.shouldContinue();
		}
	}
}
