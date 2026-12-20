package net.jackcooper.shapeShifterCurseAddon.client;

import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;
import virtuoel.pehkui.util.ScaleUtils;

/** One tick of a surface trail. Both arms keep their original heading through a turn. */
final class OrcafisSternWake {
    static final int LIFE = 20;
    private final long born;
    private final double x, z, level;
    private final float dx, dz, size, speed;
    private final int count, seed;
    private final BlockPos.Mutable cell = new BlockPos.Mutable();
    private final boolean water;
    private double left, right;

    OrcafisSternWake(ClientWorld world, PlayerEntity player, Vec3d dir, boolean water, double level, long now) {
        born = now;
        this.water = water;
        this.level = level;
        double distance = Math.hypot(player.getX() - player.prevX, player.getZ() - player.prevZ);
        float width = ScaleUtils.getModelWidthScale(player);
        speed = MathHelper.clamp((float)distance / .52f, .22f, 1);
        // Keep the root near the tail base. The tip can swing well outside the turn.
        Vec3d tail = OrcafisBabyAnimation.tailTip(player, 0);
        x = MathHelper.lerp(.24, player.prevX - dir.x * 1.48 * width, tail.x) + dir.x * distance * .5;
        z = MathHelper.lerp(.24, player.prevZ - dir.z * 1.48 * width, tail.z) + dir.z * distance * .5;
        dx = (float)dir.x;
        dz = (float)dir.z;
        size = .125f * width;
        count = MathHelper.clamp((int)Math.round(distance / size), 1, 8);
        seed = player.getId() * 31 + (int)now * 17;
        update(world, now);
    }

    private float spread(float age) {
        return size * (5 + age * (.32f + .42f * speed));
    }

    boolean expired(long now) {
        return now - born >= LIFE;
    }

    void update(ClientWorld world, long now) {
        // Sample the two short strips once per tick, never per rendered pixel.
        float distance = spread(now - born);
        left = surface(world, x - dz * distance, z + dx * distance);
        right = surface(world, x + dz * distance, z - dx * distance);
    }

    private double surface(ClientWorld world, double px, double pz) {
        if (water) {
            cell.set(px, level - .015, pz);
            return OrcafisBowWave.openWater(world, cell, level) ? level + .04 : Double.NaN;
        }
        // The tail can still be on the lower step after the chest has climbed.
        cell.set(px, level - .015, pz);
        for (int i = 0; i < 2; i++) {
            var block = world.getBlockState(cell);
            if (!block.getFluidState().isEmpty()) break;
            var shape = block.getCollisionShape(world, cell);
            if (!shape.isEmpty()) {
                double y = cell.getY() + shape.getEndingCoord(Direction.Axis.Y, pz - cell.getZ(), px - cell.getX());
                if (y >= level - 1.01 && y <= level + .03) return y + .022;
            }
            cell.setY(cell.getY() - 1);
        }
        return Double.NaN;
    }

    void draw(VertexConsumer out, Matrix4f matrix, Vec3d eye, long now, float delta) {
        float age = now - born + delta;
        float t = age / LIFE;
        float width = spread(age);
        float alpha = speed * (1 - t * t) * Math.min(1, (1 - t) * 3);
        for (int side = -1; side <= 1; side += 2) {
            float y = (float)((side < 0 ? left : right) - eye.y);
            if (!Float.isFinite(y) || y >= 0) continue;
            for (int i = 0; i < count; i++) {
                int bits = MathHelper.idealHash(seed + i * 23 + side * 97);
                // Stable gaps split the crest into short, increasingly sparse flecks.
                if ((bits & 31) < 2 + 17 * t * t) continue;
                float along = (i - (count - 1) * .5f) * size;
                float across = side * (width + (((bits >> 5) & 3) - 1) * size * (.28f + t * .45f));
                float px = (float)(x - eye.x) + dx * along + dz * across;
                float pz = (float)(z - eye.z) + dz * along - dx * across;
                float white = (bits & 64) == 0 ? .86f : .43f;
                tile(out, matrix, px, y, pz, white, alpha * .86f);
                if ((bits & 128) != 0) {
                    float gap = size * side * ((bits & 256) == 0 ? 1 : 2 + t * 2);
                    tile(out, matrix, px - dz * gap, y, pz + dx * gap, .21f, alpha * .51f);
                }
            }
        }
    }

    private void tile(VertexConsumer out, Matrix4f matrix, float x, float y, float z, float tint, float alpha) {
        float r = size * .52f;
        float g = .72f + tint * .29f;
        out.vertex(matrix, x-r, y, z+r).color(tint, g, 1, alpha).next();
        out.vertex(matrix, x+r, y, z+r).color(tint, g, 1, alpha).next();
        out.vertex(matrix, x+r, y, z-r).color(tint, g, 1, alpha).next();
        out.vertex(matrix, x-r, y, z-r).color(tint, g, 1, alpha).next();
    }
}
