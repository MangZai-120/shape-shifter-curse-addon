package net.jackcooper.shapeShifterCurseAddon.entity;

import net.jackcooper.shapeShifterCurseAddon.ability.PrismPath;
import net.jackcooper.shapeShifterCurseAddon.ability.PrismPath.Bend;
import net.jackcooper.shapeShifterCurseAddon.ability.PrismSkills;
import net.jackcooper.shapeShifterCurseAddon.util.AbilityUseGuard;
import net.jackcooper.shapeShifterCurseAddon.sound.AddonSoundRange;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.entity.data.TrackedData;
import net.minecraft.entity.data.TrackedDataHandlerRegistry;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import org.joml.Vector3f;
import org.jetbrains.annotations.Nullable;
import net.minecraft.network.listener.ClientPlayPacketListener;
import net.minecraft.network.packet.Packet;
import net.minecraft.network.packet.s2c.play.EntitySpawnS2CPacket;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.jackcooper.shapeShifterCurseAddon.SscAddon;
import net.jackcooper.shapeShifterCurseAddon.balance.BalanceReader;
import net.jackcooper.shapeShifterCurseAddon.compat.FluorescentAxolotlPerks;
import net.jackcooper.shapeShifterCurseAddon.util.FormIdMigration;
import net.jackcooper.shapeShifterCurseAddon.util.FormUtils;
import net.jackcooper.shapeShifterCurseAddon.ability.FluorescentLaserAim;
import net.jackcooper.shapeShifterCurseAddon.util.EntityDisplayClock;
import net.jackcooper.shapeShifterCurseAddon.util.PowerUtils;

import java.util.UUID;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.jackcooper.shapeShifterCurseAddon.ability.FluorescentLaserManager;
import net.jackcooper.shapeShifterCurseAddon.balance.BalanceIntegration;
import net.jackcooper.shapeShifterCurseAddon.client.ClientAxolotlEntities;
import net.jackcooper.shapeShifterCurseAddon.cooldown.SkillCastManager;
import net.jackcooper.shapeShifterCurseAddon.cooldown.SkillCooldowns;
import net.minecraft.client.network.ClientPlayerEntity;

/**
 * 荧光幼灵主要技能「法阵激光」实体（自驱状态机）。
 *
 * <p>阶段：
 * <ul>
 *   <li>CHARGE（默认 100t）：玩家定身，法阵追向准星，再按对应技能键可提前收起。</li>
 *   <li>RELEASE（60t）：光柱从法阵向前延伸 48 格，每 10t 结算一次，不能手动收起。</li>
 *   <li>FADE（30t）：光柱半径缩小后随法阵消失，结束后进入冷却。</li>
 * </ul>
 * 渲染由 {@code FluorescentLaserRenderer} 负责。
 */
public class LaserBeamEntity extends Entity {
    private long cooldownCastId = -1;
    public void bindCast(long id) { cooldownCastId = id; }


	// ===== 时序 =====
	private static final int CHARGE_TICKS = 100;
	private static final int RELEASE_TICKS = 60;      // 3 秒激光
	private static final int FADE_TICKS = 30;         // 1.5 秒消退

	// ===== 几何 =====
	private static final double ARRAY_DIST = 2.0;
	private static final double BEAM_LENGTH = 48.0;    // 光柱/四线长度
	private static final double BEAM_RADIUS = 2.5;     // 光柱半径（直径 5 格）

	// ===== 海晶荧光坠增强（三连发单道视觉）=====
	private static final float ENH_BEAM_RADIUS = 0.75f;   // 增强光柱半径（原 2.5 的 30%）
	private static final float ENH_ARRAY_SCALE = 0.3f;    // 增强法阵缩到原 30%
	private static final int ENH_SHOT_TICKS = 8;          // 增强单道存活 8t（纯视觉）
	// 注：增强激光射程由 Manager.ENH_BEAM_LENGTH 管（resolveHitPoint 射线长度），实体不再单独存 ENH_LENGTH（渲染改用实时距离）

	// ===== 伤害 =====
	private static final int DAMAGE_INTERVAL = 10;      // 每 10t 结算
	private static final float DAMAGE = 40.0f;          // 普通光柱基础伤害，PvE 另计

	// 阶段 5：运行时快照读取（abilities.laser_beam；快照未初始化回退默认常量；
	// 几何 ARRAY_DIST 与装饰 ENH_ARRAY_SCALE 不迁移）
	private static final BalanceReader BAL = new BalanceReader("abilities.laser_beam");

	// ===== 同步数据（供渲染器）=====
	private static final TrackedData<Integer> PHASE = DataTracker.registerData(LaserBeamEntity.class, TrackedDataHandlerRegistry.INTEGER);       // 0 CHARGE / 1 RELEASE / 2 FADE
	private static final TrackedData<Long> PHASE_EPOCH = DataTracker.registerData(LaserBeamEntity.class, TrackedDataHandlerRegistry.LONG);
	private static final TrackedData<Integer> CHARGE_DURATION = DataTracker.registerData(LaserBeamEntity.class, TrackedDataHandlerRegistry.INTEGER);
	private static final TrackedData<Integer> OWNER_ID = DataTracker.registerData(LaserBeamEntity.class, TrackedDataHandlerRegistry.INTEGER);
	// 海晶荧光坠增强：单道视觉标记 + 发射方向（Vec3d 拆 3 个 float 同步给渲染器）
	private static final TrackedData<Boolean> ENHANCED = DataTracker.registerData(LaserBeamEntity.class, TrackedDataHandlerRegistry.BOOLEAN);
	private static final TrackedData<Float> DIR_X = DataTracker.registerData(LaserBeamEntity.class, TrackedDataHandlerRegistry.FLOAT);
	private static final TrackedData<Float> DIR_Y = DataTracker.registerData(LaserBeamEntity.class, TrackedDataHandlerRegistry.FLOAT);
	private static final TrackedData<Float> DIR_Z = DataTracker.registerData(LaserBeamEntity.class, TrackedDataHandlerRegistry.FLOAT);
	private static final TrackedData<Boolean> FIRING = DataTracker.registerData(LaserBeamEntity.class, TrackedDataHandlerRegistry.BOOLEAN);
	private static final TrackedData<Integer> ARRAYS_LEFT = DataTracker.registerData(LaserBeamEntity.class, TrackedDataHandlerRegistry.INTEGER);
	private static final TrackedData<Integer> FIRING_IDX = DataTracker.registerData(LaserBeamEntity.class, TrackedDataHandlerRegistry.INTEGER);
	// 海晶荧光坠增强：实时锁定点（准星落点，服务端每 tick 同步）——供渲染器让剩余待发射法阵预瞑转向
	private static final TrackedData<Float> LOCK_X = DataTracker.registerData(LaserBeamEntity.class, TrackedDataHandlerRegistry.FLOAT);
	private static final TrackedData<Float> LOCK_Y = DataTracker.registerData(LaserBeamEntity.class, TrackedDataHandlerRegistry.FLOAT);
	private static final TrackedData<Float> LOCK_Z = DataTracker.registerData(LaserBeamEntity.class, TrackedDataHandlerRegistry.FLOAT);

	private static final TrackedData<NbtCompound> BEND = DataTracker.registerData(LaserBeamEntity.class, TrackedDataHandlerRegistry.NBT_COMPOUND);
	private @Nullable Bend bend;

	private static final TrackedData<Vector3f> BEAM_AIM = DataTracker.registerData(LaserBeamEntity.class, TrackedDataHandlerRegistry.VECTOR3F);
	private static final TrackedData<Boolean> TOO_CLOSE = DataTracker.registerData(LaserBeamEntity.class, TrackedDataHandlerRegistry.BOOLEAN);
	private boolean warned;
	private int warningAge;
	private Vec3d beamAim = Vec3d.ZERO;
	private Vec3d previousBeamAim = Vec3d.ZERO;
	private Vec3d turnVelocity = Vec3d.ZERO;

	private enum Phase { CHARGE, RELEASE, FADE }

	private Phase phase = Phase.CHARGE;
	private int phaseTicks = 0;
	private static final int ROOT_TICKS = 8;
	private @Nullable StatusEffectInstance beamRoot;
	private UUID ownerUuid;
	private Identifier casterForm;
	private float damage = (float) BAL.d("damage", DAMAGE);
	private int releaseTicks = BAL.i("release_ticks", RELEASE_TICKS);
	private int enhFiringTicks = 0;   // 增强发射态剩余 tick

	/** 客户端渲染器粒子门控：记录本阶段 tick 已发过粒子（render 每帧调用，同 tick 多帧只放行一次，
	 *  保证粒子频率与服务端每 tick 一致；非同步字段，仅客户端使用）。 */
	public int clientParticleGate = -1;
	/** Last client-side charge particle sample, independent of the release spiral's phase clock. */
	public int clientChargeSample = -1;

	public LaserBeamEntity(EntityType<?> type, World world) {
		super(type, world);
		this.noClip = true;
	}

	public LaserBeamEntity(World world, ServerPlayerEntity owner) {
		super(SscAddon.LASER_BEAM_ENTITY, world);
		this.ownerUuid = owner.getUuid();
		setBeamAim(owner.getRotationVector().normalize());
		this.casterForm = net.onixary.shapeShifterCurseFabric.player_form.utils.FormUtils.getPlayerForm(owner).getFormID();
		this.setPosition(owner.getX(), owner.getEyeY(), owner.getZ());
		this.dataTracker.set(OWNER_ID, owner.getId());
		this.dataTracker.set(CHARGE_DURATION, FluorescentAxolotlPerks.laserChargeTicks(
				BAL.i("charge_ticks", CHARGE_TICKS), FluorescentAxolotlPerks.hasWaterMagicEfficiency(owner)));
		syncPhaseClock();
		this.noClip = true;
	}

	/** 海晶荧光坠增强：持久「待机法阵」实体——combo 期间跟随玩家、在其前方显示旋转法阵（像原激光）；
	 *  发射时 startFiring 进 8t 发射态额外画光柱。不定身/不伤害/不设 CD（由 Manager 管，combo 结束 discard）。 */
	public LaserBeamEntity(World world, ServerPlayerEntity owner, boolean enhancedStandby) {
		super(SscAddon.LASER_BEAM_ENTITY, world);
		this.ownerUuid = owner.getUuid();
		this.setPosition(owner.getX(), owner.getEyeY(), owner.getZ());
		this.dataTracker.set(OWNER_ID, owner.getId());
		this.dataTracker.set(ENHANCED, true);
		this.dataTracker.set(PHASE, 1);
		syncPhaseClock();
		this.noClip = true;
	}

	/** 发射一道：进入 8t 发射态，记录发射法阵索引 + 发射瞬间定格的世界锁定点。
	 *  激光落点固定为此世界点，法阵随玩家移动时激光始终指向它（追踪锁定，方向由渲染器/伤害按当前法阵位置实时算）。 */
	public void startFiring(int arrayIdx, Vec3d fireLock) {
		this.dataTracker.set(FIRING, true);
		this.dataTracker.set(FIRING_IDX, arrayIdx);
		this.dataTracker.set(DIR_X, (float) fireLock.x);
		this.dataTracker.set(DIR_Y, (float) fireLock.y);
		this.dataTracker.set(DIR_Z, (float) fireLock.z);
		this.enhFiringTicks = BAL.i("enh_shot_ticks", ENH_SHOT_TICKS);
	}

	public boolean isFiring() {
		return this.dataTracker.get(FIRING);
	}

	/** combo 当前剩余法阵数（渲染器据此画斜后方剩余法阵）。 */
	public void setArraysLeft(int n) {
		this.dataTracker.set(ARRAYS_LEFT, n);
	}

	public int getArraysLeft() {
		return this.dataTracker.get(ARRAYS_LEFT);
	}

	public int getFiringIdx() {
		return this.dataTracker.get(FIRING_IDX);
	}

	/** 服务端每 tick 同步的实时锁定点（准星落点），供渲染器让剩余待发射法阵预瞑转向。 */
	public void setLockPoint(Vec3d p) {
		this.dataTracker.set(LOCK_X, (float) p.x);
		this.dataTracker.set(LOCK_Y, (float) p.y);
		this.dataTracker.set(LOCK_Z, (float) p.z);
	}

	/** 锁定点（未同步时返回 null，渲染器回退朝准星）。 */
	public Vec3d getLockPoint() {
		float x = this.dataTracker.get(LOCK_X);
		float y = this.dataTracker.get(LOCK_Y);
		float z = this.dataTracker.get(LOCK_Z);
		if (x == 0f && y == 0f && z == 0f) return null;
		return new Vec3d(x, y, z);
	}

	@Override
	protected void initDataTracker() {
		this.dataTracker.startTracking(PHASE, 0);
		this.dataTracker.startTracking(PHASE_EPOCH, EntityDisplayClock.UNSET);
		this.dataTracker.startTracking(CHARGE_DURATION, CHARGE_TICKS);
		this.dataTracker.startTracking(OWNER_ID, 0);
		this.dataTracker.startTracking(ENHANCED, false);
		this.dataTracker.startTracking(DIR_X, 0f);
		this.dataTracker.startTracking(DIR_Y, 0f);
		this.dataTracker.startTracking(DIR_Z, 0f);
		this.dataTracker.startTracking(FIRING, false);
		this.dataTracker.startTracking(ARRAYS_LEFT, 3);
		this.dataTracker.startTracking(FIRING_IDX, 0);
		this.dataTracker.startTracking(LOCK_X, 0f);
		this.dataTracker.startTracking(LOCK_Y, 0f);
		this.dataTracker.startTracking(LOCK_Z, 0f);
		this.dataTracker.startTracking(BEAM_AIM, new Vector3f());
		this.dataTracker.startTracking(TOO_CLOSE, false);
		this.dataTracker.startTracking(BEND, new NbtCompound());
	}

	// ===== 渲染器读取 =====
	public int getPhaseId() {
		return this.dataTracker.get(PHASE);
	}

	public int getPhaseTick() {
		return this.getWorld().isClient
				? EntityDisplayClock.elapsed(this.getWorld().getTime(), this.dataTracker.get(PHASE_EPOCH))
				: phaseTicks;
	}

	/** The server counter remains authoritative; a stable phase only needs its start marker. */
	private void syncPhaseClock() {
		long epoch = this.getWorld().getTime() - phaseTicks;
		if (this.dataTracker.get(PHASE_EPOCH) != epoch) this.dataTracker.set(PHASE_EPOCH, epoch);
	}

	/** Per-cast duration, synchronized to clients and retained through entity NBT. */
	public int getChargeTicks() {
		return this.dataTracker.get(CHARGE_DURATION);
	}

	public int getTrackedOwnerId() {
		return this.dataTracker.get(OWNER_ID);
	}

	public boolean isEnhanced() {
		return this.dataTracker.get(ENHANCED);
	}

	/** 增强单道发射瞬间定格的世界锁定点（渲染器/伤害据当前法阵位置算方向与长度，实现落点固定的追踪锁定）。 */
	/** 折点使用绝对双精度坐标，避免远离世界原点后漂移。 */
	public void setBend(@Nullable Bend next) {
		if (next == null ? bend == null : next.equals(bend)) return;
		bend = next;
		NbtCompound tag = new NbtCompound();
		if (next != null) {
			putPoint(tag, "p", next.center());
			putPoint(tag, "e", next.end());
			if (next.straight() != null) putPoint(tag, "s", next.straight());
		}
		dataTracker.set(BEND, tag);
	}

	private static void putPoint(NbtCompound tag, String key, Vec3d point) {
		tag.putDouble(key+"x", point.x);
		tag.putDouble(key+"y", point.y);
		tag.putDouble(key+"z", point.z);
	}

	private static Vec3d point(NbtCompound tag, String key) {
		return new Vec3d(tag.getDouble(key+"x"),tag.getDouble(key+"y"),tag.getDouble(key+"z"));
	}

	@Override
	public void onTrackedDataSet(TrackedData<?> data) {
		super.onTrackedDataSet(data);
		if (data == TOO_CLOSE && getWorld().isClient && targetTooClose()) warningAge = age;
		if (data == BEND && getWorld().isClient) {
			NbtCompound tag = dataTracker.get(BEND);
			bend = tag.isEmpty() ? null : new Bend(point(tag,"p"), point(tag,"e"),
					tag.contains("sx") ? point(tag,"s") : null);
		}
	}

	public boolean targetTooClose() {
		return dataTracker.get(TOO_CLOSE);
	}

	public boolean flashWarning() {
		return targetTooClose() && age - warningAge < 12;
	}

	public @Nullable Bend bend() { return bend; }

	public Vec3d getFireLock() {
		return new Vec3d(this.dataTracker.get(DIR_X), this.dataTracker.get(DIR_Y), this.dataTracker.get(DIR_Z));
	}

	public float enhArrayScale() {
		return ENH_ARRAY_SCALE;
	}

	public float enhBeamRadius() {
		// 渲染器（客户端）与服务端 shotDamage（Manager 侧独立读）共用：双端一致读取
		if (BalanceIntegration.isClientThread()) {
			var s = BalanceIntegration.clientSnapshot();
			if (s != null) return (float) s.getDouble("abilities.laser_beam", "enh_beam_radius");
		}
		return (float) BAL.d("enh_beam_radius", ENH_BEAM_RADIUS);
	}

	public static double arrayDist() {
		return ARRAY_DIST;
	}

	public double beamLength() {
		// 渲染器（客户端）与服务端 beamDamage 共用：双端一致读取——
		// 客户端读客户端镜像快照，服务端读权威快照（同 MeteorSpell.maxRange 模式）
		if (BalanceIntegration.isClientThread()) {
			var s = BalanceIntegration.clientSnapshot();
			if (s != null) return s.getDouble("abilities.laser_beam", "beam_length");
		}
		return BAL.d("beam_length", BEAM_LENGTH);
	}

	/** 增强单道光柱达 24 格、碰撞盒仅 0.5，放宽视锥剔除避免离屏被 cull。 */
	@Override
	public boolean shouldRender(double distance) {
		return true;
	}

	@Override
	public Box getVisibilityBoundingBox() {
		// 增强单道光柱最长 24 格、起点在玩家斜后方，扩大可见盒避免视锥剔除导致法阵/光柱整体不渲染
		if (bend != null) {
			Box box = getBoundingBox().union(new Box(bend.center(), bend.end()));
			if (bend.straight() != null) box = box.union(new Box(bend.center(), bend.straight()));
			return box.expand(4);
		}
		if (isEnhanced()) return getBoundingBox().expand(48.0);
		return getBoundingBox().stretch(beamAim.multiply(ARRAY_DIST + beamLength())).expand(BEAM_RADIUS);
	}

	@Override
	public void tick() {
		super.tick();
		// 海晶荧光坠增强：持久「待机法阵」——combo 期间跟随玩家、前方显示旋转法阵；发射态额外画光柱 8t；由 Manager combo 结束 discard
		if (this.dataTracker.get(ENHANCED)) {
			if (this.getWorld().isClient) return;
			if (!(this.getWorld() instanceof ServerWorld sw2)) return;
			ServerPlayerEntity ownerE = getOwner(sw2);
			if (ownerE == null || ownerE.isRemoved() || ownerE.isDead() || !FormUtils.isAxolotlFluorescent(ownerE)) {
				this.discard();
				return;
			}
			this.setPosition(ownerE.getX(), ownerE.getEyeY(), ownerE.getZ());   // 跟随玩家
			phaseTicks++;
			syncPhaseClock();
			if (this.dataTracker.get(FIRING)) {
				enhFiringTicks--;
				if (enhFiringTicks <= 0) this.dataTracker.set(FIRING, false);
			}
			return;
		}
		if (this.getWorld().isClient) {
			previousBeamAim = beamAim;
			beamAim = new Vec3d(dataTracker.get(BEAM_AIM)).normalize();
			if (previousBeamAim.lengthSquared() == 0) previousBeamAim = beamAim;
			return;
		}
		if (!(this.getWorld() instanceof ServerWorld sw)) return;

		ServerPlayerEntity owner = getOwner(sw);
		if (owner == null || owner.isRemoved() || owner.isDead()
				|| !FormUtils.isAxolotlFluorescent(owner)
				|| (casterForm != null && !casterForm.equals(
					net.onixary.shapeShifterCurseFabric.player_form.utils.FormUtils.getPlayerForm(owner).getFormID()))) {
			cancelNoCd(owner);
			this.discard();
			return;
		}

		// 跟随玩家眼部（法阵在前方由 aim 计算）
		this.setPosition(owner.getX(), owner.getEyeY(), owner.getZ());

		// 定身只锁移动。施法者可以自由转头，法阵单独追向准星。
		updateRoot(owner);

		Vec3d target = owner.getRotationVector().normalize();
		double degreesPerSecond = phase == Phase.CHARGE ? 5.0 + 0.5 * MathHelper.clamp(getChargeTicks() - phaseTicks, 0, 40) : 5.0;
		var turn = FluorescentLaserAim.advance(beamAim, target, turnVelocity, degreesPerSecond);
		setBeamAim(turn.direction());
		turnVelocity = turn.angularVelocity();
		Vec3d aim = beamAim;
		Vec3d arrayPos = new Vec3d(owner.getX(), owner.getEyeY(), owner.getZ()).add(aim.multiply(ARRAY_DIST));

		if (phase != Phase.FADE) {
			setBend(PrismPath.laser(PrismSkills.lens(owner), arrayPos, aim, beamLength(), beamLength()));
			if (phaseTicks % 3 == 0) updateWarning(sw, owner, aim);
		}
		phaseTicks++;
		switch (phase) {
			case CHARGE -> tickCharge(sw, owner, aim, arrayPos);
			case RELEASE -> tickRelease(sw, owner, aim, arrayPos);
			case FADE -> tickFade(sw, owner, aim, arrayPos);
		}
		syncPhaseClock();
	}

	// 森冠鹿的盘根也用 ROOTED，原版会在同一实例上延长效果。外部定身生效期间不接管它。
	private boolean ownsRoot(StatusEffectInstance effect) {
		return effect != null && effect == beamRoot && effect.getAmplifier() == 0
				&& !effect.isInfinite() && effect.getDuration() <= ROOT_TICKS && !effect.shouldShowIcon();
	}

	private void updateRoot(ServerPlayerEntity owner) {
		var current = owner.getStatusEffect(SscAddon.ROOTED);
		if (current != null && !ownsRoot(current)) {
			beamRoot = null;
			return;
		}
		owner.addStatusEffect(new StatusEffectInstance(SscAddon.ROOTED, ROOT_TICKS, 0, false, false, false));
		beamRoot = owner.getStatusEffect(SscAddon.ROOTED);
	}

	private void releaseRoot(ServerPlayerEntity owner) {
		if (ownsRoot(owner.getStatusEffect(SscAddon.ROOTED))) owner.removeStatusEffect(SscAddon.ROOTED);
		beamRoot = null;
	}

	// 与光柱判定共用目标中心和实际朝向。前方但位于法阵之前的目标不会吃到直射。
	private void updateWarning(ServerWorld world, ServerPlayerEntity owner, Vec3d aim) {
		Vec3d eye = owner.getEyePos();
		double radius = BAL.d("beam_radius", BEAM_RADIUS);
		Box box = new Box(eye, eye.add(aim.multiply(ARRAY_DIST))).expand(radius);
		boolean close = !world.getEntitiesByClass(LivingEntity.class, box, target -> {
			if (target == owner || !target.isAttackable()) return false;
			Vec3d delta = target.getPos().add(0, target.getHeight() * .5, 0).subtract(eye);
			double along = delta.dotProduct(aim);
			return along >= 0 && along < ARRAY_DIST && delta.lengthSquared() - along * along <= radius * radius
					&& AbilityUseGuard.enemy(owner, target) && owner.canSee(target);
		}).isEmpty();
		dataTracker.set(TOO_CLOSE, close);
		if (close && !warned) {
			warned = true;
			owner.sendMessage(Text.translatable("message.ssc_addon.fluorescent_laser.too_close").formatted(Formatting.GOLD), true);
		}
	}

	private void setBeamAim(Vec3d direction) {
		previousBeamAim = beamAim.lengthSquared() == 0 ? direction : beamAim;
		beamAim = direction;
		dataTracker.set(BEAM_AIM, direction.toVector3f());
	}

	public Vec3d getBeamAim(float tickDelta) {
		if (beamAim.lengthSquared() == 0) return new Vec3d(dataTracker.get(BEAM_AIM)).normalize();
		return previousBeamAim.lerp(beamAim, tickDelta).normalize();
	}

	// ==================== LASER_STATE 去重同步 ====================
	/** 上次已同步给客户端的 laser_state 值（-1 = 尚未同步）；值不变时不重发，阶段内每 tick 重复同步是纯带宽浪费。 */
	private int lastSyncedLaserState = -1;

	private void syncLaserStateDedup(ServerPlayerEntity owner, int value) {
		if (lastSyncedLaserState == value) return;
		lastSyncedLaserState = value;
		PowerUtils.setResourceValueAndSync(owner, LASER_STATE, value);
	}

	// ==================== CHARGE ====================
	private void tickCharge(ServerWorld sw, ServerPlayerEntity owner, Vec3d aim, Vec3d arrayPos) {
		// 净化打断：取消，返还 40% CD（进 60% CD）
		if (owner.hasStatusEffect(SscAddon.PURIFIED)) {
			cancelWithInterruptCd(owner);
			AddonSoundRange.play(sw, null, owner.getX(), owner.getY(), owner.getZ(),
					SoundEvents.BLOCK_FIRE_EXTINGUISH, SoundCategory.PLAYERS, 1.0f, 1.2f);
			this.discard();
			return;
		}
		syncLaserStateDedup(owner, 1);
		int chargeTicks = getChargeTicks();

		// 蓄力音效（volume=3.0：反编译实证客户端 clamp 到 1，近处响度不变不震耳；
		// 可闻半径 16×3=48 格=光柱射程 32 格+16 格富余，OpenAL 距离线性衰减到 48 格归零）
		if (phaseTicks == 1) {
			AddonSoundRange.play(sw, null, arrayPos.x, arrayPos.y, arrayPos.z,
					SoundEvents.BLOCK_BEACON_ACTIVATE, SoundCategory.PLAYERS, 3.0f, 0.8f);
		}
		if (phaseTicks % 12 == 0) {
			float p = phaseTicks / (float) chargeTicks;
			AddonSoundRange.play(sw, null, arrayPos.x, arrayPos.y, arrayPos.z,
					SoundEvents.BLOCK_CONDUIT_AMBIENT, SoundCategory.PLAYERS, 3.0f, 0.8f + p * 0.8f);
		}

		// 四条白线由渲染器绘制（客户端，无粒子残留）；法阵核心发光粒子改为客户端渲染器按视角生成
		// （第一人称不生成、第三人称生成），避免服务端粒子无法区分视角导致第一人称被遮挡
		if (phaseTicks >= chargeTicks) {
			phase = Phase.RELEASE;
            SkillCooldowns.released(owner, FluorescentLaserManager.SKILL_ID, cooldownCastId);
			phaseTicks = 0;
			this.dataTracker.set(PHASE, 1);
			syncLaserStateDedup(owner, 2);
				// 发射音（volume=3.0：48 格可闻=射程+16，距离衰减归零；近处 clamp 到 1 不震耳）
				AddonSoundRange.play(sw, null, arrayPos.x, arrayPos.y, arrayPos.z,
						SoundEvents.ENTITY_WARDEN_SONIC_BOOM, SoundCategory.PLAYERS, 3.0f, 1.0f);
				AddonSoundRange.play(sw, null, arrayPos.x, arrayPos.y, arrayPos.z,
						SoundEvents.BLOCK_CONDUIT_ACTIVATE, SoundCategory.PLAYERS, 3.0f, 0.7f);
		}
	}

	// ==================== RELEASE ====================
	private void tickRelease(ServerWorld sw, ServerPlayerEntity owner, Vec3d aim, Vec3d arrayPos) {
		syncLaserStateDedup(owner, 2);
		// 螺旋粒子已移到客户端渲染器自绘（逐行照抄未改参数，网络包归零）
		// 伤害沿穿墙光柱的轴线按配置间隔结算。
		if (phaseTicks % BAL.i("damage_interval", DAMAGE_INTERVAL) == 0) {
			FluorescentLaserManager.damagePath(owner, arrayPos, arrayPos.add(aim.multiply(beamLength())),
					bend, BAL.d("beam_radius", BEAM_RADIUS), damage, null);
		}
		if (phaseTicks % 8 == 0) {
			AddonSoundRange.play(sw, null, arrayPos.x, arrayPos.y, arrayPos.z,
					SoundEvents.BLOCK_BEACON_AMBIENT, SoundCategory.PLAYERS, 3.0f, 1.4f);
		}
		if (phaseTicks >= releaseTicks) {
			phase = Phase.FADE;
			dataTracker.set(TOO_CLOSE, false);
			phaseTicks = 0;
			this.dataTracker.set(PHASE, 2);
			syncLaserStateDedup(owner, 3);
		}
	}

	// ==================== FADE ====================
	private void tickFade(ServerWorld sw, ServerPlayerEntity owner, Vec3d aim, Vec3d arrayPos) {
		// 螺旋粒子已移到客户端渲染器自绘（含消退期半径缩小，网络包归零）
		if (phaseTicks >= BAL.i("fade_ticks", FADE_TICKS)) {
			// 完全消失 → 进 CD、解除定身、清状态
			releaseRoot(owner);
			syncLaserStateDedup(owner, 0);
			SkillCooldowns.completed(owner,
					FluorescentLaserManager.SKILL_ID, cooldownCastId);
			AddonSoundRange.play(sw, null, arrayPos.x, arrayPos.y, arrayPos.z,
					SoundEvents.BLOCK_BEACON_DEACTIVATE, SoundCategory.PLAYERS, 3.0f, 1.0f);
			this.discard();
		}
	}

	// ==================== 四线粒子 ====================
	// ==================== 光柱螺旋粒子 ====================
        // 已移到客户端 FluorescentLaserRenderer.spawnBeamSpiralClient 自绘（逐行照抄未改参数；
        // phase/phaseTick 已 DataTracker 同步、螺旋角纯时间函数），服务端不再广播——持续粒子网络包归零。方法删除。
	// ==================== 伤害 ====================


    @Override
    public void remove(RemovalReason reason) {
        if (!isRemoved() && getWorld() instanceof ServerWorld world) {
            ServerPlayerEntity owner = getOwner(world);
            var manager = SkillCastManager.get(world);
            var cast = ownerUuid == null ? null : manager.control(ownerUuid,
                    FluorescentLaserManager.SKILL_ID);
            if (!isEnhanced() && cast != null && cast.castId == cooldownCastId) {
                manager.interrupt(cooldownCastId, world.getServer().getOverworld().getTime());
                if (owner != null) {
                    releaseRoot(owner);
                    syncLaserStateDedup(owner, 0);
                }
            }
            super.remove(reason);
            FluorescentLaserManager.onBeamRemoved(this, owner);
            return;
        }
        super.remove(reason);
    }

	// ==================== 取消/清理 ====================
	public void cancelCharge(ServerPlayerEntity owner) {
		if (phase != Phase.CHARGE || isEnhanced() || !owner.getUuid().equals(ownerUuid)
				|| owner.hasStatusEffect(SscAddon.PURIFIED)) return;
		String skill = FluorescentLaserManager.SKILL_ID;
		String tier = phaseTicks < 20 ? "cancel_early" : phaseTicks < 60 ? "cancel_mid" : "cancel_late";
		SkillCooldowns.retune(owner, skill, cooldownCastId, SkillCooldowns.extra(owner, skill, tier));
		SkillCooldowns.interruptedFull(owner, skill, cooldownCastId);
		releaseRoot(owner);
		syncLaserStateDedup(owner, 0);
		discard();
	}

	public void interruptControl(ServerPlayerEntity owner) {
		cancelNoCd(owner);
		discard();
	}

	private void cancelNoCd(ServerPlayerEntity owner) {
		if (owner != null) {
            SkillCooldowns.cancelled(owner, FluorescentLaserManager.SKILL_ID, cooldownCastId);
			releaseRoot(owner);
			syncLaserStateDedup(owner, 0);
		}
	}

	/** 被净化打断时取消：按 power JSON fail_cooldown 进 CD。 */
	private void cancelWithInterruptCd(ServerPlayerEntity owner) {
		if (owner != null) {
			releaseRoot(owner);
			syncLaserStateDedup(owner, 0);
			SkillCooldowns.failed(owner,
					FluorescentLaserManager.SKILL_ID, cooldownCastId);
		}
	}

	private ServerPlayerEntity getOwner(ServerWorld sw) {
		if (ownerUuid == null) return null;
		var server = sw.getServer();
		ServerPlayerEntity owner = server == null ? null : server.getPlayerManager().getPlayer(ownerUuid);
		if (owner != null && this.dataTracker.get(OWNER_ID) != owner.getId()) this.dataTracker.set(OWNER_ID, owner.getId());
		return owner;
	}

	/** laser_state 资源 id（0 空闲 /1 蓄力 /2 释放 /3 消退）。 */
	public static final Identifier LASER_STATE =
			new Identifier("ssc_addon", "form_axolotl_fluorescent_laser_state");

	/** Find the owner's normal laser; enhanced arrays have independent aiming. */
	@Environment(EnvType.CLIENT)
	public static LaserBeamEntity getActiveForClient(ClientPlayerEntity player) {
		return ClientAxolotlEntities.findLaser(player);
	}

	@Override
	public void writeCustomDataToNbt(NbtCompound nbt) {
		nbt.putInt("Phase", phase.ordinal());
		nbt.putInt("PhaseTicks", phaseTicks);
		nbt.putInt("ChargeTicks", getChargeTicks());
		nbt.putLong("CooldownCastId", cooldownCastId);
		if (beamAim.lengthSquared() > 0) nbt.put("BeamAim", toNbtList(beamAim.x, beamAim.y, beamAim.z));
		if (turnVelocity.lengthSquared() > 0) nbt.put("BeamTurnVelocity", toNbtList(turnVelocity.x, turnVelocity.y, turnVelocity.z));
		if (casterForm != null) nbt.putString("CasterForm", casterForm.toString());
		if (ownerUuid != null) nbt.putUuid("Owner", ownerUuid);
	}

	@Override
	public void readCustomDataFromNbt(NbtCompound nbt) {
		var savedAim = nbt.getList("BeamAim", NbtElement.DOUBLE_TYPE);
		if (savedAim.size() == 3) {
			var direction = new Vec3d(savedAim.getDouble(0), savedAim.getDouble(1), savedAim.getDouble(2));
			if (Double.isFinite(direction.lengthSquared()) && direction.lengthSquared() > 1.0e-8) setBeamAim(direction.normalize());
		}
		turnVelocity = Vec3d.ZERO;
		var savedVelocity = nbt.getList("BeamTurnVelocity", NbtElement.DOUBLE_TYPE);
		if (savedAim.size() == 3 && savedVelocity.size() == 3) {
			var v = new Vec3d(savedVelocity.getDouble(0), savedVelocity.getDouble(1), savedVelocity.getDouble(2));
			if (Double.isFinite(v.lengthSquared()) && v.length() <= Math.toRadians(25.0 / 20) + 1e-9)
				turnVelocity = v.subtract(beamAim.multiply(v.dotProduct(beamAim)));
		}
		int p = nbt.contains("Phase") ? nbt.getInt("Phase") : 0;
		phase = Phase.values()[MathHelper.clamp(p, 0, Phase.values().length - 1)];
		phaseTicks = nbt.contains("PhaseTicks") ? nbt.getInt("PhaseTicks") : 0;
		this.dataTracker.set(PHASE, phase.ordinal());
		syncPhaseClock();
		this.dataTracker.set(CHARGE_DURATION, Math.max(1, nbt.contains("ChargeTicks")
				? nbt.getInt("ChargeTicks") : BAL.i("charge_ticks", CHARGE_TICKS)));
		if (nbt.contains("CooldownCastId")) cooldownCastId = nbt.getLong("CooldownCastId");
		if (nbt.contains("CasterForm")) casterForm = FormIdMigration.canonical(Identifier.tryParse(nbt.getString("CasterForm")));
		if (nbt.containsUuid("Owner")) ownerUuid = nbt.getUuid("Owner");
	}

	@Override
	public Packet<ClientPlayPacketListener> createSpawnPacket() {
		return new EntitySpawnS2CPacket(this);
	}

	@Override
	public boolean isCollidable() {
		return false;
	}

	@Override
	public boolean canHit() {
		return false;
	}
}
