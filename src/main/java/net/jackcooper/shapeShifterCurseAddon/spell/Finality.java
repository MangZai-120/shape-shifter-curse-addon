package net.jackcooper.shapeShifterCurseAddon.spell;

import net.jackcooper.shapeShifterCurseAddon.ability.fruit.GrudgeVines;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.jackcooper.shapeShifterCurseAddon.anomaly.SpellAnomalyContext;
import net.jackcooper.shapeShifterCurseAddon.anomaly.SpellAnomalyHits;
import net.jackcooper.shapeShifterCurseAddon.network.visual.ParametricVisuals;
import net.jackcooper.shapeShifterCurseAddon.sound.AddonSoundRange;
import net.jackcooper.shapeShifterCurseAddon.spell.banishment.Banishment;
import net.jackcooper.shapeShifterCurseAddon.spell.banishment.BanishmentArena;
import net.jackcooper.shapeShifterCurseAddon.spell.banishment.BanishmentInteractions;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.MovementType;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;

/** One field per cast. The world owns the clock, including when the caster moves away. */
public final class Finality {
    public static final Identifier SNAPSHOT = new Identifier("ssc_addon", "finality");
    public static final double HEIGHT = 4.5;
    public static final int PULSE = 20;
    public static final int COLLAPSE = PULSE * 15;
    public static final int FADE = 18;
    public static final int FLIGHT = 35;
    public static final int MAX_BLOCKS = 10;
    public static final double MAX_RADIUS = 64;
    private static final List<Finality> ACTIVE = new ArrayList<>();

    private final UUID id = UUID.randomUUID();
    private final ServerWorld world;
    private final UUID casterId;
    private final BanishmentArena phase;
    private final Vec3d center;
    private final BlockPos core;
    private final double radius;
    private final Box bounds;
    private final float power;
    private final UUID refund;
    private final SpellAnomalyContext anomaly = SpellAnomalyHits.current();
    private final AllaySpellLink.Cast allay = FormSpellStyle.currentAllay();
    private final CourtSpellLink.Cast court = FormSpellStyle.currentCourt();
    private int experience;
    private int age;
    private int liftedAt;
    private Map<BlockPos, BlockState> debris = Map.of();

    private Finality(ServerPlayerEntity caster, Vec3d center, double radius, float power, UUID refund, int exp) {
        world = caster.getServerWorld();
        casterId = caster.getUuid();
        phase = Banishment.phase(caster);
        this.center = center;
        core = BlockPos.ofFloored(center);
        this.radius = radius;
        bounds = new Box(center, center.add(0, -HEIGHT, 0)).expand(radius);
        this.power = power;
        this.refund = refund;
        experience = exp;
    }

    public static void init() {
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            if (ACTIVE.isEmpty()) return;
            // A hit can itself trigger a new cast. Start that field on the next tick.
            for (var field : List.copyOf(ACTIVE)) {
                if (field.advance()) continue;
                ACTIVE.remove(field);
                FinalityTerrain.restore(field.world, field.id);
            }
        });
        ServerLifecycleEvents.SERVER_STOPPING.register(server -> {
            for (var field : ACTIVE) FinalityTerrain.restore(field.world, field.id);
            ACTIVE.clear();
        });
    }

    public static void open(ServerPlayerEntity caster, Vec3d center, double radius, float power, UUID refund, int exp) {
        var field = new Finality(caster, center, radius, power, refund, exp);
        ACTIVE.add(field);
        field.sound(SoundEvents.BLOCK_END_PORTAL_SPAWN, 1.15f, 1.6f);
        field.sound(SoundEvents.BLOCK_BEACON_ACTIVATE, 1.4f, .65f);
        field.sync();
    }

    private boolean advance() {
        var caster = world.getServer().getPlayerManager().getPlayer(casterId);
        if (caster == null || caster.getWorld() != world || !caster.isAlive() || caster.isSpectator()
                || Banishment.phase(caster) != phase || !world.isChunkLoaded(core.getX() >> 4, core.getZ() >> 4)
                || DomainManager.blocksPath(world, caster.getPos(), center, 0)) {
            age = COLLAPSE + FADE;
            debris = Map.of();
            sync();
            return false;
        }
        age++;
        if (age == 8 || age == 8 + FLIGHT) {
            liftedAt = age;
            int count = Math.min(MAX_BLOCKS, 3 + (int) (radius * .55));
            debris = FinalityTerrain.lift(caster, id, center, radius, count);
            if (!debris.isEmpty()) sound(SoundEvents.BLOCK_DEEPSLATE_BREAK, 1.5f, .62f);
        } else if (age - liftedAt >= FLIGHT) {
            debris = Map.of();
        }
        BanishmentInteractions.withActor(caster, () -> attract(caster));
        if (age == COLLAPSE) {
            sound(SoundEvents.ENTITY_WARDEN_SONIC_BOOM, 1.8f, .7f);
            sound(SoundEvents.BLOCK_RESPAWN_ANCHOR_DEPLETE.value(), 1.45f, .65f);
            sound(SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME, 1.6f, 1.45f);
        } else if (age % PULSE == 0) {
            sound(SoundEvents.BLOCK_CONDUIT_ATTACK_TARGET, .82f, .55f + .75f * age / COLLAPSE);
            if (age == COLLAPSE - PULSE) sound(SoundEvents.BLOCK_RESPAWN_ANCHOR_CHARGE, 1.5f, 1.25f);
        }
        if (age == liftedAt || age % 20 == 0 || age == COLLAPSE) sync();
        return age < COLLAPSE;
    }

    private void attract(ServerPlayerEntity caster) {
        if (age % PULSE == 0 && power>0) GrudgeVines.area(caster,center,radius);
        for (var target : world.getEntitiesByClass(LivingEntity.class, bounds,
                e -> FormSpellStyle.legalTarget(caster, e))) {
            Vec3d delta = center.subtract(target.getBoundingBox().getCenter());
            // A vertical capsule keeps the full preview radius at ground level.
            double dy = Math.max(0, Math.max(-delta.y, delta.y - HEIGHT));
            if (delta.horizontalLengthSquared() + dy * dy > radius * radius
                    || DomainManager.blocksPath(world, center, target.getPos(), 0)
                    || target instanceof ServerPlayerEntity player
                    && (player.isCreative() || !world.getServer().isPvpEnabled())) continue;
            if (age % PULSE == 0 && power > 0) {
                // One hit per second, including the final second.
                float before = target.getHealth();
                if (CourtSpellLink.with(court, () -> SpellHitHelper.projectileHit(caster, target, power,
                        FormationElement.SPACE, refund, experience, anomaly, center) == SpellHitHelper.HitResult.HIT)) {
                    experience = 0;
                    if (allay != null) allay.damage(caster, target, Math.max(0, before - target.getHealth()));
                }
            }
            if (target.isAlive() && age < COLLAPSE) pull(target, delta);
        }
    }

    private void pull(LivingEntity target, Vec3d delta) {
        // Ease into orbit, brake near the core and compensate gravity while suspended.
        double distance = delta.length();
        double intake = Math.min(1, age / 10.0);
        double speed = .38 + .32 * radius / (radius + distance);
        double swirl = .23 * Math.min(1, (COLLAPSE - age) / 16.0);
        Vec3d velocity = delta.multiply(speed / Math.max(2.0, distance))
                .add(delta.z * swirl / Math.max(1, distance), 0, -delta.x * swirl / Math.max(1, distance));
        if (target instanceof MobEntity mob && mob.isAiDisabled()) {
            // NoAI skips travel. Move through the usual collision resolver without enabling AI.
            mob.move(MovementType.SELF, velocity.multiply(intake));
        } else {
            if (!target.hasNoGravity()) velocity = velocity.add(0, .09, 0);
            target.setVelocity(target.getVelocity().lerp(velocity, .58 * intake));
            target.velocityModified = true;
        }
        target.fallDistance = 0;
    }

    private void sound(SoundEvent sound, float volume, float pitch) {
        AddonSoundRange.play(world, null, center.x, center.y, center.z, sound, SoundCategory.PLAYERS, volume, pitch);
    }

    /** Send only the current wave of block states. Clients interpolate every orbit locally. */
    private void sync() {
        for (var viewer : world.getPlayers()) {
            if (viewer.squaredDistanceTo(center) > 96 * 96 || !ServerPlayNetworking.canSend(viewer, SNAPSHOT)) continue;
            var packet = PacketByteBufs.create();
            packet.writeIdentifier(world.getRegistryKey().getValue());
            packet.writeUuid(id);
            ParametricVisuals.vector(packet, center);
            packet.writeDouble(radius);
            packet.writeVarInt(Banishment.phase(viewer) == phase ? age : COLLAPSE + FADE);
            packet.writeVarInt(liftedAt);
            packet.writeVarInt(debris.size());
            debris.forEach((pos, state) -> {
                packet.writeBlockPos(pos);
                packet.writeVarInt(Block.getRawIdFromState(state));
            });
            ServerPlayNetworking.send(viewer, SNAPSHOT, packet);
        }
    }
}
