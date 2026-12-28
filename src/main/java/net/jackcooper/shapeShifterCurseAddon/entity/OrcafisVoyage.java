package net.jackcooper.shapeShifterCurseAddon.entity;

import java.util.UUID;
import net.jackcooper.shapeShifterCurseAddon.entity.OrcafisDens.Calf;
import net.jackcooper.shapeShifterCurseAddon.entity.OrcafisDens.Den;
import net.jackcooper.shapeShifterCurseAddon.entity.OrcafisDens.Duty;
import net.jackcooper.shapeShifterCurseAddon.entity.OrcafisEntity.Motion;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.Heightmap;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;

/** Parents at sea keep their identity, health, cooldowns and equipment without ticking an ocean chunk. */
final class OrcafisVoyage {
    static final int VISIT = 90 * 20;

    private OrcafisVoyage() {}

    static void giveFish(ServerPlayerEntity child, Den den, Calf calf) {
        var inventory = child.getInventory();
        boolean changed = false;
        // Vanilla insertStack discards overflow in creative mode. Offer only as much as the chosen slot can hold.
        for (ItemStack stack : calf.catchOfDay) {
            while (!stack.isEmpty()) {
                int slot = inventory.getOccupiedSlotWithRoomForStack(stack);
                if (slot < 0) slot = inventory.getEmptySlot();
                if (slot < 0) break;
                int room = Math.min(stack.getMaxCount(), inventory.getMaxCountPerStack()) - inventory.getStack(slot).getCount();
                int count = Math.min(room, stack.getCount());
                if (count <= 0) break;
                ItemStack portion = stack.copyWithCount(count);
                inventory.insertStack(slot, portion);
                int accepted = count - portion.getCount();
                if (accepted <= 0) break;
                stack.decrement(accepted);
                changed = true;
            }
        }
        if (changed) {
            calf.catchOfDay.removeIf(ItemStack::isEmpty);
            inventory.markDirty();
            den.dirty();
        }
        if (!calf.catchOfDay.isEmpty()) OrcafisFamily.tell(child, "full");
        else child.playSound(SoundEvents.ENTITY_ITEM_PICKUP, SoundCategory.PLAYERS, .85f, 1.05f);
    }

    static void summon(ServerWorld world, Den den, BlockPos destination) {
        if (den.fatherDead || world.getRegistryKey() != den.dimension) return;
        if (den.arrival != 0) {
            if (den.rescueAt == null || !world.shouldTickEntity(den.rescueAt) && world.shouldTickEntity(destination)) {
                den.rescueAt = destination.toImmutable();
                den.dirty();
            }
            return;
        }
        long now = world.getTime();
        if (den.father != null) {
            den.leaveAt = now + VISIT;
            if (den.father.isDowned() || den.father.risingFromRescue()
                    || destination.isWithinDistance(den.father.getPos(), 64)
                    && world.shouldTickEntity(den.father.getBlockPos())) return;
        }
        den.arrival = now + 100;
        den.rescueAt = destination.toImmutable();
        world.playSound(null, destination, OrcafisSounds.REPLY, SoundCategory.HOSTILE, 2.1f, .84f);
        den.state.wake(den);
        den.dirty();
    }

    static void tick(ServerWorld world, Den den) {
        long now = world.getTime();
        if (den.motherTicketUntil > 0) {
            if (now >= den.motherTicketUntil) den.motherTicketUntil = 0;
            else if (den.mother != null && world.shouldTickEntity(den.mother.getBlockPos())) {
                OrcafisEntity mother = den.mother;
                if (!mother.isAlive() || mother.isDowned() || mother.nest().caringForEgg()) {
                    den.motherTicketUntil = 0;
                } else if (!mother.attacking() && !mother.risingFromRescue()
                        && mother.family.target() == null && world.shouldTickEntity(den.home)) {
                    den.motherTicketUntil = 0;
                    if (!watched(world, mother.getPos(), horizon(world)))
                        approach(world, den, mother, den.home, false);
                }
            }
        }
        if (!den.threats.isEmpty()) den.threats.values().removeIf(end -> end <= now);
        fishing(world, den);
        if (den.cryAt > 0 && now >= den.cryAt && (!den.reply || den.arrival == 0)) {
            OrcafisEntity responder = den.motherDead ? den.father : den.mother;
            if (responder != null && responder.isAlive() && !responder.isDowned()
                    && world.shouldTickEntity(responder.getBlockPos())) {
                responder.playSound(den.reply ? OrcafisSounds.REPLY : OrcafisSounds.MOURN,
                        1.7f, den.motherDead ? .84f : 1f);
                // An unloaded nest can miss both deadlines. Leave the full pause after the audible lament.
                if (!den.reply && den.roarAt > 0) den.roarAt = Math.max(den.roarAt, now + 40);
                den.cryAt = 0;
                den.reply = false;
                den.dirty();
            }
        }
        if (den.roarAt > 0 && now >= den.roarAt) {
            boolean silent = den.motherDead || den.foes.isEmpty();
            if (silent || den.cryAt == 0 && den.mother != null && !den.mother.isDowned()
                    && world.shouldTickEntity(den.mother.getBlockPos())) {
                if (!silent) den.mother.playSound(OrcafisSounds.RAGE, 2.4f, 1f);
                den.roarAt = 0;
                den.dirty();
            }
        }

        if (den.basket == null && now >= den.nextBasketCheck && world.shouldTickEntity(den.home)) {
            den.basket = OrcafisProvisions.ensureBasket(world, den.home, den.id);
            den.nextBasketCheck = now + 600;
            if (den.basket != null) den.dirty();
        }
        if (den.fatherDead) return;
        if (den.arrival == 0 && !den.foes.isEmpty() && den.mother != null && den.mother.nest().caringForEgg()
                && (den.father == null || !world.shouldTickEntity(den.father.getBlockPos()))) {
            // A brooding mother cannot leave her clutch to pursue a returning killer.
            for (var id : den.foes) {
                if (world.getEntity(id) instanceof LivingEntity enemy
                        && den.home.isWithinDistance(enemy.getPos(), 64) && den.mother.canDefendAgainst(enemy)) {
                    summon(world, den, den.home);
                    break;
                }
            }
        }
        // Tracking range can exceed simulation distance. Wake the original father in either case.
        if (den.arrival != 0 && !den.offshore && now + 30 >= den.arrival
                && (den.father == null || !world.shouldTickEntity(den.father.getBlockPos()))) {
            BlockPos prior = den.father == null ? den.lastFather : den.father.getBlockPos();
            if (den.fatherTicketUntil == 0 && prior != null
                    && (world.shouldTickEntity(den.home) || den.rescueAt != null && world.shouldTickEntity(den.rescueAt))) {
                OrcafisEncounter.keepActive(world, prior, den.fatherId);
                den.fatherTicketUntil = now + 60;
            }
            if (now >= den.fatherTicketUntil) {
                den.arrival = den.fatherTicketUntil = 0;
                den.rescueAt = null;
                den.dirty();
            }
            return;
        }
        if (den.arrival != 0 && now >= den.arrival && !arrive(world, den)) {
            den.arrival = now + 60;
            return;
        }
        if (den.father != null && (den.father.isDowned() || !den.father.isAlive())) return;

        if (den.arrival != 0) return;
        boolean delivery = due(world, den);
        if (den.father == null || !world.shouldTickEntity(den.father.getBlockPos())) {
            if (delivery && world.shouldTickEntity(den.home)) {
                if (!den.offshore) summon(world, den, den.home);
                else {
                    den.arrival = now + 100;
                    den.rescueAt = null;
                    den.dirty();
                }
            }
            return;
        }
        if (den.father.family.target() != null || den.father.attacking()) return;
        if (delivery && den.home.isWithinDistance(den.father.getPos(), 12) && world.shouldTickEntity(den.home)) {
            OrcafisProvisions.deliver(world, den);
            den.father.playSound(OrcafisSounds.REPLY, 1.8f, 1f);
            den.schedule(world);
            den.leaveAt = now + VISIT;
        }
        if (den.motherDead || !den.threats.isEmpty() || delivery || den.leaveAt > now) return;
        depart(world, den, den.father);
    }

    static void finishCatch(ServerWorld world, Den den, Calf calf) {
        calf.fishing = 0;
        calf.catchOfDay.addAll(OrcafisProvisions.catchFish(world));
        calf.meal = Den.day(world);
        den.returning = true;
        den.dirty();
    }

    // Keep the crossing inside the simulation distance. The outer eight blocks
    // are already fully faded on the client, even with increased entity range.
    static int horizon(ServerWorld world) {
        var players = world.getServer().getPlayerManager();
        return MathHelper.clamp((Math.min(players.getSimulationDistance(), players.getViewDistance()) - 1) * 16, 48, 112);
    }

    static boolean inSight(ServerPlayerEntity player, Vec3d point, int radius) {
        var camera = player.getCameraEntity();
        double dx = camera.getX() - point.x, dz = camera.getZ() - point.z;
        return dx * dx + dz * dz <= radius * radius;
    }

    private static boolean watched(ServerWorld world, Vec3d point, int radius) {
        for (ServerPlayerEntity player : world.getPlayers()) {
            if (inSight(player, point, radius)) return true;
        }
        return false;
    }

    private static void depart(ServerWorld world, Den den, OrcafisEntity parent) {
        int horizon = parent.seaHorizon();
        if (horizon == 0 || !parent.isAlive() || parent.isDowned() || parent.risingFromRescue()
                || parent.attacking() || parent.getTarget() != null || parent.family.target() != null
                || parent.hasPassengers() || parent.hasVehicle() || !parent.waterAtFeet()
                || parent.nest() != null && parent.nest().caringForEgg()
                || den.home.isWithinDistance(parent.getPos(), horizon)
                || watched(world, parent.getPos(), horizon + 2)) return;
        // The unload callback must see the saved parent before discard. This is not a death.
        NbtCompound saved = parent.writeNbt(new NbtCompound());
        if (parent.isFather()) {
            den.atSea = saved;
            den.offshore = true;
        } else {
            den.motherAtSea = saved;
        }
        parent.discard();
        den.dirty();
    }

    private static void fishing(ServerWorld world, Den den) {
        boolean dad = den.motherDead;
        OrcafisEntity fisher = dad ? den.father : den.mother;
        boolean fishing = den.duty == Duty.FISH && !den.returning;
        if (fisher != null) {
            if (fishing && den.threats.isEmpty()) depart(world, den, fisher);
            return;
        }
        if (dad ? den.fatherDead || !den.offshore || den.arrival != 0 : den.motherAtSea == null) return;
        // The den ticks once per ten game ticks while the fisher is off the map.
        // Keep the same calf's saved countdown through reloads and interruptions.
        if (fishing && den.threats.isEmpty()) {
            Calf calf = den.calves.get(den.requester);
            calf.fishing = Math.max(0, calf.fishing - 10);
            den.dirty();
            if (calf.fishing > 0) return;
            finishCatch(world, den, calf);
        }
        if (world.getTime() < den.nextSeaSearch || !world.shouldTickEntity(den.home)) return;
        if (!returnFromSea(world, den, dad, den.home)) den.nextSeaSearch = world.getTime() + 60;
    }

    private static boolean returnFromSea(ServerWorld world, Den den, boolean father, BlockPos destination) {
        UUID id = father ? den.fatherId : den.id;
        if (world.getEntity(id) != null) return false;
        OrcafisEntity parent = RegAddonEntities.ORCAFIS.create(world);
        if (parent == null) return false;
        NbtCompound saved = father ? den.atSea : den.motherAtSea;
        if (saved != null) parent.readNbt(saved.copy());
        parent.setFather(father);
        parent.setUuid(id);
        parent.family.join(den);
        boolean urgent = father && den.rescueAt != null || !den.threats.isEmpty();
        if (!approach(world, den, parent, destination, urgent) || !world.spawnEntity(parent)) return false;
        den.dirty();
        return true;
    }

    private static boolean approach(ServerWorld world, Den den, OrcafisEntity parent,
                                    BlockPos destination, boolean urgent) {
        int horizon = urgent ? 48 : horizon(world);
        Vec3d point = entry(world, den, parent, destination, horizon);
        // A coastline with a small bay may not have room for the full crossing.
        if (point == null && horizon > 48) {
            horizon = 48;
            point = entry(world, den, parent, destination, horizon);
        }
        if (point == null) return false;
        parent.setSeaHorizon(horizon);
        parent.refreshPositionAndAngles(point.x, point.y, point.z, 0, 0);
        parent.face(Vec3d.ofCenter(destination).subtract(point), 180);
        parent.begin(parent.waterAtFeet() ? Motion.SWIM : Motion.WALK);
        return true;
    }

    // Start in the direction of the nest's entrance. In an inland emergency or a
    // rebuilt bay, keep a safe, unseen overland approach as the last resort.
    private static @Nullable Vec3d entry(ServerWorld world, Den den, OrcafisEntity parent,
                                         BlockPos destination, int horizon) {
        Direction front = den.seaward == null ? Direction.SOUTH : den.seaward;
        double start = Math.atan2(front.getOffsetZ(), front.getOffsetX());
        Vec3d land = null;
        for (int step = 0; step < 16; step++) {
            double angle = start + (step % 2 == 0 ? step / 2 : -(step + 1) / 2) * Math.PI / 8;
            for (int distance = horizon + 6; distance <= horizon + 54; distance += 16) {
                BlockPos pos = destination.add((int)Math.round(distance * Math.cos(angle)), 0,
                        (int)Math.round(distance * Math.sin(angle)));
                if (!world.shouldTickEntity(pos) || !world.isChunkLoaded(pos)
                        || watched(world, Vec3d.ofCenter(pos), horizon + 2)) continue;
                BlockPos deep = deepWater(world, destination, pos);
                if (deep != null) {
                    Vec3d at = clearLanding(world, parent, deep);
                    if (at != null) return at;
                } else if (horizon == 48 && land == null) {
                    land = clearLanding(world, parent, pos);
                }
            }
        }
        return land;
    }

    private static @Nullable BlockPos deepWater(ServerWorld world, BlockPos origin, BlockPos pos) {
        if (!world.isChunkLoaded(pos) || !world.getWorldBorder().contains(pos)) return null;
        int top = world.getTopY(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, pos.getX(), pos.getZ()) - 1;
        if (Math.abs(top - origin.getY()) > 8 || !OrcafisHabitat.water(world, pos.withY(top))) return null;
        // Dive below the surface as the parent clears the shallows.
        for (int depth = 8; depth >= 2; depth -= 3) {
            if (OrcafisHabitat.clearWater(world, pos.getX(), top, pos.getZ(), 2, depth + 1))
                return pos.withY(top - depth);
        }
        return null;
    }

    static @Nullable BlockPos outward(ServerWorld world, Den den, OrcafisEntity parent) {
        BlockPos here = parent.getBlockPos();
        double dx = here.getX() - den.home.getX(), dz = here.getZ() - den.home.getZ();
        double start = dx * dx + dz * dz > 4 ? Math.atan2(dz, dx) : Math.toRadians(parent.getYaw() + 90);
        double fromHome = Math.sqrt(dx * dx + dz * dz);
        int step = parent.waterAtFeet() ? 18 : 28;
        BlockPos best = null;
        double bestScore = -Double.MAX_VALUE;
        for (int i = 0; i < 8; i++) {
            double angle = start + i * Math.PI / 4;
            BlockPos pos = here.add((int)Math.round(Math.cos(angle) * step), 0, (int)Math.round(Math.sin(angle) * step));
            double progress = Math.hypot(pos.getX() - den.home.getX(), pos.getZ() - den.home.getZ()) - fromHome;
            if (progress < 0) continue;
            double nearestSquared = 144 * 144;
            for (ServerPlayerEntity viewer : world.getPlayers()) {
                var camera = viewer.getCameraEntity();
                double x = pos.getX() + .5 - camera.getX(), z = pos.getZ() + .5 - camera.getZ();
                nearestSquared = Math.min(nearestSquared, x * x + z * z);
            }
            double score = Math.sqrt(nearestSquared) + progress * .6;
            if (score <= bestScore) continue;
            BlockPos water = deepWater(world, den.home, pos);
            if (water != null) {
                bestScore = score;
                best = water;
            }
        }
        return best;
    }

    private static boolean due(ServerWorld world, Den den) {
        return den.deliveryDay >= 0 && !den.calves.isEmpty() && Den.day(world) >= den.deliveryDay;
    }

    private static boolean arrive(ServerWorld world, Den den) {
        BlockPos destination = den.rescueAt != null && world.shouldTickEntity(den.rescueAt)
                ? den.rescueAt : den.home;
        if (!world.shouldTickEntity(destination)) return false;
        if (den.father == null) {
            if (!den.offshore || !returnFromSea(world, den, true, destination)) return false;
        } else {
            OrcafisEntity father = den.father;
            if (father.isDowned() || father.risingFromRescue()) return false;
            // A visible father can simply turn around. Only reposition a distant, unseen adult.
            if (!destination.isWithinDistance(father.getPos(), 64) && !watched(world, father.getPos(), horizon(world))
                    && !approach(world, den, father, destination, true)) return false;
        }
        den.leaveAt = world.getTime() + VISIT;
        den.arrival = den.fatherTicketUntil = 0;
        den.rescueAt = null;
        den.dirty();
        return true;
    }

    // Don't place a 6.67-block-tall parent inside the roof of a wreck or over its eggs.
    private static @Nullable Vec3d clearLanding(ServerWorld world, OrcafisEntity parent, BlockPos p) {
        if (!world.shouldTickEntity(p) || !world.isChunkLoaded(p.add(-2,0,-2)) || !world.isChunkLoaded(p.add(2,0,2))
                || !world.isChunkLoaded(p.add(-2,0,2)) || !world.isChunkLoaded(p.add(2,0,-2))) return null;
        // The distress call may come from the apex of a leap. Check the actual surface
        // below that column without sending a cave resident to the roof above it.
        int surface = world.getTopY(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, p.getX(), p.getZ());
        if (surface < p.getY() - 3 && surface >= p.getY() - 24) p = p.withY(surface);
        for (int dy = 0; dy <= 6; dy++) {
            BlockPos floor = p.up((dy%2==0 ? 1 : -1) * ((dy+1)/2));
            if (!world.getBlockState(floor.down()).isSolidBlock(world, floor.down()) && !OrcafisHabitat.water(world,floor)) continue;
            Vec3d at = Vec3d.ofBottomCenter(floor);
            Box bounds = parent.getDimensions(parent.getPose()).getBoxAt(at);
            if (world.getWorldBorder().contains(bounds) && world.isSpaceEmpty(parent, bounds)
                    && world.getOtherEntities(parent, bounds, e -> e instanceof LivingEntity).isEmpty()) return at;
        }
        return null;
    }

    static void guard(ServerWorld world, OrcafisEntity father, Den den, OrcafisEncounter movement) {
        Vec3d home = Vec3d.ofBottomCenter(den.home);
        if (den.motherDead || den.leaveAt > world.getTime() || due(world, den)) {
            // Leave the mouth of the swim channel clear for a patrolling mother.
            if (den.seaward != null && den.home.isWithinDistance(father.getPos(), 14)) {
                if (den.fatherRest == null) {
                    Direction side = den.seaward.rotateYClockwise();
                    BlockPos bank = den.home.offset(den.seaward, 3);
                    if (den.basket != null && bank.offset(side, 6).getSquaredDistance(den.basket) < 25)
                        side = side.getOpposite();
                    den.fatherRest = clearLanding(world, father, bank.offset(side, 6));
                    if (den.fatherRest == null) den.fatherRest = clearLanding(world, father, bank.offset(side, -6));
                    if (den.fatherRest == null) den.fatherRest = home;
                }
                if (!den.fatherRest.equals(home)) {
                    if (father.family.follow(movement, den.fatherRest, 1.5))
                        father.face(Vec3d.of(den.seaward.getVector()), 6);
                    return;
                }
            }
            father.family.followHome(movement, home, 7);
        } else {
            den.fatherRest = null;
            father.family.sail(world, movement);
        }
    }

    static Vec3d channel(World world, Den den) {
        return Vec3d.ofCenter(den.home.offset(den.seaward, OrcafisNest.SEA_EXIT_DISTANCE).withY(world.getSeaLevel() - 3));
    }
}
