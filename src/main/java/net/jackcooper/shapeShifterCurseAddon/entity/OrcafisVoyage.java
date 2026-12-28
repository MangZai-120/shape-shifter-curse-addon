package net.jackcooper.shapeShifterCurseAddon.entity;

import net.jackcooper.shapeShifterCurseAddon.entity.OrcafisDens.Calf;
import net.jackcooper.shapeShifterCurseAddon.entity.OrcafisDens.Den;
import net.jackcooper.shapeShifterCurseAddon.entity.OrcafisEntity.Motion;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.registry.tag.BiomeTags;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.Heightmap;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;

/** At sea the father retains his UUID, health, cooldowns and equipment without ticking an ocean chunk. */
final class OrcafisVoyage {
    // Two blocks inside the surveyed 11x11 swim area, with room for the father's full width.
    private static final int SURFACING_DISTANCE = OrcafisNest.SEA_EXIT_DISTANCE - 4;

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
            if (den.rescueAt != null && !world.shouldTickEntity(den.rescueAt) && world.shouldTickEntity(destination)) {
                den.rescueAt = destination.toImmutable();
                den.dirty();
            }
            return;
        }
        long now = world.getTime();
        if (den.father != null) {
            den.leaveAt = now + 600;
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
                    Vec3d at = landing(world, mother, den.home, den.home);
                    if (at != null) {
                        mother.refreshPositionAndAngles(at.x, at.y, at.z, mother.getYaw(), 0);
                        mother.playSound(OrcafisSounds.AMBIENT, 1f, 1f);
                    }
                }
            }
        }
        if (!den.threats.isEmpty()) den.threats.values().removeIf(end -> end <= now);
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
            if (delivery && world.shouldTickEntity(den.home)) summon(world, den, den.home);
            return;
        }
        if (den.father.family.target() != null || den.father.attacking()) return;
        if (delivery && den.basket != null && den.home.isWithinDistance(den.father.getPos(), 12)
                && world.isChunkLoaded(den.basket)) {
            if (OrcafisProvisions.deliver(world, den.basket, den.id)) {
                den.father.playSound(OrcafisSounds.REPLY, 1.8f, 1f);
                den.schedule(world);
                den.leaveAt = now + 600;
            } else den.basket = null;
        }
        if (den.motherDead || !den.threats.isEmpty() || delivery || den.leaveAt > now) return;
        // At a broad beach the old 16-block cutoff could remove him while still on dry
        // sand. Keep a land fallback beyond the channel if terrain was rebuilt later.
        int departure = den.seaward == null ? 16 : den.father.waterAtFeet() ? SURFACING_DISTANCE : SURFACING_DISTANCE + 2;
        if (!den.home.isWithinDistance(den.father.getPos(), departure) && den.father.getTarget() == null) {
            den.atSea = den.father.writeNbt(new NbtCompound());
            den.offshore = true;
            den.father.discard();
            den.dirty();
        }
    }

    private static boolean due(ServerWorld world, Den den) {
        return den.deliveryDay >= 0 && !den.calves.isEmpty() && Den.day(world) >= den.deliveryDay;
    }

    private static boolean arrive(ServerWorld world, Den den) {
        BlockPos destination = den.rescueAt == null ? den.home : den.rescueAt;
        if (!world.shouldTickEntity(destination)) destination = den.home;
        if (!world.shouldTickEntity(destination)) return false;
        OrcafisEntity father = den.father;
        if (father == null && (!den.offshore || world.getEntity(den.fatherId) != null)) return false;
        if (father != null && (father.isDowned() || father.risingFromRescue())) return false;
        BlockPos shore = den.seaward != null && destination.equals(den.home)
                ? den.home.offset(den.seaward, SURFACING_DISTANCE).withY(world.getSeaLevel() - 2)
                : sea(world, destination, 9, 17);
        if (father == null) {
            father = RegAddonEntities.ORCAFIS.create(world);
            if (father == null) return false;
            if (den.atSea != null) father.readNbt(den.atSea.copy());
            father.setFather(true);
            father.setUuid(den.fatherId);
            father.family.join(den);
        }
        Vec3d point = landing(world, father, shore == null ? destination : shore, destination);
        if (point == null && !destination.equals(den.home) && world.shouldTickEntity(den.home)) {
            point = landing(world, father, den.home, den.home);
        }
        if (point == null) return false;
        father.refreshPositionAndAngles(point.x, point.y, point.z, father.getYaw(), 0);
        father.face(Vec3d.ofCenter(destination).subtract(point), 180);
        if (den.father == null && !world.spawnEntity(father)) return false;
        father.begin(father.waterAtFeet() ? Motion.SWIM : Motion.WALK);
        father.playSound(father.waterAtFeet() ? SoundEvents.ENTITY_GENERIC_SPLASH : SoundEvents.ENTITY_RAVAGER_STEP, 1.8f, .7f);
        if (father.waterAtFeet()) world.spawnParticles(ParticleTypes.SPLASH, point.x, point.y+2, point.z, 50, 2, .8, 2, .2);
        den.leaveAt = world.getTime() + 600;
        den.arrival = den.fatherTicketUntil = 0;
        den.rescueAt = null;
        den.dirty();
        return true;
    }

    private static @Nullable Vec3d landing(ServerWorld world, OrcafisEntity parent, BlockPos shore, BlockPos near) {
        if (!shore.equals(near)) {
            Vec3d point = clearLanding(world, parent, shore);
            if (point != null) return point;
            // A fishing mother can have her tail across the middle of the channel.
            // Its eleven-block width leaves room for the father on either side.
            Direction side = Math.abs(shore.getX() - near.getX()) > Math.abs(shore.getZ() - near.getZ())
                    ? Direction.SOUTH : Direction.EAST;
            point = clearLanding(world, parent, shore.offset(side, 4));
            if (point == null) point = clearLanding(world, parent, shore.offset(side, -4));
            if (point != null) return point;
        }
        for (int i = 1; i <= 24; i++) {
            double angle = i * Math.PI / 6;
            int r = i <= 12 ? 11 : 7;
            BlockPos p = near.add((int) Math.round(Math.cos(angle)*r), 0, (int) Math.round(Math.sin(angle)*r));
            Vec3d point = clearLanding(world, parent, p);
            if (point != null) return point;
        }
        return null;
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

    static @Nullable BlockPos fishingWater(ServerWorld world, Den den) {
        Direction front = den.seaward;
        if (front != null) {
            // Each open-water patch is 11 wide. Overlap patches on the way out so a
            // school on the far side of a headland cannot pull the parent into the rock.
            BlockPos start = den.home.offset(front, OrcafisNest.SEA_EXIT_DISTANCE);
            BlockPos water = openPatch(world, start);
            if (water != null) {
                int steps = world.random.nextBetween(1, 4);
                for (int i = 0; i < steps; i++) {
                    BlockPos next = openPatch(world, water.offset(front, 6)
                            .offset(front.rotateYClockwise(), world.random.nextBetween(-4, 4)));
                    if (next == null) break;
                    water = next;
                }
                return water;
            }
        }
        // Pre-existing dens have no recorded entrance.
        BlockPos water = sea(world, den.home, 28, 52);
        return water != null ? water : sea(world, den.home, 9, OrcafisNest.SEA_EXIT_DISTANCE);
    }

    private static @Nullable BlockPos openPatch(ServerWorld world, BlockPos column) {
        if (!world.shouldTickEntity(column)) return null;
        BlockPos water = OrcafisHabitat.openWater(world, column.getX(), column.getZ(), false);
        return water != null && water.getY() == world.getSeaLevel() - 3 ? water : null;
    }

    private static @Nullable BlockPos sea(ServerWorld world, BlockPos home, int min, int max) {
        double angle = world.random.nextDouble() * Math.PI * 2;
        BlockPos fallback = null;
        BlockPos.Mutable surface = new BlockPos.Mutable();
        for (int i = 0; i < 24; i++) {
            int distance = world.random.nextBetween(min, max);
            int x = home.getX() + (int) Math.round(Math.cos(angle)*distance);
            int z = home.getZ() + (int) Math.round(Math.sin(angle)*distance);
            angle += Math.PI * 2 / 24;
            surface.set(x, world.getSeaLevel(), z);
            if (!world.shouldTickEntity(surface)) continue;
            // Check the column once. After the first fallback only ocean candidates matter.
            BlockPos water = OrcafisHabitat.openWater(world, x, z, fallback != null);
            // The heightmap can see an ocean on the other side of a cave ceiling. Keep
            // fishing and emergency arrivals on the same level as the family.
            if (water == null || Math.abs(water.getY() - home.getY()) > 8) continue;
            if (fallback != null || world.getBiome(surface).isIn(BiomeTags.IS_OCEAN)) return water;
            fallback = water;
        }
        return fallback;
    }

    static void guard(ServerWorld world, OrcafisEntity father, Den den, OrcafisEncounter movement) {
        Vec3d home = Vec3d.ofBottomCenter(den.home);
        if (den.motherDead || den.leaveAt > world.getTime() || due(world, den)) {
            father.family.followHome(movement, home, 7);
        } else if (den.seaward != null) {
            father.family.follow(movement, channel(world, den), 1);
        } else {
            Vec3d away = father.getPos().subtract(home).multiply(1,0,1);
            if (away.lengthSquared() < .1) away = Vec3d.fromPolar(0, father.getYaw());
            father.family.follow(movement, home.add(away.normalize().multiply(22)), 1);
        }
    }

    static Vec3d channel(World world, Den den) {
        return Vec3d.ofCenter(den.home.offset(den.seaward, OrcafisNest.SEA_EXIT_DISTANCE).withY(world.getSeaLevel() - 3));
    }
}
