package net.jackcooper.shapeShifterCurseAddon.client.particle;

import net.minecraft.client.particle.Particle;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.VertexConsumer;

/** Applies opacity at the draw-call boundary, including renderers that pack vertex colours directly. */
public final class ParticleOpacity {
    private ParticleOpacity() {}

    public static void draw(Particle geometry, OwnedDecoration particle, float visibility,
                            VertexConsumer vertices, Camera camera, float tickDelta) {
        float original = particle.ssca$getRenderAlpha();
        particle.ssca$setRenderAlpha(original * visibility);
        try {
            geometry.buildGeometry(vertices, camera, tickDelta);
        } finally {
            // Simulation, later render passes and perspective changes always see the original alpha.
            particle.ssca$setRenderAlpha(original);
        }
    }
}
