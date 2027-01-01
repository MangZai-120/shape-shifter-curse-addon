package net.jackcooper.shapeShifterCurseAddon.entity;

import net.jackcooper.shapeShifterCurseAddon.sound.AddonSoundRange;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.entity.data.TrackedData;
import net.minecraft.entity.data.TrackedDataHandlerRegistry;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.projectile.ProjectileEntity;
import net.minecraft.entity.projectile.ProjectileUtil;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.network.listener.ClientPlayPacketListener;
import net.minecraft.network.packet.Packet;
import net.minecraft.network.packet.s2c.play.EntitySpawnS2CPacket;
import net.minecraft.network.packet.s2c.play.PlaySoundFromEntityS2CPacket;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.registry.Registries;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.jackcooper.shapeShifterCurseAddon.SscAddon;
import net.jackcooper.shapeShifterCurseAddon.balance.BalanceReader;
import net.jackcooper.shapeShifterCurseAddon.util.FormIdentifiers;
import net.jackcooper.shapeShifterCurseAddon.util.FormUtils;
import net.jackcooper.shapeShifterCurseAddon.util.SkillAim;
import net.jackcooper.shapeShifterCurseAddon.util.WhitelistUtils;
import net.jackcooper.shapeShifterCurseAddon.ability.FrostSpikeManager;
import net.jackcooper.shapeShifterCurseAddon.ability.snowfox.SnowMemorySkills;

import java.util.Optional;
import java.util.UUID;
import net.jackcooper.shapeShifterCurseAddon.item.FrostSpineCollarItem;
import net.minecraft.block.FluidBlock;

/**
 * 环绕、悬停和飞行共用一个冰锥实体类型。服务端处理寿命、追踪和碰撞，
 * 客户端跟随环绕槽并按同步速度显示飞行轨迹。
 */
public class FrostThornEntity extends ProjectileEntity {

	public static final int STATE_HOVER = 0;
	public static final int STATE_FLY = 1;
	private static final int STATE_SUSPENDED = 2;
	private static final int STATE_DRAW = 3;
	private static final int DRAW_TICKS = 2;
	private int launchAge;
	private float previousVisibility, visibility;
	private static final BalanceReader MARK = new BalanceReader("abilities.frost_hunt_mark");
	private static final BalanceReader SUSPEND = new BalanceReader("abilities.suspended_thorn");
	private static final int TRACKING_TICKS = 60;
	private static final double TURN_RATE = 0.32;
	private static final double SUSPENDED_SPEED = 2.4, SUSPENDED_RANGE = 40.0;
	private static final float SUSPENDED_DAMAGE = 10.0f;
	private long suspendedAt = -1;
	private boolean suspendedShot;
	private boolean guided;
	private LivingEntity trackedPrey;
	private Vec3d clientAnchor;
	private int clientReturnStart;

	private static final TrackedData<Integer> STATE = DataTracker.registerData(FrostThornEntity.class, TrackedDataHandlerRegistry.INTEGER);
	private static final TrackedData<Integer> STAGE = DataTracker.registerData(FrostThornEntity.class, TrackedDataHandlerRegistry.INTEGER);
	// 环绕 slot 索引 + 主人 UUID：供客户端 HOVER 态按本地玩家自算贴合位置（平滑跟手，不依赖网络包跳位）
	private static final TrackedData<Integer> SLOT = DataTracker.registerData(FrostThornEntity.class, TrackedDataHandlerRegistry.INTEGER);
	private static final TrackedData<Optional<UUID>> OWNER_UUID = DataTracker.registerData(FrostThornEntity.class, TrackedDataHandlerRegistry.OPTIONAL_UUID);
	private static final TrackedData<Float> VEL_X = DataTracker.registerData(FrostThornEntity.class, TrackedDataHandlerRegistry.FLOAT);
	private static final TrackedData<Float> VEL_Y = DataTracker.registerData(FrostThornEntity.class, TrackedDataHandlerRegistry.FLOAT);
	private static final TrackedData<Float> VEL_Z = DataTracker.registerData(FrostThornEntity.class, TrackedDataHandlerRegistry.FLOAT);
	// 强化等级（凝棘）：0=普通冰刺；>=1=强化直飞冰锥（消耗 N 个环绕冰锥凝成），同步客户端用于渲染放大
	private static final TrackedData<Integer> LEVEL = DataTracker.registerData(FrostThornEntity.class, TrackedDataHandlerRegistry.INTEGER);
	// 只在攻击窗口的边界同步，观察者中途加入也能读到正确状态。
	private static final TrackedData<Boolean> REVEALED = DataTracker.registerData(FrostThornEntity.class, TrackedDataHandlerRegistry.BOOLEAN);

	private static final double SPEED = 0.8;          // 16 格/秒
	private static final double STRAIGHT_DIST = 16.0; // 16 格内直线，之后下坠
	private static final double GRAVITY = 0.03;       // 16 格后每 tick 竖直衰减
	private static final int MAX_FLY_TICKS = 100;     // 5 秒超时自毁
	private static final int MAX_HOVER_TICKS = 1200;  // 60 秒存在时间
	private static final double MAX_FLY_DIST = 128.0; // 最远飞行 128 格
	private static final float DAMAGE = 8.0f;
	private static final double CONVERGE = 0.6;       // 向准星射线靠拢的弯曲强度（越大越急弯）
	private static final double CONVERGE_DONE = 0.35; // 靠拢完成阈值（格），汇入射线后转直飞
	// ===== 凝棘强化直飞=====
	private static final int ENHANCED_MAX_FLY_TICKS = 200;  // 10 秒后自动消失（无距离销毁、无下坠）
	private static final float ENHANCED_BASE_DAMAGE = 8.0f; // 每消耗一个冰锥 +100%：伤害 = 8×(1+level)
	// 强化冰锥专用并线参数：并线路程 ≈ 初始偏差/弯曲强度（与速度无关）。大冰锥从头顶出发偏差约 0.5~1 格，
	// 用低弯曲强度把弧线拉长到约 9 格（偏转角仅 ~3.4°，平缓滑入准星线，用距离换视觉效果，防近处猛拐）；
	// 阈值收紧到 0.1 格——主技能 0.35 格残差对小冰锥看不出来，大冰锥会肉眼可见「没在射线上」
	private static final double ENHANCED_CONVERGE = 0.06;
	private static final double ENHANCED_CONVERGE_DONE = 0.1;
	private static final int FLIGHT_SOUND_DELAY = 17;
	private static final int FLIGHT_SOUND_INTERVAL = 7;  // 飞行中每 7 tick 播一次高速划破空气音（连续呼啸）

	// 阶段 5：服务端权威快照读取（快照未初始化回退默认常量）；物理插值（GRAVITY/CONVERGE 系列）与
	// 环绕摆位（HOVER_*/SLOT_*/MAX_THORN_TURN）不在 schema，保持常量直读
	private static final BalanceReader BAL = new BalanceReader("abilities.frost_thorn");

	// ===== 环绕几何（锺点参照雪狐 FeralBody 胸部方块：背部竖直面 150° 开屏，服务端 / 客户端共用一套计算） =====
	private static final double HOVER_RADIUS = 0.7;
	private static final double HOVER_HEIGHT = 0.45;
	private static final double BACK_DIST = 0.25;    // 扇形圆心沿背后方向的偏移
	/** 冰锥与身体朝向平行，尖朝头部所指方向，水平/垂直最多各沿这条平行线偏转此角度。 */
	private static final float MAX_THORN_TURN = 45f;
	/** 5 个 slot 的仰角（度）：上→左→右→左上→右上；扇形以正上为中心对称跨 150°（间隔 37.5°）。 */
	private static final double[] SLOT_ELEV = {90, 15, 15, 52.5, 52.5};
	/** 5 个 slot 的左右符号（沿玩家左手方向为正）：上=0、左=+1、右=-1、左上=+1、右上=-1。 */
	private static final int[] SLOT_SIDE = {0, 1, -1, 1, -1};

	private int hoverTicks = 0;
	private int flyTicks = 0;
	private Vec3d flyStart;
	private Vec3d rayOrigin;              // 发射瞬间的准星射线起点（玩家眼睛）
	private Vec3d rayDir;                 // 发射瞬间的准星射线方向（归一化）
	private boolean converging = false;   // 是否处于向准星射线靠拢阶段
	private double enhancedSpeed = BAL.d("speed", SPEED); // 凝棘强化冰锥飞行速度（converging 靠拢/直飞共用；真正发射时在 launchEnhanced 重读快照）

	public FrostThornEntity(EntityType<? extends FrostThornEntity> type, World world) {
		super(type, world);
	}

	public FrostThornEntity(World world, PlayerEntity owner) {
		super(SscAddon.FROST_THORN_ENTITY, world);
		this.setOwner(owner);
		this.dataTracker.set(OWNER_UUID, Optional.of(owner.getUuid()));
		this.setPosition(owner.getX(), owner.getEyeY(), owner.getZ());
	}

	@Override
	protected void initDataTracker() {
		this.dataTracker.startTracking(STATE, STATE_HOVER);
		this.dataTracker.startTracking(STAGE, 0);
		this.dataTracker.startTracking(SLOT, 0);
		this.dataTracker.startTracking(OWNER_UUID, Optional.empty());
		this.dataTracker.startTracking(VEL_X, 0.0f);
		this.dataTracker.startTracking(VEL_Y, 0.0f);
		this.dataTracker.startTracking(VEL_Z, 0.0f);
		this.dataTracker.startTracking(LEVEL, 0);
		this.dataTracker.startTracking(REVEALED, false);
	}

	public int getState() { return this.dataTracker.get(STATE); }
	public int getStage() { return this.dataTracker.get(STAGE); }
	/** 强化等级：0=普通冰刺，>=1=凝棘强化冰锥（渲染放大 + 命中伤害用）。 */
	public int getLevel() { return this.dataTracker.get(LEVEL); }
	public int getHoverTicks() {
		if (!isSuspended() || suspendedAt < 0) return hoverTicks;
		return hoverTicks + (int) Math.max(0, getWorld().getTime() - suspendedAt);
	}
	/** One accepted ice spell spends lifespan once, including a final full discount from a nearly expired thorn. */
	public int spendHoverLifetime(int ticks) {
		if(getWorld().isClient||isRemoved()||!isHover()||ticks<=0)return 0;
		int maximum=BAL.i("max_hover_ticks",MAX_HOVER_TICKS);
		int spent=Math.min(ticks,Math.max(0,maximum-hoverTicks));
		hoverTicks=(int)Math.min(maximum,(long)hoverTicks+ticks);
		if(hoverTicks>=maximum)shatter();else updateStage();
		return spent;
	}
	public boolean isHover() { return getState() == STATE_HOVER; }
	public void setSlot(int slot) { this.dataTracker.set(SLOT, slot); }
	public int getSlot() { return this.dataTracker.get(SLOT); }
	public void setRevealed(boolean visible) {
		if (dataTracker.get(REVEALED) != visible) dataTracker.set(REVEALED, visible);
	}

	public float modelScale(float tickDelta) {
		if (getState() == STATE_FLY || isSuspended()) return 1.0f;
		return MathHelper.lerp(tickDelta, previousVisibility, visibility);
	}

	/** 主人 UUID（DataTracker，重载后由 NBT 恢复）——客户端跟随 / 服务端自认领都用它找回主人。 */
	public Optional<UUID> getOwnerUuid() { return this.dataTracker.get(OWNER_UUID); }
	/** 重进重建时恢复已存在 tick（阶段材质/剩余寿命延续退出前状态）。 */
	public void restoreHoverTicks(int ticks) {
		this.hoverTicks = Math.max(0, ticks);
		updateStage();
	}

	/** 环绕目标位置（服务端 / 客户端共用同一套几何）：背部竖直面 150° 开屏。 */
	public static Vec3d hoverTarget(LivingEntity owner, int slot) {
		float bodyYaw = owner.bodyYaw;
		double bodyRad = Math.toRadians(bodyYaw);
		// MC 水平朝向 facing=(-sin,0,cos)，背后=(sin,0,-cos)；左侧方向 left=(cos,0,sin)
		double centerX = owner.getX() + Math.sin(bodyRad) * BACK_DIST;
		double centerZ = owner.getZ() - Math.cos(bodyRad) * BACK_DIST;
		double centerY = owner.getY() + HOVER_HEIGHT;
		double leftX = Math.cos(bodyRad);
		double leftZ = Math.sin(bodyRad);
		double th = Math.toRadians(SLOT_ELEV[slot]);
		double a = SLOT_SIDE[slot] * Math.cos(th);
		double b = Math.sin(th);
		return new Vec3d(centerX + leftX * a * HOVER_RADIUS, centerY + b * HOVER_RADIUS, centerZ + leftZ * a * HOVER_RADIUS);
	}

	/** 环绕朝向（水平）：与身体朝向平行，尖朝头部所指方向，最多偏 ±MAX_THORN_TURN。 */
	public static float hoverYaw(LivingEntity owner) {
		float headDelta = MathHelper.wrapDegrees(owner.headYaw - owner.bodyYaw);
		return owner.bodyYaw + MathHelper.clamp(headDelta, -MAX_THORN_TURN, MAX_THORN_TURN);
	}

	/** 环绕朝向（垂直）：尖随头部俯仰抬起/压低，最多偏 ±MAX_THORN_TURN。 */
	public static float hoverPitch(LivingEntity owner) {
		return MathHelper.clamp(owner.getPitch(), -MAX_THORN_TURN, MAX_THORN_TURN);
	}

	/** 回收时逻辑槽位立即恢复，渲染在六刻内从悬点滑回。 */
	public Vec3d returnOffset(float tickDelta) {
		if (clientAnchor == null || !isHover()) return Vec3d.ZERO;
		double remaining = MathHelper.clamp(1.0 - (age - clientReturnStart + tickDelta) / 6.0, 0.0, 1.0);
		return clientAnchor.subtract(getPos()).multiply(remaining * remaining);
	}

	private void hoverFollowClient() {
		Optional<UUID> oid = this.dataTracker.get(OWNER_UUID);
		if (oid.isEmpty()) return;
		PlayerEntity p = this.getWorld().getPlayerByUuid(oid.get());
		if (p == null) return;
		// 先同步 prev 位置/朝向再写入新值（渲染用 lerp(prev, cur, tickDelta)）：
		// 防服务端 40 格校正的瞬移包造成「从旧位置到新位置」的一帧插值拖影闪现，也保证朝向变化平滑插值
		this.prevX = this.getX();
		this.prevY = this.getY();
		this.prevZ = this.getZ();
		this.prevYaw = this.getYaw();
		this.prevPitch = this.getPitch();
		if (clientAnchor != null && age - clientReturnStart >= 6) clientAnchor = null;
		Vec3d target = hoverTarget(p, getSlot());
		this.setPosition(target.x, target.y, target.z);
		// 钉死渲染插值源：trackedPos 是 EntityRenderer 平移/lerp 的唯一数据源，
		// 若不重置，服务器同步包（生成位/校正位等旧值）会周期性喂入缓冲、逐帧向旧位逼近，
		// 与本地自算位置打架——表现为冰锥周期性「自后向前蹿一下」。用公开 API 更新插值源。
		this.updateTrackedPosition(target.x, target.y, target.z);
		if (clientAnchor != null && age == clientReturnStart) {
			prevX = target.x;
			prevY = target.y;
			prevZ = target.z;
		}
		this.setYaw(hoverYaw(p));
		this.setPitch(hoverPitch(p));
		previousVisibility = visibility;
		if (dataTracker.get(REVEALED) || getState() == STATE_DRAW) {
			visibility = Math.min(1.0f, visibility + 1.0f / DRAW_TICKS);
		} else {
			visibility = Math.max(0.0f, visibility - 0.25f);
		}
	}

	public void setHoverTransform(Vec3d pos, float yaw, float pitch) {
		this.setPosition(pos.x, pos.y, pos.z);
		this.setYaw(yaw); this.prevYaw = yaw;
		this.setPitch(pitch); this.prevPitch = pitch;
	}

	public boolean isSuspended() {
		return getState() == STATE_SUSPENDED;
	}

	public static double suspendedRange() {
		return SUSPEND.d("straight_dist", SUSPENDED_RANGE);
	}

	public int remainingHoverTicks() {
		return Math.max(0, BAL.i("max_hover_ticks", MAX_HOVER_TICKS) - getHoverTicks());
	}

	public boolean hasLifetime() {
		return remainingHoverTicks() > 0;
	}

	public void suspend(Vec3d position, Vec3d direction, int usedTicks) {
		setPosition(position);
		updateRotationFromVelocity(direction);
		restoreHoverTicks(usedTicks);
		suspendedAt = getWorld().getTime();
		dataTracker.set(STATE, STATE_SUSPENDED);
	}

	public void returnToSlot(ServerPlayerEntity owner, int slot) {
		restoreHoverTicks(getHoverTicks());
		setSlot(slot);
		setHoverTransform(hoverTarget(owner, slot), hoverYaw(owner), hoverPitch(owner));
		dataTracker.set(STATE, STATE_HOVER);
	}

	/** 起手先让整排冰锥显形。方向和猎物取按键时的值，出发点跟随玩家至离身。 */
	public void prepareLaunch(ServerPlayerEntity owner, LivingEntity prey) {
		rayDir = owner.getRotationVector();
		trackedPrey = prey;
		launchAge = age + DRAW_TICKS;
		dataTracker.set(STATE, STATE_DRAW);
	}

	private void tickDraw(Entity owner) {
		if (!(owner instanceof ServerPlayerEntity player) || player.isRemoved() || !player.isAlive()
				|| player.isSpectator() || !FormUtils.isForm(player, FormIdentifiers.SNOW_FOX_FROSTSPINE)
				|| rayDir == null) {
			discard();
			return;
		}
		if (age < launchAge) return;
		setHoverTransform(hoverTarget(player, getSlot()), hoverYaw(player), hoverPitch(player));
		if (trackedPrey != null && (trackedPrey.getWorld() != getWorld() || !SnowMemorySkills.enemy(player, trackedPrey))) {
			trackedPrey = null;
		}
		launchAlongRay(player.getEyePos(), rayDir, rayDir, BAL.d("speed", SPEED), trackedPrey);
		AddonSoundRange.playIncludingSource(player, SoundEvents.BLOCK_AMETHYST_BLOCK_HIT, 0.9f, 1.4f);
	}

	public void launchEnhanced(Vec3d origin, Vec3d dir, int level, Vec3d rayOrigin, Vec3d rayDir, LivingEntity prey) {
		dataTracker.set(LEVEL, Math.max(1, level));
		setPosition(origin);
		enhancedSpeed = BAL.d("speed", SPEED) * (1.0 + 0.5 * level);
		launchAlongRay(rayOrigin, rayDir, dir, enhancedSpeed, prey);
	}

	public void launchSuspended(Vec3d direction, LivingEntity prey) {
		suspendedShot = true;
		launchAlongRay(getPos(), direction, direction, SUSPEND.d("speed", SUSPENDED_SPEED), prey);
	}

	private void launchAlongRay(Vec3d origin, Vec3d direction, Vec3d initial, double speed, LivingEntity prey) {
		dataTracker.set(STATE, STATE_FLY);
		flyStart = getPos();
		flyTicks = 0;
		rayOrigin = origin;
		rayDir = direction.normalize();
		converging = prey == null && !suspendedShot;
		// 发射时锁定猎物。后续印记消失或改换目标都不改变在途冰锥。
		trackedPrey = prey;
		guided = prey != null;
		Vec3d aim = guided ? prey.getBoundingBox().getCenter().subtract(flyStart) : initial;
		if (aim.lengthSquared() < 1.0e-8) aim = initial;
		syncVelocity(aim.normalize().multiply(speed));
		updateRotationFromVelocity(getVelocity());
	}

	public void redirect(Vec3d velocity) {
		dataTracker.set(OWNER_UUID, Optional.of(getOwner().getUuid()));
		trackedPrey = null;
		guided = false;
		converging = false;
		syncVelocity(velocity);
		updateRotationFromVelocity(velocity);
	}

	private void syncVelocity(Vec3d velocity) {
		setVelocity(velocity);
		dataTracker.set(VEL_X, (float) velocity.x);
		dataTracker.set(VEL_Y, (float) velocity.y);
		dataTracker.set(VEL_Z, (float) velocity.z);
	}

	private void steerToPrey() {
		if (trackedPrey == null) return;
		if (flyTicks > MARK.i("tracking_ticks", TRACKING_TICKS) || trackedPrey.isRemoved()
				|| trackedPrey.getWorld() != getWorld() || !(getOwner() instanceof ServerPlayerEntity owner)
				|| !SnowMemorySkills.enemy(owner, trackedPrey)) {
			trackedPrey = null;
			return;
		}
		Vec3d toward = trackedPrey.getBoundingBox().getCenter().subtract(getPos()).normalize();
		Vec3d velocity = getVelocity();
		syncVelocity(LunarSpiritBoltEntity.steer(velocity, toward, MARK.d("turn_rate", TURN_RATE), velocity.length()));
	}

	private void updateRotationFromVelocity(Vec3d v) {
		// 渲染器绕 Y(+yaw)/X(+pitch) 旋转且模型尖朝 +Z：yaw/pitch 取负号才能让尖端指向速度方向
		double horiz = Math.sqrt(v.x * v.x + v.z * v.z);
		this.setYaw((float) (MathHelper.atan2(-v.x, v.z) * (180.0 / Math.PI)));
		this.setPitch((float) (MathHelper.atan2(-v.y, horiz) * (180.0 / Math.PI)));
	}

	/**
	 * 客户端 FLY 态：忽略服务端 move/rotate 跟踪包（位置 + 朝向全部以本地外推为唯一权威）。
	 *
	 * <p>反编译 {@code EntityTrackerEntry} 实证：服务端每 tick 发的 rotate 包携带的是上一 tick 的朝向
	 * （网络延迟 1~3t + 256 级量化），基类 {@code updateTrackedPositionAndAngles} 对非生物实体是
	 * 无插值的直接 setRotation——网络旧值与本地按速度自算的新朝向每 tick 相互拉锯，
	 * 弯曲段（向准星射线靠拢，yaw 逐 tick 大变）被放大成「旋转着飞」。
	 * 位置/速度经 DataTracker 全精度每 tick 同步（VEL_X/Y/Z），本地外推已自洽，忽略跟踪包即可根治。</p>
	 */
	@Override
	public void updateTrackedPositionAndAngles(double x, double y, double z, float yaw, float pitch, int interpolationSteps, boolean interpolate) {
		if (this.getWorld().isClient && getState() == STATE_FLY) return; // FLY 态：外推权威，忽略网络包
		super.updateTrackedPositionAndAngles(x, y, z, yaw, pitch, interpolationSteps, interpolate);
	}

	@Override
	public void updateTrackedHeadRotation(float yaw, int interpolationSteps) {
		if (this.getWorld().isClient && getState() == STATE_FLY) return;
		super.updateTrackedHeadRotation(yaw, interpolationSteps);
	}

	@Override
	public void tick() {
		super.tick();
		if (this.getWorld().isClient) {
			// 客户端外推 FLY 位置（用 DataTracker 全精度速度覆盖被生成包截断的 velocity）
			if (getState() == STATE_FLY) {
				Vec3d v = new Vec3d(dataTracker.get(VEL_X), dataTracker.get(VEL_Y), dataTracker.get(VEL_Z));
				// 速度数据包比生成包晚到 1~2 tick：未到前 VEL 为初始 0，若照常更新会把朝向 atan2(0,0)=0 归零，
				// 数据到达后跳回正确朝向 → 起飞瞬间「先甩头再归位」。未到前不动不转，保持生成包携带的正确姿态。
				if (v.lengthSquared() > 1.0e-8) {
					this.setVelocity(v.x, v.y, v.z);
					this.prevYaw = getYaw(); this.prevPitch = getPitch();
					this.setPosition(getX() + v.x, getY() + v.y, getZ() + v.z);
					// 朝向与速度同步：客户端按与服务端同款公式自算，平滑贴合轨迹（单/多人一致）
					updateRotationFromVelocity(v);
				}
			} else if (isSuspended()) {
				clientAnchor = getPos();
				clientReturnStart = age + 1;
				if (age % 3 == 0) getWorld().addParticle(ParticleTypes.SNOWFLAKE, getX(), getY(), getZ(), 0, 0.01, 0);
			} else {
				hoverFollowClient();  // HOVER 态：按本地玩家自算贴合，平滑跟手
			}
			return;
		}
		// 已发射的冰锥不在环绕槽内，主人换世界后也不能继续用旧坐标结算命中。
		Entity owner = getOwner();
		if (owner != null && owner.getWorld() != getWorld()) {
			discard();
			return;
		}
		if (isSuspended()) {
			// 寿命由世界时间推进，回收与发射由持有本次施放的服务端玩家决定。
			if (suspendedAt < 0) discard();
			else updateStage();
			return;
		}
		// 重载的飞行残留没有起点；区块重载的环绕冰锥则仍可由 adopt 恢复。
		if (getState() == STATE_FLY && (this.flyStart == null || owner == null)) {
			this.discard();
			return;
		}
		// 净化消除：主人被 SP 悦灵净化 → 无论环绕 / 飞行都碎裂（owner 引用在下方 adopt 中恢复）
		if (owner instanceof ServerPlayerEntity op && op.hasStatusEffect(SscAddon.PURIFIED)) {
			shatter();
			return;
		}
		if (getState() == STATE_DRAW) {
			tickDraw(owner);
		} else if (isHover()) {
			hoverTicks++;
			// 自动补锥后，在水边闲置也会周期性到期。自然消融不触发攻击的碎裂结冰。
			if (!hasLifetime()) { discard(); return; }
			updateStage();
			// 重进游戏自找回：ProjectileEntity 的 owner 不写 NBT、管理器静态状态也不持久化，
			// 重载后环绕冰锥成孤儿——用 OWNER_UUID 找回主人并重新挂进管理器（幂等，已认领则跳过）
			FrostSpikeManager.adopt(this);
		} else {
			tickFly();
		}
	}

	private void updateStage() {
		int used = getHoverTicks();
		int stage = used < 400 ? 0 : (used < 800 ? 1 : 2);
		if (this.dataTracker.get(STAGE) != stage) this.dataTracker.set(STAGE, stage);
	}

	private void tickFly() {
		flyTicks++;
		steerToPrey();
		// 凝棘强化冰锥：从法阵中央弯曲汇入准星射线（同主技能），汇入后直飞（无下坠、无距离销毁），10 秒后消失；飞行中持续播高速划破空气音
		if (getLevel() > 0) {
			Vec3d ev = this.getVelocity();
			if (converging && rayDir != null) {
				// 真正并入准星中线（垂足靠拢）：朝射线上最近点偏转，横向偏差收敛到阈值后沿准星线直飞。
				// 强化冰锥用低弯曲强度（ENHANCED_CONVERGE）：弧线拉长约 9 格平缓滑入，防近处猛拐；
				// 阈值收紧 0.1 格，大冰锥最终弹道与准星线重合（残差肉眼不可见）
				Vec3d pos = this.getPos();
				double t = Math.max(0.0, pos.subtract(rayOrigin).dotProduct(rayDir));
				Vec3d proj = rayOrigin.add(rayDir.multiply(t));
				Vec3d lateral = proj.subtract(pos);
				if (lateral.length() < ENHANCED_CONVERGE_DONE) {
					converging = false;
					ev = rayDir.multiply(enhancedSpeed);
				} else {
					Vec3d cdir = rayDir.add(lateral.normalize().multiply(ENHANCED_CONVERGE)).normalize();
					ev = cdir.multiply(enhancedSpeed);
				}
				syncVelocity(ev);
			}
			if (hitOnPath()) return;
			this.prevYaw = getYaw(); this.prevPitch = getPitch();
			this.setPosition(getX() + ev.x, getY() + ev.y, getZ() + ev.z);
			updateRotationFromVelocity(ev);
			if (this.getWorld() instanceof ServerWorld sw) {
				sw.spawnParticles(ParticleTypes.SNOWFLAKE, getX(), getY(), getZ(), 3, 0.08, 0.08, 0.08, 0.0);
				// 先留出凝棘发射音的尾声，远距离飞行再接续风声。
				if (flyTicks >= FLIGHT_SOUND_DELAY && (flyTicks - FLIGHT_SOUND_DELAY) % FLIGHT_SOUND_INTERVAL == 0) {
					// 高速划破空气音：用 FromEntity 包让声源跟随冰锥移动（非钉在播放坐标）
					RegistryEntry<SoundEvent> entry = Registries.SOUND_EVENT.getEntry(SoundEvents.ITEM_TRIDENT_RIPTIDE_3);
					PlaySoundFromEntityS2CPacket pkt = AddonSoundRange.trackingPacket(entry, SoundCategory.PLAYERS, this, 0.8f, 1.0f, this.random.nextLong());
					for (ServerPlayerEntity p : sw.getPlayers()) {
						if (p.squaredDistanceTo(this) < 64.0 * 64.0) p.networkHandler.sendPacket(pkt);
					}
				}
			}
			if (flyTicks > BAL.i("enhanced_max_fly_ticks", ENHANCED_MAX_FLY_TICKS)) { this.discard(); }
			return;
		}
		Vec3d v = this.getVelocity();
		if (converging && rayDir != null) {
			double speed = BAL.d("speed", SPEED);
			// 向发射瞬间的准星射线自然靠拢：速度方向 = 射线方向 + 指向射线垂足的横向分量（随靠近而减小）
			Vec3d pos = this.getPos();
			double t = Math.max(0.0, pos.subtract(rayOrigin).dotProduct(rayDir));
			Vec3d proj = rayOrigin.add(rayDir.multiply(t));
			Vec3d lateral = proj.subtract(pos);
			if (lateral.length() < CONVERGE_DONE) {
				// 已汇入射线 → 转直飞，从此点重新起算 16 格直线
				converging = false;
				v = rayDir.multiply(speed);
				this.flyStart = pos;
			} else {
				Vec3d dir = rayDir.add(lateral.normalize().multiply(CONVERGE)).normalize();
				v = dir.multiply(speed);
			}
			syncVelocity(v);
		} else if (!guided) {
			double straightDist = suspendedShot ? suspendedRange() : BAL.d("straight_dist", STRAIGHT_DIST);
			if (this.squaredDistanceTo(flyStart) > straightDist * straightDist) {
				v = new Vec3d(v.x, v.y - GRAVITY, v.z);
				this.setVelocity(v);
				this.dataTracker.set(VEL_Y, (float) v.y);
			}
		}
		if (hitOnPath()) return;
		this.prevYaw = getYaw(); this.prevPitch = getPitch();
		this.setPosition(getX() + v.x, getY() + v.y, getZ() + v.z);
		updateRotationFromVelocity(v);
		if (this.getWorld() instanceof ServerWorld sw) {
			sw.spawnParticles(ParticleTypes.SNOWFLAKE, getX(), getY(), getZ(), 2, 0.05, 0.05, 0.05, 0.0);
		}
		double maxFlyDist = BAL.d("max_fly_dist", MAX_FLY_DIST);
		if (this.squaredDistanceTo(flyStart) > maxFlyDist * maxFlyDist || flyTicks > BAL.i("max_fly_ticks", MAX_FLY_TICKS)) discard();
	}

	// 按本刻转向或下坠后的实际位移扫掠，碎裂音效、粒子和结冰都以撞击点为中心。
	private boolean hitOnPath() {
		HitResult hit = ProjectileUtil.getCollision(this, this::canHit);
		if (hit.getType() == HitResult.Type.MISS) return false;
		setPosition(SkillAim.projectileContact(this, hit));
		onCollision(hit);
		return isRemoved();
	}

	@Override
	protected void onEntityHit(EntityHitResult hitResult) {
		super.onEntityHit(hitResult);
		if (this.getWorld().isClient) return;
		if (getState() != STATE_FLY) return;
		if (!(getOwner() instanceof ServerPlayerEntity owner) || owner.getWorld() != getWorld()
				|| hitResult.getEntity().getWorld() != getWorld()) {
			discard();
			return;
		}
		float dmg = suspendedShot ? (float) SUSPEND.d("damage", SUSPENDED_DAMAGE) : getLevel() > 0
				? (float) BAL.d("enhanced_base_damage", ENHANCED_BASE_DAMAGE) * (1 + getLevel())
				: (float) BAL.d("damage", DAMAGE);
		if (hitResult.getEntity() instanceof FrostWallPillarEntity pillar) {
			pillar.hitBySpell(this, dmg);
		} else if (hitResult.getEntity() instanceof LivingEntity living && !WhitelistUtils.isProtected(owner, living)) {
			// 猎印不改变冰锥种类，只有普通冰刺命中触发寒棘项圈。
			boolean collar = !suspendedShot && getLevel() == 0 && FrostSpineCollarItem.isWearingBy(owner);
			if (collar) dmg *= FrostSpineCollarItem.DAMAGE_MULTIPLIER;
			living.damage(getDamageSources().mobAttack(owner), dmg);
			if (collar && owner.getWorld() == getWorld()) FrostSpikeManager.refundThorn(owner, getSlot());
		}
		shatter();
	}

	@Override
	protected void onCollision(HitResult hitResult) {
		super.onCollision(hitResult);
		if (this.getWorld().isClient) return;
		if (getState() != STATE_FLY) return;
		if (hitResult.getType() == HitResult.Type.BLOCK) shatter();
	}

	/** 碎裂：冰晶粒子 + 玻璃碎裂音效 + 移除。 */
	private void shatter() {
		if (this.getWorld() instanceof ServerWorld sw) {
			// 碎裂点用「当前真实环绕位」：HOVER 态服务端不逐 tick 移动（残留位置停在生成点），
			// 直接取 getX() 会让碎裂粒子/结冰出现在冰锥最初诞生处——按主人+槽位现算真实位置
			Vec3d at = this.getPos();
			if (isHover() && this.getOwner() instanceof LivingEntity owner) {
				at = hoverTarget(owner, getSlot());
				this.setPosition(at.x, at.y, at.z); // 同步刷新，结冰/音效也用真实位
			}
			sw.spawnParticles(ParticleTypes.ITEM_SNOWBALL, at.x, at.y, at.z, 12, 0.15, 0.15, 0.15, 0.05);
			AddonSoundRange.play(sw, null, at.x, at.y, at.z, SoundEvents.BLOCK_GLASS_BREAK, SoundCategory.PLAYERS, 0.7f, 1.3f);
			// 寒冰入体：碎裂点周园结冰——水→冰、岩浆源→黑曜石、流动岩浆→圆石（同原版水+岩浆碰撞性质）
			freezeAround(sw);
		}
		this.discard();
	}

	/**
	 * 碎裂点周围结冰（仅服务端）：普通冰锥半径 1.5 格；凝棘强化冰锥随等级增大（1 级 2 格 → 5 级 4 格）。
	 * 照原版冰霜行者做法球形扫描替换源方块；岩浆按原版水碰撞规则分源/流动两种产物。
	 */
	private void freezeAround(ServerWorld sw) {
		int level = getLevel();
		double radius = 1.5 + 0.5 * level;
		int r = (int) Math.ceil(radius);
		BlockPos base = getBlockPos();
		boolean any = false;
		for (BlockPos pos : BlockPos.iterate(base.add(-r, -r, -r), base.add(r, r, r))) {
			double dx = pos.getX() + 0.5 - getX(), dy = pos.getY() + 0.5 - getY(), dz = pos.getZ() + 0.5 - getZ();
			if (dx * dx + dy * dy + dz * dz > radius * radius) continue;
			var state = sw.getBlockState(pos);
			if (state.isOf(Blocks.WATER)) {
				sw.setBlockState(pos, Blocks.ICE.getDefaultState(), Block.NOTIFY_ALL);
				any = true;
			} else if (state.isOf(Blocks.LAVA)) {
				// 源方块 level=0 → 黑曜石；流动岩浆 → 圆石（原版水碰撞规则）
				boolean source = state.get(FluidBlock.LEVEL) == 0;
				sw.setBlockState(pos, (source ? Blocks.OBSIDIAN : Blocks.COBBLESTONE).getDefaultState(), Block.NOTIFY_ALL);
				any = true;
			}
		}
		if (any) {
			AddonSoundRange.play(sw, null, getX(), getY(), getZ(), SoundEvents.BLOCK_GLASS_BREAK, SoundCategory.PLAYERS, 0.5f, 0.6f);
		}
	}

	@Override
	protected boolean canHit(Entity entity) {
		return super.canHit(entity) && entity != this.getOwner()
				&& (entity instanceof LivingEntity || entity instanceof FrostWallPillarEntity);
	}

	@Override
	public void writeCustomDataToNbt(NbtCompound nbt) {
		super.writeCustomDataToNbt(nbt);
		nbt.putInt("State", getState());
		nbt.putInt("HoverTicks", hoverTicks);
		nbt.putInt("Slot", getSlot());
		// 主人 UUID 持久化：重进游戏后客户端跟随 / 服务端自认领都靠它找回主人
		getOwnerUuid().ifPresent(u -> nbt.putUuid("OwnerUuid", u));
	}

	@Override
	public void readCustomDataFromNbt(NbtCompound nbt) {
		super.readCustomDataFromNbt(nbt);
		this.dataTracker.set(STATE, nbt.getInt("State"));
		this.hoverTicks = Math.max(0, nbt.getInt("HoverTicks"));
		updateStage();
		this.dataTracker.set(SLOT, nbt.getInt("Slot"));
		if (nbt.containsUuid("OwnerUuid")) {
			this.dataTracker.set(OWNER_UUID, Optional.of(nbt.getUuid("OwnerUuid")));
		}
	}

	@Override
	public Box getVisibilityBoundingBox() {
		// 碰撞盒仅 0.3³，而渲染模型（缩放 0.48 + 偏心补偿平移）延伸到锚点外约半格——
		// 扩大可见盒避免视锥剔除把模型整帧剔除导致的周期性闪烁（同 LaserBeamEntity 先例）
		return this.getBoundingBox().expand(2.0);
	}

	@Override
	public Packet<ClientPlayPacketListener> createSpawnPacket() {
		return new EntitySpawnS2CPacket(this);
	}
}
