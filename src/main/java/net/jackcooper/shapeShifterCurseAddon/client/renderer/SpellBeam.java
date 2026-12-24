package net.jackcooper.shapeShifterCurseAddon.client.renderer;

import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.VertexFormat;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.RotationAxis;

/** An independent two-prism beam along local +Z. Outward winding keeps the sight line open
 * from inside the beam. The outer faces blend over the rotating core without writing depth. */
abstract class SpellBeam extends RenderLayer {
    private static final Identifier STRIP = new Identifier("ssc_addon", "textures/effect/spell_beam.png");
    private static final RenderLayer LIGHT = of("ssca_spell_beam", VertexFormats.POSITION_COLOR_TEXTURE,
            VertexFormat.DrawMode.QUADS, 4096, false, false, MultiPhaseParameters.builder()
                    .program(POSITION_COLOR_TEXTURE_PROGRAM)
                    .texture(new Texture(STRIP, false, false))
                    .transparency(TRANSLUCENT_TRANSPARENCY)
                    .cull(ENABLE_CULLING)
                    .writeMaskState(COLOR_MASK)
                    .build(false));

    private SpellBeam(String name, VertexFormat format, VertexFormat.DrawMode mode, int size,
                      boolean crumbling, boolean translucent, Runnable start, Runnable end) {
        super(name, format, mode, size, crumbling, translucent, start, end);
    }

    static VertexConsumer vertices(VertexConsumerProvider provider) {
        return provider.getBuffer(LIGHT);
    }

    static void laser(VertexConsumer out, MatrixStack matrices, float radius, float length,
                      float time, int color, boolean local) {
        draw(out, matrices, radius, length, time, 0xA4F6FF, color,
                local ? .17f : 1, local ? .11f : .32f);
    }

    static void pillar(MatrixStack matrices, float radius, float height, float time) {
        if (height <= 0) return;
        matrices.push();
        matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(-90));
        draw(SpellSprites.begin(), matrices, radius * 1.7f, height, time, 0xFF9988, 0xFF2646, 1, .68f);
        SpellSprites.flush(STRIP);
        matrices.pop();
    }

    private static void draw(VertexConsumer out, MatrixStack matrices, float radius, float length, float time,
                             int core, int shell, float coreAlpha, float shellAlpha) {
        // Wrap after one complete rotation and an integer number of texture repeats.
        float phase = time % 160;
        matrices.push();
        matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(phase * 2.25f - 45));
        prism(out, matrices.peek(), radius * .45f, length, core, coreAlpha, 0, -phase * .125f,
                length / Math.max(1, radius * 1.25f));
        matrices.pop();
        prism(out, matrices.peek(), radius * .8f, length, shell, shellAlpha, .5f, -phase * .05f,
                length / Math.max(2, radius * 2));
    }

    private static void prism(VertexConsumer out, MatrixStack.Entry pose, float r, float length,
                              int color, float alpha, float u, float scroll, float repeats) {
        float x = -r, y = -r;
        for (int face = 0; face < 4; face++) {
            float nx = -y, ny = x;
            vertex(out, pose, x, y, 0, u, scroll, color, alpha);
            vertex(out, pose, nx, ny, 0, u+.5f, scroll, color, alpha);
            vertex(out, pose, nx, ny, length, u+.5f, scroll+repeats, color, alpha);
            vertex(out, pose, x, y, length, u, scroll+repeats, color, alpha);
            x = nx;
            y = ny;
        }
    }

    private static void vertex(VertexConsumer out, MatrixStack.Entry pose, float x, float y, float z,
                               float u, float v, int color, float alpha) {
        out.vertex(pose.getPositionMatrix(), x, y, z)
                .color(color >> 16 & 255, color >> 8 & 255, color & 255, (int)(255 * alpha))
                .texture(u, v).next();
    }
}
