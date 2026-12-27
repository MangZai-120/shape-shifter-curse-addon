package net.jackcooper.shapeShifterCurseAddon.client.renderer;

import java.util.ArrayList;
import java.util.List;
import net.jackcooper.shapeShifterCurseAddon.entity.BrainFruitEntity;
import net.jackcooper.shapeShifterCurseAddon.entity.OrcafisBurrowProfile;
import net.jackcooper.shapeShifterCurseAddon.entity.OrcafisEntity;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.model.BakedQuad;
import net.minecraft.client.texture.Sprite;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.screen.PlayerScreenHandler;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RotationAxis;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.random.Random;

/** Lifts a grid of terrain-textured quads and lays the directional wake over the same surface. */
final class OrcafisBurrowRenderer {
    private record Point(float x, float z, float rise, float u, float v) {}
    private record Ripple(float base, Point a, Point b, Point c, Point d) {}

    static void render(OrcafisEntity boss, MatrixStack matrices, VertexConsumerProvider buffers,
                       Identifier wake, float age, float partial, float frame, int light) {
        render(boss, matrices, buffers, wake, age, partial, frame, light,
                boss.burrowYaw(partial), boss.moundStrength(age), boss.bodyScale());
    }

    static void render(Entity entity, MatrixStack matrices, VertexConsumerProvider buffers,
                       Identifier wake, float age, float partial, float frame, int light,
                       float yaw, float strength, float footprintScale) {
        var mesh = new OrcafisBurrowRenderer(entity, matrices, buffers, age, light, footprintScale);
        Vec3d origin = entity.getLerpedPos(partial);
        Vec3d forward = Vec3d.fromPolar(0, yaw);
        if (entity instanceof BrainFruitEntity fruit) {
            Direction face = fruit.burrowFace();
            if (face != Direction.UP) {
                float blend = mesh.wall(face, origin, forward, strength, wake, frame);
                if (blend >= 1) return;
                strength *= 1 - blend;
            }
        }
        mesh.ground(origin, forward, strength);
        mesh.drawWake(wake, frame);
    }

    private final MinecraftClient client = MinecraftClient.getInstance();
    private final Entity entity;
    private final MatrixStack matrices;
    private final VertexConsumerProvider buffers;
    private final Random random = Random.create(17);
    private final List<Ripple> ripples = new ArrayList<>();
    private final Point[] grid = new Point[25];
    private final float[] rowV = new float[5];
    private float cutoff;
    private final float age, scale;
    private final int light;

    private OrcafisBurrowRenderer(Entity entity, MatrixStack matrices, VertexConsumerProvider buffers,
                                  float age, int light, float scale) {
        this.entity = entity;
        this.matrices = matrices;
        this.buffers = buffers;
        this.age = age;
        this.light = light;
        this.scale = scale;
    }

    private VertexConsumer terrain() {
        return buffers.getBuffer(RenderLayer.getEntityCutoutNoCull(PlayerScreenHandler.BLOCK_ATLAS_TEXTURE));
    }

    private void ground(Vec3d origin, Vec3d forward, float strength) {
        float radius = OrcafisBurrowProfile.HALF_LENGTH * scale;
        var terrain = terrain();
        for (int z = MathHelper.floor(origin.z - radius); z <= MathHelper.floor(origin.z + radius); z++) {
            for (int x = MathHelper.floor(origin.x - radius); x <= MathHelper.floor(origin.x + radius); x++) {
                var surface = OrcafisBurrowProfile.surface(entity.getWorld(), x+.5, z+.5, origin.y);
                if (surface == null) continue;
                fillGrid(x, z, origin, forward, strength, 2, Double.NEGATIVE_INFINITY, Double.POSITIVE_INFINITY);
                drawFace(terrain, surface.block(), surface.state(), Direction.UP, surface.y() - (float)origin.y, 2);
            }
        }
    }

    // Wall-local X runs across the face, Y points out and Z runs down. Reverse only the
    // wake on the way down, leaving the side texture aligned with the surrounding blocks.
    private float wall(Direction face, Vec3d origin, Vec3d forward, float strength, Identifier wake, float frame) {
        int nx = face.getOffsetX(), nz = face.getOffsetZ();
        double side = origin.x * nz - origin.z * nx;
        double depth = origin.x * nx + origin.z * nz;
        double plane = Math.rint(depth);
        double offset = plane - depth;
        var world = entity.getWorld();
        // Probe from either end of the two-block climb. Sampling at the crest itself
        // would mistake the seam between two full blocks for the top of the wall.
        var low = OrcafisBurrowProfile.surface(world, origin.x + nx * (offset + .1), origin.z + nz * (offset + .1), origin.y - 1);
        var high = OrcafisBurrowProfile.surface(world, origin.x + nx * (offset - .1), origin.z + nz * (offset - .1), origin.y + 1);
        double bottom = low == null ? origin.y - 2 : low.y();
        double top = high == null ? origin.y + 2 : high.y();
        float blend = MathHelper.clamp((float)Math.min(origin.y - bottom, top - origin.y) * 2.5f, 0, 1);
        if (blend <= 0) return 0;
        Vec3d local = new Vec3d(side, 0, -origin.y);
        Vec3d travel = new Vec3d(0, 0, Math.signum(forward.x * nx + forward.z * nz));
        float width = OrcafisBurrowProfile.HALF_WIDTH * scale;
        matrices.push();
        try {
            matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-face.asRotation()));
            matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(90));
            var terrain = terrain();
            for (int i = MathHelper.floor(side - width); i <= MathHelper.floor(side + width); i++) {
                for (int y = MathHelper.floor(bottom); y < top; y++) {
                    BlockPos pos = BlockPos.ofFloored(nx * (plane - .01) + nz * (i + .5), y,
                            nz * (plane - .01) - nx * (i + .5));
                    BlockState state = world.getBlockState(pos);
                    if (state.isAir() || !Block.shouldDrawSide(state, world, pos, face, pos.offset(face))) continue;
                    var shape = state.getCollisionShape(world, pos);
                    if (shape.isEmpty()) continue;
                    double min = Math.max(bottom, y + shape.getMin(Direction.Axis.Y));
                    double max = Math.min(top, y + shape.getMax(Direction.Axis.Y));
                    if (max <= min) continue;
                    double lowerEdge = min > y ? min : bottom;
                    double upperEdge = max < y + 1 ? max : top;
                    fillGrid(i, -y - 1, local, travel, strength * blend, 4, lowerEdge, upperEdge);
                    drawFace(terrain, pos, state, face, (float)offset, 4);
                }
            }
            if (ripples.isEmpty()) return 0;
            drawWake(wake, frame);
            return blend;
        } finally {
            matrices.pop();
        }
    }

    private void fillGrid(int x, int z, Vec3d origin, Vec3d forward, float strength, int divisions,
                          double bottom, double top) {
        // Adjacent quads share their vertices. Fade the vertical mesh into the two ledges.
        cutoff = .035f * strength;
        for (int row = 0; row <= divisions; row++) {
            double v = MathHelper.clamp(z + (double)row / divisions, -top, -bottom);
            rowV[row] = (float)(v - z);
            float edge = MathHelper.clamp((float)Math.min(top + v, -v - bottom) * 2, 0, 1);
            for (int column = 0; column <= divisions; column++) {
                float dx = (float)(x + (double)column / divisions - origin.x), dz = (float)(v - origin.z);
                float right = (float)(dx * forward.z - dz * forward.x) / scale;
                float along = (float)(dx * forward.x + dz * forward.z) / scale;
                float rise = OrcafisBurrowProfile.lift(right, along, age, strength * edge);
                grid[row * (divisions + 1) + column] = new Point(dx, dz, rise,
                        .5f + right / (2 * OrcafisBurrowProfile.HALF_WIDTH), .5f - along / (2 * OrcafisBurrowProfile.HALF_LENGTH));
            }
        }
    }

    private void drawFace(VertexConsumer terrain, BlockPos block, BlockState state, Direction face, float y, int divisions) {
        var model = client.getBlockRenderManager().getModel(state);
        random.setSeed(17);
        var quads = model.getQuads(state, face, random);
        BakedQuad cap = quads.isEmpty() ? null : quads.get(0);
        Sprite sprite = cap == null ? model.getParticleSprite() : cap.getSprite();
        int color = cap != null && cap.hasColor() ? client.getBlockColors()
                .getColor(state, entity.getWorld(), block, cap.getColorIndex()) : 0xffffff;
        float step = 1f / divisions;
        for (int row = 0; row < divisions; row++) for (int column = 0; column < divisions; column++) {
            int i = row * (divisions + 1) + column;
            Point a = grid[i], b = grid[i + divisions + 1], c = grid[i + divisions + 2], d = grid[i + 1];
            if (rowV[row] == rowV[row + 1] || Math.max(Math.max(a.rise, b.rise), Math.max(c.rise, d.rise)) <= cutoff) continue;
            float u = column * step, v = rowV[row], end = rowV[row + 1];
            float shade = MathHelper.clamp(.83f + (a.rise + d.rise - b.rise - c.rise) * .44f, .60f, 1f);
            tile(terrain, matrices, a, y, sprite, u, v, color, shade, light);
            tile(terrain, matrices, b, y, sprite, u, end, color, shade, light);
            tile(terrain, matrices, c, y, sprite, u + step, end, color, shade, light);
            tile(terrain, matrices, d, y, sprite, u + step, v, color, shade, light);
            ripples.add(new Ripple(y, a, b, c, d));
        }
    }

    private void drawWake(Identifier wake, float frame) {
        VertexConsumer ripple = buffers.getBuffer(RenderLayer.getEntityTranslucent(wake));
        for (Ripple tile : ripples) {
            ripple(ripple, matrices, tile.a, tile.base, frame, light);
            ripple(ripple, matrices, tile.b, tile.base, frame, light);
            ripple(ripple, matrices, tile.c, tile.base, frame, light);
            ripple(ripple, matrices, tile.d, tile.base, frame, light);
        }
        ripples.clear();
    }

    private static void tile(VertexConsumer buf, MatrixStack matrices, Point p, float y, Sprite sprite,
                             float u, float v, int color, float shade, int light) {
        var entry = matrices.peek();
        buf.vertex(entry.getPositionMatrix(),p.x,y+p.rise+.012f,p.z)
                .color(Math.round((color>>16&255)*shade),Math.round((color>>8&255)*shade),Math.round((color&255)*shade),255)
                .texture(MathHelper.lerp(u,sprite.getMinU(),sprite.getMaxU()),MathHelper.lerp(v,sprite.getMinV(),sprite.getMaxV()))
                .overlay(OverlayTexture.DEFAULT_UV).light(light).normal(entry.getNormalMatrix(),0,1,0).next();
    }

    private static void ripple(VertexConsumer buf, MatrixStack matrices, Point p, float y, float frame, int light) {
        OrcafisRenderer.vertex(buf,matrices,p.x,y+p.rise+.022f,p.z,MathHelper.clamp(p.u,0,1),
                frame+MathHelper.clamp(p.v,0,1)/12,light,MathHelper.clamp((int)(p.rise*148),0,115));
    }
}
