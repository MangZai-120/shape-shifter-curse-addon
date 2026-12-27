package net.jackcooper.shapeShifterCurseAddon.ability;

import net.minecraft.server.MinecraftServer;
import net.jackcooper.shapeShifterCurseAddon.sound.AddonSoundRange;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Box;
import net.minecraft.entity.damage.DamageType;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.util.math.Vec3d;
import net.jackcooper.shapeShifterCurseAddon.SscAddon;
import net.jackcooper.shapeShifterCurseAddon.balance.BalanceReader;
import net.jackcooper.shapeShifterCurseAddon.compat.GoldenSandstormPerks;
import net.jackcooper.shapeShifterCurseAddon.item.ErosionSandPrismItem;
import net.jackcooper.shapeShifterCurseAddon.item.WitheredSandRingItem;
import net.jackcooper.shapeShifterCurseAddon.util.FormUtils;
import net.jackcooper.shapeShifterCurseAddon.util.ParticleUtils;
import net.jackcooper.shapeShifterCurseAddon.util.TrinketUtils;
import net.jackcooper.shapeShifterCurseAddon.util.WhitelistUtils;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.jackcooper.shapeShifterCurseAddon.spell.CourtSpellLink;
import net.jackcooper.shapeShifterCurseAddon.spell.DomainManager;
import net.jackcooper.shapeShifterCurseAddon.util.AbilityUseGuard;
import net.minecraft.entity.effect.StatusEffect;

/**
 * 金沙岚SP - 侵蚀烙印（被动标记系统）
 * <p>
 * 近战攻击时自动叠加侵蚀烙印，每秒最多叠1层，每个目标最多3层。
 * 烙印持续10秒（每次叠加刷新计时器）。
 * <p>
 * 层数颜色对应（用于entity_glow）：
 * - 1层 → 黄色
 * - 2层 → 橙色
 * - 3层 → 红色
 * - 绿色状态 → 已触发被动爆发，5秒内不可再次叠层（绿色标志持续10秒）
 * <p>
 * 第4次攻击（3层满后继续攻击）触发被动爆发：
 * - 造成目标当前生命值20%的伤害（上限20）
 * - 自身回复10%最大生命值
 * - 清除所有层数，进入绿色状态（5秒不可叠层，绿色标志持续10秒）
 * - 绿色状态5秒冷却期后可重新叠层
 * <p>
 * 引爆（次要技能）：
 * - 造成目标当前生命值20%的伤害（上限20）
 * - 自身按已损生命值的20%回复一次
 */
public class GoldenSandstormErosionBrand {

	// ==================== 常量 ====================
	// 带「默认」注释的常量已登记 balance（scope：abilities.golden_sandstorm_erosion_brand），运行时从快照读取；
	// 其余（STACK_COOLDOWN* / BURST_DAMAGE_CAP_WITH_RING / PRISM_SPLASH_PERCENT）未登记，保持编译期常量。
	/** 烙印持续时间（tick），每次叠加刷新。默认；运行时从 balance 快照读取 */
	private static final int BRAND_DURATION = 200; // 10秒
	/** 绿色状态持续时间（tick），仅用于视觉标记。默认；运行时从 balance 快照读取 */
	private static final int GREEN_DURATION = 200; // 10秒
	/** 爆发后叠层冷却时间（tick），冷却结束后可重新叠层。默认；运行时从 balance 快照读取 */
	private static final int BRAND_STACK_COOLDOWN = 100; // 5秒
	/** 最大叠加层数。默认；运行时从 balance 快照读取 */
	private static final int MAX_STACKS = 3;
	/** 被动爆发生命百分比伤害。默认；运行时从 balance 快照读取 */
	private static final float BURST_HP_PERCENT = 0.20f;
	/** 被动爆发伤害上限。默认；运行时从 balance 快照读取 */
	private static final float BURST_DAMAGE_CAP = 20.0f;
	/** 被动爆发自愈百分比。默认；运行时从 balance 快照读取 */
	private static final float BURST_HEAL_PERCENT = 0.10f;
	/** 叠层冷却（tick），同一目标1秒内最多叠1层 */
	private static final long STACK_COOLDOWN = 20L;
	/** 蚀沙棱晶装备时的叠层冷却（tick），1.3秒 */
	private static final long STACK_COOLDOWN_WITH_PRISM = 26L;
	/** 枯沙指环装备时的被动爆发伤害上限（+30%） */
	private static final float BURST_DAMAGE_CAP_WITH_RING = 26.0f;
	/** 蚀沙棱晶扩散伤害范围（格）。默认；运行时从 balance 快照读取 */
	private static final double SPREAD_RANGE = 5.0;
	/** 扩散叠标记半径（格）。默认；运行时从 balance 快照读取 */
	private static final double SPLASH_BRAND_RANGE = 4.0;
	/** 引爆自愈：回复已损生命值的百分比。默认；运行时从 balance 快照读取 */
	private static final float DETONATE_HEAL_LOST_PERCENT = 0.20f;
	/** 蚀沙棱晶：扩散伤害占引爆伤害的比例（40%） */
	private static final float PRISM_SPLASH_PERCENT = 0.40f;

	// ==================== 自定义伤害类型 ====================
	/** 被动爆发伤害类型（绕过近战攻击的伤害免疫帧） */
	private static final RegistryKey<DamageType> CURSED_BURST_KEY = RegistryKey.of(RegistryKeys.DAMAGE_TYPE, new Identifier("ssc_addon", "cursed_burst"));
	/** 引爆伤害类型（绕过被动爆发的伤害免疫帧） */
	private static final RegistryKey<DamageType> CURSED_EROSION_KEY = RegistryKey.of(RegistryKeys.DAMAGE_TYPE, new Identifier("ssc_addon", "cursed_erosion"));

	// ==================== 网络同步 ====================
	/** S2C 包ID：同步烙印颜色数据到客户端 */
	public static final Identifier PACKET_BRAND_SYNC = new Identifier("ssc_addon", "erosion_brand_sync");
	/** 需要同步的玩家标记集合 */
	private static final Set<UUID> DIRTY_PLAYERS = ConcurrentHashMap.newKeySet();

	// ==================== 状态追踪 ====================
	/** 玩家UUID -> { 目标UUID -> 烙印状态 } */
	private static final ConcurrentHashMap<UUID, Map<UUID, BrandState>> ACTIVE_BRANDS = new ConcurrentHashMap<>();

	// 阶段 5：服务端权威快照读取（快照未初始化回退默认常量）
	private static final BalanceReader BAL = new BalanceReader("abilities.golden_sandstorm_erosion_brand");
	private static final BalanceReader CAST_BAL = new BalanceReader("systems.form_casting");

	private GoldenSandstormErosionBrand() {
	}

	// ==================== 饰品检查 ====================

	/** 检查玩家是否装备了蚀沙棱晶（双重检测：tick追踪 + 抽象层查询） */
	private static boolean hasErosionPrism(ServerPlayerEntity player) {
		// 方法1：tick回调追踪
		if (ErosionSandPrismItem.isEquippedBy(player)) return true;
		// 方法2：走框架无关抽象层（后备方案，自动适配 Trinkets/Curios）
		return TrinketUtils.isWearing(player, stack -> stack.getItem() instanceof ErosionSandPrismItem);
	}

	/** 检查玩家是否装备了枯沙指环（双重检测：tick追踪 + 抽象层查询） */
	private static boolean hasWitheredRing(ServerPlayerEntity player) {
		// 方法1：tick回调追踪
		if (WitheredSandRingItem.isEquippedBy(player)) return true;
		// 方法2：走框架无关抽象层（后备方案，自动适配 Trinkets/Curios）
		return TrinketUtils.isWearing(player, stack -> stack.getItem() instanceof WitheredSandRingItem);
	}

	/**
	 * 近战攻击时调用 - 自动叠加烙印
	 * 该方法由 SscAddonActions 的 erosion_brand_hit biEntity action 触发
	 */
	public static void onPlayerAttack(ServerPlayerEntity player, LivingEntity target) {
		if (CourtSpellLink.suppressLegacy() || SandSkills.dealingStrideDamage(player, target)) return;
		applyBrand(player, target, 1);
	}
    /** Read without extending the duration, clearing inactive entries or triggering a burst. */
    static int sandLayers(ServerPlayerEntity player, LivingEntity target) {
        var owned = ACTIVE_BRANDS.get(player.getUuid());
        var brand = owned == null ? null : owned.get(target.getUuid());
        return brand == null || brand.greenState || player.getWorld().getTime() >= brand.expiryTick
                ? 0 : Math.min(3, brand.stacks);
    }

	public static void onSpellHit(ServerPlayerEntity player, LivingEntity target) {
		if (WhitelistUtils.isProtected(player,target)) return;
		applyBrand(player,target,1);
	}

	/** A sandstorm adds its captured layer bonus in one operation, not two attacks. */
	public static void onSandstormHit(ServerPlayerEntity player, LivingEntity target, int layers) {
		applyBrand(player, target, Math.max(1, layers));
	}

	private static void applyBrand(ServerPlayerEntity player, LivingEntity target, int layers) {
		if (!FormUtils.isGoldenSandstormSP(player) || !target.isAlive()) return;
		if (!(player.getWorld() instanceof ServerWorld serverWorld)) return;
		if (DomainManager.blocksTargeting(player, target)) return;
		// 近战攻击不检查白名单（允许对白名单目标叠标记）
		// 白名单仅限制扩散和引爆的叠标记

		UUID playerUuid = player.getUuid();
		UUID targetUuid = target.getUuid();
		long currentTick = serverWorld.getTime();

		Map<UUID, BrandState> playerBrands = ACTIVE_BRANDS.computeIfAbsent(playerUuid, k -> new HashMap<>());
		BrandState state = playerBrands.get(targetUuid);
		if (state != null && currentTick >= state.expiryTick) {playerBrands.remove(targetUuid);state=null;}
		long effectiveCooldown = (hasErosionPrism(player) ? STACK_COOLDOWN_WITH_PRISM : STACK_COOLDOWN)
				* CAST_BAL.i("sandstorm_stack_cooldown_multiplier",2);
		// One shared gate includes the hit that bursts a full stack; no rapid fourth-hit bypass.
		if (state != null && !state.greenState && currentTick-state.lastStackTick<effectiveCooldown) {
			state.expiryTick=currentTick+BAL.i("brand_duration",BRAND_DURATION);markDirty(playerUuid);updateTargetMarker(target,state,currentTick,player);return;
		}

		if (state != null && state.greenState) {
			// 叠层冷却期间（前5秒）：不叠层，不触发被动爆发
			if (currentTick < state.stackCooldownExpiryTick) {
				return;
			}
			// 冷却结束（5-10秒），取消绿色状态，从0层开始正常叠层
			state.greenState = false;
			state.stacks = 0;
		}
		// 标记需要同步
		markDirty(playerUuid);

		if (state != null && state.stacks >= BAL.i("max_stacks", MAX_STACKS)) {
			// 已满3层，第4次攻击触发被动爆发
			// !! 必须先重置状态再造成伤害，否则 target.damage() 会通过 Apoli action 递归调用 onPlayerAttack
			state.stacks = 0;
			state.greenState = true;
			int greenDuration = BAL.i("green_duration", GREEN_DURATION);
			int stackCooldown = BAL.i("brand_stack_cooldown", BRAND_STACK_COOLDOWN);
			state.greenExpiryTick = currentTick + greenDuration;			state.stackCooldownExpiryTick = currentTick + stackCooldown;			state.expiryTick = currentTick + greenDuration;

			// 同步标记效果到客户端（放在伤害前确保即时生效）
			updateTargetMarker(target, state, currentTick, player);

			// 现在安全地造成伤害
			triggerPassiveBurst(player, target, serverWorld);

			// 蚀沙棱晶：被动爆发也触发扩散（白名单目标不触发扩散）
			if (hasErosionPrism(player) && !WhitelistUtils.isProtected(player, target)) {
				float burstDmg = Math.min(target.getHealth() * damagePercent(player), damageCap(player, hasWitheredRing(player)));
				if (burstDmg < 1.0f) burstDmg = 1.0f;
				float splashDmg = burstDmg * PRISM_SPLASH_PERCENT;
				splashDamageToNearby(player, serverWorld, target.getPos(), splashDmg, target);
			}

			// 爆发音效和粒子
			AddonSoundRange.play(serverWorld, null, target.getX(), target.getY(), target.getZ(),
					SoundEvents.ENTITY_WITHER_BREAK_BLOCK, SoundCategory.PLAYERS, 0.38f, 1.2f);
			ParticleUtils.spawnParticles(serverWorld, ParticleTypes.SOUL_FIRE_FLAME,
					target.getX(), target.getY() + target.getHeight() * 0.5, target.getZ(),
					30, 0.5, 0.5, 0.5, 0.1);
			ParticleUtils.spawnParticles(serverWorld, ParticleTypes.FLASH,
					target.getX(), target.getY() + target.getHeight() * 0.5, target.getZ(),
					1, 0, 0, 0, 0);
			return;
		}

		// 正常叠层
		if (state == null) {
			state = new BrandState();
			playerBrands.put(targetUuid, state);
		}

		// 检查叠层冷却（蚀沙棱晶：1.3秒，默认：1秒）
		if (currentTick - state.lastStackTick < effectiveCooldown) {
			// 冷却中，刷新持续时间但不叠层
			state.expiryTick = currentTick + BAL.i("brand_duration", BRAND_DURATION);
			updateTargetMarker(target, state, currentTick, player); // 刷新标记持续时间
			return;
		}

		state.stacks = Math.min(state.stacks + layers, BAL.i("max_stacks", MAX_STACKS));
		state.lastStackTick = currentTick;
		state.expiryTick = currentTick + BAL.i("brand_duration", BRAND_DURATION);

		// 同步标记效果到客户端
		updateTargetMarker(target, state, currentTick, player);

		// 叠加粒子提示
		ParticleUtils.spawnParticles(serverWorld, ParticleTypes.SOUL_FIRE_FLAME,
				target.getX(), target.getY() + target.getHeight() * 0.5, target.getZ(),
				5 * state.stacks, 0.2, 0.2, 0.2, 0.05);

		// 叠加音效
		AddonSoundRange.play(serverWorld, null, target.getX(), target.getY(), target.getZ(),
				SoundEvents.BLOCK_ENCHANTMENT_TABLE_USE, SoundCategory.PLAYERS, 0.5f, 0.8f + state.stacks * 0.2f);
	}

	/**
	 * 触发被动爆发 - 造成20%当前生命伤害（上限20），自我回复10%最大生命
	 */
	private static void triggerPassiveBurst(ServerPlayerEntity player, LivingEntity target, ServerWorld serverWorld) {
		// 计算伤害：目标当前生命值的20%（枯沙指环：上限26，默认：上限20）
		boolean hasRing = hasWitheredRing(player);
		float cap = damageCap(player, hasRing);
		float rawDamage = target.getHealth() * damagePercent(player);
		float damage = Math.min(rawDamage, cap);
		if (damage < 1.0f) damage = 1.0f;

		// 造成自定义伤害（绕过近战攻击的伤害免疫帧）
		Vec3d oldVelocity = target.getVelocity();
		target.timeUntilRegen = 0; // 重置伤害免疫计时器
		boolean damaged = target.damage(target.getDamageSources().create(CURSED_BURST_KEY, player), damage);
		if (damaged) {
			target.setVelocity(oldVelocity); // 不击退
		}

		// 自我回复10%最大生命值
		float healAmount = player.getMaxHealth() * (float) BAL.d("burst_heal_percent", BURST_HEAL_PERCENT);
		player.heal(healAmount);
	}

	/**
	 * 次要技能引爆 - 引爆所有非绿色标记的目标
	 * @param player 施法者
	 * @return 引爆信息：[引爆目标数, 总层数]
	 */
	public static int[] detonateAll(ServerPlayerEntity player) {
		if (!FormUtils.isGoldenSandstormSP(player)) return new int[]{0, 0};
		Map<UUID, BrandState> playerBrands = ACTIVE_BRANDS.get(player.getUuid());
		if (playerBrands == null || playerBrands.isEmpty()) return new int[]{0, 0};

		if (!(player.getWorld() instanceof ServerWorld serverWorld)) return new int[]{0, 0};

		// 预先检查饰品状态（避免循环内重复检查）
		boolean hasRing = hasWitheredRing(player);
		boolean hasPrism = hasErosionPrism(player);
		float cap = damageCap(player, hasRing);
		int totalTargets = 0;
		int totalStacks = 0;

		// Prism splash can create more entries. Only detonate the accepted target snapshot.
		for (Map.Entry<UUID, BrandState> entry : new ArrayList<>(playerBrands.entrySet())) {
			if (playerBrands.get(entry.getKey()) != entry.getValue()) continue;
			BrandState state = entry.getValue();

			// 绿色状态的目标不参与引爆
			if (state.greenState || state.stacks <= 0) {
				continue;
			}

			LivingEntity target = findEntity(serverWorld, entry.getKey());
			if (target == null || !target.isAlive()) {
				playerBrands.remove(entry.getKey(), state);
				continue;
			}
			// Recheck protection before either the full-stack burst or manual settlement.
			if (WhitelistUtils.isProtected(player, target)) continue;
			if (DomainManager.blocksTargeting(player, target)) continue;

			// Reserve the mark before damage can reenter through Apoli's hit action.
			int stacks = state.stacks;
			long currentTick = serverWorld.getTime();
			int greenDuration = BAL.i("green_duration", GREEN_DURATION);
			state.stacks = 0;
			state.greenState = true;
			state.greenExpiryTick = currentTick + greenDuration;
			state.stackCooldownExpiryTick = currentTick + BAL.i("brand_stack_cooldown", BRAND_STACK_COOLDOWN);
			state.expiryTick = currentTick + greenDuration;

			// Full layers trigger one passive burst before the manual detonation.
			if (stacks >= BAL.i("max_stacks", MAX_STACKS)) {
				triggerPassiveBurst(player, target, serverWorld);
				// 被动爆发的额外粒子
				ParticleUtils.spawnParticles(serverWorld, ParticleTypes.FLASH,
						target.getX(), target.getY() + target.getHeight() * 0.5, target.getZ(),
						1, 0, 0, 0, 0);
			}

			totalTargets++;
			totalStacks += stacks;

			// 引爆伤害 = 目标当前生命值20%（上限20/26）
			float rawDetonateDmg = target.getHealth() * damagePercent(player);
			float detonateDamage = Math.min(rawDetonateDmg, cap);
			if (detonateDamage < 1.0f) detonateDamage = 1.0f;

			// 蚀沙棱晶：主目标承受60%，40%扩散给周围
			float mainDamage = hasPrism ? detonateDamage * (1.0f - PRISM_SPLASH_PERCENT) : detonateDamage;
			Vec3d oldVelocity = target.getVelocity();
			target.timeUntilRegen = 0; // 重置伤害免疫计时器
			boolean detonateResult = target.damage(target.getDamageSources().create(CURSED_EROSION_KEY, player), mainDamage);
			if (detonateResult) {
				target.setVelocity(oldVelocity);
			}

			// 蚀沙棱晶：40%引爆伤害扩散给周围5格内的生物
			if (hasPrism) {
				float splashDamage = detonateDamage * PRISM_SPLASH_PERCENT;
				splashDamageToNearby(player, serverWorld, target.getPos(), splashDamage, target);
			}

			// 引爆粒子
			ParticleUtils.spawnParticles(serverWorld, ParticleTypes.SOUL_FIRE_FLAME,
					target.getX(), target.getY() + target.getHeight() * 0.5, target.getZ(),
					20 * stacks, 0.5, 0.5, 0.5, 0.1);

			// 同步标记效果到客户端
			updateTargetMarker(target, state, currentTick, player);
		}

		// 自我回复：已损生命值的20%
		if (totalTargets > 0) {
			float lostHealth = player.getMaxHealth() - player.getHealth();
			if (lostHealth > 0) {
				float healAmount = lostHealth * (float) BAL.d("detonate_heal_lost_percent", DETONATE_HEAL_LOST_PERCENT);
				player.heal(healAmount);
			}
			markDirty(player.getUuid());
		}

		return new int[]{totalTargets, totalStacks};
	}

	private static float damagePercent(ServerPlayerEntity player) {
		return GoldenSandstormPerks.damagePercent(player, (float) BAL.d("burst_hp_percent", BURST_HP_PERCENT));
	}

	private static float damageCap(ServerPlayerEntity player, boolean ring) {
		return GoldenSandstormPerks.damageCap(player, ring ? BURST_DAMAGE_CAP_WITH_RING : (float) BAL.d("burst_damage_cap", BURST_DAMAGE_CAP));
	}

	/** Consume this player's valid, loaded, non-green layers without running any damage path. */
	public static int recallAll(ServerPlayerEntity player) {
		if (!FormUtils.isGoldenSandstormSP(player) || AbilityUseGuard.blocked(player)) return 0;
		var brands = ACTIVE_BRANDS.get(player.getUuid());
		if (brands == null || brands.isEmpty()) return 0;
		var world = player.getServerWorld();
		long now = world.getTime();
		int layers = 0;
		boolean changed = false;
		for (var entry : new ArrayList<>(brands.entrySet())) {
			var state = entry.getValue();
			if (state.greenState || state.stacks <= 0) continue;
			var target = findEntity(world, entry.getKey());
			// An unloaded target or a target in another dimension cannot fund healing.
			if (target == null) continue;
			if (state.expiryTick <= now || !target.isAlive()) {
				if (brands.remove(entry.getKey(), state)) {
					refreshOtherMarkers(target, player.getUuid());
					changed = true;
				}
				continue;
			}
			if (DomainManager.blocksTargeting(player, target)) continue;
			if (brands.remove(entry.getKey(), state)) {
				layers += state.stacks;
				refreshOtherMarkers(target, player.getUuid());
				changed = true;
			}
		}
		if (changed) {
			if (brands.isEmpty()) ACTIVE_BRANDS.remove(player.getUuid(), brands);
			markDirty(player.getUuid());
			syncIfDirty(player);
		}
		if (layers > 0) player.heal(GoldenSandstormPerks.recallHealing(player.getMaxHealth(), layers));
		return layers;
	}

	/** Shared status icons must not disappear when another owner's layers are removed. */
	private static void refreshOtherMarkers(LivingEntity target, UUID removedOwner) {
		if (!(target.getWorld() instanceof ServerWorld world)) return;
		BrandState selected = null;
		ServerPlayerEntity owner = null;
		long now = world.getTime();
		for (var entry : ACTIVE_BRANDS.entrySet()) {
			if (entry.getKey().equals(removedOwner)) continue;
			var candidate = entry.getValue().get(target.getUuid());
			if (candidate == null || candidate.greenState || candidate.stacks <= 0 || candidate.expiryTick <= now) continue;
			var other = world.getPlayerByUuid(entry.getKey());
			if (!(other instanceof ServerPlayerEntity player) || !FormUtils.isGoldenSandstormSP(player)) continue;
			if (selected == null || candidate.lastStackTick > selected.lastStackTick) { selected = candidate; owner = player; }
		}
		if (selected == null) removeAllBrandMarkers(target);
		else updateTargetMarker(target, selected, now, owner);
	}

	/**
	 * 蚀沙棱晶效果 - 对引爆/爆发目标周围5格内的非白名单生物造成扩散伤害，
	 * 并对4格半径球内的目标额外叠1层烙印。若叠到满3层则触发被动爆发并重置层数。
	 */
	private static void splashDamageToNearby(ServerPlayerEntity player, ServerWorld serverWorld, Vec3d center, float damage, LivingEntity excludeTarget) {
		UUID playerUuid = player.getUuid();
		UUID excludeUuid = excludeTarget != null ? excludeTarget.getUuid() : null;

		// 确保最低伤害为1
		if (damage < 1.0f) damage = 1.0f;

		// 使用较大的范围搜索（取伤害范围和叠标记范围的较大值）
		double spreadRange = BAL.d("spread_range", SPREAD_RANGE);
		double splashBrandRange = BAL.d("splash_brand_range", SPLASH_BRAND_RANGE);
		double maxRange = Math.max(spreadRange, splashBrandRange);
		Box searchBox = new Box(
				center.x - maxRange, center.y - maxRange, center.z - maxRange,
				center.x + maxRange, center.y + maxRange, center.z + maxRange
		);

		List<Entity> allEntities = serverWorld.getOtherEntities(player, searchBox);

		DamageSource splashDamageSource = player.getDamageSources().create(CURSED_EROSION_KEY, player);
		long currentTick = serverWorld.getTime();
		Map<UUID, BrandState> playerBrands = ACTIVE_BRANDS.computeIfAbsent(playerUuid, k -> new HashMap<>());
		int hitCount = 0;

		// 收集需要触发爆发的目标（避免在遍历中修改集合）
		List<LivingEntity> burstTargets = new ArrayList<>();

		for (Entity entity : allEntities) {
			if (!(entity instanceof LivingEntity living)) continue;
			if (!living.isAlive()) continue;
			if (living.getUuid().equals(playerUuid) || living.getUuid().equals(excludeUuid)) continue;
			if (WhitelistUtils.isProtected(player, living)) continue;
			if (DomainManager.blocksTargeting(player, living)) continue;

			double distSq = living.squaredDistanceTo(center);

			// 伤害范围检查（5格）
			if (distSq <= spreadRange * spreadRange) {
				Vec3d oldVelocity = living.getVelocity();
				living.timeUntilRegen = 0;
				boolean damaged = living.damage(splashDamageSource, damage);
				if (damaged) {
					living.setVelocity(oldVelocity);
					hitCount++;
				}
				ParticleUtils.spawnParticles(serverWorld, ParticleTypes.SOUL_FIRE_FLAME,
						living.getX(), living.getY() + living.getHeight() * 0.5, living.getZ(),
						8, 0.3, 0.3, 0.3, 0.05);
			}

			// 叠标记范围检查（4格半径）
			if (distSq <= splashBrandRange * splashBrandRange) {
				UUID livingUuid = living.getUuid();
				BrandState state = playerBrands.get(livingUuid);

				// 绿色状态的目标：检查叠层冷却是否结束
				if (state != null && state.greenState) {
					if (currentTick < state.stackCooldownExpiryTick) {
						continue;
					}
					// 冷却结束，取消绿色状态，从0开始叠层
					state.greenState = false;
					state.stacks = 0;
				}

				if (state == null) {
					state = new BrandState();
					playerBrands.put(livingUuid, state);
				}

				state.stacks = Math.min(state.stacks + 1, BAL.i("max_stacks", MAX_STACKS));
				state.lastStackTick = currentTick;
				state.expiryTick = currentTick + BAL.i("brand_duration", BRAND_DURATION);

				// 满3层触发爆发
				if (state.stacks >= BAL.i("max_stacks", MAX_STACKS)) {
					state.stacks = 0;
					state.greenState = true;
					int greenDuration = BAL.i("green_duration", GREEN_DURATION);
					state.greenExpiryTick = currentTick + greenDuration;
					state.stackCooldownExpiryTick = currentTick + BAL.i("brand_stack_cooldown", BRAND_STACK_COOLDOWN);
					state.expiryTick = currentTick + greenDuration;
					updateTargetMarker(living, state, currentTick, player);
					burstTargets.add(living);
				} else {
					updateTargetMarker(living, state, currentTick, player);
				}
			}
		}

		// 延迟处理满3层的爆发（避免遍历中修改状态冲突）
		for (LivingEntity burstTarget : burstTargets) {
			triggerPassiveBurst(player, burstTarget, serverWorld);
			AddonSoundRange.play(serverWorld, null, burstTarget.getX(), burstTarget.getY(), burstTarget.getZ(),
					SoundEvents.ENTITY_WITHER_BREAK_BLOCK, SoundCategory.PLAYERS, 0.38f, 1.2f);
			ParticleUtils.spawnParticles(serverWorld, ParticleTypes.SOUL_FIRE_FLAME,
					burstTarget.getX(), burstTarget.getY() + burstTarget.getHeight() * 0.5, burstTarget.getZ(),
					30, 0.5, 0.5, 0.5, 0.1);
			ParticleUtils.spawnParticles(serverWorld, ParticleTypes.FLASH,
					burstTarget.getX(), burstTarget.getY() + burstTarget.getHeight() * 0.5, burstTarget.getZ(),
					1, 0, 0, 0, 0);
		}

		markDirty(playerUuid);

		if (hitCount > 0) {
			AddonSoundRange.play(serverWorld, null, center.x, center.y, center.z,
					SoundEvents.BLOCK_SAND_BREAK, SoundCategory.PLAYERS, 0.6f, 0.6f);
		}
	}

	/**
	 * 获取指定玩家对指定目标的烙印颜色
	 * @return "yellow"/"orange"/"red"/"green"/null
	 */
	public static String getBrandColor(UUID playerUuid, UUID targetUuid) {
		Map<UUID, BrandState> playerBrands = ACTIVE_BRANDS.get(playerUuid);
		if (playerBrands == null) return null;
		return getColorFromState(playerBrands.get(targetUuid));
	}

	/**
	 * 检查指定玩家对指定目标是否有某颜色的烙印
	 * 提供给 BiEntity 条件使用
	 */
	public static boolean hasColor(UUID playerUuid, UUID targetUuid, String color) {
		String currentColor = getBrandColor(playerUuid, targetUuid);
		return color.equals(currentColor);
	}

	/**
	 * 每tick更新 - 清理过期烙印
	 */
	public static void tick(ServerPlayerEntity player) {
		Map<UUID, BrandState> playerBrands = ACTIVE_BRANDS.get(player.getUuid());
		if (playerBrands == null) return;

		// 形态检查
		if (!FormUtils.isGoldenSandstormSP(player)) {
			// 脱离形态，清理所有目标的标记效果
			if (player.getWorld() instanceof ServerWorld serverWorld) {
				for (UUID targetUuid : playerBrands.keySet()) {
					LivingEntity target = findEntity(serverWorld, targetUuid);
					if (target != null) refreshOtherMarkers(target, player.getUuid());
				}
			}
			ACTIVE_BRANDS.remove(player.getUuid());
			DIRTY_PLAYERS.remove(player.getUuid());
			// 发送空同步包到客户端，清除发光缓存（防止切回形态时残留旧数据）
			if (ServerPlayNetworking.canSend(player, PACKET_BRAND_SYNC)) {
				PacketByteBuf buf = PacketByteBufs.create();
				buf.writeInt(0);
				ServerPlayNetworking.send(player, PACKET_BRAND_SYNC, buf);
			}
			return;
		}

		long currentTick = player.getServerWorld().getTime();
		ServerWorld serverWorld = player.getServerWorld();
		boolean[] hadExpiry = {false};
		playerBrands.entrySet().removeIf(entry -> {
			BrandState state = entry.getValue();
			boolean expired = state.greenState && currentTick >= state.greenExpiryTick; // 绿色状态过期检查
            // 普通烙印过期检查
			if (!state.greenState && currentTick >= state.expiryTick) {
				expired = true;
			}
			if (expired) {
				hadExpiry[0] = true;
				// 移除目标的标记效果
				LivingEntity target = findEntity(serverWorld, entry.getKey());
				if (target != null) refreshOtherMarkers(target, player.getUuid());
			}
			return expired;
		});
		if (hadExpiry[0]) {
			markDirty(player.getUuid());
		}

		// 如果该玩家没有任何活跃烙印了，清除整个map
		if (playerBrands.isEmpty()) {
			ACTIVE_BRANDS.remove(player.getUuid());
		}

		// 同步烙印状态到客户端（仅在父变时发送）
		syncIfDirty(player);
	}

	/**
	 * 玩家断线/变形时清理，同时移除目标上的标记效果并发送空同步包
	 */
	public static void clearPlayer(ServerPlayerEntity player) {
		Map<UUID, BrandState> playerBrands = ACTIVE_BRANDS.remove(player.getUuid());
		if (playerBrands != null && player.getWorld() instanceof ServerWorld serverWorld) {
			for (UUID targetUuid : playerBrands.keySet()) {
				LivingEntity target = findEntity(serverWorld, targetUuid);
				if (target != null) refreshOtherMarkers(target, player.getUuid());
			}
		}
		DIRTY_PLAYERS.remove(player.getUuid());
		// 发送空同步包到客户端
		if (ServerPlayNetworking.canSend(player, PACKET_BRAND_SYNC)) {
			PacketByteBuf buf = PacketByteBufs.create();
			buf.writeInt(0);
			ServerPlayNetworking.send(player, PACKET_BRAND_SYNC, buf);
		}
	}

	/**
	 * 服务器重启/热重载时清理所有状态
	 */
	public static void clearAll() {
		ACTIVE_BRANDS.clear();
		DIRTY_PLAYERS.clear();
	}

	public static void resetAfterReload(MinecraftServer server) {
		Set<UUID> targets = new HashSet<>();
		for (var brands : ACTIVE_BRANDS.values()) targets.addAll(brands.keySet());
		clearAll();
		for (ServerWorld world : server.getWorlds()) {
			for (UUID id : targets) {
				LivingEntity target = findEntity(world, id);
				if (target != null) removeAllBrandMarkers(target);
			}
		}
		for (ServerPlayerEntity player : server.getPlayerManager().getPlayerList()) resyncToPlayer(player);
	}

	/** 重连/换维度后强制把当前烙印状态同步给该玩家（无视 dirty 标记） */
	public static void resyncToPlayer(ServerPlayerEntity player) {
		if (!ServerPlayNetworking.canSend(player, PACKET_BRAND_SYNC)) return;
		Map<UUID, BrandState> playerBrands = ACTIVE_BRANDS.get(player.getUuid());
		PacketByteBuf buf = PacketByteBufs.create();
		if (playerBrands == null || playerBrands.isEmpty()) {
			buf.writeInt(0);
		} else {
			List<Map.Entry<UUID, String>> entries = new ArrayList<>();
			for (Map.Entry<UUID, BrandState> entry : playerBrands.entrySet()) {
				String color = getColorFromState(entry.getValue());
				if (color != null) entries.add(Map.entry(entry.getKey(), color));
			}
			buf.writeInt(entries.size());
			for (Map.Entry<UUID, String> entry : entries) {
				buf.writeUuid(entry.getKey());
				buf.writeString(entry.getValue());
			}
		}
		ServerPlayNetworking.send(player, PACKET_BRAND_SYNC, buf);
		DIRTY_PLAYERS.remove(player.getUuid());
	}

	// ==================== 网络同步方法 ====================

	/**
	 * 标记玩家的烙印数据需要同步到客户端
	 */
	private static void markDirty(UUID playerUuid) {
		DIRTY_PLAYERS.add(playerUuid);
	}

	/**
	 * 如果玩家的烙印数据已变化，同步到其客户端
	 * 在 tick 结束时调用，避免每次变化都发包
	 */
	private static void syncIfDirty(ServerPlayerEntity player) {
		if (!DIRTY_PLAYERS.remove(player.getUuid())) return;
		if (!ServerPlayNetworking.canSend(player, PACKET_BRAND_SYNC)) return;

		Map<UUID, BrandState> playerBrands = ACTIVE_BRANDS.get(player.getUuid());
		PacketByteBuf buf = PacketByteBufs.create();

		if (playerBrands == null || playerBrands.isEmpty()) {
			buf.writeInt(0);
		} else {
			// 收集有效颜色条目
			List<Map.Entry<UUID, String>> entries = new ArrayList<>();
			for (Map.Entry<UUID, BrandState> entry : playerBrands.entrySet()) {
				String color = getColorFromState(entry.getValue());
				if (color != null) {
					entries.add(Map.entry(entry.getKey(), color));
				}
			}
			buf.writeInt(entries.size());
			for (Map.Entry<UUID, String> entry : entries) {
				buf.writeUuid(entry.getKey());
				buf.writeString(entry.getValue());
			}
		}

		ServerPlayNetworking.send(player, PACKET_BRAND_SYNC, buf);
	}

	/**
	 * 从 BrandState 获取颜色字符串
	 */
	private static String getColorFromState(BrandState state) {
		if (state == null) return null;
		if (state.greenState) return "green";
		return switch (state.stacks) {
			case 1 -> "yellow";
			case 2 -> "orange";
			case 3 -> "red";
			default -> null;
		};
	}

	/**
	 * 同步烙印状态到客户端 - 通过状态效果实现
	 * 拆分为3个独立效果以支持不同层数显示不同图标：
	 * erosion_brand_marker_1: 1层(黄色), erosion_brand_marker_2: 2层(橙色), erosion_brand_marker_3: 3层(红色)
	 * 绿色冷却状态不显示图标。
	 */
	/** 同步标记到目标（owner 作为效果 source，供食梦魔「入梦」debuff/高光拦截归因）。 */
	private static void updateTargetMarker(LivingEntity target, BrandState state, long currentTick,
	                                       ServerPlayerEntity owner) {
		if (state == null || (state.stacks <= 0 && !state.greenState)) {
			removeAllBrandMarkers(target);
			return;
		}
		int duration;
		if (state.greenState) {
			// 绿色冷却状态：不显示图标，移除所有标记
			removeAllBrandMarkers(target);
			return;
		} else {
			duration = (int) (state.expiryTick - currentTick);
		}
		if (duration <= 0) {
			removeAllBrandMarkers(target);
			return;
		}
		// 先移除所有旧标记，再施加当前层数对应的标记
		removeAllBrandMarkers(target);
		StatusEffect markerEffect = switch (state.stacks) {
			case 1 -> SscAddon.EROSION_BRAND_MARKER_1;
			case 2 -> SscAddon.EROSION_BRAND_MARKER_2;
			case 3 -> SscAddon.EROSION_BRAND_MARKER_3;
			default -> null;
		};
		if (markerEffect != null) {
			// ambient=false, showParticles=false, showIcon=true（显示对应层数图标）
			target.addStatusEffect(new StatusEffectInstance(
					markerEffect, duration, 0, false, false, true
			), owner);
		}
	}

	/**
	 * 移除目标上的所有烙印标记效果
	 */
	private static void removeAllBrandMarkers(LivingEntity target) {
		target.removeStatusEffect(SscAddon.EROSION_BRAND_MARKER_1);
		target.removeStatusEffect(SscAddon.EROSION_BRAND_MARKER_2);
		target.removeStatusEffect(SscAddon.EROSION_BRAND_MARKER_3);
	}

	/**
	 * 在世界中查找目标实体
	 */
	private static LivingEntity findEntity(ServerWorld world, UUID uuid) {
		var entity = world.getEntity(uuid);
		return entity instanceof LivingEntity living ? living : null;
	}

	// ==================== 内部数据类 ====================
	private static class BrandState {
		int stacks = 0;
		boolean greenState = false;
		long lastStackTick = -100; // 上次叠层时间
		long expiryTick = 0; // 烙印过期时间
		long greenExpiryTick = 0; // 绿色状态过期时间（视觉标记，10秒）
		long stackCooldownExpiryTick = 0; // 叠层冷却过期时间（5秒）
	}
}
