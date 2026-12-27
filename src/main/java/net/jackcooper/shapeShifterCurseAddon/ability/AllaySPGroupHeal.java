package net.jackcooper.shapeShifterCurseAddon.ability;

import net.jackcooper.shapeShifterCurseAddon.network.SscAddonNetworking;
import static net.jackcooper.shapeShifterCurseAddon.ability.BoughEffectLayers.fromAbility;

import net.jackcooper.shapeShifterCurseAddon.sound.AddonSoundRange;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Box;
import net.jackcooper.shapeShifterCurseAddon.util.PowerUtils;
import net.jackcooper.shapeShifterCurseAddon.SscAddon;
import net.jackcooper.shapeShifterCurseAddon.util.SkillBlocker;
import net.jackcooper.shapeShifterCurseAddon.util.FormIdentifiers;
import net.jackcooper.shapeShifterCurseAddon.util.WhitelistUtils;

import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.ArrayList;
import net.jackcooper.shapeShifterCurseAddon.balance.BalanceReader;
import net.jackcooper.shapeShifterCurseAddon.cooldown.SkillCooldowns;
import net.jackcooper.shapeShifterCurseAddon.util.FormUtils;
import net.jackcooper.shapeShifterCurseAddon.util.ParticleUtils;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.registry.Registries;

/**
 * SP悦灵群体治疗 - 白名单治疗系统
 * <p>
 * 当JSON蓄力完成后设置 heal_execute 资源为1，
 * 此类的tick检测到后执行白名单过滤治疗，然后重置为0。
 * <p>
 * 白名单存储在SP悦灵玩家的 command tags 中，
 * 格式: "ssc_allay_wl:<目标玩家UUID>"
 */
public class AllaySPGroupHeal {

	public static final String WHITELIST_TAG_PREFIX = "ssc_allay_wl:";
	private static final Identifier HEAL_EXECUTE_ID = FormIdentifiers.ALLAY_GROUP_HEAL_EXECUTE;
	private static final Identifier CHARGING_STATE_ID = new Identifier("ssc_addon", "form_allay_sp_group_heal_charging_state");
	private static final Identifier CHARGE_TIMER_ID = new Identifier("ssc_addon", "form_allay_sp_group_heal_charge_timer");
	private static final String SKILL_ID = "ssc_addon:form_allay_sp_group_heal_key_activation";
	private static final Identifier SOLO_DAMAGE_TIMER_ID = FormIdentifiers.ALLAY_GROUP_HEAL_SOLO_DAMAGE_TIMER;
	// 群疗参数：默认与注释一致；运行时从 balance 快照读取（abilities.allay_sp_group_heal）
	private static final double HEAL_RADIUS = 20.0;
	private static final int RESISTANCE_TICKS = 200;
	private static final int SOLO_BLESSING_TICKS = 400;
	// 群体治疗：每个目标回血 = 最大生命×75%，额外给 最大生命×50% 的黄心，持续30秒
	private static final float HEAL_PERCENT = 0.75f;
	private static final float ABSORPTION_PERCENT = 0.5f;
	private static final int HEAL_ABSORPTION_TICKS = 600;

	// 阶段 5：服务端权威快照读取（快照未初始化回退默认常量）
	private static final BalanceReader BAL =
			new BalanceReader("abilities.allay_sp_group_heal");

	private AllaySPGroupHeal() {
		throw new UnsupportedOperationException("This class cannot be instantiated.");
	}

	/**
	 * 每tick检查是否需要执行治疗
	 */
	public static void tick(ServerPlayerEntity player) {
		// 廉价形态门控前置：非 SP 悦灵玩家直接跳过，避免对全员每 tick 做 Apoli 资源查询
		// （getResourceValue 每次都要遍历玩家全部 power 列表，非持有者 100% 浪费）
		if (!FormUtils.isForm(player, FormIdentifiers.ALLAY_SP)) {
			return;
		}
		if (SkillBlocker.isSkillBlocked(player, "allay", "group_heal")) {
			return;
		}
		if (player.hasStatusEffect(SscAddon.PURIFIED)) {
			onPurified(player);
			return;
		}
		int healExecute = getResourceValue(player, HEAL_EXECUTE_ID);
		if (healExecute != 1) return;

		// 立即重置触发器（不同步，避免重置飘浮计时器）
		setResourceValueNoSync(player, HEAL_EXECUTE_ID, 0);

		// 执行白名单过滤治疗
		executeWhitelistHeal(player);
	}

	/** 净化只中断群体治疗；不改变其它悦灵群体净化的蓄力资源。 */
	public static void onPurified(ServerPlayerEntity player) {
		long castId = stopCharge(player);
		if (castId >= 0) SkillCooldowns.interruptedFull(player, SKILL_ID, castId);
	}

	public static void interruptControl(ServerPlayerEntity player) {
		long castId = stopCharge(player);
		if (castId >= 0) SkillCooldowns.cancelled(player, SKILL_ID, castId);
	}

	private static long stopCharge(ServerPlayerEntity player) {
		if (!FormUtils.isForm(player, FormIdentifiers.ALLAY_SP)) return -1;
		if (getResourceValue(player, CHARGING_STATE_ID) <= 0 && getResourceValue(player, HEAL_EXECUTE_ID) <= 0) return -1;
		long castId = SkillCooldowns.currentCastId(player, SKILL_ID);
		PowerUtils.setResourceValueAndSync(player, CHARGING_STATE_ID, 0);
		PowerUtils.setResourceValueAndSync(player, CHARGE_TIMER_ID, 0);
		PowerUtils.setResourceValueAndSync(player, HEAL_EXECUTE_ID, 0);
		player.removeStatusEffect(StatusEffects.SLOWNESS);
		AddonSoundRange.play(player.getWorld(), null, player.getX(), player.getY(), player.getZ(),
				SoundEvents.BLOCK_BEACON_DEACTIVATE, SoundCategory.PLAYERS, 0.5f, 1.5f);
		return castId;
	}

	/**
	 * 执行白名单过滤的群体治疗
	 * 白名单为空时治疗所有活体（原版行为）；有白名单时只治疗白名单内的玩家及其召唤物
	 */
	private static void executeWhitelistHeal(ServerPlayerEntity allayPlayer) {
		ServerWorld world = (ServerWorld) allayPlayer.getWorld();
		boolean soloHeal = !hasOtherHealablePlayer(allayPlayer, world);
		// balance 运行时参数（同方法多次使用，先取局部变量）
		double healRadius = BAL.d("heal_radius", HEAL_RADIUS);
		double healRadiusSq = healRadius * healRadius;
		int resistanceTicks = BAL.i("resistance_ticks", RESISTANCE_TICKS);

		// 治疗自身
		if (soloHeal) {
			applySoloBlessing(allayPlayer);
		} else {
			healTarget(allayPlayer);
			allayPlayer.addStatusEffect(fromAbility(new StatusEffectInstance(StatusEffects.RESISTANCE, resistanceTicks, 0, false, true, true)));
		}
		spawnHealParticles(world, allayPlayer);
		// 只有SP悦灵自己能听见
		AddonSoundRange.play(allayPlayer, SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP, SoundCategory.PLAYERS, 0.5f, 1.0f);

		// 获取范围内所有活体
		Box box = allayPlayer.getBoundingBox().expand(healRadius);
		List<LivingEntity> entities = world.getEntitiesByClass(LivingEntity.class, box,
					e -> e != allayPlayer && e.isAlive() && e.squaredDistanceTo(allayPlayer) <= healRadiusSq);

		for (LivingEntity entity : entities) {
			// 统一走 WhitelistUtils.isBuffTarget，同时遵从服务端 whitelistEnabled 总开关
			if (WhitelistUtils.isBuffTarget(allayPlayer, entity)) {
				healTarget(entity);
				entity.addStatusEffect(fromAbility(new StatusEffectInstance(StatusEffects.RESISTANCE, resistanceTicks, 0, false, true, true)));
				spawnHealParticles(world, entity);
				// 播放声音：治疗者听见私有声音，其他人听见空间声音
				AddonSoundRange.play(allayPlayer, SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP, SoundCategory.PLAYERS, 0.5f, 1.0f);
				AddonSoundRange.play(world, allayPlayer, entity.getX(), entity.getY(), entity.getZ(),
						SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP, SoundCategory.PLAYERS, 0.5f, 1.0f);
			}
		}
	}

	private static boolean hasOtherHealablePlayer(ServerPlayerEntity allayPlayer, ServerWorld world) {
		double healRadius = BAL.d("heal_radius", HEAL_RADIUS);
		double healRadiusSq = healRadius * healRadius;
		Box box = allayPlayer.getBoundingBox().expand(healRadius);
		List<ServerPlayerEntity> players = world.getEntitiesByClass(ServerPlayerEntity.class, box,
				player -> player != allayPlayer
						&& player.isAlive()
						&& !player.isSpectator()
						&& player.squaredDistanceTo(allayPlayer) <= healRadiusSq
						&& WhitelistUtils.isBuffTarget(allayPlayer, player));
		return !players.isEmpty();
	}

	private static void applySoloBlessing(ServerPlayerEntity allayPlayer) {
		int soloBlessingTicks = BAL.i("solo_blessing_ticks", SOLO_BLESSING_TICKS);
		healTarget(allayPlayer);
		allayPlayer.addStatusEffect(fromAbility(new StatusEffectInstance(StatusEffects.STRENGTH, soloBlessingTicks, 1, false, true, true)));
		allayPlayer.addStatusEffect(fromAbility(new StatusEffectInstance(StatusEffects.RESISTANCE, soloBlessingTicks, 1, false, true, true)));
		setResourceValue(allayPlayer, SOLO_DAMAGE_TIMER_ID, soloBlessingTicks);
	}

	/** 治疗单个目标：回血=最大生命×75%，并给予 最大生命×50% 的黄心（持续30秒）。 */
	private static void healTarget(LivingEntity entity) {
		float maxHp = entity.getMaxHealth();
		entity.heal(maxHp * (float) BAL.d("heal_percent", HEAL_PERCENT));
        float absorption = maxHp * (float) BAL.d("absorption_percent", ABSORPTION_PERCENT);
        if (absorption > 0) {
            // Vanilla absorption grants 4 HP per amplifier level; round to its available granularity.
            int amplifier = Math.max(0, Math.round(absorption / 4.0f) - 1);
            entity.addStatusEffect(fromAbility(new StatusEffectInstance(StatusEffects.ABSORPTION,
                    BAL.i("heal_absorption_ticks", HEAL_ABSORPTION_TICKS), amplifier, false, true, true)));
        }
	}

	/**
	 * 将目标实体的所有者（如果是宠物）或实体本身（如果是普通生物/玩家）加入白名单
	 */
	public static void addToWhitelist(ServerPlayerEntity allayPlayer, LivingEntity target) {
		if (WhitelistUtils.fixedParents(allayPlayer).includes(target.getUuid())) return;
		if (target instanceof PlayerEntity) {
			// 玩家：只写 player 前缀
			allayPlayer.getCommandTags().add(WHITELIST_TAG_PREFIX + target.getUuid().toString());
		} else {
			// 任何非玩家生物（含宠物）：双写 player 前缀（兼容 isInWhitelist 判定）+ mob 前缀（GUI 用，带物种信息）
			// 注意：白名单玩家的所有宠物已通过"主人 UUID 在 player 白名单"路径默认受保护，
			// 这里写宠物自身 UUID 仅在该宠物被显式标记时生效，不影响主人的其它宠物。
			String uuidStr = target.getUuid().toString();
			allayPlayer.getCommandTags().add(WHITELIST_TAG_PREFIX + uuidStr);
			Identifier typeId = Registries.ENTITY_TYPE.getId(target.getType());
			String mobTag = WhitelistUtils.WHITELIST_MOB_TAG_PREFIX
					+ uuidStr + ":" + typeId.getNamespace() + ":" + typeId.getPath();
			allayPlayer.getCommandTags().add(mobTag);
		}
	}

	/**
	 * 移除被明确标记的实体，宠物与主人分别处理。
	 */
	public static void removeFromWhitelist(ServerPlayerEntity allayPlayer, LivingEntity target) {
		UUID id = target.getUuid();
		// 标记非玩家时会同时写入 UUID 和物种条目，两处都要删除。
		boolean playerEntry = removeFromWhitelistByUuid(allayPlayer, id);
		boolean mobEntry = WhitelistUtils.removeMobFromWhitelist(allayPlayer, id);
		if (playerEntry || mobEntry) SscAddonNetworking.sendWhitelistRemoval(allayPlayer, id);
	}

	/**
	 * 检查UUID是否在白名单中
	 */
	public static boolean isInWhitelist(Set<String> allayTags, UUID targetUuid) {
		return allayTags.contains(WHITELIST_TAG_PREFIX + targetUuid.toString());
	}

	/**
	 * 便捷方法：检查一个实体是否在玩家的白名单中（供唱片机等外部系统使用）
	 * 白名单为空时返回true（允许所有玩家和友好生物）
	 */
	public static boolean isInWhitelist(ServerPlayerEntity allayPlayer, LivingEntity entity) {
		// 统一走 WhitelistUtils.isBuffTarget，遵从 whitelistEnabled 总开关
		return WhitelistUtils.isBuffTarget(allayPlayer, entity);
	}

	/**
	 * 在实体位置生成爱心粒子
	 */
	private static void spawnHealParticles(ServerWorld world, LivingEntity entity) {
		ParticleUtils.spawnParticles(world, ParticleTypes.HEART,
				entity.getX(), entity.getY() + entity.getHeight() + 0.5, entity.getZ(),
				5, 0.3, 0.3, 0.3, 0.01);
	}

	// ===== 白名单管理方法（供 GUI / 网络层调用） =====
	// 旧的 SP-only 玩家重载（add/remove/clear）已随 /ssc_addon whitelist 指令一并删除。

	/**
	 * 从白名单按UUID移除
	 */
	public static boolean removeFromWhitelistByUuid(ServerPlayerEntity allayPlayer, UUID targetUuid) {
		if (WhitelistUtils.fixedParents(allayPlayer).includes(targetUuid)) return false;
		String tag = WHITELIST_TAG_PREFIX + targetUuid.toString();
		return allayPlayer.getCommandTags().remove(tag);
	}

	/**
	 * 获取白名单中的所有UUID
	 */
	public static List<UUID> getWhitelistUuids(ServerPlayerEntity allayPlayer) {
		List<UUID> uuids = new ArrayList<>();
		for (String tag : allayPlayer.getCommandTags()) {
			if (tag.startsWith(WHITELIST_TAG_PREFIX)) {
				try {
					uuids.add(UUID.fromString(tag.substring(WHITELIST_TAG_PREFIX.length())));
				} catch (IllegalArgumentException e) {
					// 无效UUID，跳过
				}
			}
		}
		return uuids;
	}

		// ===== Apoli资源读写工具 =====

	private static int getResourceValue(ServerPlayerEntity player, Identifier resourceId) {
		return PowerUtils.getResourceValue(player, resourceId);
	}

	private static void setResourceValue(ServerPlayerEntity player, Identifier resourceId, int value) {
		PowerUtils.setResourceValueAndSync(player, resourceId, value);
	}

		/**
	 * 设置资源值但不同步到客户端，避免重置飘浮等power的内部计时器
	 * 仅用于不需要客户端感知的内部触发器（如 heal_execute）
	 */
	private static void setResourceValueNoSync(ServerPlayerEntity player, Identifier resourceId, int value) {
		PowerUtils.setResourceValue(player, resourceId, value);
	}
}
