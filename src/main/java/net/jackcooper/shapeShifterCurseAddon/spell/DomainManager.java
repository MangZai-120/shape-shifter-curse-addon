package net.jackcooper.shapeShifterCurseAddon.spell;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.jackcooper.shapeShifterCurseAddon.ability.NightmareSpookManager;
import net.jackcooper.shapeShifterCurseAddon.util.WhitelistUtils;
import net.jackcooper.shapeShifterCurseAddon.spell.banishment.Banishment;
import net.jackcooper.shapeShifterCurseAddon.spell.banishment.BanishmentInteractions;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.projectile.ProjectileEntity;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.ArrayList;
import java.util.List;
import java.util.function.BiPredicate;
import net.fabricmc.fabric.api.event.player.AttackBlockCallback;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.jackcooper.shapeShifterCurseAddon.anomaly.AnomalyRules;
import net.jackcooper.shapeShifterCurseAddon.anomaly.SpellAnomalyContext;
import net.jackcooper.shapeShifterCurseAddon.anomaly.SpellAnomalyHits;
import net.jackcooper.shapeShifterCurseAddon.event.PlayerSessionCleanup;
import net.jackcooper.shapeShifterCurseAddon.network.SnapshotAudience;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.sound.SoundEvent;
import net.minecraft.util.ActionResult;
import net.minecraft.util.math.Box;

public final class DomainManager {
	public static final Identifier STATE = new Identifier("ssc_addon", "domain_state");
	public static final Identifier SOUND = new Identifier("ssc_addon", "domain_sound");
	private static final Map<UUID, Field> FIELDS = new LinkedHashMap<>();
	// The live field (including its moving center) stays in FIELDS. Keep the same owner order per world.
	private static final Map<ServerWorld, Set<UUID>> OWNERS_BY_WORLD = new IdentityHashMap<>();
    private static final SnapshotAudience AUDIENCE =
            new SnapshotAudience();
    private record Pressure(SpellAnomalyContext pulse, int intervalTicks) {}
    private static final Map<UUID, Pressure> PRESSURES = new LinkedHashMap<>();
	private static final ThreadLocal<Entity> EFFECT_SOURCE = new ThreadLocal<>();
	private static final ThreadLocal<AttachedEffect> ATTACHED_EFFECT = new ThreadLocal<>();
	private record AttachedEffect(Entity source, LivingEntity target) {}
	private DomainManager() {}
	/** 起手快照（2026-09-27 审计修复）：物理约束参数在 begin() 时从 balance 快照捕获一次，
	 * 会话期间（activate 与蓄力跟随复制）原样携带——reload 中途改变 balance 不再影响
	 * 已展开领域的结算几何（本次结算用旧快照原则）。 */
	private record Field(ServerPlayerEntity owner, ServerWorld world, Vec3d center,
	                     double headHeight, int startTick, boolean active,
	                     double innerRadius, double outerRadius, int chargeTicks, int durationTicks,
	                     int expandStartTick, int expandDurationTicks, double maxCastDisplacement) {
		int elapsed() { return world.getServer().getTicks() - startTick; }

		/** 扩张期当前壳半径（active 恒 0）：蓄力第 10s 起 0.75 格三次缓出生长至快照 inner。
		 * 曲线参数全部来自起手快照，reload 不影响已展开领域。 */
		double chargingRadius() {
			return active ? 0 : DomainRules.expansionRadius(elapsed(), expandStartTick, chargeTicks,
					expandDurationTicks, innerRadius);
		}
	}

	/** 蓄力期锚点（2026-09-22 用户定稿：领域随玩家走）：锚在施法开始时的位置，
	 * 蓄力期间中心跟随玩家当前位置（掉落中施放不会把领域留在天上），
	 * 位移超过 MAX_CAST_DISPLACEMENT（3 格）仍会被 canContinue 打断——防止跳跃蹭施放。 */
	private static final Map<UUID, Vec3d> CHARGE_ANCHORS = new LinkedHashMap<>();

	public static void init() {
		ServerTickEvents.END_SERVER_TICK.register(DomainManager::tick);
		PlayerSessionCleanup.register((handler, server) -> {
            try { remove(handler.player); }
            finally { AUDIENCE.disconnect(handler.player.getUuid(), handler); }
        });
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> { FIELDS.clear(); OWNERS_BY_WORLD.clear(); PRESSURES.clear(); CHARGE_ANCHORS.clear(); AUDIENCE.clear(); });
		// 方块跨界隔离（2026-09-21 需求）：领域内无法干涉外界方块（破坏/放置/右键/攻击），
		// 外界同样无法干涉领域内方块。玩家眼睛坐标 ↔ 目标方块中心分属壳内外即拒绝。
		UseBlockCallback.EVENT.register((player, world, hand, hitResult) -> {
			if (player instanceof ServerPlayerEntity serverPlayer
					&& blocksCrossBoundary(serverPlayer.getServerWorld(), serverPlayer.getEyePos(),
							Vec3d.ofCenter(hitResult.getBlockPos()))) {
				return ActionResult.FAIL;
			}
			return ActionResult.PASS;
		});
		AttackBlockCallback.EVENT.register((player, world, hand, pos, direction) -> {
			if (player instanceof ServerPlayerEntity serverPlayer
					&& blocksCrossBoundary(serverPlayer.getServerWorld(), serverPlayer.getEyePos(), Vec3d.ofCenter(pos))) {
				return ActionResult.FAIL;
			}
			return ActionResult.PASS;
		});
	}

	/**
	 * 方块跨界判定：眼睛位置与目标位置分属任一领域壳的内外两侧 → 跨界，应拒绝。
	 * 壳间（内层~外层）算内，与 enclosedComplete 语义一致；扩张期壳同样适用。
	 */
	public static boolean blocksCrossBoundary(ServerWorld world, Vec3d from, Vec3d to) {
		for (UUID owner : ownersIn(world)) {
			Field field = FIELDS.get(owner);
			double inner = field.active ? field.innerRadius : field.chargingRadius();
			if (inner <= 0.1) continue;
			if (DomainRules.separates(from.subtract(field.center), to.subtract(field.center), inner + 1)) return true;
		}
		return false;
	}

	/** 客户端领域边界判定钩子（服务端 common 定义、客户端注册）：供双端共用的几何（如法术瞄准）
	 * 在客户端镜像壳数据上做同款跨界判定。专用服务器上钩子为 null，判定自动退化为不拦。 */
	public static volatile BiPredicate<Vec3d, Vec3d> clientBoundaryCheck;

	/** 双端通用：施法者与落点是否被任一领域壳隔开（服务端查权威表；客户端查同步镜像）。 */
	public static boolean blocksAimBoundary(World world, Vec3d from, Vec3d to) {
		if (world instanceof ServerWorld serverWorld) {
			return blocksCrossBoundary(serverWorld, from, to);
		}
		// 客户端：镜像判定（钩子未注册时不拦，服务端权威拒兕底）
		BiPredicate<Vec3d, Vec3d> check = clientBoundaryCheck;
		return check != null && check.test(from, to);
	}
	public static boolean blocksTargeting(Entity source, Entity target) {
		if (NightmareSpookManager.isIllusion(target)) return true;
		if (Banishment.separated(source, target)) return true;
		if (source == null || target == null || source == target || !(source.getWorld() instanceof ServerWorld world)) return false;
		if (target.getWorld() == world) return blocksCrossBoundary(world, source.getPos(), target.getPos());
		return enclosedForTargeting(world, source.getPos()) || enclosedForTargeting(target.getWorld(), target.getPos());
	}
	private static boolean enclosedForTargeting(World world, Vec3d position) {
		for (UUID owner : ownersIn(world)) {
			Field field = FIELDS.get(owner);
			double inner = field.active ? field.innerRadius : field.chargingRadius();
			if (inner > 0.1 && field.center.squaredDistanceTo(position) <= (inner + 1) * (inner + 1)) return true;
		}
		return false;
	}
	public static boolean canStart(ServerPlayerEntity player) {
		if (FIELDS.containsKey(player.getUuid())) return false;
		// 2026-09-22 需求①：已被任一领域困住（完全体或扩张壳内）不能再施放领域，防止叠加。
		return !enclosedTrapping(player.getServerWorld(), player.getPos());
	}
	public static void begin(ServerPlayerEntity player) {
		var timing=SpellChannelManager.animationTiming(player);
		CHARGE_ANCHORS.put(player.getUuid(), player.getPos());
		// 起手捕获快照：本次领域会话全程沿用这组参数（reload 改 balance 不影响已展开领域）。
		Field field = new Field(player, player.getServerWorld(), player.getPos(),
				player.getHeight() + 0.8, player.getServer().getTicks(), false,
				DomainRules.innerRadius(), DomainRules.outerRadius(),
				timing==null?DomainRules.chargeTicks():timing.duration(), DomainRules.durationTicks(),
				timing==null?DomainRules.expandStartTick():timing.preparation(), DomainRules.expandDurationTicks(),
				DomainRules.maxCastDisplacement());
		UUID owner = player.getUuid();
		Field previous = FIELDS.put(owner, field);
		if (previous != null && previous.world != field.world) unindex(previous);
		OWNERS_BY_WORLD.computeIfAbsent(field.world, ignored -> new LinkedHashSet<>()).add(owner);
		if (SpellCastingRules.playsChargeSound(field.chargeTicks)) broadcast(field, SoundEvents.BLOCK_BEACON_ACTIVATE, 0.65f, 1.0f);
		sync(player.getServer());
	}
	public static boolean canContinue(ServerPlayerEntity player) {
		Field field = FIELDS.get(player.getUuid());
		Vec3d anchor = CHARGE_ANCHORS.get(player.getUuid());
		// 位移判定改用蓄力锚点（不是跟随中的 center）：随玩家走 + 超 3 格仍打断。
		// 壳开始扩张后进入锁定态（2026-09-23）：位移不再打断，必须释放。
		if (isExpanding(player)) return true;
		return field != null && anchor != null && !field.active && player.getWorld() == field.world
				&& (OcelotSpellLink.wind(player)||player.getPos().squaredDistanceTo(anchor)
				<= field.maxCastDisplacement * field.maxCastDisplacement);
	}

	/** 壳是否已开始扩张（蓄力 ≥200t，含完全体）：扩张后施法锁定不可打断（2026-09-23 用户定稿）。 */
	public static boolean isExpanding(ServerPlayerEntity player) {
		Field field = FIELDS.get(player.getUuid());
		return field != null && field.elapsed() >= field.expandStartTick;
	}
	public static void activate(ServerPlayerEntity player) {
		Field field = FIELDS.get(player.getUuid());
		if (field == null || field.active) return;
		CHARGE_ANCHORS.remove(player.getUuid()); // 蓄力结束：完全体锁定在跟随后的当前位置
		// 快照沿用蓄力期捕获值（activate 不重读 balance——完全体几何必须与蓄力扩张终点一致）。
		FIELDS.put(player.getUuid(), new Field(player, field.world, field.owner.getPos(), field.headHeight,
				player.getServer().getTicks(), true,
				field.innerRadius, field.outerRadius, field.chargeTicks, field.durationTicks,
				field.expandStartTick, field.expandDurationTicks, field.maxCastDisplacement));
        var origin = SpellAnomalyHits.current();
        UUID cast = origin == null ? UUID.randomUUID() : origin.castUUID();
        int level = origin == null ? 1 : origin.level();
        var initial = new SpellAnomalyContext(
                new Identifier("ssc_addon", "domain"), "space", level,
                AnomalyRules.domainInitial(), player.getUuid(), cast);
        var pulse = new SpellAnomalyContext(
                initial.spellId(), initial.element(), initial.level(),
                AnomalyRules.domainPulse(), initial.casterUUID(), cast);
        PRESSURES.put(player.getUuid(), new Pressure(pulse,
                AnomalyRules.domainPulseTicks()));
        pressure(FIELDS.get(player.getUuid()), initial);
		// 2026-09-23 用户两轮反馈：完全展开的轰鸣仍偏响，音量倍率 0.7 → 0.5（其余领域音效维持 1.0）
		broadcast(field, SoundEvents.ENTITY_WITHER_SPAWN, 0.55f, 0.5f);
		sync(player.getServer());
	}
	public static void remove(ServerPlayerEntity player) {
		PRESSURES.remove(player.getUuid());
		CHARGE_ANCHORS.remove(player.getUuid());
		Field field = FIELDS.remove(player.getUuid());
		if (field == null) return;
		unindex(field);
		if (field.active) broadcast(field, SoundEvents.BLOCK_BEACON_DEACTIVATE, 0.6f, 1.0f);
		sync(player.getServer());
	}
	private static void unindex(Field field) {
		var owners = OWNERS_BY_WORLD.get(field.world);
		owners.remove(field.owner.getUuid());
		if (owners.isEmpty()) OWNERS_BY_WORLD.remove(field.world);
	}

	private static Set<UUID> ownersIn(World world) {
		return world instanceof ServerWorld serverWorld
				? OWNERS_BY_WORLD.getOrDefault(serverWorld, Collections.emptySet()) : Collections.emptySet();
	}

	/** 仅向同维度 64 格内发送音效事件；客户端按施法者距离更新音量，避免原版二次衰减与音量钳制。
	 * volumeScale：该音效的整体音量倍率（2026-09-23 新增，随包下发，客户端乘在距离曲线上）。 */
	private static void broadcast(Field field, SoundEvent sound, float pitch, float volumeScale) {
		Vec3d position = field.owner.getWorld() == field.world ? field.owner.getPos() : field.center;
		long seed = field.world.getRandom().nextLong();
		for (ServerPlayerEntity listener : field.world.getPlayers()) {
			if (listener.getPos().squaredDistanceTo(position) >= DomainRules.SOUND_RANGE * DomainRules.SOUND_RANGE
					|| !ServerPlayNetworking.canSend(listener, SOUND)) continue;
			var buf = PacketByteBufs.create();
			buf.writeIdentifier(field.world.getRegistryKey().getValue());
			buf.writeUuid(field.owner.getUuid());
			buf.writeIdentifier(sound.getId());
			buf.writeDouble(position.x);
			buf.writeDouble(position.y);
			buf.writeDouble(position.z);
			buf.writeFloat(pitch);
			buf.writeFloat(volumeScale);
			buf.writeLong(seed);
			// v2 尾部追加（2026-09-27）：起手快照 inner/outer，客户端音量距离曲线用包值
			// （与服务端结算几何同源；旧端无剩余字节时客户端回退本地 balance 镜像）。
			buf.writeDouble(field.innerRadius);
			buf.writeDouble(field.outerRadius);
			ServerPlayNetworking.send(listener, SOUND, buf);
		}
	}
	private static void tick(MinecraftServer server) {
		if (FIELDS.isEmpty()) return; // 常态（无领域施放）零分配早退
		for (Field field : List.copyOf(FIELDS.values())) {
			if (!field.owner.isAlive() || field.owner.isRemoved() || field.owner.isSpectator()
					|| field.owner.getWorld() != field.world
					|| field.active && field.elapsed() >= field.durationTicks
					|| !field.active && !SpellChannelManager.isCasting(field.owner)) {
				CHARGE_ANCHORS.remove(field.owner.getUuid());
				remove(field.owner);
			}
		}
		// 蓄力跟随（2026-09-22）：非激活领域中心每 tick 跟随玩家（掉落/破推开都跟），
		// 位移越界由 canContinue（统一读条 valid 校验）打断；完全体中心锁定不动。
		for (var entry : List.copyOf(FIELDS.entrySet())) {
			Field field = entry.getValue();
			if (field.active) continue;
			Vec3d current = field.owner.getPos();
			if (field.owner.getWorld() == field.world && !field.center.equals(current)) {
				// 快照字段原样携带（跟随复制不改物理约束参数）。
				FIELDS.put(entry.getKey(), new Field(field.owner, field.world, current,
						field.headHeight, field.startTick, false,
						field.innerRadius, field.outerRadius, field.chargeTicks, field.durationTicks,
						field.expandStartTick, field.expandDurationTicks, field.maxCastDisplacement));
			}
		}
		for (Field field : FIELDS.values()) {
            if (field.active) {
                Pressure pressure = PRESSURES.get(field.owner.getUuid());
                if (pressure != null && field.elapsed() > 0 && field.elapsed() % pressure.intervalTicks() == 0)
                    pressure(field, pressure.pulse());
                continue;
            }
			if (field.active || !SpellCastingRules.playsChargeSound(field.chargeTicks) || field.elapsed() <= 0 || field.elapsed() % 40 != 0) continue;
			float pitch = 0.65f + Math.min(1f, (float) field.elapsed() / field.chargeTicks) * 0.25f;
			broadcast(field, SoundEvents.BLOCK_CONDUIT_AMBIENT_SHORT, pitch, 1.0f);
		}
		if (!FIELDS.isEmpty() && server.getTicks() % 10 == 0) sync(server);
	}
    /** Only activation and one pulse per forty ticks perform a local query; no world entity scan. */
    private static void pressure(Field field, SpellAnomalyContext context) {
        if (context.amount() <= 0) return;
        double squared = field.innerRadius * field.innerRadius;
        var bounds = new Box(field.center, field.center).expand(field.innerRadius);
        for (LivingEntity target : field.world.getEntitiesByClass(LivingEntity.class, bounds,
                candidate -> FormSpellStyle.legalTarget(field.owner, candidate)
                        && (!(candidate instanceof PlayerEntity player) || !player.isCreative()))) {
            if (target.squaredDistanceTo(field.center) <= squared)
                SpellAnomalyHits.hit(context, target);
        }
    }
	private static void sync(MinecraftServer server) {
		if (server == null) return;
		for (ServerPlayerEntity viewer : server.getPlayerManager().getPlayerList()) {
			if (!ServerPlayNetworking.canSend(viewer, STATE)) continue;
			var visible = ownersIn(viewer.getWorld()).stream().map(FIELDS::get)
					.filter(field -> viewer.getPos().squaredDistanceTo(field.center) < 256 * 256).toList();
            if (!AUDIENCE.shouldSend(viewer.getUuid(), viewer.networkHandler, !visible.isEmpty())) continue;
			var buf = PacketByteBufs.create();
			buf.writeIdentifier(viewer.getWorld().getRegistryKey().getValue());
			buf.writeVarInt(visible.size());
			for (Field field : visible) {
				buf.writeUuid(field.owner.getUuid());
				buf.writeDouble(field.center.x);
				buf.writeDouble(field.center.y);
				buf.writeDouble(field.center.z);
				buf.writeDouble(field.headHeight);
				buf.writeBoolean(field.active);
				buf.writeVarInt(field.elapsed());
				// v2 尾部追加（2026-09-27）：每条领域末尾附带起手快照 inner/outer 半径——
				// 客户端渲染与预测墙改用包值，与服务端结算几何同源（本模组双端同装直接扩；
				// 旧端无剩余字节时客户端回退本地 balance 镜像读取，见 DomainRenderer 接收端）。
				buf.writeDouble(field.innerRadius);
				buf.writeDouble(field.outerRadius);
			}
			ServerPlayNetworking.send(viewer, STATE, buf);
            AUDIENCE.sent(viewer.getUuid(), viewer.networkHandler, !visible.isEmpty());
		}
	}
	public static boolean blocksPath(World world, Vec3d from, Vec3d to, double padding) {
		if (from.equals(to)) return false;
		for (UUID owner : ownersIn(world)) {
			Field field = FIELDS.get(owner);
			Vec3d start = from.subtract(field.center), end = to.subtract(field.center);
			if (field.active) {
				if (DomainRules.crosses(start.x, start.y, start.z, end.x, end.y, end.z, padding,
						field.innerRadius, field.outerRadius)) return true;
			} else {
				// 扩张期单向阀（2006-09-21）：壳内向外=拦（含投射物）；壳外向内=放行
				if (DomainRules.crossesOutward(start.x, start.y, start.z, end.x, end.y, end.z,
						field.chargingRadius())) return true;
			}
		}
		return false;
	}
	public static boolean hasFields(World world) {
		return world instanceof ServerWorld && OWNERS_BY_WORLD.containsKey(world);
	}

	public static Vec3d limitMovement(Entity entity, Vec3d movement) {
		var arena = Banishment.arena(entity);
		if (arena != null && entity.isAlive()) movement = DomainRules.limitMovement(entity.getPos(), movement, entity.getWidth() * 0.5, arena.shells);
		if (!hasFields(entity.getWorld())) return movement;
		Vec3d feet = entity.getPos();
		double padding = entity.getWidth() * 0.5;
		if (!blocksPath(entity.getWorld(), feet, feet.add(movement), padding)) return movement;
		if (entity instanceof ProjectileEntity) { entity.discard(); return Vec3d.ZERO; }
		return DomainRules.limitMovement(feet, movement, padding, movementShells(entity.getWorld()));
	}

	public static Vec3d finishMovement(Entity entity, Vec3d movement) {
		var arena = Banishment.arena(entity);
		if (arena != null && entity.isAlive()) movement = DomainCollision.finishMovement(entity, movement, arena.shells);
		if (!hasFields(entity.getWorld())) return movement;
		if (!blocksPath(entity.getWorld(), entity.getPos(), entity.getPos().add(movement), entity.getWidth() * 0.5)) return movement;
		if (entity instanceof ProjectileEntity) { entity.discard(); return Vec3d.ZERO; }
		return DomainCollision.finishMovement(entity, movement, movementShells(entity.getWorld()));
	}

	private static List<DomainRules.Shell> movementShells(World world) {
		var owners = ownersIn(world);
		List<DomainRules.Shell> shells = new ArrayList<>(owners.size());
		for (UUID owner : owners) {
			Field field = FIELDS.get(owner);
			double radius = field.active ? field.innerRadius : field.chargingRadius();
			if (radius > 0) shells.add(new DomainRules.Shell(field.center, radius, field.outerRadius, field.active));
		}
		return shells;
	}

	public static Vec3d clampToBoundary(Entity entity, Vec3d target) {
		Vec3d from = entity.getPos();
		return from.add(limitMovement(entity, target.subtract(from)));
	}

	/**
	 * 传送点方块安全化（2026-09-22 反馈：贴界蹭墙陷进地里）：服务端钳制结果直接
	 * requestTeleport 会绕过方块碰撞——球面滑行的切向在弯曲处带竖直向下分量，贴界蹭到
	 * 「只剩一角」的方块时钳制点可能落在其顶面之下，玩家被传进方块/地下。
	 * 对每个候选点同时检查方块和领域边界；没有安全位置则返回原位，避免纠正传送自身
	 * 被跨界保护取消、客户端继续在墙外移动。使用当前碰撞箱，兼容潜行、游泳和缩放形态。
	 */
	public static Vec3d liftOutOfBlocks(Entity entity, Vec3d target) {
		Vec3d from = entity.getPos();
		return DomainRules.safeCorrection(from, target, candidate ->
				!blocksTeleport(entity, entity.getWorld(), candidate)
				&& entity.getWorld().isSpaceEmpty(entity, entity.getBoundingBox().offset(candidate.subtract(from))));
	}
	public static boolean blocksTeleport(Entity entity, World destination, Vec3d position) {
		if (Banishment.blocksTeleport(entity, destination, position)) return true;
		if (!(entity.getWorld() instanceof ServerWorld)) return false;
		// 2026-09-22 穿壳根因修复：同维度移动判定改用脚部锚点（position 本就是目标脚坐标），
		// 不再用碰撞箱中心（中心垂直偏移使贴墙玩家被误判为壳外 → 可自由走出）。
		if (destination == entity.getWorld()) return blocksPath(destination, entity.getPos(), position,
				entity.getWidth() * 0.5);
		// 跨维度：出发侧被任一阶段领域困住=拒；目标侧仅"完全体"阻止进入（扩张中的可进，单向阀）。
		if (enclosedTrapping(entity.getWorld(), entity.getPos())) return true;
		return enclosedComplete(destination, position);
	}

	/** 出发侧拦截（含扩张期）：扩张中壳内实体也不许跨维度逃离。 */
	public static boolean enclosedTrapping(World world, Vec3d position) {
		for (UUID owner : ownersIn(world)) {
			Field field = FIELDS.get(owner);
			if (field.active) {
				if (field.center.squaredDistanceTo(position) <= field.outerRadius * field.outerRadius) return true;
			} else {
				double radius = field.chargingRadius();
				if (radius > 0 && field.center.squaredDistanceTo(position) <= radius * radius) return true;
			}
		}
		return false;
	}

	/** 完全体判定：仅 active 的领域算完全展开（目标侧阻止进入用）。 */
	public static boolean enclosedComplete(World world, Vec3d position) {
		for (UUID owner : ownersIn(world)) {
			Field field = FIELDS.get(owner);
			if (field.active && field.center.squaredDistanceTo(position)
					<= field.outerRadius * field.outerRadius) return true;
		}
		return false;
	}
	public static boolean hasActive(World world) {
		for (UUID owner : ownersIn(world)) {
			if (FIELDS.get(owner).active) return true;
		}
		return false;
	}
	public static Entity setEffectSource(Entity source) {
		Entity previous = EFFECT_SOURCE.get();
		if (source == null) EFFECT_SOURCE.remove(); else EFFECT_SOURCE.set(source);
		return previous;
	}
	public static Entity effectSource() {
		return EFFECT_SOURCE.get();
	}
	public static boolean blocksEffect(LivingEntity target, Entity source) {
		return blocksEffect(target, source, false);
	}
	public static boolean blocksEffect(LivingEntity target, Entity source, boolean purifying) {
		Entity actual = source == null ? EFFECT_SOURCE.get() : source;
		if (!purifying && Banishment.active(target.getWorld()) && Banishment.separated(actual != null ? actual : BanishmentInteractions.actor(), target)) return true;
		if (isAttachedEffect(actual, target)) return false;
		return actual != null && blocksPath(target.getWorld(), actual.getPos(), target.getPos(), 0);
	}
	public static void runAttachedEffect(Entity source, LivingEntity target, Runnable action) {
		AttachedEffect previous = ATTACHED_EFFECT.get();
		ATTACHED_EFFECT.set(new AttachedEffect(source, target));
		try {
			action.run();
		} finally {
			if (previous == null) ATTACHED_EFFECT.remove(); else ATTACHED_EFFECT.set(previous);
		}
	}
	private static boolean isAttachedEffect(Entity source, LivingEntity target) {
		AttachedEffect effect = ATTACHED_EFFECT.get();
		return effect != null && effect.source == source && effect.target == target;
	}
	public static boolean blocksDamage(LivingEntity target, DamageSource source) {
		if (Banishment.separated(source.getSource(), target) || Banishment.separated(source.getAttacker(), target)) return true;
		if (isAttachedEffect(source.getAttacker(), target)) return false;
		if (blocksEffect(target, source.getAttacker())) return true;
		Vec3d position = source.getPosition();
		return position != null && blocksPath(target.getWorld(), position, target.getPos(), 0);
	}
	public static float modifyDamage(LivingEntity target, DamageSource source, float amount) {
		if (!(target.getWorld() instanceof ServerWorld)) return amount;
		Field received = fieldAt(target);
		Field dealt = source.getAttacker() == null ? null : fieldAt(source.getAttacker());
		if (received != null) amount *= DomainRules.receivedMultiplier(friendly(received, target));
		if (dealt != null) amount *= DomainRules.dealtMultiplier(friendly(dealt, source.getAttacker()));
		return amount;
	}
	private static Field fieldAt(Entity entity) {
		for (UUID owner : ownersIn(entity.getWorld())) {
			Field field = FIELDS.get(owner);
			if (field.active
					&& field.center.squaredDistanceTo(entity.getPos()) <= field.innerRadius * field.innerRadius) return field;
		}
		return null;
	}
	private static boolean friendly(Field field, Entity target) {
		return field.owner == target || target instanceof LivingEntity living && WhitelistUtils.isProtected(field.owner, living);
	}
}
