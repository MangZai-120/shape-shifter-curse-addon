package net.jackcooper.shapeShifterCurseAddon.power;

import io.github.apace100.apoli.component.PowerHolderComponent;
import io.github.apace100.apoli.power.Power;
import io.github.apace100.apoli.power.PowerType;
import io.github.apace100.apoli.power.factory.PowerFactory;
import io.github.apace100.calio.data.SerializableData;
import java.util.Comparator;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import net.jackcooper.shapeShifterCurseAddon.SscAddon;
import net.jackcooper.shapeShifterCurseAddon.ability.NightmareDreamManager;
import net.jackcooper.shapeShifterCurseAddon.ability.fruit.GrudgeVines;
import net.jackcooper.shapeShifterCurseAddon.compat.BatEchoFeedback;
import net.jackcooper.shapeShifterCurseAddon.evolution.EvolutionTalents;
import net.jackcooper.shapeShifterCurseAddon.network.SscAddonNetworking;
import net.jackcooper.shapeShifterCurseAddon.sound.AddonSoundRange;
import net.jackcooper.shapeShifterCurseAddon.sound.RegAddonSounds;
import net.jackcooper.shapeShifterCurseAddon.util.AbilityUseGuard;
import net.jackcooper.shapeShifterCurseAddon.util.FormIdentifiers;
import net.jackcooper.shapeShifterCurseAddon.util.FormUtils;
import net.jackcooper.shapeShifterCurseAddon.util.SkillBlocker;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.Identifier;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;
import net.onixary.shapeShifterCurseFabric.additional_power.BatBlockAttachPower;

/** 回声只属于施放者。记录随起点形态的 Power 一起销毁，不写入存档。 */
public final class BatHuntPower extends Power {
    public static final String ECHO = "bat_echo";
    public static final String SWOOP = "bat_swoop";
    private static final int RANGE = 18;
    private static final int ECHO_TICKS = 80;
    private static final int MAX_TARGETS = 8;
    private final Set<UUID> echoes = new HashSet<>();
    private ServerWorld world;
    private long echoEnd;
    private long flightEnd;
    private Vec3d previous;

    private BatHuntPower(PowerType<?> type, LivingEntity entity) {
        super(type, entity);
        setTicking();
    }

    public static PowerFactory<Power> createFactory() {
        return new PowerFactory<>(new Identifier("ssc_addon", "bat_hunt"),
                new SerializableData(), data -> BatHuntPower::new);
    }

    public static boolean canLaunch(PlayerEntity player) {
        // SSC 让吸附中的玩家保持 onGround，倒挂或攀墙也能直接起掠。
        return !player.hasVehicle() && !player.isTouchingWater() && !player.isInLava()
                && (!player.isOnGround() || PowerHolderComponent.hasPower(
                        player, BatBlockAttachPower.class, BatBlockAttachPower::isAttached));
    }

    public static void use(Entity actor, String skill) {
        if (actor instanceof ServerPlayerEntity player && player.isAlive() && !player.isSpectator()
                && !player.isSleeping() && !player.hasVehicle() && !player.hasPassengers()
                && !player.hasStatusEffect(SscAddon.PURIFIED) && !AbilityUseGuard.cannotStart(player)
                && FormUtils.isForm(player, FormIdentifiers.UPGRADE_BAT) && EvolutionTalents.isActive(player, skill)
                && !SkillBlocker.isSkillBlocked(player, FormIdentifiers.UPGRADE_BAT.getPath(), skill)) {
            for (BatHuntPower hunt : PowerHolderComponent.getPowers(player, BatHuntPower.class)) {
                if (hunt.world != player.getWorld()) hunt.clear();
                hunt.world = player.getServerWorld();
                if (ECHO.equals(skill)) {
                    hunt.pulse(player);
                    return;
                }
                if (SWOOP.equals(skill) && canLaunch(player) && !GrudgeVines.bound(player) && hunt.previous == null) {
                    hunt.launch(player);
                    return;
                }
            }
        }
        FailAwareActiveSelfPower.markFail();
    }

    private static boolean target(ServerPlayerEntity player, LivingEntity candidate) {
        return candidate.isAttackable() && candidate.canHit() && AbilityUseGuard.enemy(player, candidate)
                && !NightmareDreamManager.isBlocked(player, candidate);
    }

    private void pulse(ServerPlayerEntity player) {
        echoes.clear();
        echoEnd = world.getTime() + ECHO_TICKS;
        var nearby = world.getEntitiesByClass(LivingEntity.class, player.getBoundingBox().expand(RANGE),
                e -> e.squaredDistanceTo(player) <= RANGE * RANGE && target(player, e));
        nearby.sort(Comparator.comparingDouble(e -> e.squaredDistanceTo(player)));
        for (int i = 0; i < Math.min(MAX_TARGETS, nearby.size()); i++) {
            LivingEntity e = nearby.get(i);
            echoes.add(e.getUuid());
            SscAddonNetworking.sendWebHighlight(player, e.getId(), ECHO_TICKS, 0x79ECE0);
            BatEchoFeedback.play(player, e, MAX_TARGETS, .4f);
        }
        player.playSound(SoundEvents.ENTITY_BAT_AMBIENT, SoundCategory.PLAYERS, .55f, 1.6f);
        world.spawnParticles(player, ParticleTypes.SONIC_BOOM, true,
                player.getX(), player.getEyeY(), player.getZ(), 1, 0, 0, 0, 0);
    }

    private void launch(ServerPlayerEntity player) {
        for (var grip : PowerHolderComponent.getPowers(player, BatBlockAttachPower.class)) {
            if (grip.isAttached()) grip.detach(player, false);
        }
        Vec3d aim = player.getRotationVec(1);
        // 抬头时贴近平飞，避免把俯掠变成无限爬升。
        double vertical = Math.min(.12, aim.y);
        double horizontal = Math.sqrt(Math.max(0, 1 - vertical * vertical));
        double yaw = Math.toRadians(player.getYaw());
        previous = player.getBoundingBox().getCenter();
        flightEnd = world.getTime() + 10;
        impulse(player, new Vec3d(-Math.sin(yaw) * horizontal, vertical, Math.cos(yaw) * horizontal).multiply(1.25));
        AddonSoundRange.play(world, null, player.getX(), player.getY(), player.getZ(),
                RegAddonSounds.BAT_SWOOP, SoundCategory.PLAYERS, 1f, 1.75f);
    }

    private static void impulse(ServerPlayerEntity player, Vec3d velocity) {
        player.setVelocity(velocity);
        player.velocityModified = true;
        player.fallDistance = 0;
    }

    public static boolean isSwooping(ServerPlayerEntity player) {
        return FormUtils.isForm(player, FormIdentifiers.UPGRADE_BAT) && !landed(player)
                && PowerHolderComponent.hasPower(player, BatHuntPower.class,
                        hunt -> hunt.canSweep(player, player.getBoundingBox().getCenter()));
    }

    private static boolean landed(ServerPlayerEntity player) {
        return player.isOnGround() || player.isTouchingWater() || player.isInLava() || player.horizontalCollision;
    }

    private boolean canSweep(ServerPlayerEntity player, Vec3d current) {
        return previous != null && world == player.getWorld() && world.getTime() <= flightEnd
                && current.squaredDistanceTo(previous) <= 9 && player.isAlive() && !player.isSpectator()
                && !player.hasVehicle() && !player.isSleeping() && !player.hasStatusEffect(SscAddon.PURIFIED)
                && !AbilityUseGuard.blocked(player) && !GrudgeVines.bound(player)
                && EvolutionTalents.isActive(player, SWOOP);
    }

    @Override
    public void tick() {
        if (!(entity instanceof ServerPlayerEntity player) || previous == null && echoes.isEmpty()) return;
        if (world != player.getWorld() || !player.isAlive() || player.isSpectator()
                || !FormUtils.isForm(player, FormIdentifiers.UPGRADE_BAT)) {
            clear();
            return;
        }
        long now = world.getTime();
        if (!echoes.isEmpty() && (now >= echoEnd || !EvolutionTalents.isActive(player, ECHO))) echoes.clear();
        if (previous == null) return;
        Vec3d current = player.getBoundingBox().getCenter();
        if (!canSweep(player, current)) {
            previous = null;
            return;
        }
        Vec3d step = current.subtract(previous);
        // 用服务器实际收到的两帧位置扫掠。原地等待移动包时不能隔空命中。
        if (step.lengthSquared() > .0001) {
            LivingEntity hit = firstContact(player, current);
            previous = current;
            if (hit != null) {
                boolean resonant = echoes.contains(hit.getUuid());
                boolean damaged;
                try {
                    // 本次命中触发的荆棘反伤仍在冲刺内，弹起时已可受伤。
                    damaged = hit.damage(player.getDamageSources().playerAttack(player), resonant ? 12 : 8);
                } finally {
                    previous = null;
                }
                if (damaged && world == player.getWorld()) {
                    world.spawnParticles(ParticleTypes.CRIT, current.x, current.y, current.z, 10, .22, .2, .22, .1);
                    if (resonant && player.isAlive()) {
                        impulse(player, new Vec3d(-step.x * .35, .68, -step.z * .35));
                        AddonSoundRange.play(world, null, current.x, current.y, current.z,
                                SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME, SoundCategory.PLAYERS, .85f, 1.4f);
                    }
                }
                return;
            }
            world.spawnParticles(ParticleTypes.GLOW, current.x, current.y, current.z, 2, .18, .1, .18, .01);
        }
        if (now >= flightEnd || landed(player)) previous = null;
    }

    private LivingEntity firstContact(ServerPlayerEntity player, Vec3d end) {
        double width = player.getWidth() * .5 + .24;
        double height = player.getHeight() * .5 + .24;
        Box area = new Box(previous, end).expand(width, height, width);
        LivingEntity nearest = null;
        double distance = Double.POSITIVE_INFINITY;
        for (LivingEntity e : world.getEntitiesByClass(LivingEntity.class, area, t -> target(player, t))) {
            Box box = e.getBoundingBox().expand(width, height, width);
            Vec3d contact = box.contains(previous) ? previous : box.raycast(previous, end).orElse(null);
            if (contact == null || contact.squaredDistanceTo(previous) >= distance) continue;
            if (world.raycast(new RaycastContext(previous, e.getBoundingBox().getCenter(),
                    RaycastContext.ShapeType.COLLIDER, RaycastContext.FluidHandling.NONE, player)).getType()
                    != HitResult.Type.MISS) continue;
            distance = contact.squaredDistanceTo(previous);
            nearest = e;
        }
        return nearest;
    }

    private void clear() {
        previous = null;
        echoes.clear();
        world = null;
    }

    @Override public void onRemoved() { clear(); }
}
