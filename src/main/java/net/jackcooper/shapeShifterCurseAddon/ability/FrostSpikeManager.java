package net.jackcooper.shapeShifterCurseAddon.ability;

import net.jackcooper.shapeShifterCurseAddon.sound.AddonSoundRange;
import net.jackcooper.shapeShifterCurseAddon.entity.FrostThornEntity;
import net.jackcooper.shapeShifterCurseAddon.entity.FrostArrayEntity;
import net.jackcooper.shapeShifterCurseAddon.entity.FrostArrayEntity.AimSample;
import org.jetbrains.annotations.Nullable;
import net.minecraft.entity.attribute.EntityAttributeInstance;
import net.minecraft.entity.attribute.EntityAttributeModifier;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.jackcooper.shapeShifterCurseAddon.SscAddon;
import net.jackcooper.shapeShifterCurseAddon.network.FrostThornSync;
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
import net.jackcooper.shapeShifterCurseAddon.ability.snowfox.SnowFoxSounds;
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
 * 寒棘狐的冰锥逐槽独立恢复，与配装无关。冰刺、凝棘和悬棘共用环绕槽，离身的冰锥不再护体或供能。
 * 猎印归施术者所有，发射时把当前猎物交给各自的冰锥。
 */
public final class FrostSpikeManager {

	// 以下常量均为默认值；运行时从 balance 快照读取（scope：abilities.frost_spike_manager）
	private static final int CHARGE_INTERVAL = 100; // 每个空槽独立恢复，默认 5 秒
	public static final int MAX_THORNS = 5;
	private static final int VISIBLE_TICKS = 5 * 20;
	private static final String SKILL_ID = "ssc_addon:form_snow_fox_frostspine_frost_spike";
	// ===== 凝棘蓄力 =====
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
		long visibleUntil;
		// 凝棘蓄力态
		boolean forging = false;
		int forgeTicks = 0;
		// 凝棘占用的格子不接受被动恢复、项圈回补或悬棘回收。
		int forgedSlots;
		FrostArrayEntity arrayEntity = null; // 蓄力法阵（视觉）
		final FrostThornEntity[] slots = new FrostThornEntity[BAL.i("max_thorns", MAX_THORNS)];
		final int[] rechargeTicks = new int[slots.length];
		int rechargeInterval;
		final FrostThornSync hud = new FrostThornSync();

		State(ServerPlayerEntity player) {
			dimension = player.getWorld().getRegistryKey();
		}

		boolean canRefill(int slot) {
			return slots[slot] == null && (forgedSlots & (1 << slot)) == 0;
		}

		int forgeLevel() {
			return Integer.bitCount(forgedSlots);
		}

		void store(FrostThornEntity thorn) {
			int slot = thorn.getSlot();
			slots[slot] = thorn;
			rechargeTicks[slot] = 0;
		}
	}

	private FrostSpikeManager() {}

	/** 跨维度的瞬间，旧世界的冰锥不能参与新世界的技能结算。 */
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
		return player.currentScreenHandler == player.playerScreenHandler && canStoreThorns(player);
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
		reveal(player, s);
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
		thorn.setSlot(slot);
		thorn.suspend(end, look, old.getHoverTicks());
		if (!world.spawnEntity(thorn)) {
			SkillCooldowns.aborted(player, SUSPEND_ID, castId);
			return;
		}
		s.slots[slot] = null;
		old.discard();
		reveal(player, s);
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
		int slot = emptySlot(s, thorn.getSlot());
		if (!recover || slot < 0 || thorn.isRemoved() || !thorn.hasLifetime() || thorn.getWorld() != player.getWorld()) {
			thorn.discard();
			return;
		}
		thorn.returnToSlot(player, slot);
		s.store(thorn);
		AddonSoundRange.playIncludingSource(player, SoundEvents.BLOCK_AMETHYST_BLOCK_STEP, 0.55f, 1.35f);
	}

	/** 施法和冰锥成形共用显形时间，从最近一次触发重新计满五秒。 */
	private static void reveal(ServerPlayerEntity player, State s) {
		s.visibleUntil = SkillCastManager.now(player) + VISIBLE_TICKS;
		for (FrostThornEntity thorn : s.slots) {
			if (thorn != null) thorn.setRevealed(true);
		}
	}

	public static void revealForSpell(ServerPlayerEntity player) {
		State s = currentState(player);
		if (s != null && isFrostspine(player)) reveal(player, s);
	}

	public static boolean hasActiveSkill(ServerPlayerEntity player) {
		State s = currentState(player);
		return s != null && (s.forging || s.prey != null || s.suspension != null);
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
		// 按下时锁定瞄准方向并扣除这一格。起手期间这枚冰锥已不能再护体、供能或被其他技能取走。
		reveal(player, s);
		thorn.prepareLaunch(player, markedTarget(player, s));
		SkillCooldowns.instant(player, SKILL_ID);
	}

	/** 法阵、聚集粒子和发射点共用头顶的第一个冰锥位置。 */
	public static Vec3d forgeFocus(ServerPlayerEntity player) {
		return FrostThornEntity.hoverTarget(player, 0);
	}

	/** 凝棘开始蓄力：有冰锥才能发动，移速降至 10%。 */
	public static void startForge(ServerPlayerEntity player) {
		if (SoulFall.silenced(player)) return;
		if (!equipped(player, 1)) return;
		State s = currentState(player);
		if (s == null) return;
		cleanupSlots(player, s);
		if (s.forging || countThorns(s) == 0) return;
		ServerWorld world = player.getServerWorld();
		FrostArrayEntity array = new FrostArrayEntity(world, player);
		if (!world.spawnEntity(array)) return;
		s.arrayEntity = array;
		s.forging = true;
		s.forgeTicks = 0;
		// 蓄力期间持续显形，只有实际射出才刷新五秒计时。
		applyChargeSlow(player);
		AddonSoundRange.play(world, null, player.getX(), player.getY(), player.getZ(),
				SoundEvents.BLOCK_CONDUIT_ACTIVATE, SoundCategory.PLAYERS, 0.9f, 1.0f);
	}

	/**
	 * 凝棘松开：发射一根强化冰锥（伤害/大小/速度按已消耗冰锥数强化）。
	 * 一个冰锥都没消耗（level==0）则取消不发射（环绕冰锥保留）。
	 */
	public static void releaseForge(ServerPlayerEntity player, @Nullable AimSample sample) {
		State s = currentState(player);
		if (s == null || !s.forging) return;
		if (sample != null && sample.arrayId() != s.arrayEntity.getId()) return;
		int level = s.forgeLevel();
		if (level == 0 || !equipped(player, 1)) {
			endForge(player, s);
			return;
		}
		ServerWorld sw = player.getServerWorld();
		FrostThornEntity thorn = new FrostThornEntity(sw, player);
		// 取方框对应的法阵方向。离手时仍从头顶飞出，再平滑汇入这条射线。
		Vec3d eye = player.getEyePos();
		Vec3d origin = forgeFocus(player);
		Vec3d offset = s.arrayEntity.releaseOffset(sample);
		Vec3d flyDir = eye.add(offset).subtract(origin).normalize();
		thorn.launchEnhanced(origin, flyDir, level, eye, offset.normalize(), markedTarget(player, s));
		boolean fired = sw.spawnEntity(thorn);
		endForge(player, s);
		if (!fired) return;
		reveal(player, s);
		AddonSoundRange.play(sw, null, origin.x, origin.y, origin.z,
				SnowFoxSounds.FROST_FORGE, SoundCategory.PLAYERS, 1.0f, 1.0f);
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
		if (s.forging) endForge(player, s);
	}

	private static void endForge(ServerPlayerEntity player, State s) {
		EntityAttributeInstance speed = player.getAttributeInstance(EntityAttributes.GENERIC_MOVEMENT_SPEED);
		if (speed != null) speed.removeModifier(SECONDARY_SLOW_UUID);
		s.forging = false;
		s.forgeTicks = 0;
		// 发射或被打断时释放本次占用的格子，从下一次恢复结算起共同计时。
		s.forgedSlots = 0;
		if (s.arrayEntity != null) {
			s.arrayEntity.discard();
			s.arrayEntity = null;
		}
	}

	/** 每服务端 tick 对每个在线玩家调用（挂 SscAddonServerEvents 世界 tick）。 */
	public static void tick(ServerPlayerEntity player) {
		if (!canStoreThorns(player)) {
			if (STATES.containsKey(player.getUuid())) clear(player);
			return;
		}
		State s = getOrCreate(player);
		cleanupSlots(player, s);
		if (s.forging && s.arrayEntity.isRemoved()) endForge(player, s);
		// 凝棘暂停所有空槽，包括起手前已在恢复的格子。保留已走过的时间及对应的显示比例。
		if (!s.forging) s.rechargeInterval = recharge(player, s);
		updateSuspension(player, s);
		LivingEntity prey = markedTarget(player, s);
		if (prey != null && player.age % 5 == 0 && !prey.isInvisibleTo(player) && player.canSee(prey)) {
			// 只向施术者显示可见猎物的印记。
			player.getServerWorld().spawnParticles(player, ParticleTypes.SNOWFLAKE, true,
					prey.getX(), prey.getBodyY(1.0) + 0.2, prey.getZ(), 3, 0.12, 0.03, 0.12, 0.005);
		}

		if (s.forging) {
			s.arrayEntity.steer(player, prey);
			int consumeInterval = BAL.i("secondary_consume_interval", SECONDARY_CONSUME_INTERVAL);
			if (s.forgeLevel() < s.slots.length) s.forgeTicks++;
			// 蓄力底音保持低音量，留出逐级升高的进度提示。
			if (player.age % 25 == 0 && player.getWorld() instanceof ServerWorld amb) {
				AddonSoundRange.play(amb, null, player.getX(), player.getY(), player.getZ(),
						SoundEvents.BLOCK_CONDUIT_AMBIENT, SoundCategory.PLAYERS, 0.35f, 1.0f);
			}
			// 持续汇聚已移到客户端（法阵实体 tick 本地自算，零网络粒子包）
			if (s.forgeTicks >= consumeInterval) {
				s.forgeTicks = 0;
				int idx = consumeSlot(s);
				if (idx >= 0) {
					ServerWorld world = player.getServerWorld();
					Vec3d taken = FrostThornEntity.hoverTarget(player, idx);
					world.spawnParticles(ParticleTypes.ITEM_SNOWBALL, taken.x, taken.y, taken.z, 5, 0.1, 0.1, 0.1, 0.03);
					s.slots[idx].discard();
					s.slots[idx] = null;
					s.forgedSlots |= 1 << idx;
					float pitch = 0.8f + s.forgeLevel() * 0.22f;
					AddonSoundRange.play(world, null, player.getX(), player.getY(), player.getZ(),
							SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP, SoundCategory.PLAYERS, 1.2f, pitch);
					AddonSoundRange.play(world, null, player.getX(), player.getY(), player.getZ(),
							SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME, SoundCategory.PLAYERS, 1.8f, pitch);
				}
			}
			int level = s.forgeLevel();
			s.arrayEntity.setLevel(level);
			if (level == s.slots.length) {
				s.arrayEntity.setProgress(level * consumeInterval);
			} else {
				s.arrayEntity.setProgressCycle(level * consumeInterval, s.forgeTicks, consumeInterval);
			}
		}
		updateHoverPositions(player, s);
		s.hud.update(player, s.slots, s.rechargeTicks, s.rechargeInterval, s.forging);
	}

	private static boolean canStoreThorns(ServerPlayerEntity player) {
		return isFrostspine(player) && player.isAlive() && !player.isSpectator() && !player.hasStatusEffect(SscAddon.PURIFIED);
	}

	/** 只计入可补充的空槽。一刻内共用项圈判定，HUD 和实际补锥使用同一时长。 */
	private static int recharge(ServerPlayerEntity player, State s) {
		int interval = 0;
		for (int i = 0; i < s.slots.length; i++) {
			if (!s.canRefill(i)) continue;
			if (interval == 0) {
				interval = BAL.i("charge_interval", CHARGE_INTERVAL);
				if (FrostSpineCollarItem.isWearingBy(player)) interval += FrostSpineCollarItem.EXTRA_RECHARGE_TICKS;
			}
			if (++s.rechargeTicks[i] >= interval) formThorn(player, s, i);
		}
		return interval;
	}

	/** 失形、净化或切换维度时同时清空冰锥和逐槽计时。 */
	public static void clear(ServerPlayerEntity player) {
		State s = STATES.remove(player.getUuid());
		if (s != null) {
			endForge(player, s);
			endSuspension(player, s, false);
			clearAll(s);
			FrostThornSync.clear(player);
		}
	}

	/**
	 * 玩家退出时保存冰锥寿命和空槽恢复进度，清除环绕实体。
	 * 飞行中的冰锥直接清空（不持久化）。重进后由 onJoin 按存档重建。
	 */
	public static void onDisconnect(ServerPlayerEntity player) {
		State s = STATES.remove(player.getUuid());
		if (s != null) {
			endForge(player, s);
			cleanupSlots(player, s);
			endSuspension(player, s, true);
		}
		FrostSpikeState state = FrostSpikeState.get(player.getServer());
		if (s == null) {
			state.thorns.remove(player.getUuid());
		} else {
			int[] ticks = new int[s.slots.length];
			for (int i = 0; i < s.slots.length; i++) {
				FrostThornEntity thorn = s.slots[i];
				ticks[i] = thorn == null ? -1 : thorn.getHoverTicks();
			}
			state.thorns.put(player.getUuid(), new FrostSpikeState.Saved(ticks, s.rechargeTicks));
			clearAll(s);
		}
		state.markDirty();
		// 飞行中的冰锥：同主人的全部清空（速度/起点不持久化，留着会冻在空中）
		if (player.getWorld() instanceof ServerWorld sw) {
			for (FrostThornEntity e : sw.getEntitiesByClass(FrostThornEntity.class,
					player.getBoundingBox().expand(256),
					ex -> !ex.isHover() && player.getUuid().equals(ex.getOwnerUuid().orElse(null)))) {
				e.discard();
			}
		}
	}

	/** 重进后各槽从退出时的进度继续。 */
	public static void onJoin(ServerPlayerEntity player) {
		FrostSpikeState state = FrostSpikeState.get(player.getServer());
		var saved = state.thorns.remove(player.getUuid());
		if (saved == null) return;
		state.markDirty();
		if (!canStoreThorns(player)) return;
		State s = getOrCreate(player);
		int[] ticks = saved.ages();
		for (int i = 0; i < ticks.length && i < s.slots.length; i++) {
			if (s.slots[i] != null) continue;
			if (ticks[i] < 0) s.rechargeTicks[i] = saved.progress()[i];
			else fillSlot(player, s, i, ticks[i]);
		}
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
		int idx = thorn.getSlot();
		State s = STATES.get(oid.get());
		if (s != null && idx >= 0 && idx < s.slots.length && s.slots[idx] == thorn) return;
		ServerPlayerEntity player = sw.getServer().getPlayerManager().getPlayer(oid.get());
		if (player == null) return;
		if (player.getWorld() != sw || !canStoreThorns(player)) { thorn.discard(); return; }
		s = getOrCreate(player);
		thorn.setOwner(player); // 恢复 ProjectileEntity 的伤害归属，含同 UUID 重生后的新实例。
		cleanupSlots(player, s);
		idx = emptySlot(s, idx);
		if (idx < 0) { thorn.discard(); return; }
		thorn.setSlot(idx);
		s.store(thorn);
		onThornAvailable(player);
	}

	/** 命中优先补回这发冰刺的原槽。该槽已补好时，选刚消耗的空槽，保留其余槽的进度。 */
	public static void refundThorn(ServerPlayerEntity player, int originalSlot) {
		if (!canStoreThorns(player)) return;
		State s = getOrCreate(player);
		cleanupSlots(player, s);
		int slot = emptySlot(s, originalSlot);
		if (slot >= 0) formThorn(player, s, slot);
	}

	/** 仅新生成的冰锥刷新显形时间，加载存档时不触发。 */
	private static void formThorn(ServerPlayerEntity player, State s, int slot) {
		if (fillSlot(player, s, slot, 0)) reveal(player, s);
	}

	private static boolean fillSlot(ServerPlayerEntity player, State s, int slot, int age) {
		ServerWorld sw = player.getServerWorld();
		FrostThornEntity thorn = new FrostThornEntity(sw, player);
		thorn.setSlot(slot);
		thorn.restoreHoverTicks(age);
		if (!thorn.hasLifetime()) return false;
		thorn.setHoverTransform(FrostThornEntity.hoverTarget(player, slot), FrostThornEntity.hoverYaw(player), FrostThornEntity.hoverPitch(player));
		if (!sw.spawnEntity(thorn)) return false;
		s.store(thorn);
		onThornAvailable(player);
		return true;
	}

	public static void syncGrowthTo(ServerPlayerEntity player, ServerPlayerEntity observer) {
		State s = currentState(player);
		if (s != null) s.hud.syncGrowthTo(player, observer);
	}

	private static void updateHoverPositions(ServerPlayerEntity player, State s) {
		// 佩戴项圈时恢复需七秒，汇聚期间已有的冰锥也保持显形。
		boolean visible = s.forging || s.rechargeInterval > 0 || SkillCastManager.now(player) < s.visibleUntil;
		// HOVER 态服务端不逐 tick 移动（无移动→无移动包，客户端独占每 tick 自算贴合位置，避免与延迟网络包打架致鬼畜）。
		// 仅当服务端残留位置离玩家超过 40 格（超出常规移动范围、追踪快失效且远不可见）才校正一次，维持实体在追踪范围内。
		for (int i = 0; i < s.slots.length; i++) {
			FrostThornEntity t = s.slots[i];
			if (t == null || t.isRemoved() || !t.isHover()) continue;
			t.setRevealed(visible);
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

	private static int emptySlot(State s, int preferred) {
		if (preferred >= 0 && preferred < s.slots.length && s.canRefill(preferred)) return preferred;
		int slot = -1;
		for (int i = 0; i < s.slots.length; i++) {
			if (s.canRefill(i) && (slot < 0 || s.rechargeTicks[i] < s.rechargeTicks[slot])) slot = i;
		}
		return slot;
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

	private static boolean isFrostspine(ServerPlayerEntity player) {
		return FormUtils.isForm(player, FormIdentifiers.SNOW_FOX_FROSTSPINE);
	}
}
