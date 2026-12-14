package net.jackcooper.shapeShifterCurseAddon.ability;

import static net.jackcooper.shapeShifterCurseAddon.ability.BoughEffectLayers.fromAbility;

import net.jackcooper.shapeShifterCurseAddon.sound.AddonSoundRange;
import net.minecraft.entity.Entity;
import net.minecraft.entity.attribute.EntityAttributeInstance;
import net.minecraft.entity.attribute.EntityAttributeModifier;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.BlockPos;
import net.onixary.shapeShifterCurseFabric.minion.IPlayerEntityMinion;
import net.onixary.shapeShifterCurseFabric.minion.MinionRegister;
import net.onixary.shapeShifterCurseFabric.minion.mobs.AnubisWolfMinionEntity;
import net.jackcooper.shapeShifterCurseAddon.SscAddon;
import net.jackcooper.shapeShifterCurseAddon.balance.BalanceReader;
import net.jackcooper.shapeShifterCurseAddon.compat.AnubisWolfSpPerks;
import net.onixary.shapeShifterCurseFabric.additional_power.WolfMinionPower;
import net.jackcooper.shapeShifterCurseAddon.util.FormUtils;
import net.jackcooper.shapeShifterCurseAddon.util.ParticleUtils;
import net.jackcooper.shapeShifterCurseAddon.util.TrinketUtils;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import net.jackcooper.shapeShifterCurseAddon.cooldown.SkillCooldowns;
import net.jackcooper.shapeShifterCurseAddon.util.AbilityUseGuard;
import net.minecraft.block.Blocks;
import net.minecraft.registry.tag.FluidTags;
import net.minecraft.server.MinecraftServer;

/**
 * SP阿努比斯之狼次要技能 - 冥狼裁庭
 * 召唤AnubisWolfMinionEntity（与受击/攻击时召唤的胡狼相同实体）协助战斗。
 * 嚎叫蓄力1.5秒后，交错出现2只冥狼（Death Domain激活时为4只，且增强属性）。
 * 冥狼持续30秒后消散。
 * 冥狼自带凋零攻击和治愈主人逻辑（level 3：攻击力4，生命20，治愈2HP/hit）。
 * 死亡领域联动时进一步增强属性并给予速度。
 * CD30秒，若已达最大召唤数（4只）则惩罚性CD5秒。
 */
public class AnubisWolfSpSummonWolves {

	/**
	 * 嚎叫蓄力时间（tick）
	 */
	private static final int HOWL_TICKS = 30; // 1.5秒

	// ==================== 常量 ====================
	// 以下常量均为默认值；运行时从 balance 快照读取（scope：abilities.anubis_summon_wolves）
	/**
	 * 嚎叫减速比例（保留50%速度）
	 */
	private static final double HOWL_SLOW_FACTOR = 0.5;
	/**
	 * 召唤间隔（tick），交错出现
	 */
	private static final int SUMMON_INTERVAL = 5;
	/**
	 * 冥狼存活时间（tick）
	 */
	private static final int WOLF_DURATION = 600; // 30秒
	// CD（正常/惩罚）已由统一冷却服务 SkillCooldowns + power JSON 配置管理，原常量已删
	/**
	 * 最大同时存在冥狼数
	 */
	private static final int MAX_WOLVES = 6;
	/**
	 * 基础召唤数量
	 */
	private static final int BASE_SUMMON_COUNT = 2;
	/**
	 * 领域增强召唤数量
	 */
	private static final int DOMAIN_SUMMON_COUNT = 4;
	/**
	 * 冥狼等级（与SSC原版level 3一致）
	 */
	private static final int MINION_LEVEL = 3;
	/**
	 * 领域增强额外生命值
	 */
	private static final double DOMAIN_BONUS_HEALTH = 10.0;
	/**
	 * 领域增强额外攻击力
	 */
	private static final double DOMAIN_BONUS_ATTACK = 2.0;
	/**
	 * 嚎叫减速修饰符UUID
	 */
	private static final UUID HOWL_SLOW_UUID = UUID.fromString("c9d5e6f7-a8b9-4c0d-1e2f-3a4b5c6d7e8f");
	/**
	 * 领域增强攻击力修饰符UUID
	 */
	private static final UUID DOMAIN_ATTACK_UUID = UUID.fromString("d0e1f2a3-b4c5-4d6e-7f8a-9b0c1d2e3f4a");
	/**
	 * 领域增强生命值修饰符UUID
	 */
	private static final UUID DOMAIN_HEALTH_UUID = UUID.fromString("e1f2a3b4-c5d6-4e7f-8a9b-0c1d2e3f4a5b");
	/**
	 * 饰品攻击力削减修饰符UUID
	 */
	private static final UUID TRINKET_DAMAGE_UUID = UUID.fromString("f2a3b4c5-d6e7-4f8a-9b0c-1d2e3f4a5b6c");
	/**
	 * 饰品攻击力削减比例（-25%）
	 */
	private static final double TRINKET_DAMAGE_REDUCTION = -0.25;
	/**
	 * 饰品血量削减修饰符UUID
	 */
	private static final UUID TRINKET_HEALTH_UUID = UUID.fromString("a3b4c5d6-e7f8-4a9b-0c1d-2e3f4a5b6c7d");
	/**
	 * 饰品血量削减比例（-35%）
	 */
	private static final double TRINKET_HEALTH_REDUCTION = -0.35;
	// ==================== 状态追踪 ====================
	private static final ConcurrentHashMap<UUID, SummonData> ACTIVE_SUMMONS = new ConcurrentHashMap<>();
	/** 统一冷却服务的稳定技能 ID（= power 注册路径）。 */
	public static final String SKILL_ID = "ssc_addon:form_anubis_wolf_sp_summon_wolves";

	// 阶段 5：服务端权威快照读取（快照未初始化回退默认常量）
	private static final BalanceReader BAL = new BalanceReader("abilities.anubis_summon_wolves");

	private AnubisWolfSpSummonWolves() {
	}

	/**
	 * 玩家按下次要技能键触发
	 */
	public static boolean execute(ServerPlayerEntity player) {
        if (AnubisWolfSpSoulEnergy.isFullEnergy(player)) {
            return SkillCooldowns.ready(player, SKILL_ID) && AnubisWolfSpDeathDomain.execute(player);
        }
		// 重复释放检查（CD 门禁已由 power 层 begin 统一拦截，修 P1-1）
		if (ACTIVE_SUMMONS.containsKey(player.getUuid())) {
			return false;
		}

		// 检查饰品加成
		boolean hasCrystal = hasTrinketEquipped(player);
		int maxWolves = maximumWolves(player);

		// 通过IPlayerEntityMinion系统检查当前冥狼数量
		int aliveCount = getMinionCount(player);
		if (aliveCount >= maxWolves) {
			// 已达上限：按 fail_cooldown 结算 + 失败音效
			SkillCooldowns.penalizeAttempt(player, SKILL_ID);
			AddonSoundRange.play(player.getServerWorld(), null, player.getX(), player.getY(), player.getZ(),
					SoundEvents.BLOCK_NOTE_BLOCK_BASS.value(), SoundCategory.PLAYERS, 0.8f, 0.5f);
			return false;
		}

		// 检查是否在死亡领域中
		boolean domainActive = AnubisWolfSpDeathDomain.hasActiveDomain(player.getUuid());

		// 计算可召唤数量（饰品增加1只常规召唤）
		int baseSummon = hasCrystal ? BAL.i("base_summon_count", BASE_SUMMON_COUNT) + 1 : BAL.i("base_summon_count", BASE_SUMMON_COUNT);
		int domainSummon = hasCrystal ? BAL.i("domain_summon_count", DOMAIN_SUMMON_COUNT) + 1 : BAL.i("domain_summon_count", DOMAIN_SUMMON_COUNT);
		int targetCount = domainActive ? domainSummon : baseSummon;
		int canSummon = Math.min(targetCount, maxWolves - aliveCount);

		// 创建召唤数据并进入嚎叫阶段
		if (!SkillCooldowns.begin(player, SKILL_ID)) return false;
		SummonData data = new SummonData(canSummon, domainActive);
        data.castId = SkillCooldowns.currentCastId(player, SKILL_ID);
		ACTIVE_SUMMONS.put(player.getUuid(), data);

		// 播放狼嚎叫声
		ServerWorld world = player.getServerWorld();
		AddonSoundRange.play(world, null, player.getX(), player.getY(), player.getZ(),
				SoundEvents.ENTITY_WOLF_HOWL, SoundCategory.PLAYERS, 1.5f, 0.6f);

		// 应用减速
		applyHowlSlow(player);

		return true;
	}

	// ==================== 公开接口 ====================

	/**
	 * 每tick更新
	 */
	public static void tick(ServerPlayerEntity player) {
		// 周期门控前置（先取余再查形态）：非阿努比斯狼玩家每 tick 只花一次取余，
		// 避免 %20 判断之前先做 CCA 形态查询
		if (player.getServerWorld().getTime() % 20 == 0 && FormUtils.isAnubisWolfSP(player)) {
			tickTrinketModifiers(player);
		}

		UUID uuid = player.getUuid();
		SummonData data = ACTIVE_SUMMONS.get(uuid);
		if (data == null) {
			if (player.age % 20 == 0) removeHowlSlow(player);
			return;
		}
		if (!player.isAlive() || !FormUtils.isAnubisWolfSP(player)) {
			ACTIVE_SUMMONS.remove(uuid);
			removeHowlSlow(player);
			SkillCooldowns.cancelled(player, SKILL_ID, data.castId);
			return;
		}
		if (data.phase != Phase.ACTIVE && !data.enhancedDomain
				&& (AbilityUseGuard.fullyControlled(player)
				|| SkillCooldowns.currentCastId(player, SKILL_ID) != data.castId)) {
			interruptControl(player);
			return;
		}

		data.ticksElapsed++;

		switch (data.phase) {
			case HOWLING -> tickHowling(player, data);
			case SUMMONING -> tickSummoning(player, data);
			case ACTIVE -> tickActive(player, data);
		}
	}

	/**
	 * 玩家断线/变形时清理
	 */
	public static void clearPlayer(UUID uuid) {
		ACTIVE_SUMMONS.remove(uuid);
	}

	/**
	 * 清理所有召唤状态（服务器重启时调用）
	 */
	public static void clearAll() {
		ACTIVE_SUMMONS.clear();
	}

	/** Stop the pending action while keeping wolves which have already become autonomous. */
	public static void interruptControl(ServerPlayerEntity player) {
		SummonData data = ACTIVE_SUMMONS.get(player.getUuid());
		removeHowlSlow(player);
		if (data == null || data.phase == Phase.ACTIVE || data.enhancedDomain) return;
		if (data.summonedWolfUuids.isEmpty()) ACTIVE_SUMMONS.remove(player.getUuid());
		data.wolvesToSummon = data.wolvesSummoned;
		data.phase = Phase.ACTIVE;
		data.ticksElapsed = 0;
		SkillCooldowns.cancelled(player, SKILL_ID, data.castId);
	}

	public static void clearAll(MinecraftServer server) {
		if (server.getPlayerManager() != null)
			for (ServerPlayerEntity player : server.getPlayerManager().getPlayerList()) removeHowlSlow(player);
		clearAll();
	}

	/** Stop pending summons before killing owned wolves, so recall cannot spawn replacements. */
	public static void recallAll(ServerPlayerEntity player) {
		SummonData data = ACTIVE_SUMMONS.remove(player.getUuid());
		removeHowlSlow(player);
		if (data != null && data.phase != Phase.ACTIVE && data.castId >= 0) {
			SkillCooldowns.cancelled(player, SKILL_ID, data.castId);
		}
		player.removeStatusEffect(StatusEffects.WITHER);
		if (!(player instanceof IPlayerEntityMinion owner)) return;
		var minions = owner.shape_shifter_curse$getMinionsByMinionID(AnubisWolfMinionEntity.MinionID);
		if (minions == null) return;
		for (UUID uuid : List.copyOf(minions)) {
			for (ServerWorld world : player.getServer().getWorlds()) {
				if (world.getEntity(uuid) instanceof AnubisWolfMinionEntity wolf && wolf.isAlive()
						&& player.getUuid().equals(wolf.getOwnerUuid())) {
					// Keep SSC's onDeath/death-heal path; discard would lose the recall heal.
					wolf.kill();
				}
			}
		}
		owner.shape_shifter_curse$clearMinions(AnubisWolfMinionEntity.MinionID);
	}

	public static int maximumWolves(ServerPlayerEntity player) {
		return AnubisWolfSpPerks.capacity(player,
				BAL.i("max_wolves", MAX_WOLVES) + (hasTrinketEquipped(player) ? 2 : 0));
	}

	/**
	 * 增强死亡领域自动召唤冥狼（跳过嚎叫阶段，直接生成）
	 * 实际召唤数量 = min(requestCount, MAX_WOLVES - 已有数量)
	 */
	public static void autoSummonForEnhancedDomain(ServerPlayerEntity player, int requestCount) {
		removeHowlSlow(player);
		// 增强领域：先消散现有冥狼和召唤流程，确保能召满6只
		SummonData oldData = ACTIVE_SUMMONS.remove(player.getUuid());
		if (oldData != null) {
            SkillCooldowns.aborted(player, SKILL_ID, oldData.castId);
			dissipateWolves(player, oldData, player.getServerWorld());
		}
		// 消散IPlayerEntityMinion系统中残留的冥狼
		dissipateAllMinions(player);

		// 创建一个领域增强的SummonData，直接进入SUMMONING阶段
		SummonData data = new SummonData(Math.min(requestCount, maximumWolves(player)), true);
		data.enhancedDomain = true;
		data.phase = Phase.SUMMONING;
		data.ticksElapsed = 0;

		ACTIVE_SUMMONS.put(player.getUuid(), data);
	}

	private static void tickHowling(ServerPlayerEntity player, SummonData data) {
		ServerWorld world = player.getServerWorld();

		// 嚎叫期间粒子效果 - 灵魂粒子围绕
		if (data.ticksElapsed % 3 == 0) {
			double angle = (data.ticksElapsed * 12.0) * Math.PI / 180.0;
			double radius = 1.5;
			double px = player.getX() + Math.cos(angle) * radius;
			double pz = player.getZ() + Math.sin(angle) * radius;
			ParticleUtils.spawnDecorationParticles(world, player, ParticleTypes.SOUL,
					px, player.getY() + 0.5, pz, 2, 0.1, 0.3, 0.1, 0.02);
		}

		if (data.ticksElapsed >= BAL.i("howl_ticks", HOWL_TICKS)) {
			// 蓄力完成，移除减速
			removeHowlSlow(player);

			// 进入召唤阶段
			data.phase = Phase.SUMMONING;
			data.ticksElapsed = 0;

			// 播放召唤音效
			AddonSoundRange.play(world, null, player.getX(), player.getY(), player.getZ(),
					SoundEvents.ENTITY_WITHER_SPAWN, SoundCategory.PLAYERS, 0.5f, 1.5f);
		}
	}

	private static void tickSummoning(ServerPlayerEntity player, SummonData data) {
		// 每SUMMON_INTERVAL tick召唤一只
		if (data.ticksElapsed % BAL.i("summon_interval", SUMMON_INTERVAL) == 0 && data.wolvesSummoned < data.wolvesToSummon) {
			spawnMinionWolf(player, data);
			data.wolvesSummoned++;
		}

		// 全部召唤完毕则转入ACTIVE阶段
		if (data.wolvesSummoned >= data.wolvesToSummon) {
			data.phase = Phase.ACTIVE;
			data.ticksElapsed = 0;

			SkillCooldowns.completed(player, SKILL_ID, data.castId);
		}
	}

	// ==================== 阶段处理 ====================

	private static void tickActive(ServerPlayerEntity player, SummonData data) {
		ServerWorld world = player.getServerWorld();
		int wolfDuration = BAL.i("wolf_duration", WOLF_DURATION);

		// 每20tick检查一次冥狼的灵魂沙免疫
		if (data.ticksElapsed % 20 == 0) {
			refreshWolfBuffs(world, data);
		}

		// 冥狼持续时间到期
		if (data.ticksElapsed >= wolfDuration) {
			// 消散所有本批次的狼
			dissipateWolves(player, data, world);
			ACTIVE_SUMMONS.remove(player.getUuid());
		}
	}

	private static void spawnMinionWolf(ServerPlayerEntity player, SummonData data) {
		ServerWorld world = player.getServerWorld();
		// Passive summons and accessory changes can fill the slots during the howl.
		if (getMinionCount(player) >= maximumWolves(player)) return;

		BlockPos spawnPos = summonPosition(world, player, player);
		AnubisWolfMinionEntity wolf = spawnSpellWolf(player, spawnPos, data.domainActive, data.enhancedDomain);
		if (wolf != null) data.summonedWolfUuids.add(wolf.getUuid());
	}

	/** Shared construction keeps native minion registration, level, domain and accessories identical. */
	public static AnubisWolfMinionEntity spawnSpellWolf(ServerPlayerEntity player, BlockPos spawnPos, boolean domainActive, boolean enhancedDomain) {
		ServerWorld world = player.getServerWorld();
		if (getMinionCount(player) >= maximumWolves(player)) return null;

		// 使用MinionRegister.SpawnMinion生成（自动调用InitMinion注册到IPlayerEntityMinion系统）
		AnubisWolfMinionEntity wolf = MinionRegister.SpawnMinion(
				MinionRegister.ANUBIS_WOLF_MINION, world, spawnPos, player);

		if (wolf == null) return null;

		int wolfDuration = BAL.i("wolf_duration", WOLF_DURATION);

		// 设置等级（level 3: HP=20, Attack=4, 治愈主人2HP/hit）
		wolf.setMinionLevel(BAL.i("minion_level", MINION_LEVEL));
		WolfMinionPower.onSpawn(player, wolf);

		// 死亡领域联动增强
		if (domainActive) {
			// 额外生命值
			EntityAttributeInstance healthAttr = wolf.getAttributeInstance(EntityAttributes.GENERIC_MAX_HEALTH);
			if (healthAttr != null) {
				healthAttr.addPersistentModifier(new EntityAttributeModifier(
						DOMAIN_HEALTH_UUID, "domain_bonus_health",
						BAL.d("domain_bonus_health", DOMAIN_BONUS_HEALTH), EntityAttributeModifier.Operation.ADDITION));
				wolf.setHealth((float) healthAttr.getValue());
			}
			// 额外攻击力
			EntityAttributeInstance attackAttr = wolf.getAttributeInstance(EntityAttributes.GENERIC_ATTACK_DAMAGE);
			if (attackAttr != null) {
				attackAttr.addPersistentModifier(new EntityAttributeModifier(
						DOMAIN_ATTACK_UUID, "domain_bonus_attack",
						BAL.d("domain_bonus_attack", DOMAIN_BONUS_ATTACK), EntityAttributeModifier.Operation.ADDITION));
			}
			// 速度I效果
			wolf.addStatusEffect(fromAbility(new StatusEffectInstance(
					StatusEffects.SPEED, wolfDuration, 0, false, false, true)));
		}

		// 饰品效果：降低冥狼攻击力25%、血量35%
		if (hasTrinketEquipped(player)) {
			EntityAttributeInstance atkAttr = wolf.getAttributeInstance(EntityAttributes.GENERIC_ATTACK_DAMAGE);
			if (atkAttr != null && atkAttr.getModifier(TRINKET_DAMAGE_UUID) == null) {
				atkAttr.addPersistentModifier(new EntityAttributeModifier(
						TRINKET_DAMAGE_UUID, "trinket_damage_reduction",
						TRINKET_DAMAGE_REDUCTION, EntityAttributeModifier.Operation.MULTIPLY_TOTAL));
			}
			EntityAttributeInstance hpAttr = wolf.getAttributeInstance(EntityAttributes.GENERIC_MAX_HEALTH);
			if (hpAttr != null && hpAttr.getModifier(TRINKET_HEALTH_UUID) == null) {
				hpAttr.addPersistentModifier(new EntityAttributeModifier(
						TRINKET_HEALTH_UUID, "trinket_health_reduction",
						TRINKET_HEALTH_REDUCTION, EntityAttributeModifier.Operation.MULTIPLY_TOTAL));
				// 同步当前血量到新上限
				wolf.setHealth(Math.min(wolf.getHealth(), (float) hpAttr.getValue()));
			}
		}

		// 生成粒子效果（增强领域召唤的狼不显示灵魂冒出粒子）
		if (!enhancedDomain) {
			ParticleUtils.spawnParticles(world, ParticleTypes.SOUL_FIRE_FLAME,
					wolf.getX(), wolf.getY() + 0.5, wolf.getZ(), 15, 0.5, 0.5, 0.5, 0.05);
			ParticleUtils.spawnParticles(world, ParticleTypes.SOUL,
					wolf.getX(), wolf.getY() + 0.3, wolf.getZ(), 8, 0.3, 0.5, 0.3, 0.02);
		}

		// 播放出现音效
		AddonSoundRange.play(world, null, wolf.getX(), wolf.getY(), wolf.getZ(),
				SoundEvents.ENTITY_WOLF_GROWL, SoundCategory.NEUTRAL, 1.0f, 0.7f);
		return wolf;
	}
	public static int spellWolfDuration() { return BAL.i("wolf_duration", WOLF_DURATION); }

	private static void refreshWolfBuffs(ServerWorld world, SummonData data) {
		for (UUID wolfUuid : data.summonedWolfUuids) {
			Entity entity = world.getEntity(wolfUuid);
			if (entity instanceof AnubisWolfMinionEntity wolf && wolf.isAlive()) {
				// 灵魂沙免疫：在灵魂沙上时给予速度III抵消减速
				BlockPos below = wolf.getBlockPos().down();
				if (world.getBlockState(below).isOf(Blocks.SOUL_SAND)
						|| world.getBlockState(wolf.getBlockPos()).isOf(Blocks.SOUL_SAND)) {
					wolf.addStatusEffect(fromAbility(new StatusEffectInstance(
							StatusEffects.SPEED, 25, 2, false, false, false)));
				}
			}
		}
	}

	// ==================== 狼召唤与管理 ====================

	private static void dissipateWolves(ServerPlayerEntity player, SummonData data, ServerWorld world) {
		for (UUID wolfUuid : data.summonedWolfUuids) {
			Entity entity = world.getEntity(wolfUuid);
			if (entity instanceof AnubisWolfMinionEntity wolf && wolf.isAlive()) {
				// 消散粒子
				ParticleUtils.spawnParticles(world, ParticleTypes.SOUL,
						wolf.getX(), wolf.getY() + 0.5, wolf.getZ(), 12, 0.4, 0.6, 0.4, 0.03);
				ParticleUtils.spawnParticles(world, ParticleTypes.SMOKE,
						wolf.getX(), wolf.getY() + 0.3, wolf.getZ(), 8, 0.3, 0.4, 0.3, 0.02);
				// 播放消散音效
				AddonSoundRange.play(world, null, wolf.getX(), wolf.getY(), wolf.getZ(),
						SoundEvents.PARTICLE_SOUL_ESCAPE, SoundCategory.NEUTRAL, 0.8f, 0.8f);
				// 从IPlayerEntityMinion系统移除并销毁
				if (player instanceof IPlayerEntityMinion minionPlayer) {
					minionPlayer.shape_shifter_curse$removeMinion(AnubisWolfMinionEntity.MinionID, wolfUuid);
				}
				wolf.discard();
			}
		}
	}

	/**
	 * 消散玩家所有存活的冥狼（通过IPlayerEntityMinion系统）
	 */
	private static void dissipateAllMinions(ServerPlayerEntity player) {
		if (!(player instanceof IPlayerEntityMinion minionPlayer)) return;
		ServerWorld world = player.getServerWorld();
		// 获取所有冥狼UUID副本后逐个消散
		List<UUID> minionUuids = new ArrayList<>(minionPlayer.shape_shifter_curse$getMinionsByMinionID(AnubisWolfMinionEntity.MinionID));
		for (UUID wolfUuid : minionUuids) {
			Entity entity = world.getEntity(wolfUuid);
			if (entity instanceof AnubisWolfMinionEntity wolf && wolf.isAlive()) {
				ParticleUtils.spawnParticles(world, ParticleTypes.SOUL,
						wolf.getX(), wolf.getY() + 0.5, wolf.getZ(), 12, 0.4, 0.6, 0.4, 0.03);
				wolf.discard();
			}
			minionPlayer.shape_shifter_curse$removeMinion(AnubisWolfMinionEntity.MinionID, wolfUuid);
		}
	}

	private static int getMinionCount(ServerPlayerEntity player) {
		if (player instanceof IPlayerEntityMinion minionPlayer) {
			return minionPlayer.shape_shifter_curse$getMinionsCount(AnubisWolfMinionEntity.MinionID);
		}
		return 0;
	}

	/**
	 * 检查玩家是否装备了阿努比斯权杖上的水晶（框架无关：自动适配 Trinkets/Curios）
	 */
	public static boolean hasTrinketEquipped(ServerPlayerEntity player) {
		return TrinketUtils.isWearing(player, SscAddon.ANUBIS_CRYSTAL);
	}

	/** Soul sand lowers the anchor into its block; do not choose air below a thin floor. */
	public static BlockPos summonPosition(ServerWorld world, ServerPlayerEntity owner, Entity anchor) {
		BlockPos candidate = MinionRegister.getNearbyEmptySpace(world, owner.getRandom(), anchor.getBlockPos(), 3, 1, 1, 4);
		if (candidate != null && (world.getFluidState(candidate).isIn(FluidTags.WATER)
				|| !world.getBlockState(candidate.down()).getCollisionShape(world, candidate.down()).isEmpty())) {
			return candidate;
		}
		return BlockPos.ofFloored(anchor.getX(), Math.ceil(anchor.getY()), anchor.getZ());
	}

	// ==================== 辅助方法 ====================

	private static void applyHowlSlow(ServerPlayerEntity player) {
		EntityAttributeInstance speedAttr = player.getAttributeInstance(EntityAttributes.GENERIC_MOVEMENT_SPEED);
		if (speedAttr != null && speedAttr.getModifier(HOWL_SLOW_UUID) == null) {
			speedAttr.addTemporaryModifier(new EntityAttributeModifier(
					HOWL_SLOW_UUID, "howl_slow",
					BAL.d("howl_slow_factor", HOWL_SLOW_FACTOR) - 1.0, // -0.5 = 保留50%
					EntityAttributeModifier.Operation.MULTIPLY_TOTAL));
		}
	}

	private static void removeHowlSlow(ServerPlayerEntity player) {
		EntityAttributeInstance speedAttr = player.getAttributeInstance(EntityAttributes.GENERIC_MOVEMENT_SPEED);
		if (speedAttr != null) {
			speedAttr.removeModifier(HOWL_SLOW_UUID);
		}
	}

	/**
	 * 周期性更新所有冥狼的饰品属性修饰符
	 * 遍历玩家所有冥狼，根据饰品装备状态添加/移除-25%攻击力和-35%血量修饰符
	 * 主要覆盖受击/攻击时由JSON power召唤的冥狼（它们不经过spawnMinionWolf）
	 */
	private static void tickTrinketModifiers(ServerPlayerEntity player) {
		if (!(player instanceof IPlayerEntityMinion minionPlayer)) return;
		ServerWorld world = player.getServerWorld();
		boolean hasCrystal = hasTrinketEquipped(player);

		List<UUID> wolfUuids = minionPlayer.shape_shifter_curse$getMinionsByMinionID(AnubisWolfMinionEntity.MinionID);
		for (UUID wolfUuid : wolfUuids) {
			Entity entity = world.getEntity(wolfUuid);
			if (!(entity instanceof AnubisWolfMinionEntity wolf) || !wolf.isAlive()) continue;

			// 攻击力修饰符
			EntityAttributeInstance attackAttr = wolf.getAttributeInstance(EntityAttributes.GENERIC_ATTACK_DAMAGE);
			if (attackAttr != null) {
				EntityAttributeModifier dmgMod = attackAttr.getModifier(TRINKET_DAMAGE_UUID);
				if (hasCrystal && dmgMod == null) {
					attackAttr.addPersistentModifier(new EntityAttributeModifier(
							TRINKET_DAMAGE_UUID, "trinket_damage_reduction",
							TRINKET_DAMAGE_REDUCTION, EntityAttributeModifier.Operation.MULTIPLY_TOTAL));
				} else if (!hasCrystal && dmgMod != null) {
					attackAttr.removeModifier(TRINKET_DAMAGE_UUID);
				}
			}

			// 血量修饰符
			EntityAttributeInstance healthAttr = wolf.getAttributeInstance(EntityAttributes.GENERIC_MAX_HEALTH);
			if (healthAttr != null) {
				EntityAttributeModifier hpMod = healthAttr.getModifier(TRINKET_HEALTH_UUID);
				if (hasCrystal && hpMod == null) {
					healthAttr.addPersistentModifier(new EntityAttributeModifier(
							TRINKET_HEALTH_UUID, "trinket_health_reduction",
							TRINKET_HEALTH_REDUCTION, EntityAttributeModifier.Operation.MULTIPLY_TOTAL));
					wolf.setHealth(Math.min(wolf.getHealth(), (float) healthAttr.getValue()));
				} else if (!hasCrystal && hpMod != null) {
					healthAttr.removeModifier(TRINKET_HEALTH_UUID);
				}
			}
		}
	}

	// ==================== 阶段枚举 ====================
	private enum Phase {
		HOWLING,     // 嚎叫蓄力中（1.5秒）
		SUMMONING,   // 交错召唤中
		ACTIVE,      // 冥狼活动中（30秒）
	}

	// ==================== 数据类 ====================
	private static class SummonData {
        long castId = -1;
		Phase phase;
		int ticksElapsed;
		int wolvesToSummon;     // 本次需要召唤的总数
		int wolvesSummoned;     // 已召唤的数量
		boolean domainActive;   // 召唤时是否有激活的死亡领域
		boolean enhancedDomain; // 是否为增强死亡领域召唤（不显示灵魂冒出粒子）
		List<UUID> summonedWolfUuids = new ArrayList<>(); // 当前批次召唤的狼UUID

		SummonData(int wolvesToSummon, boolean domainActive) {
			this.phase = Phase.HOWLING;
			this.ticksElapsed = 0;
			this.wolvesToSummon = wolvesToSummon;
			this.wolvesSummoned = 0;
			this.domainActive = domainActive;
			this.enhancedDomain = false;
		}
	}
}
