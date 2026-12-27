package net.jackcooper.shapeShifterCurseAddon.entity;

import net.jackcooper.shapeShifterCurseAddon.ability.NightmareSpookManager;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.mob.PathAwareEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.world.World;
import software.bernie.geckolib.core.animatable.GeoAnimatable;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

/**
 * 食梦魔「惊吓」幽灵野猫实体 —— 真实体 + 野猫形态 geo 模型。
 *
 * <p>由 {@code NightmareSpookManager} 在目标攻击幽灵苦力怕后生成，仅向该目标同步。
 * 服务端按阶段手动驱动位移：
 * 追跑 → 4 格起跳扑脸 → 贴身挥爪（12 魔法伤）→ 烟雾消散。
 * 客户端用野猫模型和四足动作渲染，起跳由服务端的攻击标志同步。</p>
 */
public class GhostCatEntity extends PathAwareEntity implements GeoAnimatable {
	private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("idle");
	private static final RawAnimation RUN = RawAnimation.begin().thenLoop("run");
	private static final RawAnimation POUNCE = RawAnimation.begin().thenPlayAndHold("jump");

	private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

	public GhostCatEntity(EntityType<? extends PathAwareEntity> type, World world) {
		super(type, world);
	}

	// Check both directions. Nearby mobs can push this entity and its own
	// cramming pass can push unknowing bystanders even when it is not pushable.
	@Override
	public boolean isPushable() {
		return false;
	}

	@Override
	protected void tickCramming() {}

	@Override
	public boolean canAvoidTraps() {
		return true;
	}

	// A direct attack on the illusion still works. Projectiles pass through.
	@Override
	public boolean canBeHitByProjectile() {
		return false;
	}

	@Override
	public boolean canBeSpectated(ServerPlayerEntity viewer) {
		return NightmareSpookManager.isGhostCatTarget(getUuid(), viewer);
	}

	@Override
	public boolean shouldSave() {
		return false;
	}

	public static DefaultAttributeContainer.Builder createGhostCatAttributes() {
		return PathAwareEntity.createMobAttributes()
				.add(EntityAttributes.GENERIC_MAX_HEALTH, 20.0)
				.add(EntityAttributes.GENERIC_MOVEMENT_SPEED, 0.3);
	}

	@Override
	protected void initGoals() {
		// NoAI 使用：目标由 NightmareSpookManager 服务端手动驱动，不注册任何 AI
	}

	// ========== GeoEntity 实现 ==========

	@Override
	public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
		// The server moves the cat with setPosition, so velocity alone cannot detect a stride.
		controllers.add(new AnimationController<>(this, "movement", 1, state ->
				state.setAndContinue(isAttacking() ? POUNCE : state.getLimbSwingAmount() > 0.01f ? RUN : IDLE)));
	}

	@Override
	public AnimatableInstanceCache getAnimatableInstanceCache() {
		return cache;
	}

	@Override
	public double getTick(Object object) {
		return this.age;
	}
}
