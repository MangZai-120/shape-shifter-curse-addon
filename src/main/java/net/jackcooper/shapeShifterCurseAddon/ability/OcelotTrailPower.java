package net.jackcooper.shapeShifterCurseAddon.ability;

import io.github.apace100.apoli.component.PowerHolderComponent;
import io.github.apace100.apoli.power.Power;
import io.github.apace100.apoli.power.PowerType;
import io.github.apace100.apoli.power.factory.PowerFactory;
import io.github.apace100.calio.data.SerializableData;
import net.fabricmc.fabric.api.networking.v1.EntityTrackingEvents;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.jackcooper.shapeShifterCurseAddon.SscAddon;
import net.jackcooper.shapeShifterCurseAddon.ability.fruit.FruitGarden;
import net.jackcooper.shapeShifterCurseAddon.ability.fruit.GrudgeVines;
import net.jackcooper.shapeShifterCurseAddon.anomaly.AnomalyTeleportGuard;
import net.jackcooper.shapeShifterCurseAddon.cooldown.SkillCooldowns;
import net.jackcooper.shapeShifterCurseAddon.evolution.EvolutionTalents;
import net.jackcooper.shapeShifterCurseAddon.network.SkillBarSync;
import net.jackcooper.shapeShifterCurseAddon.power.FailAwareActiveSelfPower;
import net.jackcooper.shapeShifterCurseAddon.sound.AddonSoundRange;
import net.jackcooper.shapeShifterCurseAddon.spell.DomainManager;
import net.jackcooper.shapeShifterCurseAddon.util.AbilityUseGuard;
import net.jackcooper.shapeShifterCurseAddon.util.FormIdentifiers;
import net.jackcooper.shapeShifterCurseAddon.util.FormUtils;
import net.jackcooper.shapeShifterCurseAddon.util.LineOfSightUtils;
import net.jackcooper.shapeShifterCurseAddon.util.SkillBlocker;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;

/** 归林印只跟随当前豹猫实体，离开形态或维度时结算，位置不存档。 */
public final class OcelotTrailPower extends Power {
    public static final String CROSSWIND = "ocelot_crosswind";
    public static final String RETURN = "ocelot_return";
    public static final Identifier VISUAL = new Identifier("ssc_addon", "ocelot_trail");
    public static final int DURATION = 120;
    public static final double REACH = 4;
    public static final double HALF_ANGLE = 50;
    public static final double TRAIL_RADIUS = 1.25;
    private static final double COSINE = Math.cos(Math.toRadians(HALF_ANGLE));
    private static final double RETURN_RANGE = 32;
    public static final String RETURN_ID = "ssc_addon:" + RETURN;
    public static final int CLEAR = 0, PLACE = 1, SLASH = 2;

    private ServerWorld markedWorld;
    private Vec3d mark;
    private float markYaw;
    private long expires;
    private long castId = -1;

    private OcelotTrailPower(PowerType<?> type, LivingEntity entity) {
        super(type, entity);
        setTicking();
    }

    public static PowerFactory<Power> createFactory() {
        return new PowerFactory<>(VISUAL, new SerializableData(), data -> OcelotTrailPower::new);
    }

    public static void registerTracking() {
        EntityTrackingEvents.START_TRACKING.register((tracked, viewer) -> {
            if (!(tracked instanceof ServerPlayerEntity owner) || !FormUtils.isForm(owner, FormIdentifiers.UPGRADE_OCELOT)) return;
            for (var trail : PowerHolderComponent.getPowers(owner, OcelotTrailPower.class)) {
                if (trail.active(owner)) trail.send(owner, viewer, PLACE, null);
            }
        });
    }

    public static void use(Entity actor, String skill) {
        if (actor instanceof ServerPlayerEntity player && player.isAlive() && !player.isSpectator()
                && !player.hasVehicle() && !player.hasPassengers() && !player.isSleeping()
                && !player.hasStatusEffect(SscAddon.PURIFIED) && !AbilityUseGuard.blocked(player)
                && FormUtils.isForm(player, FormIdentifiers.UPGRADE_OCELOT) && EvolutionTalents.isActive(player, skill)
                && !SkillBlocker.isSkillBlocked(player, FormIdentifiers.UPGRADE_OCELOT.getPath(), skill)) {
            for (var trail : PowerHolderComponent.getPowers(player, OcelotTrailPower.class)) {
                if (RETURN.equals(skill)) trail.placeOrReturn(player);
                else if (CROSSWIND.equals(skill)) trail.slash(player);
                return;
            }
        }
        // 归林印自行登记施放，二段被阻挡时保留原有倒计时。
        if (CROSSWIND.equals(skill)) FailAwareActiveSelfPower.markFail();
    }

    private boolean active(ServerPlayerEntity player) {
        return mark != null && markedWorld == player.getWorld() && markedWorld.getTime() < expires
                && player.isAlive() && !player.isSpectator() && !player.isRemoved()
                && !player.hasStatusEffect(SscAddon.PURIFIED) && EvolutionTalents.isActive(player, RETURN)
                && SkillCooldowns.currentCastId(player, RETURN_ID) == castId;
    }

    @Override public void tick() {
        if (mark != null && entity instanceof ServerPlayerEntity player && !active(player)) finish(player);
    }

    @Override public void onRemoved() {
        if (mark != null && entity instanceof ServerPlayerEntity player) finish(player);
    }

    private void finish(ServerPlayerEntity player) {
        if (castId == SkillCooldowns.currentCastId(player, RETURN_ID)) {
            SkillCooldowns.ended(player, RETURN_ID, castId);
            SkillBarSync.clear(player, RETURN_ID);
        }
        if (player.getWorld() == markedWorld && !player.isRemoved()) broadcast(player, CLEAR, null);
        mark = null;
        markedWorld = null;
        castId = -1;
    }

    private void placeOrReturn(ServerPlayerEntity player) {
        if (GrudgeVines.bound(player) || AnomalyTeleportGuard.reject(player)) return;
        ServerWorld world = player.getServerWorld();
        Vec3d feet = player.getPos();
        if (mark == null) {
            if (!player.isOnGround() || !TeleportLanding.safe(world, player, feet, true)) {
                player.sendMessage(Text.translatable("message.ssc_addon.ocelot_return.ground"), true);
                return;
            }
            if (!SkillCooldowns.begin(player, RETURN_ID)) return;
            castId = SkillCooldowns.currentCastId(player, RETURN_ID);
            markedWorld = world;
            mark = feet;
            markYaw = player.getYaw();
            expires = world.getTime() + DURATION;
            SkillCooldowns.released(player, RETURN_ID, castId);
            SkillBarSync.countdown(player, RETURN_ID, DURATION);
            broadcast(player, PLACE, null);
            AddonSoundRange.playIncludingSource(player, SoundEvents.BLOCK_AZALEA_LEAVES_PLACE, .85f, .85f);
            AddonSoundRange.playIncludingSource(player, SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME, .7f, 1.12f);
            return;
        }
        if (!active(player)) {
            finish(player);
            return;
        }
        // 归林印可穿过普通方块。落点和领域边界仍由传送规则检查。
        if (!inReturnRange(player) || !TeleportLanding.safe(world, player, mark, true)) {
            player.sendMessage(Text.translatable("message.ssc_addon.ocelot_return.blocked"), true);
            return;
        }
        Vec3d destination = mark;
        player.requestTeleport(destination.x, destination.y, destination.z);
        if (player.getWorld() != world || player.getPos().squaredDistanceTo(destination) > 1.0E-6) return;
        player.fallDistance = 0;
        player.setVelocity(Vec3d.ZERO);
        player.velocityModified = true;
        finish(player);
        for (Vec3d point : new Vec3d[]{feet, destination}) {
            world.spawnParticles(ParticleTypes.COMPOSTER, point.x, point.y + .4, point.z, 15, .28, .28, .28, .06);
        }
        AddonSoundRange.playIncludingSource(player, SoundEvents.ITEM_CHORUS_FRUIT_TELEPORT, .85f, 1.28f);
    }

    private Vec3d trailStart(ServerPlayerEntity player) {
        return mark.add(0, player.getHeight() * .5, 0);
    }

    private boolean inReturnRange(ServerPlayerEntity player) {
        return player.squaredDistanceTo(mark) <= RETURN_RANGE * RETURN_RANGE;
    }

    private boolean clearAttackPath(ServerPlayerEntity player) {
        if (!inReturnRange(player)) return false;
        Vec3d start = trailStart(player), end = player.getBoundingBox().getCenter();
        return !DomainManager.blocksPath(markedWorld, start, end, 0)
                && FruitGarden.visible(markedWorld, player, start, end);
    }

    private void slash(ServerPlayerEntity player) {
        ServerWorld world = player.getServerWorld();
        Vec3d center = player.getBoundingBox().getCenter();
        Vec3d look = player.getRotationVec(1);
        Vec3d start = active(player) && player.squaredDistanceTo(mark) >= 2 * 2 && clearAttackPath(player)
                ? trailStart(player) : null;
        Vec3d axis = start == null ? null : start.subtract(center);
        Box area = Box.of(center, REACH * 2, REACH * 2, REACH * 2);
        if (start != null) area = area.union(new Box(start, center).expand(TRAIL_RADIUS));
        broadcast(player, SLASH, start);
        AddonSoundRange.playIncludingSource(player, SoundEvents.ENTITY_PLAYER_ATTACK_SWEEP, .95f, 1.12f);
        if (start != null) AddonSoundRange.playIncludingSource(player, SoundEvents.ITEM_TRIDENT_RIPTIDE_1, .45f, 1.55f);

        // 先合并两个范围再结算，交叠处只调用一次 damage，保留原版受击保护。
        for (LivingEntity target : world.getEntitiesByClass(LivingEntity.class, area, e -> e != player)) {
            Vec3d delta = target.getBoundingBox().getCenter().subtract(center);
            double distanceSq = delta.lengthSquared();
            boolean claw = distanceSq <= REACH * REACH && look.dotProduct(delta) >= COSINE * Math.sqrt(distanceSq);
            boolean trail = axis != null && onTrail(delta, axis);
            if ((!claw && !trail) || !target.isAttackable() || !target.canHit()
                    || !AbilityUseGuard.enemy(player, target) || NightmareDreamManager.isBlocked(player, target)
                    || !LineOfSightUtils.hasLineOfSight(world, player, target)) continue;
            if (target.damage(player.getDamageSources().playerAttack(player), claw && trail ? 15 : 9)) {
                world.spawnParticles(ParticleTypes.CRIT, target.getX(), target.getBodyY(.5), target.getZ(),
                        7, .18, .22, .18, .05);
            }
        }
    }

    private static boolean onTrail(Vec3d delta, Vec3d axis) {
        double projection = delta.dotProduct(axis) / axis.lengthSquared();
        return projection >= 0 && projection <= 1
                && delta.squaredDistanceTo(axis.multiply(projection)) <= TRAIL_RADIUS * TRAIL_RADIUS;
    }

    private void broadcast(ServerPlayerEntity owner, int kind, Vec3d start) {
        send(owner, owner, kind, start);
        for (var viewer : PlayerLookup.tracking(owner)) {
            if (viewer != owner) send(owner, viewer, kind, start);
        }
    }

    private void send(ServerPlayerEntity owner, ServerPlayerEntity viewer, int kind, Vec3d start) {
        if (!ServerPlayNetworking.canSend(viewer, VISUAL)) return;
        PacketByteBuf buf = PacketByteBufs.create();
        buf.writeIdentifier(owner.getWorld().getRegistryKey().getValue());
        buf.writeUuid(owner.getUuid());
        buf.writeVarInt(owner.getId());
        buf.writeByte(kind);
        if (kind == PLACE) {
            point(buf, mark);
            buf.writeVarInt((int) (expires - markedWorld.getTime()));
            buf.writeFloat(markYaw);
        } else if (kind == SLASH) {
            point(buf, owner.getBoundingBox().getCenter());
            buf.writeFloat(owner.getYaw());
            buf.writeFloat(owner.getPitch());
            buf.writeBoolean(start != null);
            if (start != null) point(buf, start);
        }
        ServerPlayNetworking.send(viewer, VISUAL, buf);
    }

    private static void point(PacketByteBuf buf, Vec3d pos) {
        buf.writeDouble(pos.x);
        buf.writeDouble(pos.y);
        buf.writeDouble(pos.z);
    }
}
