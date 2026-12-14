package net.jackcooper.shapeShifterCurseAddon.ability;

import net.jackcooper.shapeShifterCurseAddon.ability.fruit.GrudgeVines;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerWorldEvents;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.jackcooper.shapeShifterCurseAddon.balance.BalanceReader;
import net.jackcooper.shapeShifterCurseAddon.cooldown.SkillCooldowns;
import net.jackcooper.shapeShifterCurseAddon.network.SkillBarSync;
import net.jackcooper.shapeShifterCurseAddon.skill.FormSkillLoadout;
import net.jackcooper.shapeShifterCurseAddon.util.FormIdentifiers;
import net.jackcooper.shapeShifterCurseAddon.util.FormUtils;
import net.jackcooper.shapeShifterCurseAddon.util.WhitelistUtils;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.attribute.EntityAttributeModifier;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.boss.WitherEntity;
import net.minecraft.entity.boss.dragon.EnderDragonEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.projectile.ProjectileEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Identifier;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;

/** 风灵的风场仅由服务端判定，客户端按稀疏的位置快照演出。 */
public final class WindFields {
    public static final Identifier INPUT = new Identifier("ssc_addon", "wind_input");
    public static final Identifier VISUAL = new Identifier("ssc_addon", "wind_field");
    public static final Identifier REBOUND = new Identifier("ssc_addon", "wind_rebound");
    private static final String TORNADO = "ssc_addon:" + FormSkillLoadout.TORNADO;
    private static final String WALL = "ssc_addon:" + FormSkillLoadout.WIND_WALL;
    private static final BalanceReader VORTEX = new BalanceReader("abilities.wind_tornado");
    private static final BalanceReader BARRIER = new BalanceReader("abilities.wind_wall");
    private static final UUID SPEED_ID = UUID.fromString("2f49e605-1be6-4436-a01f-a0be36d931d9");
    private static final Map<ServerWorld, WindFields> ACTIVE = new IdentityHashMap<>();

    private final List<Field> fields = new ArrayList<>();
    // 同一生物只应用一个临时修饰符，离开最后一面墙时再移除。
    private Map<LivingEntity, Double> speeds = new IdentityHashMap<>();
    private Map<LivingEntity, Double> next = new IdentityHashMap<>();

    private WindFields() {}

    public static void register() {
        ServerTickEvents.END_WORLD_TICK.register(world -> {
            WindFields state = ACTIVE.get(world);
            if (state == null) return;
            state.tick(world);
            if (state.fields.isEmpty()) ACTIVE.remove(world);
        });
        ServerWorldEvents.UNLOAD.register((server, world) -> {
            WindFields state = ACTIVE.remove(world);
            if (state != null) state.speeds.keySet().forEach(WindFields::removeSpeed);
        });
    }

    public static void press(ServerPlayerEntity player, int index) {
        if (!FormUtils.isOcelotSP(player) || !player.isAlive() || player.isSpectator()
                || FormSkillLoadout.slotOf(player, FormIdentifiers.OCELOT_SP, index) < 0) return;
        ServerWorld world = player.getServerWorld();
        boolean wall = index == 3;
        String id = wall ? WALL : TORNADO;
        WindFields active = ACTIVE.get(world);
        if (!wall && active != null) {
            Field current = active.find(player, false);
            if (current != null) {
                active.fields.remove(current);
                current.end(world);
                return;
            }
        }
        if (!SkillCooldowns.ready(player, id)) return;
        Vec3d pos = wall ? aim(player) : floor(player, player.getPos().add(0, .05, 0), 6.05);
        if (pos == null || !world.getWorldBorder().contains(BlockPos.ofFloored(pos))
                || !SkillCooldowns.begin(player, id)) return;
        Field field = new Field(player, id, wall, pos);
        ACTIVE.computeIfAbsent(world, ignored -> new WindFields()).fields.add(field);
        SkillCooldowns.released(player, id, field.cast);
        SkillBarSync.countdown(player, id, field.duration);
        field.sync(world, field.duration);
    }

    private static Vec3d aim(ServerPlayerEntity player) {
        BlockHitResult hit = (BlockHitResult) player.raycast(BARRIER.d("range", 16), 1, false);
        return hit.getType() == HitResult.Type.BLOCK && hit.getSide() == Direction.UP && !hit.isInsideBlock()
                ? hit.getPos() : null;
    }

    private static Vec3d floor(ServerPlayerEntity player, Vec3d from, double depth) {
        BlockHitResult hit = player.getWorld().raycast(new RaycastContext(from, from.add(0, -depth, 0),
                RaycastContext.ShapeType.COLLIDER, RaycastContext.FluidHandling.NONE, player));
        return hit.getType() == HitResult.Type.BLOCK && hit.getSide() == Direction.UP && !hit.isInsideBlock()
                ? hit.getPos() : null;
    }

    private Field find(ServerPlayerEntity player, boolean wall) {
        for (Field f : fields) if (f.owner == player && f.wall == wall) return f;
        return null;
    }

    public static boolean reflect(ServerWorld world, ProjectileEntity shot) {
        WindFields state = ACTIVE.get(world);
        return state != null && WindWallReflection.bounce(world, state.fields, shot);
    }

    private void tick(ServerWorld world) {
        fields.removeIf(f -> {
            if (f.owner.isAlive() && !f.owner.isRemoved() && f.owner.getWorld() == world
                    && FormUtils.isOcelotSP(f.owner) && SkillCooldowns.currentCastId(f.owner, f.id) == f.cast) return false;
            f.end(world);
            return true;
        });
        for (var iter = fields.iterator(); iter.hasNext();) {
            Field f = iter.next();
            int left = f.duration - (int) (world.getTime() - f.start);
            if (!f.wall && left >= 0 && left < f.duration && !f.move(world)) left = 0;
            if (left <= 0) {
                iter.remove();
                f.end(world);
                continue;
            }
            boolean boosted = f.boosted;
            if (!f.wall) {
                Field wall = find(f.owner, true);
                f.boosted = wall != null && wall.contains(f.pos.add(0, .05, 0));
            }
            if (boosted != f.boosted || left < f.duration && left % (f.wall ? 20 : 5) == 0) f.sync(world, left);
            f.affect(world, next);
        }
        for (LivingEntity target : speeds.keySet()) if (!next.containsKey(target)) removeSpeed(target);
        next.forEach((target, amount) -> {
            var speed = target.getAttributeInstance(EntityAttributes.GENERIC_MOVEMENT_SPEED);
            if (speed == null) return;
            var current = speed.getModifier(SPEED_ID);
            if (current != null && current.getValue() == amount) return;
            if (current != null) speed.removeModifier(SPEED_ID);
            speed.addTemporaryModifier(new EntityAttributeModifier(SPEED_ID, "Wind wall", amount,
                    EntityAttributeModifier.Operation.MULTIPLY_TOTAL));
        });
        var old = speeds;
        speeds = next;
        next = old;
        next.clear();
    }

    private static void removeSpeed(LivingEntity target) {
        var speed = target.getAttributeInstance(EntityAttributes.GENERIC_MOVEMENT_SPEED);
        if (speed != null) speed.removeModifier(SPEED_ID);
    }

    static final class Field {
        final ServerPlayerEntity owner;
        final boolean wall;
        final double radius, height;
        final String id;
        final long start, cast;
        final int duration;
        final Vec3d step;
        private final Set<UUID> struck = new HashSet<>();
        Vec3d pos;
        boolean boosted;

        Field(ServerPlayerEntity owner, String id, boolean wall, Vec3d pos) {
            this.owner = owner;
            this.id = id;
            this.wall = wall;
            this.pos = pos;
            start = owner.getWorld().getTime();
            cast = SkillCooldowns.currentCastId(owner, id);
            BalanceReader settings = wall ? BARRIER : VORTEX;
            duration = settings.i("duration", wall ? 120 : 60);
            radius = settings.d("radius", wall ? 5 : 3);
            height = settings.d("height", 4);
            step = wall ? Vec3d.ZERO : Vec3d.fromPolar(0, owner.getYaw()).multiply(VORTEX.d("distance", 12) / duration);
        }

        boolean contains(Vec3d point) {
            double x = point.x - pos.x, z = point.z - pos.z;
            return x*x + z*z <= radius*radius && point.y >= pos.y - .01 && point.y < pos.y + height;
        }

        boolean move(ServerWorld world) {
            Vec3d ahead = pos.add(step);
            if (!world.getWorldBorder().contains(BlockPos.ofFloored(ahead))) return false;
            Vec3d ground = floor(owner, ahead.add(0, 1.01, 0), 2.02);
            if (ground == null || ground.y - pos.y > 1.001) return false;
            double y = Math.max(pos.y, ground.y) + .1;
            if (!visible(world, new Vec3d(pos.x, y, pos.z), new Vec3d(ground.x, y, ground.z))) return false;
            pos = ground;
            return true;
        }

        private boolean visible(ServerWorld world, Vec3d from, Vec3d to) {
            return world.raycast(new RaycastContext(from, to, RaycastContext.ShapeType.COLLIDER,
                    RaycastContext.FluidHandling.NONE, owner)).getType() == HitResult.Type.MISS;
        }

        void affect(ServerWorld world, Map<LivingEntity, Double> modifiers) {
            if (!wall && contains(owner.getBoundingBox().getCenter())) GrudgeVines.area(owner,pos,radius+1);
            Box bounds = new Box(pos.x-radius, pos.y-.01, pos.z-radius, pos.x+radius, pos.y+height, pos.z+radius);
            for (LivingEntity target : world.getEntitiesByClass(LivingEntity.class, bounds,
                    e -> e.isAlive() && !e.isSpectator() && e.isAttackable())) {
                Vec3d body = target.getBoundingBox().getCenter();
                if (!contains(body) || target != owner && WhitelistUtils.isProtected(owner, target)) continue;
                if (!visible(world, pos.add(0, .8, 0), body)) continue;
                if (wall) {
                    if (target == owner) modifiers.put(target, BARRIER.d("speed", .2));
                    else modifiers.putIfAbsent(target, -BARRIER.d("slow", .2));
                } else if (target != owner) {
                    pull(world, target);
                }
            }
        }

        void pull(ServerWorld world, LivingEntity target) {
            if (struck.add(target.getUuid())) {
                float amount = NpcCombatEnhancements.scale(owner, target, (float) VORTEX.d("damage", 4), "wind_primary_mul", 1.5);
                target.damage(world.getDamageSources().indirectMagic(owner, owner), amount);
            }
            if (target instanceof WitherEntity || target instanceof EnderDragonEntity || !target.isAlive()) return;
            Vec3d delta = new Vec3d(pos.x-target.getX(), 0, pos.z-target.getZ());
            double strength = (boosted ? BARRIER.d("pull_multiplier", 1.5) : 1)
                    * (target instanceof PlayerEntity ? .5 : 1);
            double len = delta.length();
            Vec3d correction = delta.multiply(Math.min(.36, .44 / Math.max(.01, len)) * strength);
            Vec3d velocity = target.getVelocity();
            Vec3d drag = correction.add(step.multiply(target instanceof PlayerEntity ? .5 : 1));
            if (target instanceof PlayerEntity) drag = drag.add(velocity.x*.65, 0, velocity.z*.65);
            double up = pos.y > target.getY()+.35 && target.isOnGround() ? .43 : velocity.y;
            target.setVelocity(drag.x, up, drag.z);
            target.velocityModified = true;
        }

        void end(ServerWorld world) {
            sync(world, 0);
            if (SkillCooldowns.currentCastId(owner, id) != cast) return;
            SkillBarSync.clear(owner, id);
            SkillCooldowns.completed(owner, id, cast);
        }

        void sync(ServerWorld world, int ticks) {
            for (ServerPlayerEntity observer : PlayerLookup.around(world, pos, 64)) {
                if (!ServerPlayNetworking.canSend(observer, VISUAL)) continue;
                var buf = PacketByteBufs.create();
                buf.writeIdentifier(world.getRegistryKey().getValue());
                buf.writeLong(cast);
                buf.writeBoolean(wall);
                buf.writeBoolean(boosted);
                buf.writeVarInt(ticks);
                buf.writeDouble(pos.x).writeDouble(pos.y).writeDouble(pos.z);
                buf.writeFloat((float)step.x).writeFloat((float)step.z);
                buf.writeFloat((float)radius).writeFloat((float)height);
                ServerPlayNetworking.send(observer, VISUAL, buf);
            }
        }
    }
}
