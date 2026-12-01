package net.jackcooper.shapeShifterCurseAddon.power;

import static net.jackcooper.shapeShifterCurseAddon.ability.BoughEffectLayers.fromAbility;

import net.jackcooper.shapeShifterCurseAddon.sound.AddonSoundRange;
import io.github.apace100.apoli.component.PowerHolderComponent;
import io.github.apace100.apoli.data.ApoliDataTypes;
import io.github.apace100.apoli.power.Active;
import io.github.apace100.apoli.power.ActiveCooldownPower;
import io.github.apace100.apoli.power.Power;
import io.github.apace100.apoli.power.PowerType;
import io.github.apace100.apoli.power.factory.PowerFactory;
import io.github.apace100.apoli.util.HudRender;
import io.github.apace100.calio.data.SerializableData;
import io.github.apace100.calio.data.SerializableDataTypes;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.Identifier;
import net.jackcooper.shapeShifterCurseAddon.SscAddon;
import net.jackcooper.shapeShifterCurseAddon.util.WhitelistUtils;

import java.util.List;
import net.jackcooper.shapeShifterCurseAddon.ability.NightmareDreamManager;
import net.jackcooper.shapeShifterCurseAddon.ability.NpcCombatEnhancements;
import net.jackcooper.shapeShifterCurseAddon.balance.BalanceIntegration;
import net.jackcooper.shapeShifterCurseAddon.util.ParticleUtils;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;

public class TrueInvisibilityDashAbilityPower extends ActiveCooldownPower {

	private static final int COOLDOWN_TICKS = 240; // 12 seconds（power JSON 未写 cooldown 时的工厂默认）
	private final int configuredCooldownTicks; // 实际生效：power JSON cooldown 参数（与主能力共享 CD 域同源）
	private static final int STUN_DELAY_TICKS = 20; // 1 second
	private int ticksSinceDash = 0;
	private boolean isWaitingForStun = false;
	// Internal cooldown tracking (same as TrueInvisibilityAbilityPower)
	private long internalCooldownEndTime = 0;

	public TrueInvisibilityDashAbilityPower(PowerType<?> type, LivingEntity entity, int cooldownAfter, HudRender hudRender, Active.Key key) {
		super(type, entity, cooldownAfter, hudRender, (e) -> {
		});
		this.configuredCooldownTicks = cooldownAfter;
		this.setKey(key);
		this.setTicking(true);
	}

	public static PowerFactory<Power> createFactory() {
		return new PowerFactory<>(new Identifier("ssc_addon", "true_invisibility_dash"),
				new SerializableData()
						.add("cooldown", SerializableDataTypes.INT, COOLDOWN_TICKS)
						.add("hud_render", ApoliDataTypes.HUD_RENDER, HudRender.DONT_RENDER)
						.add("key", ApoliDataTypes.BACKWARDS_COMPATIBLE_KEY, new Active.Key()),
				data ->
						(type, player) -> new TrueInvisibilityDashAbilityPower(
								type,
								player,
								data.getInt("cooldown"),
								data.get("hud_render"),
								data.get("key")
						)
		).allowCondition();
	}

	/**
	 * Check if internal cooldown is ready
	 * 使用服务端tick，保证多人一致性
	 */
	public boolean isInternalCooldownReady() {
		return entity.getWorld().getTime() >= internalCooldownEndTime;
	}

	/**
	 * Apply internal cooldown (called from TrueInvisibilityAbilityPower)
	 */
	public void applyInternalCooldown() {
		internalCooldownEndTime = entity.getWorld().getTime() + configuredCooldownTicks;
	}

	@Override
	public boolean canUse() {
		// Can only use when invisible
		return entity.hasStatusEffect(SscAddon.TRUE_INVISIBILITY);
	}

	@Override
	public void onUse() {
        if (entity instanceof ServerPlayerEntity syncPlayer
                && !BalanceIntegration.isPlayerReady(syncPlayer)) return;
		if (entity == null || entity.getWorld().isClient) return;

		// Double check: MUST be invisible to use this
		// Note: Apoli might call onUse without checking canUse() in some network contexts
		if (!this.canUse()) {
			return;
		}

		// Remove invisibility immediately
		entity.removeStatusEffect(SscAddon.TRUE_INVISIBILITY);
		entity.removeStatusEffect(StatusEffects.INVISIBILITY);

		// Apply 50% slow (Slowness III = -45%, close enough) for 1 second
		entity.addStatusEffect(fromAbility(new StatusEffectInstance(StatusEffects.SLOWNESS, 20, 2, false, false, false)));

		// Play Cat Hiss Sound (周围人能听见)
		AddonSoundRange.play(entity.getWorld(), null, entity.getX(), entity.getY(), entity.getZ(),
				SoundEvents.ENTITY_CAT_HISS, SoundCategory.PLAYERS, 1.0f, 1.0f);

		// Dash forward 5 blocks
		float yaw = entity.getYaw();
		float f = -MathHelper.sin(yaw * 0.017453292F);
		float g = MathHelper.cos(yaw * 0.017453292F);
		entity.addVelocity(f * 1.5, 0.5, g * 1.5);
		entity.velocityModified = true;

		// Start waiting for 1 second to apply stun
		isWaitingForStun = true;
		ticksSinceDash = 0;

		// Set both cooldowns to 12 seconds
		applyInternalCooldown();

		// Also set the main ability cooldown
		List<TrueInvisibilityAbilityPower> mainPowers = PowerHolderComponent.getPowers(entity, TrueInvisibilityAbilityPower.class);
		for (TrueInvisibilityAbilityPower mainPower : mainPowers) {
			mainPower.applyUniversalCooldown();
		}
	}

	@Override
	public void tick() {
		super.tick();

		if (entity == null || entity.getWorld().isClient) return;

		if (isWaitingForStun) {
			ticksSinceDash++;

			// Apply stun exactly 1 second (20 ticks) after dash
			if (ticksSinceDash >= STUN_DELAY_TICKS) {
				performStunEffect();
			}
		}
	}

	private void performStunEffect() {
		ServerWorld world = (ServerWorld) entity.getWorld();

		// Apply stun to nearby entities (5 blocks radius for 10 blocks diameter sphere)
		Box box = entity.getBoundingBox().expand(5.0, 5.0, 5.0);
		world.getEntitiesByClass(LivingEntity.class, box, (e) -> {
					// Filter Logic:
					// 1. Not self
					if (e == entity || !e.isAlive() || e.isRemoved() || e.isSpectator()) return false;

					// 2. Not other "Wild Cats" - check if they have the TrueInvisibility power
					// This includes all wild cats, whether visible or not
					if (!PowerHolderComponent.getPowers(e, TrueInvisibilityAbilityPower.class).isEmpty()) return false;
					if (!PowerHolderComponent.getPowers(e, TrueInvisibilityDashAbilityPower.class).isEmpty()) return false;

					return e.distanceTo(entity) <= 5.0;
				})
				.forEach(target -> {
					// Whitelist check
					if (entity instanceof ServerPlayerEntity sPlayer && WhitelistUtils.isProtected(sPlayer, target))
						return;
					// 食梦魔「入梦」：施加者（冲刺野猫）已入梦且目标正是把它打入梦的食梦魔 → STUN 无效
					if (NightmareDreamManager.isBlocked(entity, target)) {
						return;
					}
				// Apply Stun: 5s = 100 ticks
					NpcCombatEnhancements.applyWildCatStun(entity, target, 100);
				});

		// Particle effect
		ParticleUtils.spawnParticles(world, ParticleTypes.POOF,
				entity.getX(), entity.getY(), entity.getZ(), 15, 0.8, 0.2, 0.8, 0.1);
		ParticleUtils.spawnParticles(world, ParticleTypes.CLOUD,
				entity.getX(), entity.getY(), entity.getZ(), 10, 0.5, 0.1, 0.5, 0.05);

		// Play additional sound when stun triggers
		AddonSoundRange.play(world, null, entity.getX(), entity.getY(), entity.getZ(),
				SoundEvents.ENTITY_WARDEN_SONIC_BOOM, SoundCategory.PLAYERS, 0.5f, 1.5f);


		isWaitingForStun = false;
		ticksSinceDash = 0;
	}
}
