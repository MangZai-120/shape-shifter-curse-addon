package net.jackcooper.shapeShifterCurseAddon.client;

import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexFormat;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.client.texture.SpriteAtlasTexture;
import net.minecraft.util.Identifier;
import net.minecraft.util.Util;
import org.lwjgl.opengl.GL11;

import java.util.OptionalDouble;
import java.util.function.Function;

/** Draw the local attack in front of a creature touching the eye, preserving the world's depth buffer. */
abstract class BoughContactLayers extends RenderLayer {
    private static final double[] previousRange = new double[2];
    private static final Layering CONTACT_DEPTH = new Layering("bough_contact_depth", () -> {
        GL11.glGetDoublev(GL11.GL_DEPTH_RANGE, previousRange);
        GL11.glDepthRange(previousRange[0], previousRange[0] + .01 * (previousRange[1] - previousRange[0]));
    }, () -> GL11.glDepthRange(previousRange[0], previousRange[1]));

    static final Function<Identifier, RenderLayer> TAIL = Util.memoize(texture ->
            contactLayer("bough_contact_tail", texture, ENTITY_TRANSLUCENT_PROGRAM));
    static final RenderLayer TRAIL = contactLayer("bough_contact_trail", SpriteAtlasTexture.PARTICLE_ATLAS_TEXTURE,
            ENTITY_TRANSLUCENT_EMISSIVE_PROGRAM);
    static final RenderLayer TUNNEL = of("brain_fruit_tunnel", VertexFormats.LINES, VertexFormat.DrawMode.LINES,
            1024, false, false, MultiPhaseParameters.builder().program(LINES_PROGRAM).transparency(TRANSLUCENT_TRANSPARENCY)
            .lineWidth(new LineWidth(OptionalDouble.of(3))).cull(DISABLE_CULLING)
            .writeMaskState(COLOR_MASK).layering(CONTACT_DEPTH).build(false));

    private static RenderLayer contactLayer(String name, Identifier texture, ShaderProgram program) {
        return of(name, VertexFormats.POSITION_COLOR_TEXTURE_OVERLAY_LIGHT_NORMAL, VertexFormat.DrawMode.QUADS,
                256, false, true, MultiPhaseParameters.builder().program(program).texture(new Texture(texture, false, false))
                        .transparency(TRANSLUCENT_TRANSPARENCY).cull(DISABLE_CULLING).lightmap(ENABLE_LIGHTMAP)
                        .overlay(ENABLE_OVERLAY_COLOR).writeMaskState(COLOR_MASK).layering(CONTACT_DEPTH).build(false));
    }

    private BoughContactLayers(String name, VertexFormat format, VertexFormat.DrawMode mode, int size,
                               boolean crumbling, boolean translucent, Runnable start, Runnable end) {
        super(name, format, mode, size, crumbling, translucent, start, end);
    }
}
