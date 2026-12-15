package net.jackcooper.shapeShifterCurseAddon.ability;

import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.fabricmc.fabric.api.entity.event.v1.ServerEntityWorldChangeEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.EntityTrackingEvents;
import net.jackcooper.shapeShifterCurseAddon.SscAddon;
import net.jackcooper.shapeShifterCurseAddon.ability.fruit.GrudgeVines;
import net.jackcooper.shapeShifterCurseAddon.cooldown.SkillCooldowns;
import net.jackcooper.shapeShifterCurseAddon.event.PlayerSessionCleanup;
import net.jackcooper.shapeShifterCurseAddon.network.DecorationParticles;
import net.jackcooper.shapeShifterCurseAddon.network.SkillBarSync;
import net.jackcooper.shapeShifterCurseAddon.network.StompSync;
import net.jackcooper.shapeShifterCurseAddon.network.StompSync.Phase;
import net.jackcooper.shapeShifterCurseAddon.skill.FormSkillLoadout;
import net.jackcooper.shapeShifterCurseAddon.sound.SalticidaeSound;
import net.jackcooper.shapeShifterCurseAddon.spell.NeoLegacyCasting;
import net.jackcooper.shapeShifterCurseAddon.util.AbilityUseGuard;
import net.jackcooper.shapeShifterCurseAddon.util.FormIdentifiers;
import net.jackcooper.shapeShifterCurseAddon.util.FormUtils;
import net.jackcooper.shapeShifterCurseAddon.util.SalticidaeDamage;
import net.jackcooper.shapeShifterCurseAddon.util.SkillBlocker;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.network.packet.s2c.play.EntityVelocityUpdateS2CPacket;
import net.minecraft.network.packet.s2c.play.PositionFlag;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.registry.tag.FluidTags;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;
import org.jetbrains.annotations.Nullable;

/** 自然踏跃只给一次起跳冲量，二次按键后才由服务端接管移动。 */
public final class StompLeap {
    public static final int BRAKE_TICKS = 10, DROP_TICKS = 60;
    public static final double DROP_SPEED = 1.0;
    private static final String ID = "ssc_addon:" + FormSkillLoadout.STOMP_LEAP;
    // 原版每刻先移动，再按 (vy - 0.08) * 0.98 衰减。速度包 8060/8000 对应 12 刻上升 6.0004 格。
    private static final double LIFT = 1.0075;
    private static final Map<ServerPlayerEntity, StompLeap> ACTIVE = new IdentityHashMap<>();

    private final ServerPlayerEntity player;
    private final ServerWorld world;
    private final long castId;
    private Phase phase = Phase.LEAP;
    private long since;
    private Vec3d feet;
    private Vec3d momentum;
    private Vec3d steering = Vec3d.ZERO;
    private boolean airborne;
    private int previewId = -1;

    private StompLeap(ServerPlayerEntity player) {
        this.player = player;
        world = player.getServerWorld();
        castId = SkillCooldowns.currentCastId(player, ID);
    }

    public static void register() {
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            if (ACTIVE.isEmpty()) return;
            for (var leap : List.copyOf(ACTIVE.values())) {
                if (ACTIVE.get(leap.player) == leap) leap.tick();
            }
        });
        EntityTrackingEvents.START_TRACKING.register((entity, viewer) -> {
            if (entity instanceof ServerPlayerEntity player) {
                var leap = ACTIVE.get(player);
                if (leap != null) StompSync.send(player, leap.phase, viewer);
            }
        });
        ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> {
            if (entity instanceof ServerPlayerEntity player) end(player);
        });
        ServerEntityWorldChangeEvents.AFTER_PLAYER_CHANGE_WORLD.register((player, from, to) -> end(player));
        PlayerSessionCleanup.register((handler, server) -> end(handler.player));
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> ACTIVE.clear());
    }

    public static boolean active(PlayerEntity player) {
        return player instanceof ServerPlayerEntity && ACTIVE.containsKey(player);
    }

    public static boolean locked(PlayerEntity player) {
        if (!(player instanceof ServerPlayerEntity serverPlayer)) return false;
        var leap = ACTIVE.get(serverPlayer);
        return leap != null && leap.phase != Phase.LEAP;
    }

    /** 只接收方向。斜向归一化，整段制动最多修正一格，位移和碰撞仍由服务端计算。 */
    public static void steer(ServerPlayerEntity player, int sideways, int forward) {
        var leap = ACTIVE.get(player);
        if (leap != null && leap.phase == Phase.BRAKE) {
            leap.steering = new Vec3d(sideways, 0, forward).normalize().multiply(1.0 / BRAKE_TICKS);
        }
    }

    private static boolean canMove(ServerPlayerEntity player) {
        return player.isAlive() && !player.isRemoved() && !player.isSpectator() && !player.isSleeping()
                && !player.hasVehicle() && !player.hasPassengers() && !player.isTouchingWater()
                && !player.hasStatusEffect(SscAddon.SHEEP_FORM) && !player.hasStatusEffect(SscAddon.PURIFIED)
                && !AbilityUseGuard.fullyControlled(player) && !GrudgeVines.bound(player)
                && FormUtils.isForm(player, FormIdentifiers.SPIDER_SALTICIDAE);
    }

    public static void press(ServerPlayerEntity player) {
        var current = ACTIVE.get(player);
        if (current != null) {
            if (current.phase == Phase.LEAP && current.valid()) current.brake();
            return;
        }
        if (!canMove(player) || AbilityUseGuard.cannotStart(player) || NeoLegacyCasting.isCasting(player)
                || JumpKillManager.active(player)
                || FormSkillLoadout.slotOf(player, FormIdentifiers.SPIDER_SALTICIDAE, 2) < 0
                || SkillBlocker.isSkillBlocked(player, "spider_salticidae", FormSkillLoadout.STOMP_LEAP)
                || !SkillCooldowns.begin(player, ID)) return;
        var leap = new StompLeap(player);
        ACTIVE.put(player, leap);
        SkillCooldowns.released(player, ID, leap.castId);
        leap.launch(PlayerMomentum.current(player));
        SalticidaeSound.SPRING.play(leap.world, leap.feet);
        DecorationParticles.spawn(leap.world, player, ParticleTypes.CLOUD, leap.feet.x, leap.feet.y + .05, leap.feet.z,
                9, .22, .04, .22, .03);
    }

    static void end(ServerPlayerEntity player) {
        var leap = ACTIVE.remove(player);
        if (leap == null) return;
        PlayerGravityLease.release(player, ID);
        SkillBarSync.clear(player, ID);
        StompSync.send(player, Phase.END);
        SkillCooldowns.ended(player, ID, leap.castId);
    }

    private boolean valid() {
        return canMove(player) && player.getWorld() == world && SkillCooldowns.currentCastId(player, ID) == castId
                && player.squaredDistanceTo(feet) <= (phase == Phase.LEAP ? 64 : 9);
    }

    private void launch(Vec3d incoming) {
        PlayerGravityLease.release(player, ID);
        if (phase != Phase.LEAP) SkillBarSync.clear(player, ID);
        phase = Phase.LEAP;
        since = world.getTime();
        feet = player.getPos();
        airborne = false;
        previewId = -1;
        momentum = new Vec3d(incoming.x, LIFT, incoming.z);
        StompSync.send(player, phase);
        player.fallDistance = 0;
        player.setVelocity(momentum);
        player.velocityDirty = true;
        player.networkHandler.sendPacket(new EntityVelocityUpdateS2CPacket(player));
    }

    private void brake() {
        // 允许刚弹起就再次按键。此时还没收到新移动包，不能拿上一轮下落速度制动。
        if (airborne || player.getY() > feet.y) momentum = PlayerMomentum.current(player);
        phase = Phase.BRAKE;
        steering = Vec3d.ZERO;
        since = world.getTime();
        player.stopUsingItem();
        player.setSprinting(false);
        player.setVelocity(Vec3d.ZERO);
        player.velocityModified = true;
        PlayerGravityLease.acquire(player, ID);
        SkillBarSync.countdown(player, ID, BRAKE_TICKS);
        StompSync.send(player, phase);
        // 按键包与上一段移动包可能落在同一刻，保留这段脚底轨迹。
        Vec3d position = player.getPos();
        if (!contact(position)) feet = position;
    }

    private void tick() {
        if (!valid()) {
            end(player);
            return;
        }
        int age = (int) (world.getTime() - since);
        if (age <= 0) return;
        if (phase == Phase.LEAP) {
            Vec3d position = player.getPos();
            if (contact(position)) return;
            // 等待客户端确认离地，避免把起跳同刻的地面状态当成落地。
            if (player.isOnGround() && (airborne || age > 6)) {
                end(player);
                return;
            }
            airborne |= !player.isOnGround();
            feet = position;
            preview();
            return;
        }

        Vec3d step;
        if (phase == Phase.BRAKE) {
            Vec3d input = steering.rotateY((float) -Math.toRadians(player.getYaw()));
            var brake = PlayerMomentum.brake(player, feet, momentum, age, BRAKE_TICKS, input);
            momentum = brake.momentum();
            step = brake.displacement();
        } else {
            step = PlayerMomentum.advance(player, feet, new Vec3d(0, -DROP_SPEED, 0));
        }
        Vec3d position = feet.add(step);
        if (contact(position)) return;
        feet = position;
        player.setVelocity(Vec3d.ZERO);
        player.fallDistance = 0;
        if (player.squaredDistanceTo(feet) > 1e-8) GroundStep.sync(player, feet);
        if (step.y <= 0 && supported()) {
            slam();
            end(player);
        } else if (phase == Phase.BRAKE && age >= BRAKE_TICKS) {
            phase = Phase.DROP;
            SalticidaeSound.PLUNGE.play(world, feet);
            since = world.getTime();
            SkillBarSync.countdown(player, ID, DROP_TICKS);
            StompSync.send(player, phase);
        } else if (phase == Phase.DROP && (age >= DROP_TICKS || step.y == 0)) {
            end(player);
        }
    }

    private boolean supported() {
        Box box = player.getBoundingBox();
        Box sole = new Box(box.minX, feet.y - 1e-5, box.minZ, box.maxX, feet.y, box.maxZ);
        return world.getBlockCollisions(player, sole).iterator().hasNext();
    }

    private boolean waterAt(Vec3d position) {
        Box box = player.getBoundingBox().offset(position.subtract(player.getPos())).contract(.001);
        for (BlockPos pos : BlockPos.iterate(BlockPos.ofFloored(box.minX, box.minY, box.minZ),
                BlockPos.ofFloored(box.maxX, box.maxY, box.maxZ))) {
            var fluid = world.getFluidState(pos);
            if (fluid.isIn(FluidTags.WATER) && pos.getY() + fluid.getHeight(world, pos) > box.minY) return true;
        }
        return false;
    }

    private void preview() {
        Vec3d ground = StompSync.ground(player);
        var head = firstHead(ground == null ? feet.add(0, -StompSync.PREVIEW_RANGE, 0) : ground);
        if (head != null && (waterAt(head.point) || !PlayerMomentum.safe(player, head.point))) head = null;
        int next = head == null ? -1 : head.target().getId();
        if (next == previewId) return;
        previewId = next;
        StompSync.preview(player, head == null ? null : head.target());
    }

    private record Head(LivingEntity target, Vec3d point, double distance) {}

    /** 按脚底穿过头顶平面的时刻求横向位置。弹起后必须重新高于头顶才有下一次命中。 */
    private @Nullable Head firstHead(Vec3d to) {
        if (feet.y <= to.y) return null;
        double reach = player.getWidth() * .5 + .5;
        Box scan = new Box(feet, to).expand(reach, 1e-5, reach);
        Head first = null;
        for (var target : world.getEntitiesByClass(LivingEntity.class, scan, e -> e != player && e.isAlive())) {
            Box box = target.getBoundingBox();
            if (feet.y <= box.maxY || to.y > box.maxY || first != null && box.maxY < first.point.y) continue;
            double fraction = (feet.y - box.maxY) / (feet.y - to.y);
            Vec3d point = new Vec3d(feet.x + (to.x - feet.x) * fraction, box.maxY,
                    feet.z + (to.z - feet.z) * fraction);
            if (point.x < box.minX - reach || point.x > box.maxX + reach
                    || point.z < box.minZ - reach || point.z > box.maxZ + reach) continue;
            double distance = target.getPos().subtract(point).horizontalLengthSquared();
            if (first != null && first.point.y == box.maxY && first.distance <= distance) continue;
            if (AbilityUseGuard.enemy(player, target) && visible(point, target)) {
                first = new Head(target, point, distance);
            }
        }
        return first;
    }

    private boolean visible(Vec3d origin, LivingEntity target) {
        return world.raycast(new RaycastContext(origin.add(0, .1, 0), target.getBoundingBox().getCenter(),
                RaycastContext.ShapeType.COLLIDER, RaycastContext.FluidHandling.NONE, player)).getType() == HitResult.Type.MISS;
    }

    private boolean contact(Vec3d position) {
        var head = firstHead(position);
        if (waterAt(head == null ? position : head.point)) {
            end(player);
            return true;
        }
        if (head == null || !PlayerMomentum.safe(player, head.point)) return false;
        boolean natural = phase == Phase.LEAP;
        Vec3d incoming = natural ? PlayerMomentum.current(player) : Vec3d.ZERO;
        // 普通位置包先校准脚底，再发起跳速度。延迟到客户端刻末的 GroundStep 会覆盖同刻反弹。
        Vec3d point = head.point;
        player.networkHandler.requestTeleport(point.x, point.y, point.z, player.getYaw(), player.getPitch(),
                Set.of(PositionFlag.X_ROT, PositionFlag.Y_ROT));
        head.target.damage(SalticidaeDamage.stomp(player, null), natural ? 6 : 12);
        (natural ? SalticidaeSound.BOUNCE : SalticidaeSound.STRIKE).play(world, point);
        DecorationParticles.forced(world, player, natural ? SscAddon.STOMP_BOUNCE : SscAddon.STOMP_STRIKE,
                point.x, point.y, point.z, 1, 0, 0, 0, 0, 32);
        if (ACTIVE.get(player) == this && player.isAlive()) launch(incoming);
        return true;
    }

    private void slam() {
        var damage = SalticidaeDamage.stomp(player, feet);
        Box area = new Box(feet, feet).expand(4.001, 2.001, 4.001);
        for (var target : world.getEntitiesByClass(LivingEntity.class, area, e -> e != player && e.isAlive())) {
            Vec3d delta = target.getPos().subtract(feet);
            double distance = delta.horizontalLengthSquared();
            if (Math.abs(delta.y) <= 2 && distance <= 16 && AbilityUseGuard.enemy(player, target)
                    && visible(feet, target)) target.damage(damage, distance <= 4 ? 12 : 8);
        }
        SalticidaeSound.SLAM.play(world, feet);
        DecorationParticles.forced(world, player, SscAddon.STOMP_SLAM, feet.x, feet.y, feet.z, 1, 0, 0, 0, 0, 32);
    }
}
