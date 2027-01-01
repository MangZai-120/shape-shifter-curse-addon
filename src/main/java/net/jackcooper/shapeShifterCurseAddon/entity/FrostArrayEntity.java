package net.jackcooper.shapeShifterCurseAddon.entity;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.entity.data.TrackedData;
import net.minecraft.entity.data.TrackedDataHandlerRegistry;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.network.listener.ClientPlayPacketListener;
import net.minecraft.network.packet.Packet;
import net.minecraft.network.packet.s2c.play.EntitySpawnS2CPacket;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.World;
import net.jackcooper.shapeShifterCurseAddon.SscAddon;
import net.jackcooper.shapeShifterCurseAddon.ability.FluorescentLaserAim;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;
import net.jackcooper.shapeShifterCurseAddon.balance.BalanceReader;
import net.jackcooper.shapeShifterCurseAddon.util.FormIdentifiers;
import net.jackcooper.shapeShifterCurseAddon.util.FormUtils;
import net.jackcooper.shapeShifterCurseAddon.util.EntityDisplayClock;

/** 凝棘的蓄力法阵。服务端推进转向，方框、法阵和强化冰锥共用同一个瞄准点。 */
public class FrostArrayEntity extends Entity {

	private static final double TURN_DEGREES_PER_SECOND = 50.0;
	private static final double AIM_DISTANCE = 16.0;
	private static final TrackedData<Vector3f> AIM = DataTracker.registerData(FrostArrayEntity.class, TrackedDataHandlerRegistry.VECTOR3F);
	private static final TrackedData<Integer> AIM_TICK = DataTracker.registerData(FrostArrayEntity.class, TrackedDataHandlerRegistry.INTEGER);
	private Vec3d aim = Vec3d.ZERO;
	private Vec3d previousAim = Vec3d.ZERO;
	private Vec3d turnVelocity = Vec3d.ZERO;
	private int aimTick, previousAimTick;
	// 只接受本次蓄力最近一秒的服务端样本。松键包不提供射向或命中坐标。
	private static final int HISTORY = 20;
	private static final int MAX_INTERPOLATION_GAP = 12;
	private final Vec3d[] history = new Vec3d[HISTORY];
	private final int[] revisions = new int[HISTORY];

	public record AimSample(int arrayId, int previousTick, int tick, float delta) {}

	private static final TrackedData<Integer> OWNER_ID = DataTracker.registerData(FrostArrayEntity.class, TrackedDataHandlerRegistry.INTEGER);
	private static final TrackedData<Integer> LEVEL = DataTracker.registerData(FrostArrayEntity.class, TrackedDataHandlerRegistry.INTEGER);
	/** 凝棘蓄力总进度（0-100 tick = 等级×20 + 级内 ticks）：记录本次凝棘的强化等级与级内进度。 */
	private static final TrackedData<Integer> PROGRESS_BASE = DataTracker.registerData(FrostArrayEntity.class, TrackedDataHandlerRegistry.INTEGER);
	private static final TrackedData<Long> PROGRESS_EPOCH = DataTracker.registerData(FrostArrayEntity.class, TrackedDataHandlerRegistry.LONG);
	private static final TrackedData<Integer> PROGRESS_CYCLE = DataTracker.registerData(FrostArrayEntity.class, TrackedDataHandlerRegistry.INTEGER);
	private int authoritativeProgress;
	private int progressBase, progressCycleTick, progressCycleLength;
	private static final int MAX_TICKS = 400; // 20s 超时双保险（正常由管理器 discard）

	// 阶段 5：服务端权威快照读取（快照未初始化回退默认常量）
	private static final BalanceReader BAL = new BalanceReader("abilities.frost_array");

	public FrostArrayEntity(EntityType<? extends FrostArrayEntity> type, World world) {
		super(type, world);
		this.noClip = true;
	}

	public FrostArrayEntity(World world, PlayerEntity owner) {
		this(SscAddon.FROST_ARRAY_ENTITY, world);
		this.setPosition(owner.getX(), owner.getEyeY(), owner.getZ());
		this.dataTracker.set(OWNER_ID, owner.getId());
		aim = previousAim = owner.getRotationVector().normalize().multiply(AIM_DISTANCE);
		history[0] = aim;
		dataTracker.set(AIM, aim.toVector3f());
	}

	@Override
	protected void initDataTracker() {
		this.dataTracker.startTracking(AIM, new Vector3f());
		this.dataTracker.startTracking(AIM_TICK, 0);
		this.dataTracker.startTracking(OWNER_ID, -1);
		this.dataTracker.startTracking(LEVEL, 0);
		this.dataTracker.startTracking(PROGRESS_BASE, 0);
		this.dataTracker.startTracking(PROGRESS_EPOCH, EntityDisplayClock.UNSET);
		this.dataTracker.startTracking(PROGRESS_CYCLE, 0);
	}

	/** 相对施法者眼睛的瞄准点。保持猎印原有的锁敌规则。 */
	public void steer(ServerPlayerEntity player, @Nullable LivingEntity prey) {
		previousAim = aim;
		if (prey != null) {
			Vec3d toPrey = prey.getBoundingBox().getCenter().subtract(player.getEyePos());
			if (toPrey.lengthSquared() > 1.0e-8) aim = toPrey;
			turnVelocity = Vec3d.ZERO;
		} else {
			var turn = FluorescentLaserAim.advance(aim.normalize(), player.getRotationVector().normalize(),
					turnVelocity, TURN_DEGREES_PER_SECOND);
			aim = turn.direction().multiply(AIM_DISTANCE);
			turnVelocity = turn.angularVelocity();
		}
		aimTick++;
		if (!aim.equals(previousAim)) {
			dataTracker.set(AIM, aim.toVector3f());
			dataTracker.set(AIM_TICK, aimTick);
		}
		// 静止时不重复发包。按每刻实际使用的同步编号记录，停留很久的方向仍可识别。
		int index = aimTick % HISTORY;
		history[index] = aim;
		revisions[index] = dataTracker.get(AIM_TICK);
	}

	private void readAim() {
		previousAimTick = aimTick;
		previousAim = aim;
		int tick = dataTracker.get(AIM_TICK);
		if (tick != aimTick || aim.lengthSquared() == 0) {
			aim = new Vec3d(dataTracker.get(AIM));
			aimTick = tick;
			// 长时间卡顿后直接显示当前方向，给松键包的往返延迟留出历史余量。
			if (previousAim.lengthSquared() == 0 || aimTick - previousAimTick > MAX_INTERPOLATION_GAP) {
				previousAim = aim;
				previousAimTick = aimTick;
			}
		}
	}

	public Vec3d aimOffset(float tickDelta) {
		if (aim.lengthSquared() == 0) return new Vec3d(dataTracker.get(AIM));
		return previousAim == aim ? aim : previousAim.lerp(aim, tickDelta);
	}

	public AimSample displayedSample(float tickDelta) {
		return new AimSample(getId(), previousAimTick, aimTick, tickDelta);
	}

	/** 两次客户端更新间可能合并了多个服务端转向包，插值起点未必是上一刻。 */
	public Vec3d releaseOffset(@Nullable AimSample sample) {
		if (sample == null || sample.arrayId() != getId()) return aim;
		Vec3d from = null, to = null;
		for (int i = 0; i < HISTORY; i++) {
			if (history[i] == null) continue;
			if (revisions[i] == sample.previousTick()) from = history[i];
			if (revisions[i] == sample.tick()) to = history[i];
		}
		if (to == null) return aim;
		if (from == null || from == to) return to;
		Vec3d result = from.lerp(to, sample.delta());
		return result.lengthSquared() > 1.0e-8 ? result : to;
	}

	public int getTrackedOwnerId() { return this.dataTracker.get(OWNER_ID); }

	public int getLevel() { return this.dataTracker.get(LEVEL); }

	public void setLevel(int level) { if (getLevel() != level) this.dataTracker.set(LEVEL, level); }

	/** 凝棘总进度：服务端读真实进度，客户端从同步的周期起点与世界时间计算。 */
	public int getProgress() {
		return this.getWorld().isClient ? EntityDisplayClock.cyclicProgress(this.dataTracker.get(PROGRESS_BASE),
				this.dataTracker.get(PROGRESS_EPOCH), this.dataTracker.get(PROGRESS_CYCLE), this.getWorld().getTime())
				: authoritativeProgress;
	}

	public void setProgress(int progress) { setProgressCycle(progress, 0, 0); }

	/** A cycle resets even if no thorn was consumed, so it cannot be represented by one linear counter. */
	public void setProgressCycle(int base, int cycleTick, int cycleLength) {
		authoritativeProgress = base + cycleTick;
		progressBase = base; progressCycleTick = cycleTick; progressCycleLength = cycleLength;
	}

	private void syncProgressClock() {
		// The manager runs at START_WORLD_TICK, before world time advances. Publish after that advance.
		long epoch = progressCycleLength > 0 ? this.getWorld().getTime() - progressCycleTick : EntityDisplayClock.UNSET;
		int base = progressCycleLength > 0 ? progressBase : authoritativeProgress;
		if (this.dataTracker.get(PROGRESS_BASE) != base) this.dataTracker.set(PROGRESS_BASE, base);
		if (this.dataTracker.get(PROGRESS_EPOCH) != epoch) this.dataTracker.set(PROGRESS_EPOCH, epoch);
		if (this.dataTracker.get(PROGRESS_CYCLE) != progressCycleLength) this.dataTracker.set(PROGRESS_CYCLE, progressCycleLength);
	}

	/** 上一次读到的等级（客户端检测 LEVEL 跳变 = 服务端刚消耗一根冰锥 → 播 burst 密集汇聚）。 */
	private int clientPrevLevel = -1;

	@Override
	public void tick() {
		super.tick();
		// 客户端：凝棘蓄力粒子本地自算（零网络包）——中心 = 头顶法阵中心（与服务端 forgeFocus 严格同点）。
		// 服务端原逻辑：按下/每 4t 持续汇聚 + 每秒消耗时 24 颗 burst；此处等价复现（burst 由 LEVEL 跳变锚定，天然同步）。
		if (this.getWorld().isClient) {
			readAim();
			Entity ownerC = this.getWorld().getEntityById(getTrackedOwnerId());
			if (ownerC instanceof PlayerEntity p && FormUtils.isForm(p, FormIdentifiers.SNOW_FOX_FROSTSPINE)) {
				Vec3d center = FrostThornEntity.hoverTarget(p, 0);
				// 每秒消耗 burst：LEVEL 跳变（+1）= 刚消耗一根 → 密集波（24 颗，与服务端原版同密度）
				int lv = getLevel();
				if (clientPrevLevel >= 0 && lv > clientPrevLevel) {
					spawnInwardIceClient(getWorld(), random, center, 24);
				}
				clientPrevLevel = lv;
				// 持续汇聚（每 4t 一波 18 颗；服务端原条件 countThorns>0 的近似：等级未满 5 即还有冰锥可消耗）
				if (lv < 5 && this.age % 4 == 0) {
					spawnInwardIceClient(getWorld(), random, center, 18);
				}
			}
			return;
		}
		Entity owner = this.getWorld().getEntityById(getTrackedOwnerId());
		if (!(owner instanceof ServerPlayerEntity p) || p.isRemoved() || p.isDead()
				|| !FormUtils.isForm(p, FormIdentifiers.SNOW_FOX_FROSTSPINE)) {
			this.discard();
			return;
		}
		// 跟随施法者眼部（法阵前方位置由渲染器按准星实时算）
		syncProgressClock();
		this.setPosition(p.getX(), p.getEyeY(), p.getZ());
		if (this.age > BAL.i("max_ticks", MAX_TICKS)) this.discard(); // 双保险超时
	}

	@Override
	public Box getVisibilityBoundingBox() {
		// 法阵在眼前 0.2 格 + 中央冰锥延伸出锚点，扩大可见盒避免视锥剔除整帧剔除
		return this.getBoundingBox().expand(4.0);
	}

	@Override protected void readCustomDataFromNbt(NbtCompound nbt) {}

	@Override protected void writeCustomDataToNbt(NbtCompound nbt) {}

	@Override
	public Packet<ClientPlayPacketListener> createSpawnPacket() {
		return new EntitySpawnS2CPacket(this);
	}

	@Override public boolean isCollidable() { return false; }

	@Override public boolean canHit() { return false; }

	/** 客户端本地生成向内汇聚冰晶（与服务端原 spawnInwardIceParticles 同几何：球面均匀、初速 1格/20t 向心）。 */
	public static void spawnInwardIceClient(World world, Random random, Vec3d center, int count) {
		for (int i = 0; i < count; i++) {
			double u = random.nextDouble() * 2 - 1;
			double theta = random.nextDouble() * Math.PI * 2;
			double r = Math.sqrt(1 - u * u);
			double dx = r * Math.cos(theta), dy = u, dz = r * Math.sin(theta);
			double speed = 1.0 / 20.0;
			world.addParticle(SscAddon.INWARD_ICE_PARTICLE,
					center.x + dx, center.y + dy, center.z + dz,
					-dx * speed, -dy * speed, -dz * speed);
		}
	}
}
