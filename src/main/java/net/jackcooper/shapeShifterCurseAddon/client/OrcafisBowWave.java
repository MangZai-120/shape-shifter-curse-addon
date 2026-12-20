package net.jackcooper.shapeShifterCurseAddon.client;

import net.jackcooper.shapeShifterCurseAddon.ability.OrcafisBabySkills;
import net.minecraft.client.render.LightmapTextureManager;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.registry.tag.FluidTags;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RotationAxis;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.util.shape.VoxelShapes;
import virtuoel.pehkui.util.ScaleUtils;

/** A nearest-filtered, twelve-frame wake. The bow follows the front edge of the chest. */
final class OrcafisBowWave {
    static final Identifier TEXTURE = new Identifier("ssc_addon", "textures/effect/orcafis_bow_wave.png");
    private static final int FRAMES = 12;
    // The full-size body spans twice the original sheet: 64 x 40 texels over 8 x 5 blocks.
    // Each mask bit covers a 4 x 4 texel tile. Merge adjacent tiles on the same surface.
    private static final int COLS = 16, ROWS = 10;
    private final int[] rows = new int[ROWS];
    private final BlockPos.Mutable floor = new BlockPos.Mutable();
    private VoxelShape support;
    private long tick = Long.MIN_VALUE;
    private double x, y, z, lastX, lastY, lastZ;
    private float yaw, lastYaw, scale;
    private int frame, alpha;
    private boolean water;

    boolean afloat() { return water; }

    boolean expired(long now) {
        return now < tick || now - tick > 1;
    }

    void update(ClientWorld world, PlayerEntity player, Vec3d dir, long now, boolean afloat, double level) {
        Vec3d bow = OrcafisBabyAnimation.bow(player);
        double dx = player.getX() - player.prevX, dz = player.getZ() - player.prevZ;
        float angle = (float)Math.toDegrees(Math.atan2(dir.x, dir.z));
        boolean continuous = now == tick + 1 && water == afloat;
        water = afloat;
        tick = now;
        lastX = continuous ? x : bow.x;
        lastY = continuous && Math.abs(level - y) < .25 ? y : level;
        lastZ = continuous ? z : bow.z;
        lastYaw = continuous ? yaw : angle;
        // The rig was sampled at partial tick zero. Move its anchor to the new position once.
        x = bow.x + dx;
        y = level;
        z = bow.z + dz;
        yaw = angle;
        scale = 2f * ScaleUtils.getModelWidthScale(player);
        float speed = MathHelper.clamp((float)Math.sqrt(dx * dx + dz * dz) / .45f, 0, 1);
        alpha = (int)(110 + 140 * speed);
        // Six strokes in the eight-second ice animation. Only the anchor is interpolated.
        float clock = OrcafisBabySkills.rushing(player) ? OrcafisBabySkills.landTicks(player, 0) : player.age;
        frame = (int)(clock * (6f * FRAMES / 160)) % FRAMES;

        // Adjacent tiles usually share one block. Only refresh its shape when we cross a boundary.
        support = null;
        for (int row = 0; row < ROWS; row++) {
            double forward = (2.5 - row) * .25 * scale;
            int mask = 0;
            for (int col = 0; col < COLS; col++) {
                double across = (col - 7.5) * .25 * scale;
                if (supported(world, x + dir.x * forward + dir.z * across, z + dir.z * forward - dir.x * across))
                    mask |= 1 << col;
            }
            rows[row] = mask;
        }
    }

    static boolean openWater(ClientWorld world, BlockPos cell, double level) {
        var block = world.getBlockState(cell);
        var fluid = block.getFluidState();
        if (!fluid.isIn(FluidTags.WATER)) return false;
        float h = fluid.getHeight(world, cell);
        return h < 1 && Math.abs(cell.getY() + (double)h - level) < .03
                && block.getCollisionShape(world, cell).isEmpty();
    }

    private boolean supported(ClientWorld world, double px, double pz) {
        int bx = MathHelper.floor(px), bz = MathHelper.floor(pz);
        if (support == null || floor.getX() != bx || floor.getZ() != bz) {
            floor.set(bx, MathHelper.floor(y - .015), bz);
            if (water) {
                support = openWater(world, floor, y) ? VoxelShapes.fullCube() : VoxelShapes.empty();
            } else {
                var block = world.getBlockState(floor);
                support = block.isAir() || !block.getFluidState().isEmpty()
                        ? VoxelShapes.empty() : block.getCollisionShape(world, floor);
            }
        }
        if (water) return !support.isEmpty();
        if (support.isEmpty()) return false;
        double surface = floor.getY() + support.getEndingCoord(Direction.Axis.Y, pz - bz, px - bx);
        return Math.abs(surface - y) < .03;
    }

    void draw(VertexConsumer out, MatrixStack matrices, Vec3d eye, long now, float delta) {
        double offset = water ? .04 : .022;
        if (tick != now || eye.y <= y + offset) return;
        matrices.push();
        matrices.translate(MathHelper.lerp(delta, lastX, x) - eye.x, MathHelper.lerp(delta, lastY, y) + offset - eye.y,
                MathHelper.lerp(delta, lastZ, z) - eye.z);
        matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(MathHelper.lerpAngleDegrees(delta, lastYaw, yaw)));
        matrices.scale(scale, 1, scale);
        // An open stretch of level ground is a single quad. Cut gaps at shores, ledges and steps.
        for (int row = 0; row < ROWS;) {
            int mask = rows[row];
            int end = row + 1;
            while (end < ROWS && rows[end] == mask) end++;
            for (int col = 0; col < COLS;) {
                if ((mask & (1 << col)) == 0) {
                    col++;
                    continue;
                }
                int right = col + 1;
                while (right < COLS && (mask & (1 << right)) != 0) right++;
                var pose = matrices.peek();
                vertex(pose, out, col, row);
                vertex(pose, out, right, row);
                vertex(pose, out, right, end);
                vertex(pose, out, col, end);
                col = right;
            }
            row = end;
        }
        matrices.pop();
    }

    private void vertex(MatrixStack.Entry pose, VertexConsumer out, int col, int row) {
        out.vertex(pose.getPositionMatrix(), (col - 8) * .25f, 0, (3 - row) * .25f)
                .color(255, 255, 255, alpha)
                .texture(col / (float) COLS, (frame + row / (float) ROWS) / FRAMES)
                .overlay(OverlayTexture.DEFAULT_UV).light(LightmapTextureManager.MAX_LIGHT_COORDINATE)
                .normal(pose.getNormalMatrix(), 0, 1, 0).next();
    }
}
