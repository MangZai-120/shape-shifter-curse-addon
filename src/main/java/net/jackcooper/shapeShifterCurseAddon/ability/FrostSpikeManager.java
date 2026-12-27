package net.jackcooper.shapeShifterCurseAddon.ability;

import net.jackcooper.shapeShifterCurseAddon.sound.AddonSoundRange;
import net.jackcooper.shapeShifterCurseAddon.entity.FrostThornEntity;
import net.jackcooper.shapeShifterCurseAddon.entity.FrostArrayEntity;
import net.minecraft.entity.attribute.EntityAttributeInstance;
import net.minecraft.entity.attribute.EntityAttributeModifier;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.jackcooper.shapeShifterCurseAddon.SscAddon;
import net.jackcooper.shapeShifterCurseAddon.network.SscAddonNetworking;
import net.jackcooper.shapeShifterCurseAddon.network.SkillBarSync;
import net.jackcooper.shapeShifterCurseAddon.util.FormIdentifiers;
import net.jackcooper.shapeShifterCurseAddon.util.FormUtils;
import net.jackcooper.shapeShifterCurseAddon.balance.BalanceReader;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.entity.LivingEntity;
import net.minecraft.registry.RegistryKey;
import net.minecraft.text.Text;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.RaycastContext;
import net.minecraft.world.World;
import net.jackcooper.shapeShifterCurseAddon.ability.snowfox.SnowMemorySkills;
import net.jackcooper.shapeShifterCurseAddon.ability.snowfox.SnowRangedSkills;
import net.jackcooper.shapeShifterCurseAddon.cooldown.SkillCastManager;
import net.jackcooper.shapeShifterCurseAddon.skill.FormSkillLoadout;
import net.minecraft.util.math.Vec3d;

import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.Map;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import net.jackcooper.shapeShifterCurseAddon.cooldown.SkillCooldowns;
import net.jackcooper.shapeShifterCurseAddon.item.FrostSpineCollarItem;

/**
 * 寒棘狐的长按凝聚独立于配装。冰刺、凝棘和悬棘共用环绕槽，离身的冰锥不再护体或供能。
 * 猎印归施术者所有，发射时把当前猎物交给各自的冰锥。
 */
public final class FrostSpikeManager {

	// 以下常量均为默认值；运行时从 balance 快照读取（scope：abilities.frost_spike_manager）
	private static final int CHARGE_INTERVAL = 24; // 默认 1.2 秒凝聚一根
	private static final int MAX_THORNS = 5;       // 默认环绕冰锥上限
	private static final String SKILL_ID = "ssc_addon:form_snow_fox_frostspine_frost_spike";
	// ===== 凝棘（次技能）蓄力 =====
	private static final int SECONDARY_CONSUME_INTERVAL = 20;   // 默认每 1 秒消耗一个环绕冰锥强化
	private static final double SECONDARY_SLOW_AMOUNT = -0.90;  // 默认蓄力时移速降为 10%（MULTIPLY_TOTAL -0.9）
	private static final UUID SECONDARY_SLOW_UUID = UUID.fromString("f2a7c3d1-8b64-4e29-9a11-6c3d0f7e51ab");
	// 环绕几何统一在 FrostThornEntity.hoverTarget/hoverYaw（服务端权威设置；客户端每 tick 按本地玩家自算贴合，平滑不卡顿）

	private static final Map<UUID, State> STATES = new ConcurrentHashMap<>();

	// 阶段 5：服务端权威快照读取（快照未初始化回退默认常量）
	private static final BalanceReader BAL = new BalanceReader("abilities.frost_spike_manager");

	private static final String MARK_ID = "ssc_addon:" + FormSkillLoadout.HUNT_MARK;
	private static final String SUSPEND_ID = "ssc_addon:" + FormSkillLoadout.SUSPENDED_THORN;
	private static final BalanceReader MARK = new BalanceReader("abilities.frost_hunt_mark");
	private static final BalanceReader SUSPEND = new BalanceReader("abilities.suspended_thorn");
	private static final double MARK_RANGE = 32.0, PLACEMENT_RANGE = 6.0;
	private static final int MARK_TICKS = 120, SUSPEND_TICKS = 200;

	private record Suspension(FrostThornEntity thorn, long castId, long end) {}

	private static final class State {
		final RegistryKey<World> dimension;
		LivingEntity prey;
		long markEnd;
		Suspension suspension;
		boolean charging = false;
		int chargeTicks = 0;
		// 凝棘次技能蓄力态
		boolean secondaryCharging = false;
		int secondaryTicks = 0;
		int secondaryLevel = 0;
		FrostArrayEntity arrayEntity = null; // 蓄力法阵（视觉）
		final FrostThornEntity[] slots = new FrostThornEntity[BAL.i("max_thorns", MAX_THORNS)];

		State(ServerPlayerEntity player) {
			dimension = player.getWorld().getRegistryKey();
		}
	}

	private FrostSpikeManager() {}

	/** 新世界可能先触发 START_TRACKING，不能把尚未清掉的旧蓄力发给新观察者。 */
	private static State currentState(ServerPlayerEntity player) {
		State s = STATES.get(player.getUuid());
		return s != null && s.dimension.equals(player.getWorld().getRegistryKey()) ? s : null;
	}

	private static State getOrCreate(ServerPlayerEntity player) {
		State s = STATES.get(player.getUuid());
		if (s != null) {
			if (s.dimension.equals(player.getWorld().getRegistryKey())) return s;
			clear(player);
		}
		s = new State(player);
		STATES.put(player.getUuid(), s);
		return s;
	}

	private static boolean canUse(ServerPlayerEntity player) {
		return player.isAlive() && !player.isSpectator() && !player.hasStatusEffect(SscAddon.PURIFIED)
				&& player.currentScreenHandler == player.playerScreenHandler && isFrostspine(player);
	}

	private static boolean equipped(ServerPlayerEntity player, int index) {
		return canUse(player) && FormSkillLoadout.slotOf(player, FormIdentifiers.SNOW_FOX_FROSTSPINE, index) >= 0;
	}

	public static void mark(ServerPlayerEntity player) {
		if (!equipped(player, 2) || !SkillCooldowns.ready(player, MARK_ID)) return;
		HitResult hit = SnowRangedSkills.aim(player, MARK.d("range", MARK_RANGE), true);
		if (!(hit instanceof EntityHitResult entityHit) || !(entityHit.getEntity() instanceof LivingEntity target)
				|| !player.canSee(target) || target.isInvisibleTo(player)) {
			player.sendMessage(Text.translatable("message.ssc_addon.frost_hunt_mark.no_target"), true);
			return;
		}
		if (!SkillCooldowns.begin(player, MARK_ID)) return;
		State s = getOrCreate(player);
		s.prey = target;
		s.markEnd = SkillCastManager.now(player) + MARK.i("duration", MARK_TICKS);
		SkillCooldowns.completed(player, MARK_ID);
		player.sendMessage(Text.translatable("message.ssc_addon.frost_hunt_mark.locked", target.getDisplayName()), true);
		AddonSoundRange.playIncludingSource(player, SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME, 0.75f, 1.65f);
	}

	private static LivingEntity markedTarget(ServerPlayerEntity player, State s) {
		if (s.prey != null && (SkillCastManager.now(player) >= s.markEnd || s.prey.isRemoved()
				|| s.prey.getWorld() != player.getWorld() || !SnowMemorySkills.enemy(player, s.prey))) {
			s.prey = null;
		}
		return s.prey;
	}

	public static void suspendOrFire(ServerPlayerEntity player) {
		if (!equipped(player, 3)) return;
		State s = currentState(player);
		if (s == null) return;
		cleanupSlots(player, s);
		if (s.suspension == null) {
			placeThorn(player, s);
			return;
		}
		if (!updateSuspension(player, s)) return;
		Suspension shot = s.suspension;
		LivingEntity prey = markedTarget(player, s);
		Vec3d aim = prey == null ? SnowRangedSkills.aim(player, FrostThornEntity.suspendedRange(), false).getPos()
				: prey.getBoundingBox().getCenter();
		Vec3d origin = shot.thorn.getPos();
		Vec3d dir = aim.subtract(origin);
		if (dir.lengthSquared() < 1.0e-8) dir = player.getRotationVector();
		s.suspension = null;
		SkillBarSync.clear(player, SUSPEND_ID);
		shot.thorn.launchSuspended(dir, prey);
		if (countThorns(s) > 0) {
			SkillCooldowns.retune(player, SUSPEND_ID, shot.castId, shortSuspensionCooldown(player));
		}
		SkillCooldowns.completed(player, SUSPEND_ID, shot.castId);
		AddonSoundRange.play(player.getServerWorld(), null, origin.x, origin.y, origin.z,
				SoundEvents.ITEM_TRIDENT_THROW, SoundCategory.PLAYERS, 0.85f, 1.6f);
	}

	private static int shortSuspensionCooldown(ServerPlayerEntity player) {
		var spec = SkillCooldowns.spec(player, SUSPEND_ID);
		return spec == null ? Integer.MAX_VALUE : Math.min(spec.cooldown(), spec.extras().getOrDefault("with_thorns", 20));
	}

	// 空仓时已开始的长冷却按原发射时刻缩短，合成或项圈补锥不重开一秒。
	private static void onThornAvailable(ServerPlayerEntity player) {
		var cd = SkillCastManager.get(player.getServerWorld()).cooldown(player.getUuid(), SUSPEND_ID);
		if (cd == null || cd.remaining(SkillCastManager.now(player)) <= 0) return;
		int shortTicks = shortSuspensionCooldown(player);
		if (cd.totalTicks <= shortTicks) return;
		int elapsed = cd.totalTicks - cd.remaining(SkillCastManager.now(player));
		SkillCooldowns.force(player, SUSPEND_ID, Math.max(0, shortTicks - elapsed));
	}

	private static void placeThorn(ServerPlayerEntity player, State s) {
		int slot = oldestSlot(s);
		if (slot < 0 || !SkillCooldowns.ready(player, SUSPEND_ID)) return;
		ServerWorld world = player.getServerWorld();
		Vec3d eye = player.getEyePos();
		Vec3d look = player.getRotationVector();
		Vec3d end = eye.add(look.multiply(SUSPEND.d("placement_range", PLACEMENT_RANGE)));
		var wall = world.raycast(new RaycastContext(eye, end, RaycastContext.ShapeType.COLLIDER,
				RaycastContext.FluidHandling.NONE, player));
		if (wall.getType() != HitResult.Type.MISS) {
			end = wall.getPos().add(look.multiply(-Math.min(0.2, eye.distanceTo(wall.getPos()))));
		}
		if (!world.getWorldBorder().contains(BlockPos.ofFloored(end)) || !SkillCooldowns.begin(player, SUSPEND_ID)) return;
		long castId = SkillCooldowns.currentCastId(player, SUSPEND_ID);
		FrostThornEntity old = s.slots[slot];
		// 环绕位置由客户端计算。悬点按绝对坐标生成，避免沿用环绕实体的相对位移基准。
		FrostThornEntity thorn = new FrostThornEntity(world, player);
		thorn.suspend(end, look, old.getHoverTicks());
		if (!world.spawnEntity(thorn)) {
			SkillCooldowns.aborted(player, SUSPEND_ID, castId);
			return;
		}
		s.slots[slot] = null;
		old.discard();
		int duration = SUSPEND.i("duration", SUSPEND_TICKS);
		s.suspension = new Suspension(thorn, castId, SkillCastManager.now(player) + duration);
		SkillCooldowns.released(player, SUSPEND_ID, castId);
		// 旧冰锥的寿命可能比悬停时间更短。
		SkillBarSync.countdown(player, SUSPEND_ID, Math.min(duration, thorn.remainingHoverTicks()));
		AddonSoundRange.play(world, null, end.x, end.y, end.z,
				SoundEvents.BLOCK_AMETHYST_BLOCK_RESONATE, SoundCategory.PLAYERS, 0.75f, 1.25f);
	}

	private static boolean updateSuspension(ServerPlayerEntity player, State s) {
		Suspension shot = s.suspension;
		if (shot == null) return false;
		if (shot.thorn.isRemoved() || shot.thorn.getWorld() != player.getWorld()
				|| shot.castId != SkillCooldowns.currentCastId(player, SUSPEND_ID)) {
			endSuspension(player, s, false);
			return false;
		}
		if (!shot.thorn.hasLifetime() || SkillCastManager.now(player) >= shot.end) {
			endSuspension(player, s, true);
			return false;
		}
		return true;
	}

	private static void endSuspension(ServerPlayerEntity player, State s, boolean recover) {
		Suspension shot = s.suspension;
		if (shot == null) return;
		s.suspension = null;
		SkillBarSync.clear(player, SUSPEND_ID);
		SkillCooldowns.failed(player, SUSPEND_ID, shot.castId);
		FrostThornEntity thorn = shot.thorn;
		int slot = firstEmptySlot(s);
		if (!recover || slot < 0 || thorn.isRemoved() || !thorn.hasLifetime() || thorn.getWorld() != player.getWorld()) {
			thorn.discard();
			return;
		}
		thorn.returnToSlot(player, slot);
		s.slots[slot] = thorn;
		AddonSoundRange.playIncludingSource(player, SoundEvents.BLOCK_AMETHYST_BLOCK_STEP, 0.55f, 1.35f);
	}

	/** 客户端「长按确认」→ 开始蓄力。次技能（凝棘）蓄力期间禁止凝聚新冰锥。 */
	public static void startCharge(ServerPlayerEntity player) {
        if (SoulFall.silenced(player)) return;
		if (!canUse(player)) return;
		State s = getOrCreate(player);
		if (s.secondaryCharging) return; // 凝棘蓄力期间不能合成
		if (!s.charging) {
			s.charging = true;
			// 事件级状态包（发起点直发，不走 tick 对比——上次翻车根因）：客户端开始本地自算汇聚流
			SscAddonNetworking.syncFrostSpikeChargeState(player, true);
		}
	}

	/** 客户端「松开」→ 停止蓄力（保留已凝聚的冰锥）。 */
	public static void stopCharge(ServerPlayerEntity player) {
		State s = currentState(player);
		if (s != null && s.charging) {
			s.charging = false; s.chargeTicks = 0;
			SscAddonNetworking.syncFrostSpikeChargeState(player, false);
		}
	}

	public static boolean isCharging(ServerPlayerEntity player) {
		State s = currentState(player);
		return s != null && s.charging;
	}

	public static boolean hasActiveSkill(ServerPlayerEntity player) {
		State s = currentState(player);
		return s != null && (s.charging || s.secondaryCharging || s.prey != null || s.suspension != null);
	}

	/** 客户端「点按」→ 按生成顺序（最旧优先）发射一根冰锥。 */
	public static void fire(ServerPlayerEntity player) {
		if (!equipped(player, 0)) return;
		if (!SkillCooldowns.ready(player, SKILL_ID)) return; // 发射冷却
		State s = currentState(player);
		if (s == null) return;
		cleanupSlots(player, s);
		int idx = oldestSlot(s);
		if (idx < 0) return;
		FrostThornEntity thorn = s.slots[idx];
		s.slots[idx] = null;
		// 发射前把服务端位置刷新到当前环绕位（HOVER 态服务端不逐 tick 移动，防与客户端自算打架）
		thorn.setHoverTransform(FrostThornEntity.hoverTarget(player, idx), FrostThornEntity.hoverYaw(player), FrostThornEntity.hoverPitch(player));
		// 从冰锥当前(环绕)位置发射；飞行中自然靠拢到发射瞬间的准星射线，汇入后沿射线继续飞
		thorn.launch(player.getEyePos(), player.getRotationVector(), markedTarget(player, s));
		ServerWorld sw = (ServerWorld) player.getWorld();
		AddonSoundRange.play(sw, null, player.getX(), player.getY(), player.getZ(),
				SoundEvents.BLOCK_AMETHYST_BLOCK_HIT, SoundCategory.PLAYERS, 0.9f, 1.4f);
		SkillCooldowns.instant(player, SKILL_ID);
	}

/**
	 * 凝棘（次技能）蓄力锥一舞台中心：头顶正上方环绕位（slot 0）。
	 *
	 * <p>法阵渲染、蓄力粒子汇聚中心、冰锥发射点统一用此处——三处严格同点，避免「合成位置与实际出生位置不一致」。
	 * 冰锥初速 = 头顶指向准星远点的直线方向（出生即纯直线、尖朝速度方向），无弯曲汇入——弯曲拐大弯会被看成「旋转着飞」。</p>
	 */
	public static Vec3d secondaryFocus(ServerPlayerEntity player) {
		return FrostThornEntity.hoverTarget(player, 0);
	}

	/** 凝棘（次技能）开始蓄力：需身上有环绕冰锥才生效；进入后禁用主技能凝聚、移速降 10%。 */
	public static void startSecondaryCharge(ServerPlayerEntity player) {
        if (SoulFall.silenced(player)) return;
		if (!equipped(player, 1)) return;
		State s = currentState(player);
		if (s == null) return;
		cleanupSlots(player, s);
		if (s.secondaryCharging || countThorns(s) == 0) return; // 无环绕冰锥：按次键无效
		stopCharge(player); // 同时结束所有观察者的主蓄力视觉。
		s.secondaryCharging = true;
		s.secondaryTicks = 0;
		s.secondaryLevel = 0;
		applyChargeSlow(player);
		// 蓄力法阵（纯视觉，跟随施法者头顶；中央冰锥随蓄力等级放大）
		if (player.getWorld() instanceof ServerWorld sw) {
			FrostArrayEntity array = new FrostArrayEntity(sw, player);
			sw.spawnEntity(array);
			s.arrayEntity = array;
			// 潮涌核心蓄力启动音
			AddonSoundRange.play(sw, null, player.getX(), player.getY(), player.getZ(),
					SoundEvents.BLOCK_CONDUIT_ACTIVATE, SoundCategory.PLAYERS, 0.9f, 1.0f);
			// 按下瞬间的汇聚波已移到客户端：法阵实体生成包即客户端开始本地自算（零网络粒子包）
		}
	}

	/**
	 * 凝棘（次技能）松开：发射一根强化冰锥（伤害/大小/速度按已消耗冰锥数强化）。
	 * 一个冰锥都没消耗（level==0）则取消不发射（环绕冰锥保留）。
	 */
	public static void releaseSecondary(ServerPlayerEntity player) {
		State s = currentState(player);
		if (s == null) return;
		if (!s.secondaryCharging) return;
		int level = s.secondaryLevel;
		endSecondaryCharge(player, s); // 退出蓄力 + 恢复移速
		if (level <= 0 || !equipped(player, 1)) return;         // 没消耗任何冰锥：取消发射
		if (!(player.getWorld() instanceof ServerWorld sw)) return;
		FrostThornEntity thorn = new FrostThornEntity(sw, player);
		Vec3d dir = player.getRotationVector();
		// 从头顶法阵中心（与粒子/法阵严格同点）发射；初速 = 头顶指向准星远点的直线方向（纯直线无弯曲）
		Vec3d origin = secondaryFocus(player);
		Vec3d aimPoint = player.getEyePos().add(dir.multiply(16.0));
		Vec3d flyDir = aimPoint.subtract(origin).normalize();
		// 先 launchEnhanced 再 spawnEntity：生成包才会携带正确位置/朝向/FLY 态/全精度速度
		// （若先 spawn，生成包捕获的是构造器位置+朝向 0°，客户端起步姿态错误 → 起飞瞬间甩转）
		thorn.launchEnhanced(origin, flyDir, level, player.getEyePos(), dir, markedTarget(player, s));
		sw.spawnEntity(thorn);
		AddonSoundRange.play(sw, null, player.getX(), player.getY(), player.getZ(),
				SoundEvents.ENTITY_WARDEN_ROAR, SoundCategory.PLAYERS, 1.0f, 1.0f);
	}

	/** 蓄力期移速降为 10%（先移除同 UUID 旧修改器防叠加）。 */
	private static void applyChargeSlow(ServerPlayerEntity player) {
		EntityAttributeInstance speed = player.getAttributeInstance(EntityAttributes.GENERIC_MOVEMENT_SPEED);
		if (speed != null) {
			speed.removeModifier(SECONDARY_SLOW_UUID);
			speed.addTemporaryModifier(new EntityAttributeModifier(
					SECONDARY_SLOW_UUID, "Frost Forge Charge Slow", BAL.d("secondary_slow_amount", SECONDARY_SLOW_AMOUNT),
					EntityAttributeModifier.Operation.MULTIPLY_TOTAL));
		}
	}

	/** 结束凝棘蓄力：移除减速 + 清蓄力态。所有结束路径统一走此方法，防减速泄漏。 */
	public static void interruptControl(ServerPlayerEntity player) {
		State s = STATES.get(player.getUuid());
		if (s == null) return;
		stopCharge(player);
		if (s.secondaryCharging) endSecondaryCharge(player, s);
	}

	private static void endSecondaryCharge(ServerPlayerEntity player, State s) {
		EntityAttributeInstance speed = player.getAttributeInstance(EntityAttributes.GENERIC_MOVEMENT_SPEED);
		if (speed != null) speed.removeModifier(SECONDARY_SLOW_UUID);
		if (s != null) {
			s.secondaryCharging = false; s.secondaryTicks = 0; s.secondaryLevel = 0;
			if (s.arrayEntity != null) { s.arrayEntity.discard(); s.arrayEntity = null; }
		}
	}

	/** 每服务端 tick 对每个在线玩家调用（挂 SscAddonServerEvents 世界 tick）。 */
	public static void tick(ServerPlayerEntity player) {
		State s = STATES.get(player.getUuid());
		if (s == null) return;
		if (!s.dimension.equals(player.getWorld().getRegistryKey()) || !player.isAlive() || player.isSpectator()
				|| !isFrostspine(player) || player.hasStatusEffect(SscAddon.PURIFIED)) {
			clear(player);
			return;
		}
		cleanupSlots(player, s);
		updateSuspension(player, s);
		LivingEntity prey = markedTarget(player, s);
		if (prey != null && player.age % 5 == 0 && !prey.isInvisibleTo(player) && player.canSee(prey)) {
			// 只向施术者显示可见猎物的印记。
			player.getServerWorld().spawnParticles(player, ParticleTypes.SNOWFLAKE, true,
					prey.getX(), prey.getBodyY(1.0) + 0.2, prey.getZ(), 3, 0.12, 0.03, 0.12, 0.005);
		}

		if (s.secondaryCharging) {
			int consumeInterval = BAL.i("secondary_consume_interval", SECONDARY_CONSUME_INTERVAL);
			s.secondaryTicks++;
			// 潮涌核心蓄力氛围音（循环嗡鸣，充能感；压低避免盖住每秒的紫水晶消耗钟声）
			if (player.age % 25 == 0 && player.getWorld() instanceof ServerWorld amb) {
				AddonSoundRange.play(amb, null, player.getX(), player.getY(), player.getZ(),
						SoundEvents.BLOCK_CONDUIT_AMBIENT, SoundCategory.PLAYERS, 0.35f, 1.0f);
			}
			// 持续汇聚已移到客户端（法阵实体 tick 本地自算，零网络粒子包）
			if (s.secondaryTicks >= consumeInterval) {
					s.secondaryTicks = 0;
				int idx = consumeSlot(s); // 固定消耗顺序：上→左→右→左上→右上（slot 0→4）
					if (idx >= 0) {
					// 消耗 burst 已移到客户端（法阵实体检测 LEVEL 跳变即播密集汇聚，零网络粒子包）
					// 被吸走的冰锥就地碎冰反馈保留服务端（事件级一次性，与实体 discard 同帧到达）
					if (player.getWorld() instanceof ServerWorld sw) {
							Vec3d taken = FrostThornEntity.hoverTarget(player, idx);
							sw.spawnParticles(ParticleTypes.ITEM_SNOWBALL, taken.x, taken.y, taken.z, 5, 0.1, 0.1, 0.1, 0.03);
						}
						if (s.slots[idx] != null) s.slots[idx].discard();
					s.slots[idx] = null;
					s.secondaryLevel = Math.min(BAL.i("max_thorns", MAX_THORNS), s.secondaryLevel + 1);
					float pitch = 0.8f + s.secondaryLevel * 0.22f; // 越来越高的紫水晶音
					if (player.getWorld() instanceof ServerWorld sw) {
							// 双音：经验球叮声本身响亮（主音）+ 紫水晶 CHIME 作水晶泛音。
							// CHIME 原版响度极低且 volume>1 只扩可闻距离不增源响度，单提音量无效
							AddonSoundRange.play(sw, null, player.getX(), player.getY(), player.getZ(),
									SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP, SoundCategory.PLAYERS, 1.2f, pitch);
							AddonSoundRange.play(sw, null, player.getX(), player.getY(), player.getZ(),
									SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME, SoundCategory.PLAYERS, 1.8f, pitch);
					}
				}
			}
			// 同步法阵中央冰锥大小（随蓄力等级放大）+ 蓄力总进度（HUD 副槽侧边内置条从 0 涨到满）
			if (s.arrayEntity != null && !s.arrayEntity.isRemoved()) {
				s.arrayEntity.setLevel(s.secondaryLevel);
				s.arrayEntity.setProgressCycle(s.secondaryLevel * consumeInterval, s.secondaryTicks, consumeInterval);
			}
		} else if (s.charging) {
			s.chargeTicks++;
			// 主技能持续汇聚已移到客户端（状态包驱动本地自算，零网络粒子包）
			// 寒棘项圈：凝聚间隔 ×1.75（1.2s → 2.1s = 42t），与被动/饰品实时判定、摘下即回原
			int baseInterval = BAL.i("charge_interval", CHARGE_INTERVAL);
			int interval = FrostSpineCollarItem.isWearingBy(player)
					? Math.round(baseInterval * FrostSpineCollarItem.CHARGE_INTERVAL_MULTIPLIER)
					: baseInterval;
			if (s.chargeTicks >= interval) { s.chargeTicks = 0; spawnOrReplaceThorn(player, s); }
		}
		updateHoverPositions(player, s);
		if (isEmpty(s) && !s.charging && !s.secondaryCharging && s.prey == null && s.suspension == null) STATES.remove(player.getUuid());
	}

	/** 失形、净化或切换维度时，终止两种蓄力并移除原世界的环绕与悬停实体。 */
	public static void clear(ServerPlayerEntity player) {
		State s = STATES.remove(player.getUuid());
		if (s != null) {
			if (s.charging) SscAddonNetworking.syncFrostSpikeChargeState(player, false);
			endSecondaryCharge(player, s);
			endSuspension(player, s, false);
			clearAll(s);
		}
	}

	/**
	 * 玩家退出：环绕冰锥随玩家消失——各槽存在时间写入持久化存档，实体全部清除；
	 * 飞行中的冰锥直接清空（不持久化）。重进后由 onJoin 按存档重建。
	 */
	public static void onDisconnect(ServerPlayerEntity player) {
		stopCharge(player);
		State s = STATES.remove(player.getUuid());
		if (s != null) {
			endSecondaryCharge(player, s);
			cleanupSlots(player, s);
			endSuspension(player, s, true);
		}
		FrostSpikeState state = FrostSpikeState.get(player.getServer());
		int[] ticks = new int[s != null ? s.slots.length : BAL.i("max_thorns", MAX_THORNS)];
		Arrays.fill(ticks, -1);
		if (s != null) {
			for (int i = 0; i < s.slots.length; i++) {
				FrostThornEntity t = s.slots[i];
				if (t != null && !t.isRemoved()) {
					ticks[i] = t.getHoverTicks();
					t.discard();           // 环绕冰锥随玩家消失（数据已存档）
				}
			}
		}
        if (Arrays.stream(ticks).anyMatch(t -> t >= 0)) state.thorns.put(player.getUuid(), ticks);
        else state.thorns.remove(player.getUuid());
		state.markDirty();
		// 飞行中的冰锥：同主人的全部清空（速度/起点不持久化，留着会冻在空中）
				if (player.getWorld() instanceof ServerWorld sw) {
			for (FrostThornEntity e : sw.getEntitiesByClass(FrostThornEntity.class,
					player.getBoundingBox().expand(256),
					ex -> ex.getState() == FrostThornEntity.STATE_FLY && player.getUuid().equals(ex.getOwnerUuid().orElse(null)))) {
				e.discard();
			}
		}
	}

	/** 玩家重进：按退出前存档重建环绕冰锥（槽位与存在时间延续）。 */
	public static void onJoin(ServerPlayerEntity player) {
		FrostSpikeState state = FrostSpikeState.get(player.getServer());
		int[] ticks = state.thorns.remove(player.getUuid());
		if (ticks == null) return;
		state.markDirty();
		if (!isFrostspine(player)) return;
		if (!(player.getWorld() instanceof ServerWorld sw)) return;
		State s = getOrCreate(player);
		for (int i = 0; i < ticks.length && i < s.slots.length; i++) {
			if (ticks[i] < 0) continue;
			FrostThornEntity thorn = new FrostThornEntity(sw, player);
			thorn.setSlot(i);
			thorn.restoreHoverTicks(ticks[i]);
			thorn.setHoverTransform(FrostThornEntity.hoverTarget(player, i), FrostThornEntity.hoverYaw(player), FrostThornEntity.hoverPitch(player));
			if (sw.spawnEntity(thorn)) s.slots[i] = thorn;
		}
		if (isEmpty(s)) STATES.remove(player.getUuid());
		else onThornAvailable(player);
	}

	/**
	 * 重进游戏自认领（幂等，每服务端 tick 由孤儿冰锥自行调用）：
	 * NBT 恢复的环绕冰锥通过 OWNER_UUID 找回主人，重新挂进 slots 并恢复 owner 引用；
	 * 主人离线则等待上线或存在时间到期自融；主人已非寒棘狐则直接碎裂（等同 clearAll）。
	 */
	public static void adopt(FrostThornEntity thorn) {
		if (!(thorn.getWorld() instanceof ServerWorld sw)) return;
		var oid = thorn.getOwnerUuid();
		if (oid.isEmpty()) { thorn.discard(); return; } // 无主环绕冰锥无意义
		ServerPlayerEntity player = sw.getServer().getPlayerManager().getPlayer(oid.get());
		if (player == null) return;                      // 主人离线：先留着
		if (player.getWorld() != sw || player.isDead() || !isFrostspine(player)) { thorn.discard(); return; }
		thorn.setOwner(player); // 恢复 ProjectileEntity 的伤害归属，含同 UUID 重生后的新实例。
		State s = getOrCreate(player);
		cleanupSlots(player, s);
		int idx = thorn.getSlot();
		if (idx >= 0 && idx < s.slots.length && s.slots[idx] == thorn) return; // 已认领
		if (idx < 0 || idx >= s.slots.length || s.slots[idx] != null) {
			idx = firstEmptySlot(s);
			if (idx < 0) { thorn.discard(); return; }     // 超出 5 根（异常）→ 丢弃
			thorn.setSlot(idx);
		}
		s.slots[idx] = thorn;
		onThornAvailable(player);
	}

	/**
	 * 寒棘项圈命中回补：主技能普通冰锥真正命中敌人后，立刻免费凝聚 1 根环绕冰锥。
	 * 走与主动凝聚完全一致的槽位逻辑（优先空位，满 5 替换最旧）与反馈（成形粒子/凝聚音）。
	 */
	public static void refundThorn(ServerPlayerEntity player) {
		if (!isFrostspine(player)) return;
		if (!(player.getWorld() instanceof ServerWorld)) return; // 仅服务端（sw 未用，只做维度守卫）
		State s = getOrCreate(player);
		cleanupSlots(player, s);
		spawnOrReplaceThorn(player, s);
	}

	private static void spawnOrReplaceThorn(ServerPlayerEntity player, State s) {
		ServerWorld sw = (ServerWorld) player.getWorld();
		int idx = firstEmptySlot(s);
		if (idx < 0) { // 已满 5 根 → 替换存在时间最久（剩余最短）的
			idx = oldestSlot(s);
			if (idx < 0) return;
			if (s.slots[idx] != null) s.slots[idx].discard();
		}
		FrostThornEntity thorn = new FrostThornEntity(sw, player);
		thorn.setSlot(idx);
		thorn.markFresh(); // 新生冰锥：成形粒子只跟它（重进恢复的旧锥不标，不重播成形特效）
		// 生成时直接落在环绕位（否则生成包首帧在眼睛处闪现一帧）
		thorn.setHoverTransform(FrostThornEntity.hoverTarget(player, idx), FrostThornEntity.hoverYaw(player), FrostThornEntity.hoverPitch(player));
		if (!sw.spawnEntity(thorn)) return;
		s.slots[idx] = thorn;
		// 成形汇聚粒子已移到客户端（冰锥实体自身前 20t 在自己当前位置发）：中心与渲染位置完全重合，
		// 服务端预测点与客户端插值位置的错位彻底消失
		onThornAvailable(player);
		int count = countThorns(s);
		float pitch = 0.9f + count * 0.12f; // 紫水晶凝聚音，pitch 随冰锥数递增
		AddonSoundRange.play(sw, null, player.getX(), player.getY(), player.getZ(),
				SoundEvents.BLOCK_AMETHYST_BLOCK_STEP, SoundCategory.PLAYERS, 1.0f, pitch);
	}

	// 汇聚粒子（inward_ice）生成已全部移到客户端本地自算（冰锥实体/法阵实体/蓄力客户端状态三处），
	// 服务端版 spawnInwardIceParticles 在客户端化改造后无调用方，已删除。

	private static void updateHoverPositions(ServerPlayerEntity player, State s) {
		// HOVER 态服务端不逐 tick 移动（无移动→无移动包，客户端独占每 tick 自算贴合位置，避免与延迟网络包打架致鬼畜）。
		// 仅当服务端残留位置离玩家超过 40 格（超出常规移动范围、追踪快失效且远不可见）才校正一次，维持实体在追踪范围内。
		for (int i = 0; i < s.slots.length; i++) {
			FrostThornEntity t = s.slots[i];
			if (t == null || t.isRemoved() || !t.isHover()) continue;
			if (t.squaredDistanceTo(player) > 40.0 * 40.0) {
				t.setHoverTransform(FrostThornEntity.hoverTarget(player, i), FrostThornEntity.hoverYaw(player), FrostThornEntity.hoverPitch(player));
			}
		}
	}

	private static void cleanupSlots(ServerPlayerEntity player, State s) {
		for (int i = 0; i < s.slots.length; i++) {
			FrostThornEntity t = s.slots[i];
			if (t == null) continue;
			if (t.isRemoved() || !t.isHover() || !player.getUuid().equals(t.getOwnerUuid().orElse(null))) {
				s.slots[i] = null;
			} else if (t.getWorld() != player.getWorld()) {
				s.slots[i] = null;
				t.discard();
			}
		}
	}

	private static void clearAll(State s) {
		for (int i = 0; i < s.slots.length; i++) {
			if (s.slots[i] != null && !s.slots[i].isRemoved()) s.slots[i].discard();
			s.slots[i] = null;
		}
	}

	private static int firstEmptySlot(State s) {
		for (int i = 0; i < s.slots.length; i++) if (s.slots[i] == null) return i;
		return -1;
	}

	/** 存在时间最久（hoverTicks 最大 = 最旧 = 剩余最短）的 slot。 */
	private static int oldestSlot(State s) {
		int idx = -1, max = -1;
		for (int i = 0; i < s.slots.length; i++) {
			FrostThornEntity t = s.slots[i];
			if (t != null && t.getHoverTicks() > max) { max = t.getHoverTicks(); idx = i; }
		}
		return idx;
	}

	/** 凝棘消耗顺序：优先头顶正上方（slot 0）；其被耗后，剩余按剩余存在时间排列——最快消失的（hoverTicks 最大）先被消耗。 */
	private static int consumeSlot(State s) {
		if (s.slots[0] != null) return 0;
		return oldestSlot(s);
	}

	private static int countThorns(State s) {
		int c = 0;
		for (int i = 0; i < s.slots.length; i++) if (s.slots[i] != null) c++;
		return c;
	}

	/** Current same-world hovering contributors, without consuming or including already fired thorns. */
	public static List<FrostThornEntity> hoveringThorns(ServerPlayerEntity player) {
		State s = currentState(player);
		if (s == null) return List.of();
		cleanupSlots(player, s);
		return Arrays.stream(s.slots).filter(Objects::nonNull).toList();
	}

	/** 寒棘护体（棘甲）用：指定玩家当前环绕冰锥数（服务端权威；清死槽后计数）。 */
	public static int getHoverCount(ServerPlayerEntity player) {
		State s = currentState(player);
		if (s == null) return 0;
		cleanupSlots(player, s);
		return countThorns(s);
	}

	private static boolean isEmpty(State s) {
		return countThorns(s) == 0;
	}

	private static boolean isFrostspine(ServerPlayerEntity player) {
		return FormUtils.isForm(player, FormIdentifiers.SNOW_FOX_FROSTSPINE);
	}
}
