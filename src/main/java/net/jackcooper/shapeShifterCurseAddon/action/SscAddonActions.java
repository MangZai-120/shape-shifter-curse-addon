package net.jackcooper.shapeShifterCurseAddon.action;

import net.jackcooper.shapeShifterCurseAddon.ability.DeerSkills;
import net.jackcooper.shapeShifterCurseAddon.ability.OrcafisBabySkills;
import net.jackcooper.shapeShifterCurseAddon.entity.OrcafisFamily;
import net.jackcooper.shapeShifterCurseAddon.ability.TideSkills;
import net.jackcooper.shapeShifterCurseAddon.ability.OcelotTrailPower;
import net.jackcooper.shapeShifterCurseAddon.ability.EvolutionSkill;
import net.jackcooper.shapeShifterCurseAddon.spell.banishment.BanishmentInteractions;

import static net.jackcooper.shapeShifterCurseAddon.ability.BoughEffectLayers.fromAbility;

import net.jackcooper.shapeShifterCurseAddon.sound.AddonSoundRange;
import io.github.apace100.apoli.power.factory.action.ActionFactory;
import io.github.apace100.apoli.registry.ApoliRegistries;
import io.github.apace100.calio.data.SerializableData;
import io.github.apace100.calio.data.SerializableDataTypes;
import net.minecraft.block.Blocks;
import net.minecraft.enchantment.ProtectionEnchantment;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityPose;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.damage.DamageType;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.Identifier;
import net.minecraft.util.Pair;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.jackcooper.shapeShifterCurseAddon.ability.AnubisWolfSpDeathDomain;
import net.jackcooper.shapeShifterCurseAddon.ability.AnubisWolfSpSummonWolves;
import net.jackcooper.shapeShifterCurseAddon.ability.GoldenSandstormWitherSand;
import net.jackcooper.shapeShifterCurseAddon.ability.GoldenSandstormErosionBrand;
import net.jackcooper.shapeShifterCurseAddon.ability.NovaSkillManager;
import net.jackcooper.shapeShifterCurseAddon.ability.GoldenSandstormCounterBurst;
import net.jackcooper.shapeShifterCurseAddon.ability.GoldenSandstormDetonate;
import net.jackcooper.shapeShifterCurseAddon.SscAddon;
import net.jackcooper.shapeShifterCurseAddon.ability.SnowFoxSpFrostStorm;
import net.jackcooper.shapeShifterCurseAddon.ability.SnowFoxSpMeleeAbility;
import net.jackcooper.shapeShifterCurseAddon.ability.SnowFoxSpTeleportAttack;
import net.jackcooper.shapeShifterCurseAddon.entity.FrostBallEntity;
import net.jackcooper.shapeShifterCurseAddon.util.SscIgnitedEntityAccessor;
import net.jackcooper.shapeShifterCurseAddon.util.WhitelistUtils;
import net.jackcooper.shapeShifterCurseAddon.power.FailAwareActiveSelfPower;
import net.jackcooper.shapeShifterCurseAddon.util.FormIdentifiers;
import net.jackcooper.shapeShifterCurseAddon.util.PowerUtils;
import net.jackcooper.shapeShifterCurseAddon.util.SkillBlocker;

import java.util.UUID;
import io.github.apace100.apoli.component.PowerHolderComponent;
import io.github.apace100.apoli.data.ApoliDataTypes;
import io.github.apace100.apoli.power.MultiplePowerType;
import io.github.apace100.apoli.power.PowerTypeRegistry;
import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import net.jackcooper.shapeShifterCurseAddon.ability.FallenAllayVexSkill;
import net.jackcooper.shapeShifterCurseAddon.ability.KillEmpowerManager;
import net.jackcooper.shapeShifterCurseAddon.ability.NightmareFearManager;
import net.jackcooper.shapeShifterCurseAddon.ability.NightmareSpookManager;
import net.jackcooper.shapeShifterCurseAddon.ability.DreamSpirit;
import net.jackcooper.shapeShifterCurseAddon.skill.FormSkillLoadout;
import net.jackcooper.shapeShifterCurseAddon.ability.NpcCombatEnhancements;
import net.jackcooper.shapeShifterCurseAddon.balance.BalanceReader;
import net.jackcooper.shapeShifterCurseAddon.compat.AnubisWolfSpPerks;
import net.jackcooper.shapeShifterCurseAddon.compat.BatEchoFeedback;
import net.jackcooper.shapeShifterCurseAddon.power.BatHuntPower;
import net.jackcooper.shapeShifterCurseAddon.compat.GoldenSandstormPerks;
import net.jackcooper.shapeShifterCurseAddon.cooldown.SkillCooldowns;
import net.jackcooper.shapeShifterCurseAddon.entity.FoxFireballEntity;
import net.jackcooper.shapeShifterCurseAddon.item.VenomGlandItem;
import net.jackcooper.shapeShifterCurseAddon.network.CountdownSync;
import net.jackcooper.shapeShifterCurseAddon.network.DecorationParticleScope;
import net.jackcooper.shapeShifterCurseAddon.network.DecorationParticles;
import net.jackcooper.shapeShifterCurseAddon.network.SustainedVisuals;
import net.jackcooper.shapeShifterCurseAddon.network.VisualRecipe;
import net.jackcooper.shapeShifterCurseAddon.util.ParticleUtils;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.mob.VexEntity;
import net.minecraft.entity.passive.TameableEntity;
import net.minecraft.entity.projectile.ProjectileEntity;
import net.minecraft.entity.raid.RaiderEntity;
import net.minecraft.particle.ParticleTypes;
import org.slf4j.LoggerFactory;

public class SscAddonActions {

	/** 假死效果时长（6 秒；HUD 装死剩余倒数的分母同源）。 */
	public static final int PLAY_DEAD_DURATION_TICKS = 120;

	private SscAddonActions() {
		// This utility class should not be instantiated
	}

	/**
	 * 已迁移至 Apoli 资源系统，保留为接口兼容
	 */
	public static void clearPlayer(UUID uuid) {
	}

	/**
	 * 已迁移至 Apoli 资源系统，保留为接口兼容
	 */
	public static void clearAll() {
	}

	public static void register() {
		registerEntity(new ActionFactory<>(new Identifier("ssc_addon", "purify_across_phases"),
				new SerializableData().add("entity_action", ApoliDataTypes.ENTITY_ACTION),
				(data, entity) -> BanishmentInteractions.purifyAcrossPhases(
						() -> data.<Consumer<Entity>>get("entity_action").accept(entity))));
		registerBiEntity(BatEchoFeedback.factory());
		BatEchoFeedback.registerLifecycle();
		registerEntity(new ActionFactory<>(new Identifier("ssc_addon", "orca_ground_sound"),
				new SerializableData().add("landing", SerializableDataTypes.BOOLEAN),
				(data, entity) -> OrcafisBabySkills.groundSound(entity, data.getBoolean("landing"))));
        for (String skill : DeerSkills.ACTIONS) {
            registerEntity(new ActionFactory<>(new Identifier("ssc_addon", skill), new SerializableData(),
                    (data, entity) -> DeerSkills.use(entity, skill)));
        }
		registerEntity(new ActionFactory<>(new Identifier("ssc_addon", "orca_call"), new SerializableData(),
				(data, entity) -> OrcafisFamily.call(entity)));
		for (String skill : List.of("orca_rush", "orca_jet", "orca_spin")) {
			registerEntity(new ActionFactory<>(new Identifier("ssc_addon", skill), new SerializableData(),
					(data, entity) -> OrcafisBabySkills.use(entity, skill)));
		}
		for (String skill : List.of(FormSkillLoadout.DREAM_CHASE, FormSkillLoadout.DREAM_WAKE)) {
			registerEntity(new ActionFactory<>(new Identifier("ssc_addon", skill), new SerializableData(),
					(data, entity) -> DreamSpirit.use(entity, skill)));
		}
		for (EvolutionSkill skill : EvolutionSkill.values()) {
			registerEntity(new ActionFactory<>(new Identifier("ssc_addon", skill.node), new SerializableData(),
					(data, entity) -> skill.use(entity)));
		}
		for (String skill : new String[]{OcelotTrailPower.CROSSWIND, OcelotTrailPower.RETURN}) {
			registerEntity(new ActionFactory<>(new Identifier("ssc_addon", skill), new SerializableData(),
					(data, entity) -> OcelotTrailPower.use(entity, skill)));
		}
		for (String skill : new String[]{BatHuntPower.ECHO, BatHuntPower.SWOOP}) {
			registerEntity(new ActionFactory<>(new Identifier("ssc_addon", skill), new SerializableData(),
					(data, entity) -> BatHuntPower.use(entity, skill)));
		}
		registerSkillLifecycle("skill_begin", SkillCooldowns::begin);
		registerSkillLifecycle("skill_released", SkillCooldowns::released);
		registerSkillLifecycle("skill_completed", SkillCooldowns::completed);
		registerSkillLifecycle("skill_ended", SkillCooldowns::ended);
		registerSkillLifecycle("skill_failed", SkillCooldowns::failed);
		registerSkillLifecycle("skill_cancelled", SkillCooldowns::cancelled);
		registerEntity(new ActionFactory<>(new Identifier("ssc_addon", "self_decoration"),
				new SerializableData().add("entity_action", ApoliDataTypes.ENTITY_ACTION),
				(data, entity) -> DecorationParticleScope.run(entity,
						() -> data.<Consumer<Entity>>get("entity_action").accept(entity))));
		registerEntity(new ActionFactory<>(new Identifier("ssc_addon", "fallen_allay_scream"),
				new SerializableData(),
				(data, entity) -> {
					if (entity instanceof ServerPlayerEntity player) {
						ServerWorld world = (ServerWorld) player.getWorld();

// Particle and sound（owner 打标：仅本人第一人称避让）
					AddonSoundRange.play(world, null, player.getX(), player.getY(), player.getZ(), SoundEvents.ENTITY_ENDER_DRAGON_GROWL, SoundCategory.PLAYERS, 1.0f, 1.2f);
					DecorationParticles.forced(world, player, ParticleTypes.SONIC_BOOM, player.getX(), player.getY() + 1.0, player.getZ(), 10, 0.5, 0.5, 0.5, 0.1, 512);

						Box box = player.getBoundingBox().expand(25.0);

						// Glow non-whitelisted
						List<LivingEntity> entities = world.getEntitiesByClass(LivingEntity.class, box,
								e -> e != player && e.isAlive() && !e.isRemoved() && !e.isSpectator());
						for (LivingEntity e : entities) {
							// 始终跳过：自己的驯服动物、自己的恕魔、劫掠阵营
							if (e instanceof TameableEntity tameable && player.getUuid().equals(tameable.getOwnerUuid())) {
								continue;
							}
							if (e instanceof VexEntity vex && vex.getCommandTags().contains("owner:" + player.getUuidAsString())) {
								continue;
							}
							if (e instanceof RaiderEntity) {
								continue;
							}
							// 统一白名单判定：受服务端总开关控制
							if (WhitelistUtils.isProtected(player, e)) continue;
						NpcCombatEnhancements.applyFallenScream(player, e, 160);
						}

						// Kill projectiles
						List<Entity> projectiles = world.getOtherEntities(player, box, e -> e instanceof ProjectileEntity);
						for (Entity p : projectiles) {
							ParticleUtils.spawnParticles(world, ParticleTypes.SMOKE, p.getX(), p.getY(), p.getZ(), 5, 0.1, 0.1, 0.1, 0.05);
							p.discard();
						}
					}
				}
		));

		registerEntity(new ActionFactory<>(new Identifier("ssc_addon", "summon_fallen_allay_vex"),
				new SerializableData(),
				(data, entity) -> {
					if (entity instanceof ServerPlayerEntity player) {
						ServerWorld world = (ServerWorld) player.getWorld();

						// Check if player already has vex
						boolean hasVex = false;
						for (Entity e : world.getEntitiesByClass(VexEntity.class, player.getBoundingBox().expand(128.0), v -> true)) {
							if (e.getCommandTags().contains("owner:" + player.getUuidAsString()) && e.getCommandTags().contains("ssc_fallen_allay_vex")) {
								hasVex = true;
								break;
							}
						}

						if (!hasVex) {
							for (int i = 0; i < 2; i++) {
								VexEntity vex = EntityType.VEX.create(world);
								if (vex != null) {
									vex.refreshPositionAndAngles(player.getX(), player.getEyeY(), player.getZ(), player.getYaw(), player.getPitch());
									// Spawn two vexes 180° apart with small velocity so they don't overlap
									double angle = i * Math.PI;
									vex.setVelocity(Math.cos(angle) * 0.3, 0.3, Math.sin(angle) * 0.3);
									vex.addCommandTag("ssc_fallen_allay_vex");
									vex.addCommandTag("owner:" + player.getUuidAsString());
									vex.setLifeTicks(700); // 35s * 20 ticks
									world.spawnEntity(vex);
								}
							}
						}
						FallenAllayVexSkill.onSummoned(player);
					}
				}
		));
		registerEntity(new ActionFactory<>(new Identifier("ssc_addon", "fallen_allay_vex_watchdog"),
				new SerializableData(),
				(data, entity) -> {
					if (entity instanceof ServerPlayerEntity player) {
						FallenAllayVexSkill.watchdog(player);
					}
				}));
		registerEntity(PhantomBellTeleportAction.getFactory());
                // 物品冷却动作（幻铃/救命猫尾等饰品 power 用；此前漏注册导致相关 power 整体被跳过）
                registerEntity(ItemCooldownAction.getFactory());

		// 食梦魔主要技能「恐惧」：对所有已入梦目标施加恐惧（粉雾/减速/心跳/伤害翻倍/1s隐匿）
		registerEntity(new ActionFactory<>(new Identifier("ssc_addon", "nightmare_fear"),
				new SerializableData(),
				(data, entity) -> {
					if (entity instanceof ServerPlayerEntity player) {
						NightmareFearManager.execute(player);
					}
				}));

		// 食梦魔次要技能「惊吓」：假苦力怕幻影 + 复制品反击（仅目标可见）
		registerEntity(new ActionFactory<>(new Identifier("ssc_addon", "nightmare_spook"),
				new SerializableData(),
				(data, entity) -> {
					if (entity instanceof ServerPlayerEntity player) {
						NightmareSpookManager.execute(player);
					}
				}));

		registerEntity(new ActionFactory<>(new Identifier("ssc_addon", "fire_breath"),
				new SerializableData()
						.add("distance", SerializableDataTypes.FLOAT)
						.add("damage", SerializableDataTypes.FLOAT)
						.add("duration", SerializableDataTypes.INT, 100)
						.add("grants_empower", SerializableDataTypes.BOOLEAN, false)
						// 可选：对非玩家生物的伤害倍率（不传 = 1.0，保持原行为）
						.add("non_player_multiplier", SerializableDataTypes.FLOAT, 1.0f)
						// 可选：双向绕过受击无敌帧（命中前清 timeUntilRegen 使技能不被普攻无敌帧吞；
						// 命中后清使本技能不留 20t 无敌帧反吞普攻/后续技能段）
						.add("bypass_iframes", SerializableDataTypes.BOOLEAN, false),
				(data, entity) -> {
					if (!(entity instanceof LivingEntity living)) return;

					float distance = data.getFloat("distance");
					float damageAmount = data.getFloat("damage");
					// 注意：倍率按「目标」是否玩家判定（旧代码误查施法者，导致倍率从未生效，已修复）
					final float nonPlayerMult = data.getFloat("non_player_multiplier");
					int duration = data.getInt("duration");
					boolean bypassIframes = data.getBoolean("bypass_iframes");

					Vec3d eyePos = living.getEyePos();
					Vec3d lookVec = living.getRotationVec(1.0F);
					Box box = living.getBoundingBox().expand(distance).stretch(lookVec.multiply(distance));
					living.getWorld().getEntitiesByClass(LivingEntity.class, box,
							target -> target != living && target.isAlive() && !target.isRemoved() && !target.isSpectator()).forEach(target -> {
						if (living instanceof ServerPlayerEntity sPlayer && WhitelistUtils.isProtected(sPlayer, target))
							return;
						Vec3d targetVec = target.getPos().add(0, target.getHeight() / 2, 0).subtract(eyePos).normalize();
						double dot = lookVec.dotProduct(targetVec);
						double distSq = living.squaredDistanceTo(target);

						if (dot > 0.8 && distSq < distance * distance) {
							// 目标非玩家生物 → 应用倍率（狐火吐息对怪物伤害×3 等）
							final float finalDamage = target instanceof PlayerEntity
									? damageAmount : damageAmount * nonPlayerMult;
							Vec3d oldVelocity = target.getVelocity();
							if (bypassIframes) target.timeUntilRegen = 0;	// 命中前清：不被普攻无敌帧吞
							RegistryKey<DamageType> magicKey = RegistryKey.of(RegistryKeys.DAMAGE_TYPE, new Identifier("minecraft", "magic"));
							if (KillEmpowerManager.damage(target,
									target.getDamageSources().create(magicKey, living, living), finalDamage, data.getBoolean("grants_empower"))) {
								target.setVelocity(oldVelocity);
								if (bypassIframes) target.timeUntilRegen = 0;	// 命中后清：不留无敌帧反吞普攻
							}

							target.addStatusEffect(fromAbility(new StatusEffectInstance(SscAddon.FOX_FIRE_BURN, duration, 0)), living); // Duration from data; source=施法者供入梦拦截归因
							if (living instanceof ServerPlayerEntity player && data.getBoolean("grants_empower")) {
								KillEmpowerManager.trackBurn(player, target, duration, true);
							}

							if (living instanceof PlayerEntity player && target instanceof SscIgnitedEntityAccessor accessor) {
								accessor.sscAddon$setIgniterUuid(player.getUuid());
							}
						}
					});

					// 火焰吐息路径上的水有15%概率变为冰霜行者冰
					if (!living.getWorld().isClient() && living.getWorld() instanceof ServerWorld serverWorld) {
						freezeWaterInCone(serverWorld, eyePos, lookVec, distance, 0.15f);
					}
				}));

		registerBiEntity(new ActionFactory<>(new Identifier("ssc_addon", "salticidae_venom_fang"),
				new SerializableData(),
				(data, pair) -> {
				// 毒牙（跳蛛被动）：左键命中 → 中毒 I 5s（100t）；毒液腺体：等级+1（变 II）/ 3s（60t）
				Entity actor = pair.getLeft();
				Entity target = pair.getRight();
				if (!(actor instanceof ServerPlayerEntity player)
						|| !(target instanceof LivingEntity living)) return;
				boolean gland = VenomGlandItem.isWearingBy(player);
				int amp = 0 + (gland ? 1 : 0);
				int dur = gland ? 60 : 100;
					living.addStatusEffect(fromAbility(new StatusEffectInstance(
							StatusEffects.POISON, dur, amp, false, true, true)), player);
					AddonSoundRange.play(player.getWorld(), null, player.getX(), player.getY(), player.getZ(),
							SoundEvents.ENTITY_SPIDER_AMBIENT,
							SoundCategory.PLAYERS, 0.4f, 1.6f);
				}));

		registerBiEntity(new ActionFactory<>(new Identifier("ssc_addon", "npc_purification_debuffs"),
				new SerializableData(), (data, pair) -> {
					if (pair.getRight() instanceof LivingEntity target)
						NpcCombatEnhancements.applyPurification(pair.getLeft(), target);
				}));

		registerBiEntity(new ActionFactory<>(new Identifier("ssc_addon", "damage_target_from_actor"),
				new SerializableData()
						.add("amount", SerializableDataTypes.FLOAT)
						.add("damage_type", SerializableDataTypes.IDENTIFIER)
						.add("ignite_seconds", SerializableDataTypes.INT, 0)
						.add("grants_empower", SerializableDataTypes.BOOLEAN, false)
						.add("empower_burn_ticks", SerializableDataTypes.INT, 0)
						// 可选：对非玩家生物的伤害倍率（不传 = 1.0，保持原行为）
						.add("non_player_multiplier", SerializableDataTypes.FLOAT, 1.0f),
				(data, pair) -> {
					Entity actor = pair.getLeft();
					Entity target = pair.getRight();
					if (actor == null || target == null) return;

					float amount = data.getFloat("amount");
					// 目标非玩家生物 → 应用倍率（SP使魔蓝火环对怪物伤害×2 等）
					if (!(target instanceof PlayerEntity)) {
						amount *= data.getFloat("non_player_multiplier");
					}
					Identifier damageTypeId = data.getId("damage_type");

					if (target instanceof LivingEntity livingTarget) {
						int seconds = data.getInt("ignite_seconds");
						if (seconds > 0 && actor instanceof ServerPlayerEntity player) {
							livingTarget.setOnFireFor(seconds);
							int duration = ProtectionEnchantment.transformFireDuration(livingTarget, seconds * 20);
							// A shorter application leaves the existing fire and its owner in place.
							if (duration > 0 && livingTarget.getFireTicks() == duration) {
								((SscIgnitedEntityAccessor) livingTarget).sscAddon$setFireOwner(player.getUuid());
							}
						}
						RegistryKey<DamageType> damageTypeKey = RegistryKey.of(RegistryKeys.DAMAGE_TYPE, damageTypeId);
						Vec3d oldVelocity = target.getVelocity();
						if (KillEmpowerManager.damage(livingTarget,
								target.getDamageSources().create(damageTypeKey, null, actor), amount, data.getBoolean("grants_empower"))) {
							target.setVelocity(oldVelocity);
						}
						if (data.getBoolean("grants_empower") && actor instanceof ServerPlayerEntity player
								&& data.getInt("empower_burn_ticks") > 0) {
							KillEmpowerManager.trackBurn(player, livingTarget,
									data.getInt("empower_burn_ticks"), true);
						}
					}
				}));

		// SP雪狐 - 雪刺冲刺技能
		registerEntity(new ActionFactory<>(new Identifier("ssc_addon", "snow_fox_sp_dash"),
				new SerializableData(),
				(data, entity) -> {
					if (entity instanceof ServerPlayerEntity player) {
						if (SkillBlocker.isSkillBlocked(player, "snow_fox", "melee_primary")) {
							FailAwareActiveSelfPower.markFail();
							return;
						}
						SnowFoxSpMeleeAbility.execute(player);
					}
				}));

		// SP雪狐 - 瞬移攻击技能
		registerEntity(new ActionFactory<>(new Identifier("ssc_addon", "snow_fox_sp_teleport_attack"),
				new SerializableData(),
				(data, entity) -> {
					if (entity instanceof ServerPlayerEntity player) {
						if (SkillBlocker.isSkillBlocked(player, "snow_fox", "melee_secondary")) {
							FailAwareActiveSelfPower.markFail();
							return;
						}
						SnowFoxSpTeleportAttack.execute(player);
					}
				}));

		// SP雪狐 - 法术冰球技能
		registerEntity(new ActionFactory<>(new Identifier("ssc_addon", "snow_fox_sp_frost_ball"),
				new SerializableData(),
				(data, entity) -> {
					if (entity instanceof ServerPlayerEntity player) {
						if (SkillBlocker.isSkillBlocked(player, "snow_fox", "ranged_primary")) {
							FailAwareActiveSelfPower.markFail();
							return;
						}

						// 检查并消耗霜寒值（CD 门禁由 power JSON fail_aware 原生管理）
						int currentMana = PowerUtils.getResourceValue(player, FormIdentifiers.SNOW_FOX_RESOURCE);
						int manaCost = 15;
						if (currentMana < manaCost) {
							AddonSoundRange.play(player, SoundEvents.BLOCK_FIRE_EXTINGUISH, SoundCategory.PLAYERS, 0.5f, 1.0f);
							FailAwareActiveSelfPower.markFail();
							return;
						}
						PowerUtils.changeResourceValueAndSync(player, FormIdentifiers.SNOW_FOX_RESOURCE, -manaCost);
						// 设置回复冷却（默认5秒；balance abilities.frost_ball.regen_lock_ticks 可覆盖）
						PowerUtils.setResourceValueAndSync(player, FormIdentifiers.SNOW_FOX_REGEN_COOLDOWN,
								frostBallBalance().i("regen_lock_ticks", FROST_BALL_REGEN_LOCK_TICKS));
						// 创建并发射冰球（验收修复：恢复被误删的发射代码）
						FrostBallEntity frostBall = new FrostBallEntity(player.getWorld(), player);
						Vec3d lookVec = player.getRotationVec(1.0F);
						frostBall.setDirection(lookVec);
						player.getWorld().spawnEntity(frostBall);

						// 播放发射音效
						AddonSoundRange.play(player.getWorld(), null, player.getX(), player.getY(), player.getZ(),
								SoundEvents.ENTITY_SNOWBALL_THROW, SoundCategory.PLAYERS, 1.0f, 0.8f);
					}
				}));

		// 朔望 - 舍身爆炸（主技能，原指令桥迁移为自定义 action）
		registerEntity(new ActionFactory<>(new Identifier("ssc_addon", "nova_charge"),
				new SerializableData(),
				(data, entity) -> {
					if (entity instanceof ServerPlayerEntity player) {
						NovaSkillManager.startCharge(player);
					}
				}));

		// 朔望 - 灵跃闪身（次技能，原指令桥迁移为自定义 action）
		registerEntity(new ActionFactory<>(new Identifier("ssc_addon", "nova_leap"),
				new SerializableData(),
				(data, entity) -> {
					if (entity instanceof ServerPlayerEntity player) {
						NovaSkillManager.tryLeap(player);
					}
				}));

		// SP雪狐 - 冰风暴技能（点按开始蓄力）
		registerEntity(new ActionFactory<>(new Identifier("ssc_addon", "snow_fox_sp_frost_storm"),
				new SerializableData(),
				(data, entity) -> {
					if (entity instanceof ServerPlayerEntity player) {
						if (SkillBlocker.isSkillBlocked(player, "snow_fox", "ranged_secondary")) {
							FailAwareActiveSelfPower.markFail();
							return;
						}
						SnowFoxSpFrostStorm.startCharging(player);
					}
				}));

        registerEntity(new ActionFactory<>(new Identifier("ssc_addon", "lower_tide_guard"), new SerializableData(),
                (data, entity) -> {
                    if (entity instanceof ServerPlayerEntity player) TideSkills.lower(player);
                }));
		registerEntity(new ActionFactory<>(new Identifier("ssc_addon", "trigger_play_dead"),
				new SerializableData(),
				(data, entity) -> {
					if (entity instanceof LivingEntity living) {
                        repairPlayDeadPowers(living);
						// 1. Effects
						// Duration 6s = 120 ticks（HUD 装死剩余倒数同源读此常量）
						int duration = PLAY_DEAD_DURATION_TICKS;

						// 项链黄心改由 PlayingDeadEffect 每10tick累积，不再用 Absorption 效果

						// visible=false to hide icon（回血改由 PlayingDeadEffect 每10tick结算）
						if (!living.addStatusEffect(new StatusEffectInstance(SscAddon.PLAYING_DEAD, duration, 0, false, false, false))) {
							FailAwareActiveSelfPower.markFail();
							return;
						}
						living.addStatusEffect(fromAbility(new StatusEffectInstance(StatusEffects.BLINDNESS, duration, 0, false, false)));
						living.addStatusEffect(fromAbility(new StatusEffectInstance(StatusEffects.SLOWNESS, duration, 10, false, false)));

						// 2. Clear Aggro
						double radius = 64.0;
						Box box = living.getBoundingBox().expand(radius);
						living.getWorld().getEntitiesByClass(MobEntity.class, box, mob -> mob.getTarget() == living).forEach(mob -> {
							mob.setTarget(null);
							mob.setAttacker(null);
						});

						// 3. Force Pose
						living.setPose(EntityPose.SWIMMING);
						living.setSwimming(true);
					}
				}));

		registerEntity(new ActionFactory<>(new Identifier("ssc_addon", "swim_jump_out"),
				new SerializableData().add("multiplier", SerializableDataTypes.FLOAT, 2.0F),
				(data, entity) -> {
					// Must be in swimming pose (sprinting in water) to trigger
					if (entity.isSwimming()) {
						Vec3d velocity = entity.getVelocity();
						double vy = velocity.y;

						// Only boost if moving upwards
						// AND looking up (Pitch < -20) for the special "Jump Out" mechanics
						if (vy > 0) {
							double newVy = vy;
							double newVx = velocity.x;
							double newVz = velocity.z;

							// Special Jump Boost: Only when looking up (Pitch < -20)
							// Triggers explosive jump out of water
							if (entity.getPitch() < -20.0f) {
								newVy = vy * data.getFloat("multiplier");

								// Height limit constraints (Considering Air Resistance 0.98 and Gravity 0.08)
								// Min: 7 Blocks Height -> requires ~1.1 velocity
								// Max: 12 Blocks Height -> requires ~1.5 velocity
								double minVy = 1.1;
								double maxVy = 1.7;

								if (newVy < minVy) newVy = minVy;
								if (newVy > maxVy) newVy = maxVy;

								// Maintain Horizontal Acceleration (Fix "stutter/stop" when looking up)
							} else {
								// Normal Swimming Leap (Flat/Looking Down):
								// Vertical speed (Rising/Sinking) 1.5x boost
								newVy = vy * 1.5;
								// Horizontal boost (1.5x) to create composite vector acceleration
							}
							newVx = velocity.x * 1.5;
							newVz = velocity.z * 1.5;

							// Always apply velocity to preserve momentum against water exit drag
							// This ensures smooth transition for both cases
							entity.setVelocity(newVx, newVy, newVz);
							entity.velocityModified = true;
						}
					}
				}));

		// ==== SP阿努比斯之狼 - 死亡领域 ====
		registerEntity(new ActionFactory<>(new Identifier("ssc_addon", "anubis_wolf_sp_death_domain"),
				new SerializableData(),
				(data, entity) -> {
					if (entity instanceof ServerPlayerEntity sp) {
						if (SkillBlocker.isSkillBlocked(sp, "anubis_wolf", "death_domain")) {
							return;
						}
						AnubisWolfSpDeathDomain.execute(sp);
					}
				}));

		// ==== SP阿努比斯之狼 - 冥狼裁庭 ====
		registerEntity(new ActionFactory<>(new Identifier("ssc_addon", "anubis_wolf_sp_summon_wolves"),
				new SerializableData(),
				(data, entity) -> {
					if (entity instanceof ServerPlayerEntity sp) {
						if (SkillBlocker.isSkillBlocked(sp, "anubis_wolf", "summon_wolves")) {
							return;
						}
						AnubisWolfSpSummonWolves.execute(sp);
					}
				}));

		// ==== 冥狼Perk - 被动召唤与技能3回收 ====
		registerBiEntity(new ActionFactory<>(new Identifier("ssc_addon", "anubis_wolf_sp_passive_summon"),
				new SerializableData().add("reverse", SerializableDataTypes.BOOLEAN, false),
				(data, pair) -> AnubisWolfSpPerks
						.summonPassive(pair, data.getBoolean("reverse"))));
		registerEntity(new ActionFactory<>(new Identifier("ssc_addon", "anubis_wolf_sp_soul_recall"),
				new SerializableData(), (data, entity) -> {
			if (entity instanceof ServerPlayerEntity player) {
				AnubisWolfSpPerks.recall(player);
			}
		}));

		registerEntity(new ActionFactory<>(new Identifier("ssc_addon", "golden_sandstorm_brand_recall"),
				new SerializableData(), (data, entity) -> {
			if (entity instanceof ServerPlayerEntity player
					&& !GoldenSandstormPerks.recall(player)) {
				FailAwareActiveSelfPower.markFail();
			}
		}));

		// ==== 金沙岚SP - 侵蚀烙印命中处理 ====
		registerBiEntity(new ActionFactory<>(new Identifier("ssc_addon", "golden_sandstorm_erosion_brand_hit"),
				new SerializableData(),
				(data, pair) -> {
					Entity actor = pair.getLeft();
					Entity target = pair.getRight();
					if (actor instanceof ServerPlayerEntity sp && target instanceof LivingEntity living) {
						GoldenSandstormErosionBrand.onPlayerAttack(sp, living);
					}
				}));

		// ==== 金沙岚SP - 凋零金沙 ====
		registerEntity(new ActionFactory<>(new Identifier("ssc_addon", "golden_sandstorm_wither_sand"),
				new SerializableData(),
				(data, entity) -> {
					if (entity instanceof ServerPlayerEntity sp) {
						GoldenSandstormWitherSand.execute(sp);
					}
				}));

		// ==== 金沙岚SP - 引爆烙印 ====
		registerEntity(new ActionFactory<>(new Identifier("ssc_addon", "golden_sandstorm_detonate"),
				new SerializableData(),
				(data, entity) -> {
					if (entity instanceof ServerPlayerEntity sp) {
						GoldenSandstormDetonate.execute(sp);
					}
				}));

		// ==== 金沙岚SP - 反噬冲击（被动） ====
		registerEntity(new ActionFactory<>(new Identifier("ssc_addon", "golden_sandstorm_counter_burst"),
				new SerializableData(),
				(data, entity) -> {
					if (entity instanceof ServerPlayerEntity sp) {
						GoldenSandstormCounterBurst.execute(sp);
					}
				}));

		// ==== 旋转圆环粒子（附属专用，仅 red 火环外圈使用，不影响主模组 spawn_particles_in_circle） ====
		registerEntity(SpawnRotatingCircleAction.getFactory());
		registerEntity(SpawnCircleVisualAction.getFactory());
		registerEntity(new ActionFactory<>(new Identifier("ssc_addon", "tick_countdown"),
				new SerializableData().add("resource", ApoliDataTypes.POWER_TYPE),
				(data, entity) -> CountdownSync.decrement(entity, data.get("resource"))));
		registerEntity(new ActionFactory<>(new Identifier("ssc_addon", "red_fire_ring_visual"),
				new SerializableData().add("amulet", SerializableDataTypes.BOOLEAN, false)
						.add("empowered", SerializableDataTypes.BOOLEAN, false)
						.add("radius", SerializableDataTypes.DOUBLE, 6.0), (data, entity) -> {
			var kind = !data.getBoolean("amulet")
					? VisualRecipe.Kind.RED_RING
					: data.getBoolean("empowered")
					? VisualRecipe.Kind.EMPOWERED_AMULET_RING
					: VisualRecipe.Kind.AMULET_RING;
			SustainedVisuals.touch(
					entity, kind, entity.age, 0, data.getDouble("radius"), 0);
		}));

		// ==== red 狐火火球：发射火球投射物 + 近身 60°×4格 锥形霰击（5 魔法伤害，附属专用，只作用 red） ====
		registerEntity(new ActionFactory<>(new Identifier("ssc_addon", "fox_fireball"),
				new SerializableData(),
				(data, entity) -> {
					if (entity instanceof ServerPlayerEntity player) launchFoxFireball(player, false);
				}));
	}

	public static void launchFoxFireball(ServerPlayerEntity player, boolean empowered) {
		ServerWorld world = player.getServerWorld();
		Vec3d look = player.getRotationVec(1.0F);
		var ball = new FoxFireballEntity(world, player);
		ball.setEmpowered(empowered);
		ball.setDirection(look);
		world.spawnEntity(ball);
		Vec3d eye = player.getEyePos();
		RegistryKey<DamageType> magicKey = RegistryKey.of(RegistryKeys.DAMAGE_TYPE, new Identifier("minecraft", "magic"));
		Box box = player.getBoundingBox().expand(4.0);
		world.getEntitiesByClass(LivingEntity.class, box,
				target -> target != player && target.isAlive() && !target.isSpectator()).forEach(target -> {
			if (WhitelistUtils.isProtected(player, target)) return;
			Vec3d toTarget = target.getPos().add(0, target.getHeight() / 2.0, 0).subtract(eye).normalize();
			if (look.dotProduct(toTarget) > 0.5 && player.squaredDistanceTo(target) < 16.0) {
				target.timeUntilRegen = 0;
				float damage = target instanceof PlayerEntity ? 5.0f : 5.0f * 1.5f;
				KillEmpowerManager.damage(target,
						target.getDamageSources().create(magicKey, player, player), damage, !empowered);
			}
		});
	}

	private static void registerBiEntity(ActionFactory<Pair<Entity, Entity>> actionFactory) {
		if (!ApoliRegistries.BIENTITY_ACTION.containsId(actionFactory.getSerializerId())) {
			Registry.register(ApoliRegistries.BIENTITY_ACTION, actionFactory.getSerializerId(), actionFactory);
		}
	}

	private static void registerEntity(ActionFactory<Entity> actionFactory) {
		if (!ApoliRegistries.ENTITY_ACTION.containsId(actionFactory.getSerializerId())) {
			Registry.register(ApoliRegistries.ENTITY_ACTION, actionFactory.getSerializerId(), actionFactory);
		}
	}

	/** 纯 JSON 技能的通用冷却生命周期 action：{"type":"ssc_addon:skill_xxx","power":"<技能 power id>"}。 */
	private static void registerSkillLifecycle(String name, BiConsumer<ServerPlayerEntity, String> step) {
		registerEntity(new ActionFactory<>(new Identifier("ssc_addon", name),
				new SerializableData().add("power", SerializableDataTypes.IDENTIFIER),
				(data, entity) -> {
					if (entity instanceof ServerPlayerEntity player) step.accept(player, data.getId("power").toString());
				}));
	}

	/**
	 * 将锥形范围内的水源方块以概率转为冰霜行者冰（Frosted Ice）
	 *
	 * @param world     服务器世界
	 * @param origin    起始位置（玩家眼睛位置）
	 * @param direction 方向向量
	 * @param distance  最大距离
	 * @param chance    每个水方块被冻结的概率
	 */
	private static void freezeWaterInCone(ServerWorld world, Vec3d origin, Vec3d direction, float distance, float chance) {
		// 沿视线方向每格取样，锥形扩散与吐息粒子范围一致
		for (float d = 1.0f; d <= distance; d += 1.0f) {
			Vec3d center = origin.add(direction.multiply(d));
			// 锥形扩散半径：与吐息粒子效果一致（最远处约3格宽）
			int radius = Math.max(1, (int) (d * 0.375f));

			int cx = MathHelper.floor(center.x);
			int cy = MathHelper.floor(center.y);
			int cz = MathHelper.floor(center.z);

			for (int x = -radius; x <= radius; x++) {
				for (int y = -1; y <= 1; y++) {
					for (int z = -radius; z <= radius; z++) {
						if (x * x + z * z > radius * radius) continue;

						BlockPos pos = new BlockPos(cx + x, cy + y, cz + z);
						if (world.getBlockState(pos).isOf(Blocks.WATER)
								&& world.getFluidState(pos).isStill()
								&& world.getBlockState(pos.up()).isAir()) {

							if (world.getRandom().nextFloat() < chance) {
								world.setBlockState(pos, Blocks.FROSTED_ICE.getDefaultState());
								world.scheduleBlockTick(
										pos, Blocks.FROSTED_ICE,
										MathHelper.nextInt(world.getRandom(), 60, 120));
							}
						}
					}
				}
			}
		}
	}

	/** 冰球 CD/回能锁的 balance 读取器（与命令侧同 scope：abilities.frost_ball）。 */
	private static final BalanceReader FROST_BALL_BAL =
			new BalanceReader("abilities.frost_ball");
	private static final int FROST_BALL_REGEN_LOCK_TICKS = 100; // 默认 5秒回能锁；balance regen_lock_ticks 可覆盖（pin 锚点）

	/** 装死 CD 读取器（与 PlayDeadAbsorptionManager 共用同 scope 读取器，单一事实源，避免双份维护）。 */
	/** 装死的技能 ID（= 按键子 power 注册 ID）。 */
	public static final String PLAY_DEAD_SKILL_ID = "ssc_addon:form_axolotl_sp_play_dead_activate";

    /** Restore missing declared subpowers, never duplicate modifiers or add powers from another form. */
    private static void repairPlayDeadPowers(LivingEntity entity) {
        if (!(entity instanceof ServerPlayerEntity player)) return;
        var parentId = new Identifier("ssc_addon", "form_axolotl_sp_play_dead");
        if (!PowerTypeRegistry.contains(parentId)) return;
        var parent = PowerTypeRegistry.get(parentId);
        if (!(parent instanceof MultiplePowerType<?> multiple)) return;
        var holder = PowerHolderComponent.KEY.get(player);
        var sources = holder.getSources(parent);
        if (sources.isEmpty()) return;
        int restored = 0;
        for (var childId : multiple.getSubPowers()) {
            if (!PowerTypeRegistry.contains(childId)
                    || PowerTypeRegistry.isDisabled(childId)) continue;
            var child = PowerTypeRegistry.get(childId);
            // Existing instances (and their configured conditions) remain authoritative.
            if (holder.hasPower(child)) continue;
            for (var source : sources) if (holder.addPower(child, source)) restored++;
        }
        if (restored > 0) {
            PowerHolderComponent.sync(player);
            LoggerFactory.getLogger("ssc_addon").warn(
                    "[PlayDead] Restored {} missing power sources for player {}", restored, player.getUuid());
        }
    }


	private static BalanceReader frostBallBalance() {
		return FROST_BALL_BAL;
	}
}
