package net.jackcooper.shapeShifterCurseAddon.ability;

import net.jackcooper.shapeShifterCurseAddon.ability.PrismPath.Bend;
import net.jackcooper.shapeShifterCurseAddon.ability.PrismPath.Segment;
import net.jackcooper.shapeShifterCurseAddon.skill.FormSkillLoadout;
import net.jackcooper.shapeShifterCurseAddon.sound.AddonSoundRange;
import net.minecraft.entity.Entity;
import net.minecraft.entity.damage.DamageTypes;
import org.jetbrains.annotations.Nullable;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.attribute.EntityAttributeModifier;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.predicate.entity.EntityPredicates;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.jackcooper.shapeShifterCurseAddon.SscAddon;
import net.jackcooper.shapeShifterCurseAddon.balance.BalanceReader;
import net.jackcooper.shapeShifterCurseAddon.compat.FluorescentAxolotlPerks;
import net.jackcooper.shapeShifterCurseAddon.entity.LaserBeamEntity;
import net.jackcooper.shapeShifterCurseAddon.util.FormIdentifiers;
import net.jackcooper.shapeShifterCurseAddon.util.FormUtils;
import net.jackcooper.shapeShifterCurseAddon.util.PowerUtils;
import net.jackcooper.shapeShifterCurseAddon.util.TrinketUtils;
import net.jackcooper.shapeShifterCurseAddon.util.WhitelistUtils;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.jackcooper.shapeShifterCurseAddon.cooldown.SkillCooldowns;
import net.jackcooper.shapeShifterCurseAddon.spell.DomainManager;
import net.minecraft.util.Identifier;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.world.RaycastContext;

/**
 * 荧光幼灵主要技能「法阵激光」管理器。
 *
 * <p><b>普通</b>（未装备海晶荧光坠）：按 sp_primary → 生成 {@link LaserBeamEntity}（原蓄力/释放/消退单发，全程定身）。
 *
 * <p><b>海晶荧光坠增强</b>：按 sp_primary 展开斜后方三法阵进入 combo；之后窗口内每按一次从一个法阵朝准星发射一道
 * 缩型激光（8t、每发对每个目标只结算一次物理伤害），消耗 1 法阵 + 累加 6s CD + 重置 5s 窗口；
 * 3 法阵用尽或 5s 未再发射则结束，按累积 CD 起算。整段移速 -50%（视角不受限）。
 */
public final class FluorescentLaserManager {

	// ===== 普通单发 =====
	private static final Map<UUID, LaserBeamEntity> ACTIVE = new ConcurrentHashMap<>();

	// ===== 增强 combo 常量 =====
	private static final int ARRAY_COUNT = 3;              // 三法阵
	private static final int WINDOW_TICKS = 100;           // 5 秒发射窗口
	private static final int SHOT_TICKS = 8;               // 每道激光 8t
	private static final Identifier SHOT_HUD =
			new Identifier("ssc_addon", "form_axolotl_fluorescent_shot_cd");
	private static final int SHOT_DAMAGE_INTERVAL = 2;     // 每 2t 判定一次（共 4 次）
	private static final float SHOT_DAMAGE = 15.0f;        // 佩坠三连发的每发基础物理伤害
	private static final float ALING_SHOT_DAMAGE = 20.0f;
	/** 技能 ID（= 荷光幼灵/阿漪挂载的激光 power）；增强版每发累加 extra_cooldowns.per_shot。 */
	public static final String SKILL_ID = "ssc_addon:form_axolotl_fluorescent_laser";
	private static final double SPEED_PENALTY = -0.5;      // 整段移速 -50%
	// 缩型激光几何（原 32/2.5 的 30%）
	private static final double ENH_BEAM_LENGTH = 24.0;        // 攻击距离最大 24 格（与渲染光柱一致）
	private static final double ENH_BEAM_RADIUS = 0.75;        // 判定半径（与渲染光柱一致）
	private static final double AIM_CONE_DEG = 10.0;           // 微自瞄：准星 10 度锥内锁定最近非白名单生物
	// 三法阵相对玩家的偏移（斜后方 左/右/上，与渲染器一致）
	private static final double ARRAY_BACK = 1.6;
	private static final double ARRAY_SIDE = 1.3;
	private static final double ARRAY_UP = 1.7;

	// 阶段 5：运行时快照读取（abilities.fluorescent_laser；快照未初始化回退默认常量；
	// 几何摆位 ARRAY_COUNT/ARRAY_BACK/SIDE/UP 不迁移）
	private static final BalanceReader BAL = new BalanceReader("abilities.fluorescent_laser");

	/** HUD 门槛同源：单发读条 tick（balance 可调；HUD 展示用）。 */
	public static int shotTicksForHud() { return BAL.i("shot_ticks", SHOT_TICKS); }

	private static final UUID LASER_SPEED_UUID = UUID.fromString("b7e1c2d3-4f50-6172-8394-a5b6c7d8e9f0");

	private static final class ComboSession {
        ServerPlayerEntity owner;
        long castId = -1;
        int perShotCooldown;
		boolean active = false;
		boolean isAling = false;        // 阿澪：射程与判定半径 ×1.2
		boolean efficient;
		int arraysLeft = ARRAY_COUNT;
		int windowTicks = 0;
		int accumulatedCd = 0;
		int shotTicks = 0;
		LaserBeamEntity laser = null;   // 持久待机法阵实体
		Vec3d fireLock = null;          // 发射瞬间定格的世界锁定点（激光落点固定，不随法阵移动改变）
		int firingIdx = 0;              // 当前发射的法阵索引（0左/1右/2上）
		final Set<UUID> damagedThisShot = new HashSet<>();
	}

	private static final Map<UUID, ComboSession> COMBOS = new ConcurrentHashMap<>();

	private FluorescentLaserManager() {
	}

	/** 客户端「按下主要技能键」时调用。 */
	public static boolean usingLaser(ServerPlayerEntity player) {
		var beam = ACTIVE.get(player.getUuid());
		var combo = COMBOS.get(player.getUuid());
		return beam != null && beam.isAlive() && beam.getPhaseId() < 2
				|| combo != null && combo.active && combo.shotTicks > 0;
	}

	public static void onKeyPress(ServerPlayerEntity player) {
		if (!FormUtils.isAxolotlFluorescent(player)
				|| FormSkillLoadout.slotOf(player, FormIdentifiers.AXOLOTL_FLUORESCENT, 0) < 0) return;
		// Keep the active cast's variant. Changing equipment cannot start a second variant over it.
		LaserBeamEntity activeBeam = ACTIVE.get(player.getUuid());
		if (activeBeam != null && activeBeam.isAlive()) {
			activeBeam.cancelCharge(player);
			return;
		}
		ComboSession activeCombo = COMBOS.get(player.getUuid());
		if (activeCombo != null && activeCombo.active) {
			if (activeCombo.isAling != FormUtils.isForm(player, FormIdentifiers.AXOLOTL_ALING)
					|| !(activeCombo.isAling || TrinketUtils.isWearing(player, SscAddon.SEA_CRYSTAL_PENDANT))) {
				endCombo(player, activeCombo);
				return;
			}
			onKeyPressEnhanced(player);
			return;
		}
		// 阿澪天生使用三连发（无需饰品）；荧光幼灵需装备海晶荧光坠才进三连发
		boolean useEnhanced = FormUtils.isForm(player, FormIdentifiers.AXOLOTL_ALING)
				|| TrinketUtils.isWearing(player, SscAddon.SEA_CRYSTAL_PENDANT);
		if (useEnhanced) {
			onKeyPressEnhanced(player);
			return;
		}
		// 普通单发
		if (!SkillCooldowns.ready(player, SKILL_ID)) return;
		if (!(player.getWorld() instanceof ServerWorld sw)) return;
		if (!SkillCooldowns.begin(player, SKILL_ID)) return;
        LaserBeamEntity laser = new LaserBeamEntity(sw, player);
        laser.bindCast(SkillCooldowns.currentCastId(player, SKILL_ID));
		sw.spawnEntity(laser);
		ACTIVE.put(player.getUuid(), laser);
	}

	// ==================== 增强 combo ====================
	private static void onKeyPressEnhanced(ServerPlayerEntity player) {
		ComboSession s = COMBOS.computeIfAbsent(player.getUuid(), k -> new ComboSession());
		if (!(player.getWorld() instanceof ServerWorld sw)) return;
		if (!s.active) {
			// 首次：CD 中不可用
            var spec = SkillCooldowns.spec(player, SKILL_ID);
            if (spec == null || !SkillCooldowns.begin(player, SKILL_ID)) return;
            s.owner = player;
            s.castId = SkillCooldowns.currentCastId(player, SKILL_ID);
            s.perShotCooldown = spec.extra("per_shot");
            SkillCooldowns.retune(player, SKILL_ID, s.castId, 0);
            SkillCooldowns.released(player, SKILL_ID, s.castId);
			s.active = true;
			s.isAling = FormUtils.isForm(player, FormIdentifiers.AXOLOTL_ALING);
			// Once this is a three-shot session, the Perk bonus has no equipment requirement.
			s.efficient = FluorescentAxolotlPerks.hasWaterMagicEfficiency(player);
			s.arraysLeft = ARRAY_COUNT;
			s.windowTicks = BAL.i("window_ticks", WINDOW_TICKS);
			s.accumulatedCd = 0;
			s.shotTicks = 0;
			applyLaserSpeed(player, true);
			// spawn 持久待机法阵实体（前方旋转法阵，跟随玩家，combo 结束 discard）
			LaserBeamEntity e = new LaserBeamEntity(sw, player, true);
			e.setArraysLeft(ARRAY_COUNT);
			sw.spawnEntity(e);
			s.laser = e;
			AddonSoundRange.play(sw, null, player.getX(), player.getY(), player.getZ(),
					SoundEvents.BLOCK_CONDUIT_ACTIVATE, SoundCategory.PLAYERS, 1.0f, 1.3f);
			AddonSoundRange.play(sw, null, player.getX(), player.getY(), player.getZ(),
					SoundEvents.BLOCK_BEACON_ACTIVATE, SoundCategory.PLAYERS, 0.6f, 1.6f);
		} else if (s.arraysLeft > 0 && s.shotTicks <= 0) {
			// 窗口内再按：发射一道
			fireShot(player, s, sw);
		}
	}

	private static void fireShot(ServerPlayerEntity player, ComboSession s, ServerWorld sw) {
		int idx = ARRAY_COUNT - s.arraysLeft;       // 0=左 1=右 2=上
		double enhBeamLen = BAL.d("enh_beam_length", ENH_BEAM_LENGTH);
		double beamLen = s.isAling ? enhBeamLen * 1.2 : enhBeamLen;   // 阿澪射程 ×1.2
		// 发射瞬间准星落点（方块 / 微自瞄生物）= 定格世界锁定点；激光落点固定于此，法阵随玩家移动时激光始终指向它（追踪锁定）
		Vec3d fireLock = resolveHitPoint(player, sw, beamLen);
		s.fireLock = fireLock;
		s.firingIdx = idx;
		s.shotTicks = BAL.i("shot_ticks", SHOT_TICKS);
		PowerUtils.setResourceValueAndSync(player, SHOT_HUD, s.shotTicks);
		s.damagedThisShot.clear();
		s.arraysLeft--;
        s.accumulatedCd += s.perShotCooldown;
        SkillCooldowns.retune(player, SKILL_ID, s.castId, s.accumulatedCd);
		s.windowTicks = BAL.i("window_ticks", WINDOW_TICKS);               // 重置窗口
		// 持久待机法阵实体进入发射态（存固定锁定点），并同步剩余法阵数
		if (s.laser != null && s.laser.isAlive()) {
			s.laser.startFiring(idx, fireLock);
			s.laser.setBend(comboBend(player, s, arrayPos(player, idx)));
			s.laser.setArraysLeft(s.arraysLeft);
		}
		Vec3d origin = arrayPos(player, idx);
		AddonSoundRange.play(sw, null, origin.x, origin.y, origin.z,
				SoundEvents.ENTITY_WARDEN_SONIC_BOOM, SoundCategory.PLAYERS, 0.8f, 1.5f);
		AddonSoundRange.play(sw, null, origin.x, origin.y, origin.z,
				SoundEvents.BLOCK_CONDUIT_ACTIVATE, SoundCategory.PLAYERS, 0.8f, 1.2f);
	}

	/** 三法阵位置：玩家斜后方 左(0)/右(1)/上(2)。 */
	private static Vec3d arrayPos(ServerPlayerEntity player, int idx) {
		Vec3d eye = new Vec3d(player.getX(), player.getEyeY(), player.getZ());
		Vec3d look = player.getRotationVec(1.0f).normalize();
		Vec3d right = look.crossProduct(new Vec3d(0, 1, 0));
		if (right.lengthSquared() < 1.0e-6) right = new Vec3d(1, 0, 0);
		right = right.normalize();
		Vec3d base = eye.subtract(look.multiply(ARRAY_BACK));
		return switch (idx) {
			case 0 -> base.add(right.multiply(-ARRAY_SIDE));
			case 1 -> base.add(right.multiply(ARRAY_SIDE));
			default -> base.add(0, ARRAY_UP, 0);
		};
	}

	/** 落点解析：准星射线命中方块点；若准星 10 度锥内有非白名单生物则优先取最近生物（微自瞄）。 */
	private static Vec3d resolveHitPoint(ServerPlayerEntity player, ServerWorld sw, double maxDist) {
		Vec3d eye = player.getEyePos();
		Vec3d aim = player.getRotationVec(1.0f).normalize();
		var lens = PrismSkills.lens(player);
		if (lens != null && PrismPath.aligned(eye, aim, maxDist, lens.center())) return lens.center();
		Vec3d end = eye.add(aim.multiply(maxDist));
		BlockHitResult bh = sw.raycast(new RaycastContext(
				eye, end, RaycastContext.ShapeType.COLLIDER,
				RaycastContext.FluidHandling.NONE, player));
		Vec3d blockPoint = (bh.getType() != HitResult.Type.MISS) ? bh.getPos() : end;
		double reach = eye.distanceTo(blockPoint);
		LivingEntity target = findAimTarget(player, sw, eye, aim, reach);
		if (target != null) {
			return target.getPos().add(0, target.getHeight() * 0.5, 0);
		}
		return blockPoint;
	}

	/** 微自瞄：准星 AIM_CONE_DEG 锥内、maxDist 内、最近的非白名单存活生物。 */
	private static LivingEntity findAimTarget(ServerPlayerEntity player, ServerWorld sw, Vec3d eye, Vec3d aim, double maxDist) {
		if (maxDist < 0.5) return null;
		double aimConeDeg = BAL.d("aim_cone_deg", AIM_CONE_DEG);
		double cosCone = Math.cos(Math.toRadians(aimConeDeg));
		Vec3d end = eye.add(aim.multiply(maxDist));
		double expand = maxDist * Math.tan(Math.toRadians(aimConeDeg)) + 1.0;
		Box search = new Box(eye, end).expand(expand);
		LivingEntity best = null;
		double bestDist = Double.MAX_VALUE;
		for (Entity e : sw.getOtherEntities(player, search, EntityPredicates.EXCEPT_SPECTATOR)) {
			if (!(e instanceof LivingEntity le) || !le.isAlive()) continue;
			if (WhitelistUtils.isProtected(player, le)) continue;
			if (DomainManager.blocksTargeting(player, le)) continue;
			Vec3d center = le.getPos().add(0, le.getHeight() * 0.5, 0);
			Vec3d toE = center.subtract(eye);
			double dist = toE.length();
			if (dist > maxDist || dist < 1.0e-4) continue;
			if (aim.dotProduct(toE.multiply(1.0 / dist)) < cosCone) continue;
			if (dist < bestDist) { bestDist = dist; best = le; }
		}
		return best;
	}

	/** 每服务端 tick 对每个在线玩家调用（推进增强 combo）。 */
	public static void tick(ServerPlayerEntity player) {
		ComboSession s = COMBOS.get(player.getUuid());
		if (s == null || !s.active) {
			// 兜底清理降频到每秒一次：endCombo 已统一清零 SHOT_HUD，此查询仅防异常残留；
			// 原实现对全员每 tick 做 Apoli 资源查询（遍历 power 列表），非荧光幼灵玩家 100% 浪费
			if (player.age % 20 == 0 && PowerUtils.getResourceValue(player, SHOT_HUD) > 0) {
				PowerUtils.setResourceValueAndSync(player, SHOT_HUD, 0);
			}
			return;
		}
		// 被 SP 悦灵净化打断：立即结束 combo（与死亡/卸饰品同路径，含失活音效 + CD 结算）
		if (player.hasStatusEffect(SscAddon.PURIFIED)) {
			endCombo(player, s);
			return;
		}
		if (player.isDead() || !FormUtils.isAxolotlFluorescent(player)
				|| s.isAling != FormUtils.isForm(player, FormIdentifiers.AXOLOTL_ALING)
				|| !(s.isAling || TrinketUtils.isWearing(player, SscAddon.SEA_CRYSTAL_PENDANT))
				|| !(player.getWorld() instanceof ServerWorld sw)) {
			endCombo(player, s);
			return;
		}
		// 实时锁定点（准星落点）同步给渲染器，剩余待发射法阵据此预瞑转向
		if (s.laser != null && s.laser.isAlive()) {
			double enhLen = BAL.d("enh_beam_length", ENH_BEAM_LENGTH);
			double preLen = s.isAling ? enhLen * 1.2 : enhLen;
			s.laser.setLockPoint(resolveHitPoint(player, sw, preLen));
		}
		// 活跃发射推进（8t，其间每 2t 判定，每目标只 1 次）
		if (s.shotTicks > 0) {
			int shotTicks = BAL.i("shot_ticks", SHOT_TICKS);
			int elapsed = shotTicks - s.shotTicks;   // 0..7
			Vec3d origin = arrayPos(player, s.firingIdx);
			Bend bend = comboBend(player, s, origin);
			if (s.laser != null) s.laser.setBend(bend);
			if (elapsed % BAL.i("shot_damage_interval", SHOT_DAMAGE_INTERVAL) == 0) {
				double radius = BAL.d("enh_beam_radius", ENH_BEAM_RADIUS) * (s.isAling ? 1.2 : 1);
				damagePath(player, origin, s.fireLock, bend, radius,
						damagePerShot(s.isAling, s.efficient), s.damagedThisShot);
			}
			s.shotTicks--;
			// 每 tick 恰好 -1 的短倒计时：走批量预测通道（2026-09-24）
			PowerUtils.countDownAndSync(player, SHOT_HUD, s.shotTicks);
		}
		// 窗口计时（仅在没有活跃发射时倒数）
		if (s.shotTicks <= 0) {
			s.windowTicks--;
		}
		// 结束：法阵用尽 或 窗口超时（且当前发射已完）
		if (s.shotTicks <= 0 && (s.arraysLeft <= 0 || s.windowTicks <= 0)) {
			endCombo(player, s);
		}
	}

	/** Both variants retain the server's shot_damage scaling; the efficiency perk applies last. */
	static float damagePerShot(boolean aling, boolean efficient) {
		double base = BAL.d("shot_damage", SHOT_DAMAGE);
		if (aling) base = base * ALING_SHOT_DAMAGE / SHOT_DAMAGE;
		return FluorescentAxolotlPerks.enhancedLaserDamage((float)base, efficient);
	}

	private static @Nullable Bend comboBend(ServerPlayerEntity player, ComboSession s, Vec3d origin) {
		var lens = PrismSkills.lens(player);
		if (lens == null) return null;
		Vec3d incident = s.fireLock.subtract(origin);
		double budget = BAL.d("enh_beam_length", ENH_BEAM_LENGTH) * (s.isAling ? 1.2 : 1);
		return PrismPath.laser(lens, origin, incident.normalize(), incident.length(), budget);
	}

	/** 三连发按单发去重，普通激光按每次脉冲去重。先算主光，交叉位置不会只得到分支伤害。 */
	public static void damagePath(ServerPlayerEntity owner, Vec3d origin, Vec3d end, @Nullable Bend bend,
	                              double radius, float damage, @Nullable Set<UUID> shot) {
		boolean enhanced = shot != null;
		Set<UUID> touched = enhanced ? shot : bend == null ? null : new HashSet<>();
		List<Segment> path = bend == null ? List.of(new Segment(origin, end, 0, false)) : bend.segments(origin);
		for (Segment ray : path) {
			Vec3d diff = ray.end().subtract(ray.start());
			double lengthSquared = diff.lengthSquared();
			if (lengthSquared < 1.0e-8) continue;
			Box box = new Box(ray.start(), ray.end()).expand(radius);
			for (LivingEntity target : owner.getServerWorld().getEntitiesByClass(LivingEntity.class, box,
					e -> e != owner && e.isAlive() && !e.isSpectator())) {
				if (touched != null && touched.contains(target.getUuid()) || WhitelistUtils.isProtected(owner, target)) continue;
				Vec3d center = target.getPos().add(0, target.getHeight() * .5, 0);
				double proj = center.subtract(ray.start()).dotProduct(diff);
				if (proj < 0 || proj > lengthSquared) continue;
				if (center.squaredDistanceTo(ray.start().add(diff.multiply(proj / lengthSquared))) > radius*radius) continue;
				if (touched != null) touched.add(target.getUuid());
				var source = enhanced ? target.getDamageSources().playerAttack(owner)
						: target.getDamageSources().create(DamageTypes.MAGIC, owner, owner);
				// 普通光柱对敌方生物先按 40 × 0.8 计算，再走形态通用 PvE 倍率。三连射独立结算。
				float base = enhanced ? damage : NpcCombatEnhancements.scale(owner, target, damage, "fluorescent_beam_mul", .8);
				if (target.damage(source, ray.branch() ? base*.5f : base)) {
					FluorescentAxolotlPerks.onLaserHit(owner);
					if (enhanced) target.timeUntilRegen = 10;
				}
			}
		}
	}

	public static void interruptControl(ServerPlayerEntity player) {
		LaserBeamEntity beam = ACTIVE.remove(player.getUuid());
		if (beam != null && beam.isAlive()) beam.interruptControl(player);
		ComboSession combo = COMBOS.get(player.getUuid());
		if (combo != null && combo.active) endCombo(player, combo);
	}

	private static void endCombo(ServerPlayerEntity player, ComboSession s) {
        if (!s.active) return;
        s.active = false;
        COMBOS.remove(player.getUuid(), s);
		PowerUtils.setResourceValueAndSync(player, SHOT_HUD, 0);
		applyLaserSpeed(player, false);
        SkillCooldowns.ended(player, SKILL_ID, s.castId);
		// 结束音效：三发射尽 / 窗口超时失效 / 被 SP 悦灵净化打断 等所有结束路径统一播放
		// （信标失活，与开场 BLOCK_BEACON_ACTIVATE 呼应；全员可闻）
		if (player.getWorld() instanceof ServerWorld sw) {
			AddonSoundRange.play(sw, null, player.getX(), player.getY(), player.getZ(),
					SoundEvents.BLOCK_BEACON_DEACTIVATE, SoundCategory.PLAYERS, 1.0f, 1.6f);
		}
		if (s.laser != null) { s.laser.discard(); s.laser = null; }
		s.shotTicks = 0;
		s.arraysLeft = 0;
	}

	/** 整段技能期移动速度 -50%（固定 UUID，apply/remove 幂等）。 */
	private static void applyLaserSpeed(ServerPlayerEntity player, boolean apply) {
		var attr = player.getAttributeInstance(EntityAttributes.GENERIC_MOVEMENT_SPEED);
		if (attr == null) return;
		attr.removeModifier(LASER_SPEED_UUID);
		if (apply) {
			attr.addTemporaryModifier(new EntityAttributeModifier(
					LASER_SPEED_UUID, "Enhanced Laser Slow", BAL.d("speed_penalty", SPEED_PENALTY),
					EntityAttributeModifier.Operation.MULTIPLY_TOTAL));
		}
	}

    public static void onPlayerDisconnect(ServerPlayerEntity player) {
        interruptControl(player);
        COMBOS.remove(player.getUuid());
    }

    public static void onBeamRemoved(LaserBeamEntity beam, ServerPlayerEntity owner) {
        if (owner == null) return;
        ACTIVE.remove(owner.getUuid(), beam);
        ComboSession session = COMBOS.get(owner.getUuid());
        if (session != null && session.laser == beam && session.active) endCombo(owner, session);
    }

    public static void clearAll() {
        for (ComboSession session : List.copyOf(COMBOS.values())) {
            if (session.owner != null && session.active) endCombo(session.owner, session);
        }
        for (LaserBeamEntity beam : List.copyOf(ACTIVE.values())) beam.discard();
        ACTIVE.clear();
        COMBOS.clear();
    }
}
