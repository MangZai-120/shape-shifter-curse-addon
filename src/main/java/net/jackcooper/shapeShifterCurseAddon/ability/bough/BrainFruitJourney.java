package net.jackcooper.shapeShifterCurseAddon.ability.bough;

import java.util.ArrayDeque;
import java.util.Deque;
import net.jackcooper.shapeShifterCurseAddon.ability.bough.BrainFruitPath.Step;
import net.jackcooper.shapeShifterCurseAddon.ability.bough.BrainFruitPath.Terrain;
import net.jackcooper.shapeShifterCurseAddon.entity.BrainFruitEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtList;
import net.minecraft.util.math.Vec3d;

/** Only exists from dig-in through emergence. Replanting an item has no journey or movement cooldown. */
public final class BrainFruitJourney {
    private static final double SPEED = .1;
    private final Vec3d destination;
    private final Deque<Step> ahead = new ArrayDeque<>();
    private final Deque<Vec3d> safe = new ArrayDeque<>();
    private double remaining = BrainFruitProjection.RANGE;

    public BrainFruitJourney(BrainFruitPath route) {
        destination = route.end();
        safe.add(route.steps().get(0).pos());
        follow(route);
    }

    private void follow(BrainFruitPath route) {
        ahead.clear();
        ahead.addAll(route.steps());
        ahead.removeFirst();
    }

    public Vec3d heading(Vec3d from) {
        return ahead.isEmpty() ? Vec3d.ZERO : ahead.getFirst().pos().subtract(from);
    }

    /** Returns true once the fruit can emerge. A changed route never refunds distance. */
    public boolean advance(BrainFruitEntity fruit) {
        Terrain terrain = new Terrain(fruit);
        Vec3d here = fruit.getPos();
        if (ahead.isEmpty() || !passable(terrain, here, ahead.getFirst())) {
            if (!onSurface(terrain, here)) {
                if (!retreat(fruit)) return false;
                remaining = Math.max(0, remaining - here.distanceTo(fruit.getPos()));
            }
            BrainFruitPath route = BrainFruitPath.replan(fruit, destination, remaining);
            if (route == null) return retreat(fruit);
            follow(route);
            if (ahead.isEmpty()) return retreat(fruit);
            here = fruit.getPos();
        }
        Step target = ahead.getFirst();
        double distance = here.distanceTo(target.pos());
        double move = Math.min(distance, SPEED);
        if (move > remaining + 1e-6) return retreat(fruit);
        Vec3d next = distance <= SPEED + 1e-8 ? ahead.removeFirst().pos() : here.lerp(target.pos(), SPEED / distance);
        remaining = Math.max(0, remaining - here.distanceTo(next));
        fruit.setPosition(next);
        if (!target.throughWall() && terrain.canLand(next)) safe.addLast(next);
        return ahead.isEmpty() && retreat(fruit);
    }

    private boolean passable(Terrain terrain, Vec3d from, Step step) {
        Vec3d end = step.pos();
        if (ahead.size() == 1 && !terrain.canLand(end)) return false;
        if (Math.abs(from.y - end.y) > 1e-6) return true; // The vertical segment lies on the step's edge.
        double distance = from.distanceTo(end);
        Vec3d middle = from.lerp(end, Math.min(.5, SPEED * .5 / distance));
        if (step.throughWall()) {
            Vec3d exit = end.add(end.subtract(from).normalize().multiply(1e-5));
            return terrain.supported(middle.x, middle.z, middle.y)
                    && Double.isFinite(terrain.ground(exit.x, exit.z, exit.y));
        }
        if (!onSurface(terrain, middle)) return false;
        return distance <= SPEED + 1e-5 || onSurface(terrain, from.lerp(end, (SPEED + 1e-5) / distance));
    }

    private static boolean onSurface(Terrain terrain, Vec3d at) {
        return Math.abs(terrain.ground(at.x, at.z, at.y) - at.y) < 1e-6;
    }

    public boolean retreat(BrainFruitEntity fruit) {
        Terrain terrain = new Terrain(fruit);
        if (terrain.canLand(fruit.getPos())) return true;
        for (var it = safe.descendingIterator(); it.hasNext();) {
            Vec3d pos = it.next();
            if (terrain.canLand(pos)) {
                fruit.setPosition(pos);
                return true;
            }
        }
        // The whole trail may have been dug up, including the original footprint.
        for (int r = 1; r <= 3; r++) {
            for (int dx = -r; dx <= r; dx++) for (int dz = -r; dz <= r; dz++) {
                if (Math.max(Math.abs(dx), Math.abs(dz)) != r) continue;
                double x = fruit.getBlockX() + dx + .5, z = fruit.getBlockZ() + dz + .5;
                double y = terrain.ground(x, z, fruit.getY());
                if (Double.isFinite(y) && terrain.canLand(new Vec3d(x, y, z))) {
                    fruit.setPosition(x, y, z);
                    return true;
                }
            }
        }
        return false;
    }

    public void save(NbtCompound nbt) {
        nbt.putDouble("DestX", destination.x);
        nbt.putDouble("DestY", destination.y);
        nbt.putDouble("DestZ", destination.z);
        nbt.putDouble("RemainingTravel", remaining);
        var legs = new NbtList();
        for (Step step : ahead) {
            NbtCompound point = writePoint(step.pos());
            point.putBoolean("Tunnel", step.throughWall());
            legs.add(point);
        }
        nbt.put("TravelSteps", legs);
        var anchors = new NbtList();
        for (Vec3d point : safe) anchors.add(writePoint(point));
        nbt.put("TravelAnchors", anchors);
    }

    public BrainFruitJourney(NbtCompound nbt) {
        destination = new Vec3d(nbt.getDouble("DestX"), nbt.getDouble("DestY"), nbt.getDouble("DestZ"));
        // Older saves only stored the destination. An empty queue replans from the current position.
        if (nbt.contains("RemainingTravel")) remaining = nbt.getDouble("RemainingTravel");
        if (!(remaining >= 0 && remaining <= BrainFruitProjection.RANGE)) remaining = 0;
        for (var entry : nbt.getList("TravelSteps", NbtElement.COMPOUND_TYPE)) {
            var point = (NbtCompound)entry;
            ahead.add(new Step(readPoint(point), point.getBoolean("Tunnel")));
        }
        for (var entry : nbt.getList("TravelAnchors", NbtElement.COMPOUND_TYPE))
            safe.add(readPoint((NbtCompound)entry));
    }

    private static NbtCompound writePoint(Vec3d point) {
        NbtCompound tag = new NbtCompound();
        tag.putDouble("X", point.x);
        tag.putDouble("Y", point.y);
        tag.putDouble("Z", point.z);
        return tag;
    }

    private static Vec3d readPoint(NbtCompound tag) {
        return new Vec3d(tag.getDouble("X"), tag.getDouble("Y"), tag.getDouble("Z"));
    }
}
