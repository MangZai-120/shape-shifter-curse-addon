package net.jackcooper.shapeShifterCurseAddon.ability;

import net.jackcooper.shapeShifterCurseAddon.skill.FormSkillLoadout;
import net.jackcooper.shapeShifterCurseAddon.sound.AddonSoundRange;
import net.jackcooper.shapeShifterCurseAddon.entity.SpiderSwingBullet;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.attribute.EntityAttributeInstance;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.registry.RegistryKey;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.onixary.shapeShifterCurseFabric.mana.ManaComponent;
import net.onixary.shapeShifterCurseFabric.mana.RegManaComponent;
import net.jackcooper.shapeShifterCurseAddon.balance.BalanceReader;
import net.jackcooper.shapeShifterCurseAddon.network.SscAddonNetworking;
import net.jackcooper.shapeShifterCurseAddon.util.FormIdentifiers;
import net.jackcooper.shapeShifterCurseAddon.util.FormUtils;
import net.jackcooper.shapeShifterCurseAddon.util.WhitelistUtils;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.jackcooper.shapeShifterCurseAddon.cooldown.SkillCooldowns;
import net.jackcooper.shapeShifterCurseAddon.entity.RegAddonEntities;
import net.jackcooper.shapeShifterCurseAddon.network.DecorationParticles;
import net.jackcooper.shapeShifterCurseAddon.util.AbilityUseGuard;
import net.minecraft.particle.ParticleTypes;

/**
 * 月织蛛「蛛丝荡漾」次技能（sp_secondary）—— <b>服务端权威层</b>。
 *
 * <p>物理放客户端（{@code SwingPhysicsMixin}），本类只做：发射蛛丝飞弹、mana 权威、断丝检测、
 * TETHER 拖拽目标生物、状态广播。发射改为投射物 {@link SpiderSwingBullet}（抛物线飞行，命中方块→
 * 摆荡 / 命中生物→拖拽 tether / miss→落地消失）。
 */
public final class SpiderMoonWeaverSwingManager {

	// ==== 发射 / 飞行（已登记：bullet_speed / mana_per_block / tether_hit_mana_cost；运行时从 balance 快照读取 abilities.moon_weaver_swing） ====
	private static final float BULLET_SPEED = 1.7f; // 默认；运行时从 balance 快照读取
	public static final double MANA_PER_BLOCK = 2.0; // 默认；运行时从 balance 快照读取
	public static final double TETHER_HIT_MANA_COST = 8.0; // 默认；运行时从 balance 快照读取（勾中生物瞬间额外扣的 mana，不足扣到 0）

	// ==== 绳长 / 断丝（以下 6 参被 client 包 SwingPhysicsMixin / SpiderSwingBullet 引用做预测镜像，常量保留不迁移） ====
	public static final double MAX_ROPE_REACH = 32.0;
	public static final double TETHER_MAX_LEN = 16.0; // 默认；运行时从 balance 快照读取。tether 拴生物硬上限（绝不超，吸收远离 + 大力牵引）
	public static final double TETHER_SOFT_BUFFER = 4.0; // 软拉缓冲：距硬上限 4 格（=12 格）起线性牵引，到 16 大力硬限
	public static final double TETHER_PULL_GAIN = 0.2; // 12~16 线性牵引系数（每格 over 增加的牵引速度）
	public static final double TETHER_HARD_GAIN = 0.8; // 超 16 每格额外大力牵引系数（强拉回、防冲出）
	public static final double MIN_ROPE_LEN = 1.5;
	public static final double REEL_SPEED = 0.16;
	private static final double OBSCURE_BREAK_BLOCKS = 1.0;

	// 阶段 5：服务端权威快照读取（快照未初始化回退默认常量）
	private static final BalanceReader BAL = new BalanceReader("abilities.moon_weaver_swing");
	/** 统一冷却服务的稳定技能 ID（网络包触发型）。 */
	private static final String SKILL_ID = "ssc_addon:form_spider_moon_weaver_swing";

	/** 服务端断丝阈值：max_rope_reach 快照值 + 3 格余量（与常量版 BREAK_OVERSTRETCH = MAX_ROPE_REACH + 3.0 等价）。 */
	private static double breakOverstretch() {
		return BAL.d("max_rope_reach", MAX_ROPE_REACH) + 3.0;
	}

	public static double tetherReelSpeed() {
		return BAL.d("reel_speed", REEL_SPEED);
	}

	public static double tetherSoftBuffer() {
		return BAL.d("tether_soft_buffer", TETHER_SOFT_BUFFER);
	}

	public static double tetherPullGain() {
		return BAL.d("tether_pull_gain", TETHER_PULL_GAIN);
	}

	public static double tetherHardGain() {
		return BAL.d("tether_hard_gain", TETHER_HARD_GAIN);
	}

	// ==== 状态 ====
	public static final int STATE_IDLE = 0;
	public static final int STATE_SWINGING = 2;
	public static final int STATE_TETHER = 3; // 连接生物拖拽

	private static final class SwingState {
		final RegistryKey<World> dimension;
        long castId = -1;
		int state = STATE_IDLE;
		Vec3d anchor = Vec3d.ZERO;    // SWINGING 销点
		int tetherEntityId = -1;      // TETHER 目标实体 id
		double ropeLen = 0.0;
		boolean canExtend = true;
		int broadcastTick = 0;
		int lastReelTick;
		double lastPX = Double.NaN, lastPY = 0, lastPZ = 0; // 卡死检测：上 tick 玩家位置
		int stuckTicks = 0;          // 被拉但连续不动的 tick 数

		SwingState(ServerPlayerEntity player) {
			dimension = player.getWorld().getRegistryKey();
		}
	}

	private static final Map<UUID, SwingState> STATES = new ConcurrentHashMap<>();
	/** 蛛丝飞弹在飞的玩家 → 弹实体（防连发 + 支持飞行中再按键取消；命中/miss 时移除）。 */
	private static final Map<UUID, SpiderSwingBullet> BULLET_IN_FLIGHT = new ConcurrentHashMap<>();

	private SpiderMoonWeaverSwingManager() {}

	private static boolean isSpiderMoonWeaver(ServerPlayerEntity player) {
		return FormUtils.isForm(player, FormIdentifiers.SPIDER_MOON_WEAVER);
	}

	private static ManaComponent mana(ServerPlayerEntity player) {
		return RegManaComponent.MANA.get(player);
	}

	private static SwingState state(ServerPlayerEntity player) {
		return STATES.computeIfAbsent(player.getUuid(), k -> new SwingState(player));
	}

	private static void broadcastState(ServerPlayerEntity player, SwingState s) {
		SscAddonNetworking.syncSwingState(player, s.state != STATE_IDLE,
				s.anchor.x, s.anchor.y, s.anchor.z, s.ropeLen, s.state, s.canExtend, s.tetherEntityId);
	}

	/**
	 * 该玩家是否正拴住（TETHER）指定实体。用于足丝拴生物的伤害增减判定（双向通用）。
	 * 参数用 {@link Entity} 以免额外 import；player/target 任一为 null 或非 TETHER 均返回 false。
	 */
	public static boolean isTethering(Entity player, Entity target) {
		if (player == null || target == null || player.getWorld() != target.getWorld()) return false;
		SwingState s = STATES.get(player.getUuid());
		return s != null && s.state == STATE_TETHER && s.tetherEntityId == target.getId()
				&& s.dimension.equals(player.getWorld().getRegistryKey());
	}

	/**
	 * 反查正拴住（TETHER）指定实体的拴主玩家，无则返回 null。用于被拴目标受伤时找拴主（敌我判定/伤害分担）。
	 */
	public static ServerPlayerEntity getTetheringPlayer(Entity target) {
		if (target == null || target.getServer() == null) return null;
		for (Map.Entry<UUID, SwingState> e : STATES.entrySet()) {
			SwingState s = e.getValue();
			if (s.state == STATE_TETHER && s.tetherEntityId == target.getId()
					&& s.dimension.equals(target.getWorld().getRegistryKey())) {
				ServerPlayerEntity sp = target.getServer().getPlayerManager().getPlayer(e.getKey());
				if (sp != null && sp.getWorld() == target.getWorld()) return sp;
			}
		}
		return null;
	}

	private static Vec3d torso(ServerPlayerEntity player) {
		return player.getPos().add(0, 1.0, 0);
	}

	private static Vec3d entityCenter(LivingEntity e) {
		return e.getPos().add(0, e.getHeight() * 0.5, 0);
	}

	// ==== 次键：IDLE→发弹 / 否则→断丝 ====
	public static void onSecondaryPress(ServerPlayerEntity player) {
		if (!isSpiderMoonWeaver(player) || FormSkillLoadout.slotOf(player, FormIdentifiers.SPIDER_MOON_WEAVER, 1) < 0) return;
		SwingState s = state(player);
		if (!s.dimension.equals(player.getWorld().getRegistryKey())) {
			onWorldChange(player);
			return;
		}
		if (s.state == STATE_IDLE) {
			// 飞行中再按键 → 取消飞弹（→ remove → onBulletMiss → 5 秒 CD）
			SpiderSwingBullet flying = BULLET_IN_FLIGHT.get(player.getUuid());
			if (flying != null && flying.isAlive()) {
				flying.discard();
				return;
			}
			shootBullet(player);
		} else {
			breakWeb(player, s, true);
		}
	}

	/** 发射蛛丝飞弹（抛物线投射物，碰撞后回调进入摆荡 / tether）。 */
	private static void shootBullet(ServerPlayerEntity player) {
		if (!SkillCooldowns.ready(player, SKILL_ID)) return;
		if (BULLET_IN_FLIGHT.containsKey(player.getUuid())) return;
		if (mana(player).getMana() < 1.0) {
			player.sendMessage(Text.translatable("message.ssc_addon.spider_moon_weaver.swing.no_mana"), true);
			return;
		}
		// 发射即登记；CD 在断丝/miss 时才起算（cooldown_start = on_end）
		if (!SkillCooldowns.begin(player, SKILL_ID)) return;
		state(player).castId = SkillCooldowns.currentCastId(player, SKILL_ID);
        SpiderSwingBullet bullet = new SpiderSwingBullet(player);
		bullet.setVelocity(player, player.getPitch(), player.getYaw(), 0.0f,
				(float) BAL.d("bullet_speed", BULLET_SPEED), 0.0f);
		player.getWorld().spawnEntity(bullet);
		BULLET_IN_FLIGHT.put(player.getUuid(), bullet);
		ServerWorld sw = (ServerWorld) player.getWorld();
		AddonSoundRange.play(sw, null, player.getX(), player.getY(), player.getZ(),
				SoundEvents.ENTITY_SPIDER_AMBIENT, SoundCategory.PLAYERS, 0.6f, 1.3f);
	}

	// ==== 飞弹碰撞回调（由 SpiderSwingBullet 调用） ====

	/** 飞弹命中方块 → 钩住进入摆荡。 */
	public static void onBulletHitBlock(ServerPlayerEntity player, Vec3d anchor, SpiderSwingBullet bullet) {
        if (!BULLET_IN_FLIGHT.remove(player.getUuid(), bullet)) return;
		if (bullet.getWorld() != player.getWorld() || AbilityUseGuard.fullyControlled(player)) {
			settleBreak(player);
			return;
		}
		if (!isSpiderMoonWeaver(player)) return;
		SwingState s = state(player);
		s.state = STATE_SWINGING;
		s.anchor = anchor;
		s.tetherEntityId = -1;
		s.ropeLen = MathHelper.clamp(torso(player).distanceTo(anchor), MIN_ROPE_LEN, MAX_ROPE_REACH);
		s.canExtend = true;
		s.lastReelTick = player.getServer().getTicks();
		broadcastState(player, s);
	}

	/** 拴住目标的高光描边色：白名单友军→绿，敌人→蓝（仅施法者可见）。 */
	private static int tetherHighlightColor(ServerPlayerEntity player, LivingEntity target) {
		return WhitelistUtils.isProtected(player, target) ? 0x3AF03A : 0x3AA0FF;
	}

	/** 飞弹命中生物 → 连接进入 tether 拖拽。 */
	public static void onBulletHitEntity(ServerPlayerEntity player, LivingEntity target, SpiderSwingBullet bullet) {
        if (!BULLET_IN_FLIGHT.remove(player.getUuid(), bullet)) return;
		if (bullet.getWorld() != player.getWorld() || target.getWorld() != player.getWorld()
				|| target.getType().isIn(RegAddonEntities.PULL_IMMUNE)
				|| AbilityUseGuard.fullyControlled(player)) {
			settleBreak(player);
			return;
		}
		if (!isSpiderMoonWeaver(player)) return;
		SwingState s = state(player);
		s.state = STATE_TETHER;
		s.tetherEntityId = target.getId();
		s.anchor = Vec3d.ZERO;
		s.ropeLen = BAL.d("tether_max_len", TETHER_MAX_LEN); // 固定 16 格上限（不用拴住瞬间距离）：允许 0~16 自由，超 16 硬约束拉回、不可延长
		s.canExtend = true;
		s.lastReelTick = player.getServer().getTicks();
		mana(player).consumeMana(BAL.d("tether_hit_mana_cost", TETHER_HIT_MANA_COST)); // 勾中生物瞬间额外扣 8 点 mana（自动 clamp 到 0 不会负、自动同步客户端 mana 条）
		SscAddonNetworking.sendWebHighlight(player, target.getId(), 40, tetherHighlightColor(player, target)); // 仅施法者可见高光（友军绿/敌人蓝）
		broadcastState(player, s);
	}

	/** 飞弹 miss 落地消失 / 被移除 → 5 秒 CD（幂等：仅仍在飞未命中时生效；balance break_cooldown_ticks 可覆盖）。 */
	public static void onBulletMiss(ServerPlayerEntity player, SpiderSwingBullet bullet) {
        if (BULLET_IN_FLIGHT.remove(player.getUuid(), bullet)) {
			settleBreak(player);
		}
	}

	// ==== 断丝 ====
	private static void breakWeb(ServerPlayerEntity player, SwingState s, boolean giveCd) {
		boolean wasActive = s.state != STATE_IDLE;
		s.state = STATE_IDLE;
		s.anchor = Vec3d.ZERO;
		s.tetherEntityId = -1;
		s.ropeLen = 0.0;
		s.canExtend = true;
		s.stuckTicks = 0;
		s.lastPX = Double.NaN;
		if (wasActive) {
			ServerWorld sw = (ServerWorld) player.getWorld();
			AddonSoundRange.play(sw, null, player.getX(), player.getY(), player.getZ(),
					SoundEvents.BLOCK_WOOL_BREAK, SoundCategory.PLAYERS, 0.7f, 1.1f);
			if (giveCd) {
				settleBreak(player);
			} else {
				SkillCooldowns.cancelled(player, SKILL_ID, s.castId);
			}
		}
		broadcastState(player, s);
	}

	/** 断丝/miss：本次荡丝结束，按 power JSON cooldown 起算。 */
	private static void settleBreak(ServerPlayerEntity player) {
		SkillCooldowns.completed(player, SKILL_ID, state(player).castId);
	}

	// ==== 每服务端 tick ====
	public static void tick(ServerPlayerEntity player) {
		SwingState s = STATES.get(player.getUuid());
		if (s == null) return;
		if (!s.dimension.equals(player.getWorld().getRegistryKey())) {
			onWorldChange(player);
			return;
		}
		if (s.state == STATE_IDLE) return;
		if (player.isDead() || !isSpiderMoonWeaver(player)) {
			breakWeb(player, s, false);
			return;
		}
		if (s.state == STATE_SWINGING) {
			tickSwinging(player, s);
		} else if (s.state == STATE_TETHER) {
			tickTether(player, s);
		}
	}

	/** SWINGING：断丝检测 + 定期广播 + 销点粒子（物理在客户端）。 */
	private static void tickSwinging(ServerPlayerEntity player, SwingState s) {
		player.fallDistance = 0.0f; // 服务端清摔落距离防摆荡落地摔伤（不影响客户端 fallDistance 驱动的 FALL 动画）
		Vec3d torso = torso(player);
		double dist = torso.distanceTo(s.anchor);
		if (dist > breakOverstretch()) {
			breakWeb(player, s, true);
			return;
		}
		if (SpiderSilk.isObstructed(player.getWorld(), torso, s.anchor, OBSCURE_BREAK_BLOCKS)) {
			breakWeb(player, s, true);
			return;
		}
		if (++s.broadcastTick >= 3) {
			s.broadcastTick = 0;
			broadcastState(player, s);
			// 锚点丝云（owner 打标：仅本人避让）
			DecorationParticles.spawn((ServerWorld) player.getWorld(), player, ParticleTypes.CLOUD,
					s.anchor.x, s.anchor.y, s.anchor.z, 2, 0.12, 0.12, 0.12, 0.0);
		}
	}

	/** TETHER：拉目标生物向玩家（按抗性缩放，有阻力）+ 断丝检测 + 高光刷新 + 广播。 */
	private static void tickTether(ServerPlayerEntity player, SwingState s) {
		player.fallDistance = 0.0f; // 服务端清摔落距离防 tether 拖拽落地摔伤
		ServerWorld world = (ServerWorld) player.getWorld();
		Entity target = world.getEntityById(s.tetherEntityId);
		if (!(target instanceof LivingEntity living) || living.getWorld() != world || !living.isAlive()
				|| living.getType().isIn(RegAddonEntities.PULL_IMMUNE)) {
			breakWeb(player, s, true);
			return;
		}
		Vec3d pPos = torso(player);
		Vec3d tPos = entityCenter(living);
		double dist = pPos.distanceTo(tPos);
		if (dist > breakOverstretch()) {
			breakWeb(player, s, true);
			return;
		}
		if (SpiderSilk.isObstructed(player.getWorld(), pPos, tPos, OBSCURE_BREAK_BLOCKS)) {
			breakWeb(player, s, true);
			return;
		}
		double ropeLen = Math.max(s.ropeLen, MIN_ROPE_LEN); // 硬上限（初始 16）
		double softLen = Math.max(MIN_ROPE_LEN, ropeLen - tetherSoftBuffer()); // 软拉阈值（初始 12）
		// 牵引：12~16 线性加大（over×PULL_GAIN），超 16 吸收远离 + 额外大力牵引（强拉回、防冲出 16）；纯速度不改位置。
		if (dist > softLen) {
			double resist = knockbackResist(living);
			Vec3d dir = pPos.subtract(tPos).normalize(); // 目标 → 玩家
			Vec3d tv = living.getVelocity();
			double over = dist - softLen; // 12 格=0，16 格=4
			double pull = over * tetherPullGain(); // 12 起线性加大牵引
			double cap = 0.55;
			if (dist > ropeLen) {
				pull += (dist - ropeLen) * tetherHardGain(); // 超 16 额外大力（线性更陡，靠牵引力防过远、不硬吸收速度、不卡）
				cap = 0.9; // 放宽速度上限给大力
			}
			pull *= (1.0 - resist); // 按抗性：轻目标主要拉目标，重目标靠客户端把玩家拉过去
			if (pull > 0.001) {
				double toward = tv.dotProduct(dir);
				if (toward < pull) tv = tv.add(dir.multiply(pull - toward)); // 回拉向玩家
			}
			double sp = tv.length();
			if (sp > cap) tv = tv.multiply(cap / sp); // 速度上限防爆冲（超 16 放宽给大力）
			living.setVelocity(tv);
			living.velocityModified = true;
			living.velocityDirty = true;
		}
		// 高光刷新（仅施法者可见；友军绿/敌人蓝）——降频每 10t 刷一次：时长 20t，半程续期不闪断，
		// 省掉 tether 期每 tick 一个高光包的 ~20× 冗余（对齐 NightmareDreamManager 描边刷新惯例）
		if (world.getTime() % 10L == 0L) {
			SscAddonNetworking.sendWebHighlight(player, living.getId(), 20, tetherHighlightColor(player, living));
		}
		// 卡死保底：被拉（dist>绳长）但连续不动 → 2 秒后自动断丝解脱（防永久卡死）
		if (dist > ropeLen + 0.5) {
			if (!Double.isNaN(s.lastPX)) {
				double dx = pPos.x - s.lastPX, dy = pPos.y - s.lastPY, dz = pPos.z - s.lastPZ;
				if (dx * dx + dy * dy + dz * dz < 0.0016) { // 移动 < 0.04 格
					if (++s.stuckTicks > 20) {
						breakWeb(player, s, true);
						return;
					}
				} else {
					s.stuckTicks = 0;
				}
			}
			s.lastPX = pPos.x;
			s.lastPY = pPos.y;
			s.lastPZ = pPos.z;
		} else {
			s.stuckTicks = 0;
			s.lastPX = Double.NaN;
		}
		if (++s.broadcastTick >= 2) {
			s.broadcastTick = 0;
			broadcastState(player, s);
		}
	}

	private static double knockbackResist(LivingEntity living) {
		EntityAttributeInstance inst = living.getAttributeInstance(EntityAttributes.GENERIC_KNOCKBACK_RESISTANCE);
		return inst != null ? MathHelper.clamp(inst.getValue(), 0.0, 1.0) : 0.0;
	}

	/** 客户端预测长度仅是请求；服务端按经过的 tick、实际增长量和法力认可变化。 */
	public static void onReelSync(ServerPlayerEntity player, double clientRopeLen, int reel) {
		SwingState s = STATES.get(player.getUuid());
		if (s == null || !s.dimension.equals(player.getWorld().getRegistryKey())
				|| (s.state != STATE_SWINGING && s.state != STATE_TETHER)) return;
		if (player.isDead() || !isSpiderMoonWeaver(player)
				|| AbilityUseGuard.fullyControlled(player)) return;
		int now = player.getServer().getTicks(), elapsed = now - s.lastReelTick;
		s.lastReelTick = now; // Multiple packets in one tick cannot buy more movement time.
		boolean tether = s.state == STATE_TETHER;
		double maxLen = tether ? BAL.d("tether_max_len", TETHER_MAX_LEN) : MAX_ROPE_REACH;
		ManaComponent m = mana(player);
		var result = SwingReelAuthority.apply(s.ropeLen, clientRopeLen, reel, elapsed,
				MIN_ROPE_LEN, maxLen, tether, m.getMana(), BAL.d("mana_per_block", MANA_PER_BLOCK),
				!tether && player.isOnGround() ? torso(player).distanceTo(s.anchor) : Double.NaN);
		boolean changedPermission = s.canExtend != result.canExtend();
		s.ropeLen = result.length();
		s.canExtend = result.canExtend();
		if (result.cost() > 0) m.consumeMana(result.cost());
		if (changedPermission) broadcastState(player, s);
	}

	/** 旧世界的挂点与飞弹一并失效。先解除映射，避免飞弹 remove 再结算一次冷却。 */
	public static void onWorldChange(ServerPlayerEntity player) {
		UUID id = player.getUuid();
		SwingState s = STATES.remove(id);
		SpiderSwingBullet bullet = BULLET_IN_FLIGHT.remove(id);
		if (bullet != null) bullet.discard();
		if (s == null || (s.state == STATE_IDLE && bullet == null)) return;
		SkillCooldowns.completed(player, SKILL_ID, s.castId);
		SscAddonNetworking.syncSwingState(player, false, 0, 0, 0, 0, STATE_IDLE, true, -1);
	}

	public static void onDisconnect(ServerPlayerEntity player) {
        interruptControl(player);
        STATES.remove(player.getUuid());
        BULLET_IN_FLIGHT.remove(player.getUuid());
	}

	public static void interruptControl(ServerPlayerEntity player) {
		SwingState s = STATES.get(player.getUuid());
		if (s != null && s.state != STATE_IDLE) breakWeb(player, s, false);
	}
}
