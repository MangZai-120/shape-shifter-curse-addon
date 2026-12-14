package net.jackcooper.shapeShifterCurseAddon.client;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.render.BufferRenderer;
import net.minecraft.client.render.GameRenderer;
import net.minecraft.client.render.VertexFormat;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.client.texture.Sprite;
import net.minecraft.screen.PlayerScreenHandler;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;

/** Narrow strips of the web membrane block sprites. All strips in one depth pass share a draw. */
final class SilkMembrane {
    private static final double HALF_STRIP = 2.5 / 16;
    private static final BufferBuilder BUFFER = new BufferBuilder(65536);
    private static final Identifier[] SPRITES = {
            new Identifier("ssc_addon", "block/web_membrane_0"),
            new Identifier("ssc_addon", "block/web_membrane_1"),
            new Identifier("ssc_addon", "block/web_membrane_2"),
            new Identifier("ssc_addon", "block/web_membrane_3"),
            new Identifier("ssc_addon", "block/web_membrane_4")
    };

    private final Matrix4f matrix;
    private final Vec3d eye;
    private final Sprite[] web = new Sprite[SPRITES.length];

    SilkMembrane(Matrix4f matrix, Vec3d eye) {
        this.matrix = matrix;
        this.eye = eye;
        // Resolve once per frame so a resource reload never leaves stale atlas coordinates.
        var atlas = MinecraftClient.getInstance().getBakedModelManager().getAtlas(PlayerScreenHandler.BLOCK_ATLAS_TEXTURE);
        for (int i = 0; i < web.length; i++) web[i] = atlas.getSprite(SPRITES[i]);
    }

    void ground(Vec3d a, Vec3d b, int color) {
        double dx = b.x - a.x, dz = b.z - a.z;
        double length = Math.hypot(dx, dz);
        if (length < .001) return;
        double y = Math.max(a.y, b.y) + .008 - eye.y;
        strip(a.x - eye.x, y, a.z - eye.z, b.x - eye.x, y, b.z - eye.z,
                -dz / length * HALF_STRIP, 0, dx / length * HALF_STRIP, color, BlockPos.ofFloored(a).hashCode());
    }

    void edge(Vec3d a, Vec3d b, double rise, int color) {
        double half = Math.copySign(.103, rise);
        strip(a.x - eye.x, a.y - eye.y + half, a.z - eye.z,
                b.x - eye.x, b.y - eye.y + half, b.z - eye.z,
                0, half, 0, color, BlockPos.ofFloored(a).hashCode());
    }

    /** Cross the web normal with each strand so the pattern lies in the net, even viewed from the side. */
    void strand(double ax, double ay, double az, double bx, double by, double bz,
                double nx, double nz, double halfWidth, int color, int pattern) {
        double sx = -nz * (by - ay), sy = nz * (bx - ax) - nx * (bz - az), sz = nx * (by - ay);
        double length = Math.sqrt(sx * sx + sy * sy + sz * sz);
        if (length < .06) return;
        double factor = Math.min(halfWidth, length * .32) / length;
        strip(ax, ay, az, bx, by, bz, sx * factor, sy * factor, sz * factor, color, pattern);
    }

    private void strip(double ax, double ay, double az, double bx, double by, double bz,
                       double sx, double sy, double sz, int color, int pattern) {
        double dx = bx - ax, dy = by - ay, dz = bz - az;
        double length = Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (length < .001) return;
        dx /= length;
        dy /= length;
        dz /= length;
        // Iris 1.7.6 routes both textured colour programs through POSITION_TEXTURE_COLOR.
        // Match its attribute order as well as the vanilla shader, or only the untextured core survives.
        if (!BUFFER.isBuilding()) BUFFER.begin(VertexFormat.DrawMode.QUADS, VertexFormats.POSITION_TEXTURE_COLOR);
        // Start UVs at the anchor. A retracting snare clips only its last tile.
        for (int i = 0; i < length; i++) {
            Sprite sprite = web[Math.floorMod(pattern + 3 * i, web.length)];
            double step = Math.min(1, length - i);
            double x = ax + dx * step, y = ay + dy * step, z = az + dz * step;
            float u = sprite.getMinU(), endU = sprite.getFrameU(step * 16);
            float v = sprite.getFrameV(5), endV = sprite.getFrameV(11);
            vertex(ax + sx, ay + sy, az + sz, color, u, v);
            vertex(x + sx, y + sy, z + sz, color, endU, v);
            vertex(x - sx, y - sy, z - sz, color, endU, endV);
            vertex(ax - sx, ay - sy, az - sz, color, u, endV);
            ax = x;
            ay = y;
            az = z;
        }
    }

    private void vertex(double x, double y, double z, int color, float u, float v) {
        BUFFER.vertex(matrix, (float)x, (float)y, (float)z).texture(u, v).color(color).next();
    }

    static void flush() {
        if (!BUFFER.isBuilding()) return;
        int previous = RenderSystem.getShaderTexture(0);
        RenderSystem.setShaderTexture(0, PlayerScreenHandler.BLOCK_ATLAS_TEXTURE);
        RenderSystem.setShader(GameRenderer::getPositionTexColorProgram);
        try {
            BufferRenderer.drawWithGlobalProgram(BUFFER.end());
        } finally {
            RenderSystem.setShaderTexture(0, previous);
            RenderSystem.setShader(GameRenderer::getPositionColorProgram);
        }
    }
}
