package net.jackcooper.shapeShifterCurseAddon.ability;

import net.jackcooper.shapeShifterCurseAddon.ability.fruit.GrudgeVines;
import io.github.apace100.apoli.component.PowerHolderComponent;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import net.fabricmc.fabric.api.entity.event.v1.ServerEntityWorldChangeEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.EntityTrackingEvents;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.jackcooper.shapeShifterCurseAddon.SscAddon;
import net.jackcooper.shapeShifterCurseAddon.cooldown.SkillCooldowns;
import net.jackcooper.shapeShifterCurseAddon.entity.BloodOrbEntity;
import net.jackcooper.shapeShifterCurseAddon.event.PlayerSessionCleanup;
import net.jackcooper.shapeShifterCurseAddon.network.SkillBarSync;
import net.jackcooper.shapeShifterCurseAddon.resource.BarKeys;
import net.jackcooper.shapeShifterCurseAddon.resource.ResourceBars;
import net.jackcooper.shapeShifterCurseAddon.skill.FormSkillLoadout;
import net.jackcooper.shapeShifterCurseAddon.sound.AddonSoundRange;
import net.jackcooper.shapeShifterCurseAddon.spell.DomainManager;
import net.jackcooper.shapeShifterCurseAddon.spell.NeoLegacyCasting;
import net.jackcooper.shapeShifterCurseAddon.util.AbilityUseGuard;
import net.jackcooper.shapeShifterCurseAddon.util.FormIdentifiers;
import net.jackcooper.shapeShifterCurseAddon.util.FormUtils;
import net.jackcooper.shapeShifterCurseAddon.util.ImpactDamageSource;
import net.jackcooper.shapeShifterCurseAddon.util.PowerUtils;
import net.jackcooper.shapeShifterCurseAddon.util.SkillBlocker;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.registry.tag.DamageTypeTags;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.Identifier;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;
import net.onixary.shapeShifterCurseFabric.additional_power.BatBlockAttachPower;

public final class BatSkills {
    public static final Identifier INPUT = new Identifier("ssc_addon", "bat_input");
    public static final Identifier VISUAL = new Identifier("ssc_addon", "bat_cast");
    public static final String DIVE = "ssc_addon:" + FormSkillLoadout.BAT_DIVE;
    public static final String ORB = "ssc_addon:" + FormSkillLoadout.BLOOD_ORB;
    public static final int FLIGHT = 6, BITE = 60, CHARGE = 25, BRAKE = 13;
    private static final int PER_TICK = 2;
    private static final Map<ServerPlayerEntity, BatSkills> ACTIVE = new IdentityHashMap<>();
    private static final Map<ServerPlayerEntity, Samples> MOTION = new IdentityHashMap<>();

    private static final class Samples {
        Vec3d last, previous;
    }

    /** Horizontal motion packets update position but do not set the server player's velocity. */
    public static void sample(ServerPlayerEntity p) {
        if (!FormUtils.isBatDesmodus(p)) {
            if (!MOTION.isEmpty()) MOTION.remove(p);
            return;
        }
        Samples samples = MOTION.computeIfAbsent(p, ignored -> new Samples());
        samples.previous = samples.last;
        samples.last = p.getPos();
    }

    private static Vec3d momentum(ServerPlayerEntity player) {
        Samples samples = MOTION.get(player);
        Vec3d v = player.getVelocity();
        if (samples != null && samples.last != null) {
            Vec3d previous = samples.last;
            if (player.getPos().squaredDistanceTo(previous) < 1e-8 && samples.previous != null) previous = samples.previous;
            Vec3d delta = player.getPos().subtract(previous);
            if (delta.lengthSquared() <= 9 && delta.lengthSquared() > 1e-8) v = delta;
        }
        if (player.isOnGround()) v = v.multiply(1,0,1);
        return v.lengthSquared() > 9 ? v.normalize().multiply(3) : v;
    }

    private final ServerPlayerEntity player;
    private final ServerWorld world;
    private final String id;
    private final long castId;
    private final Vec3d start;
    private Vec3d feet, motion;
    private LivingEntity prey;
    private boolean ambush;
    private long since;
    private int paid;

    private BatSkills(ServerPlayerEntity p, String id) {
        player = p;
        world = p.getServerWorld();
        this.id = id;
        castId = SkillCooldowns.currentCastId(p, id);
        since = world.getTime();
        start = feet = p.getPos();
        motion = ORB.equals(id) ? momentum(p) : p.getRotationVec(1).multiply(8.0 / FLIGHT);
    }

    public static void register() {
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            if (ACTIVE.isEmpty()) return;
            for (var skill : List.copyOf(ACTIVE.values())) {
                if (ACTIVE.get(skill.player) == skill) skill.tick();
            }
        });
        EntityTrackingEvents.START_TRACKING.register((entity, viewer) -> {
            if (entity instanceof ServerPlayerEntity p) {
                var skill = ACTIVE.get(p);
                if (skill != null) skill.send(viewer, false);
            }
        });
        ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> {
            if (entity instanceof ServerPlayerEntity p) cancel(p);
        });
        ServerEntityWorldChangeEvents.AFTER_PLAYER_CHANGE_WORLD.register((p, from, to) -> cancel(p));
        PlayerSessionCleanup.register((handler, server) -> cancel(handler.player));
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
            ACTIVE.clear();
            MOTION.clear();
        });
    }

    public static boolean active(PlayerEntity player) {
        return player instanceof ServerPlayerEntity && ACTIVE.containsKey(player);
    }

    static boolean charging(ServerPlayerEntity p) {
        var skill = ACTIVE.get(p);
        return skill != null && ORB.equals(skill.id);
    }

    public static boolean canPay(PlayerEntity player) {
        return ResourceBars.get(player, BarKeys.BAT_BLOOD) >= PER_TICK * CHARGE;
    }

    public static boolean evades(ServerPlayerEntity p, DamageSource source) {
        var skill = ACTIVE.get(p);
        if (skill == null || skill.prey == null || source.isIn(DamageTypeTags.IS_EXPLOSION)
                || source instanceof ImpactDamageSource hit && hit.center() != null) return false;
        return source.isIn(DamageTypeTags.IS_PROJECTILE) || FrostArmorManager.isMeleeHit(source)
                || source instanceof ImpactDamageSource hit && hit.center() == null;
    }

    public static boolean isBlade(DamageSource source) {
        return source instanceof ImpactDamageSource hit && hit.pulse() instanceof BatSkills;
    }

    private static void cancel(ServerPlayerEntity p) {
        MOTION.remove(p);
        var skill = ACTIVE.get(p);
        if (skill != null) skill.finish(false, false);
    }

    public static boolean detach(ServerPlayerEntity p) {
        var skill = ACTIVE.get(p);
        if (skill == null || skill.prey == null) return false;
        skill.finish(true, true);
        return true;
    }

    public static void start(ServerPlayerEntity p, int index) {
        if ((index != 2 && index != 3) || !p.isAlive() || p.isSpectator() || p.isSleeping()
                || p.hasVehicle() || p.hasPassengers() || !FormUtils.isBatDesmodus(p)
                || p.hasStatusEffect(SscAddon.PURIFIED) || p.hasStatusEffect(SscAddon.MIST_FORM)
                || p.hasStatusEffect(SscAddon.MIST_CHARGING) || AbilityUseGuard.cannotStart(p)
                || NeoLegacyCasting.isCasting(p) || FormSkillLoadout.slotOf(p, FormIdentifiers.BAT_DESMODUS, index) < 0
                || SkillBlocker.isSkillBlocked(p, "bat_desmodus", index == 2 ? FormSkillLoadout.BAT_DIVE : FormSkillLoadout.BLOOD_ORB)) return;
        String id = index == 2 ? DIVE : ORB;
        if ((index == 2 && GrudgeVines.bound(p)) || (index == 3 && !canPay(p)) || !SkillCooldowns.begin(p, id)) return;
        PowerHolderComponent.getPowers(p, BatBlockAttachPower.class).stream().filter(BatBlockAttachPower::isAttached)
                .findFirst().ifPresent(power -> power.detach(p, false));
        BatSkills skill = new BatSkills(p, id);
        ACTIVE.put(p, skill);
        p.stopUsingItem();
        p.setSprinting(false);
        skill.stopMotion();
        if (index == 3) SkillBarSync.charge(p, id, CHARGE);
        else SkillCooldowns.released(p, id, skill.castId);
        skill.sound(index == 2 ? SoundEvents.ENTITY_BAT_TAKEOFF : SoundEvents.BLOCK_BEACON_POWER_SELECT, .65f);
        skill.sync(false);
    }

    private void stopMotion() {
        player.setVelocity(Vec3d.ZERO);
        player.velocityModified = true;
        player.fallDistance = 0;
    }

    private void sound(SoundEvent event, float pitch) {
        AddonSoundRange.play(world, null, player.getX(), player.getY(), player.getZ(), event, SoundCategory.PLAYERS, .85f, pitch);
    }

    private void tick() {
        if (!player.isAlive() || player.isRemoved() || player.getWorld() != world || player.isSpectator()
                || !FormUtils.isBatDesmodus(player) || player.hasVehicle() || player.isSleeping()
                || AbilityUseGuard.fullyControlled(player) || player.hasStatusEffect(SscAddon.SHEEP_FORM)
                || player.hasStatusEffect(SscAddon.PURIFIED) || player.hasStatusEffect(SscAddon.MIST_FORM)
                || SkillCooldowns.currentCastId(player, id) != castId || player.squaredDistanceTo(feet) > 9) {
            finish(false, false);
            return;
        }
        int age = (int)(world.getTime() - since);
        if (age <= 0) return;
        if (ORB.equals(id)) charge(age);
        else if (prey == null) dive(age);
        else follow(age);
    }

    private void place(Vec3d pos) {
        feet = pos;
        player.fallDistance = 0;
        player.setVelocity(Vec3d.ZERO);
        if (player.squaredDistanceTo(feet) > 1e-8) GroundStep.sync(player, feet);
    }

    private boolean clear(Vec3d from, Vec3d to) {
        return world.raycast(new RaycastContext(from, to, RaycastContext.ShapeType.COLLIDER,
                RaycastContext.FluidHandling.NONE, player)).getType() == HitResult.Type.MISS;
    }

    private boolean safe(Vec3d pos) {
        var box = player.getBoundingBox().offset(pos.subtract(player.getPos()));
        return world.isChunkLoaded(BlockPos.ofFloored(pos)) && world.getWorldBorder().contains(box)
                && box.minY >= world.getBottomY() && box.maxY < world.getTopY()
                && !DomainManager.blocksTeleport(player, world, pos) && world.isSpaceEmpty(player, box);
    }

    private Vec3d advance(Vec3d velocity) {
        Vec3d step = Entity.adjustMovementForCollisions(player, velocity,
                player.getBoundingBox().offset(feet.subtract(player.getPos())), world, List.of());
        return safe(feet.add(step)) ? step : Vec3d.ZERO;
    }

    private void charge(int age) {
        if (!ResourceBars.consume(player, BarKeys.BAT_BLOOD, PER_TICK)) {
            finish(false, false);
            return;
        }
        paid += PER_TICK;
        if (age <= BRAKE) {
            Vec3d v = motion.multiply((BRAKE - age + .5) / BRAKE);
            Vec3d step = advance(v);
            motion = motion.multiply(Math.abs(step.x-v.x) < 1e-6 ? 1 : 0, Math.abs(step.y-v.y) < 1e-6 ? 1 : 0,
                    Math.abs(step.z-v.z) < 1e-6 ? 1 : 0);
            place(feet.add(step));
        } else place(feet);
        if (age < CHARGE) return;
        var orb = new BloodOrbEntity(world, player);
        if (!world.spawnEntity(orb)) {
            finish(false, false);
            return;
        }
        sound(SoundEvents.ENTITY_WITCH_THROW, .72f);
        SkillCooldowns.released(player, id, castId);
        finish(true, false);
    }

    private void dive(int age) {
        Vec3d step = advance(motion);
        double ratio = 1;
        for (int axis = 0; axis < 3; axis++) {
            double v = axis == 0 ? motion.x : axis == 1 ? motion.y : motion.z;
            double actual = axis == 0 ? step.x : axis == 1 ? step.y : step.z;
            if (Math.abs(v) > 1e-6) ratio = Math.min(ratio, actual / v);
        }
        Vec3d end = feet.add(motion.multiply(ratio));
        if (!safe(end) || !clear(feet.add(0,player.getHeight()*.5,0), end.add(0,player.getHeight()*.5,0))) { finish(true, false); return; }
        Vec3d from = feet.add(0, player.getHeight() * .5, 0);
        Vec3d to = from.add(end.subtract(feet));
        double nearest = Double.POSITIVE_INFINITY;
        for (var e : world.getEntitiesByClass(LivingEntity.class, new Box(from, to).expand(.8), target -> target != player)) {
            if (!AbilityUseGuard.enemy(player, e)) continue;
            Box box = e.getBoundingBox().expand(player.getWidth()*.5, player.getHeight()*.5, player.getWidth()*.5);
            Vec3d contact = box.contains(from) ? from : box.raycast(from, to).orElse(null);
            if (contact == null || !clear(from, e.getBoundingBox().getCenter())) continue;
            double distance = from.squaredDistanceTo(contact);
            if (distance < nearest) {
                nearest = distance;
                prey = e;
                end = feet.add(contact.subtract(from));
            }
        }
        if (prey != null) {
            if (!atHead()) { finish(true, false); return; }
            Vec3d delta = start.subtract(prey.getPos());
            double yaw = Math.toRadians(prey.getYaw());
            ambush = delta.y >= 3 || delta.horizontalLengthSquared() > 1e-6
                    && (delta.x * Math.sin(yaw) - delta.z * Math.cos(yaw)) >= .5 * delta.horizontalLength();
            since = world.getTime();
            SkillBarSync.countdown(player, id, BITE);
            sound(SoundEvents.ENTITY_PHANTOM_BITE, .86f);
            sync(false);
        } else {
            place(end);
            if (ratio < .99999 || age >= FLIGHT) finish(true, false);
        }
    }

    private void follow(int age) {
        if (!prey.isAlive() || prey.isRemoved() || prey.getWorld() != world || !AbilityUseGuard.enemy(player, prey)) {
            finish(true, !prey.isAlive() && prey.getWorld() == world);
            return;
        }
        Vec3d center = prey.getBoundingBox().getCenter();
        if (feet.squaredDistanceTo(prey.getPos()) > 25 || !clear(feet.add(0,player.getHeight()*.5,0), center)) {
            finish(true, false);
            return;
        }
        if (!atHead()) { finish(true, false); return; }
        if (age % 20 == 0) strike(center);
        if (age >= BITE || !prey.isAlive()) finish(true, true);
    }

    /** The player's aim controls only the exit impulse, never the attachment point. */
    private boolean atHead() {
        Vec3d base = prey.getPos();
        Vec3d top = base.add(0, prey.getHeight() + .02, 0);
        if (!safe(top)) {
            if (!safe(base)) return false;
            var box = player.getBoundingBox().offset(base.subtract(player.getPos()));
            double up = Entity.adjustMovementForCollisions(player,top.subtract(base),box,world,List.of()).y;
            top = base.add(0,up,0);
            if (!safe(top)) return false;
        }
        if (!clear(prey.getBoundingBox().getCenter(),top.add(0,player.getStandingEyeHeight(),0))) return false;
        place(top);
        return true;
    }

    private void strike(Vec3d center) {
        sound(SoundEvents.ENTITY_PLAYER_ATTACK_SWEEP, .75f);
        var hit = ImpactDamageSource.fromCenter(player.getDamageSources().playerAttack(player), center, this);
        for (var victim : world.getEntitiesByClass(LivingEntity.class, new Box(center, center).expand(3),
                e -> e != player)) {
            Vec3d aim = victim.getBoundingBox().getCenter();
            if (aim.squaredDistanceTo(center) > 9 || !AbilityUseGuard.enemy(player, victim) || !clear(center, aim)) continue;
            float damage = victim instanceof PlayerEntity ? 4 : 6;
            if (victim == prey && ambush) damage *= 1.2f;
            float hp = victim.getHealth() + victim.getAbsorptionAmount();
            if (victim.damage(hit, damage) && (victim.getHealth()+victim.getAbsorptionAmount() < hp || !victim.isAlive())) {
                BatDesmodusBloodThirst.gainBlood(player, 5);
            }
        }
    }

    private void finish(boolean success, boolean leap) {
        if (!ACTIVE.remove(player, this)) return;
        sync(true);
        SkillBarSync.clear(player, id);
        if (!success && ORB.equals(id)) {
            // A refund is not a combat gain. Avoid reducing spell disintegration twice.
            if (paid > 0 && player.isAlive() && FormUtils.isBatDesmodus(player)) {
                PowerUtils.setResourceValueAndSync(player, FormIdentifiers.BAT_BLOOD_RESOURCE,
                        Math.min(ResourceBars.maxOf(player, BarKeys.BAT_BLOOD), ResourceBars.get(player, BarKeys.BAT_BLOOD) + paid));
            }
            SkillCooldowns.aborted(player, id, castId);
        } else SkillCooldowns.ended(player, id, castId);
        if (player.getWorld() != world || !player.isAlive() || player.isRemoved()) return;
        stopMotion();
        if (leap) {
            Vec3d aim = player.getRotationVec(1);
            // Retain the last valid head position on death or if the target was just removed.
            if (prey.isAlive() && !prey.isRemoved() && prey.getWorld() == world
                    && feet.squaredDistanceTo(prey.getPos()) <= 25
                    && clear(feet.add(0,player.getHeight()*.5,0),prey.getBoundingBox().getCenter())) atHead();
            player.setVelocity(aim.multiply(.215, .39, .215).add(0,.085,0));
            sound(SoundEvents.ENTITY_BAT_TAKEOFF, 1.25f);
        }
    }

    private void sync(boolean end) {
        if (player.getWorld() != world || player.isRemoved()) return;
        send(player,end);
        for (var viewer : PlayerLookup.tracking(player)) if (viewer != player) send(viewer,end);
    }

    private void send(ServerPlayerEntity viewer, boolean end) {
        if (!ServerPlayNetworking.canSend(viewer, VISUAL)) return;
        var buf = PacketByteBufs.create();
        buf.writeIdentifier(world.getRegistryKey().getValue());
        buf.writeUuid(player.getUuid());
        buf.writeVarInt(player.getId());
        buf.writeVarInt(end ? -1 : prey == null ? 0 : prey.getId());
        buf.writeBoolean(ORB.equals(id));
        buf.writeVarInt((int)(world.getTime()-since));
        ServerPlayNetworking.send(viewer, VISUAL, buf);
    }
}
