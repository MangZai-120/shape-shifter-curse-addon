package net.jackcooper.shapeShifterCurseAddon.mixin.render;

import net.jackcooper.shapeShifterCurseAddon.client.renderer.SandBody;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.util.math.MatrixStack;
import net.onixary.shapeShifterCurseFabric.render.form_render.FormAnimatable;
import net.onixary.shapeShifterCurseFabric.render.form_render.FormRenderer;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.joml.Vector4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import software.bernie.geckolib.cache.object.GeoCube;
import software.bernie.geckolib.cache.object.GeoQuad;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoObjectRenderer;
import software.bernie.geckolib.util.RenderUtils;

/** Reuse only the temporary values of GeckoLib 4.8.4's SSC cube path. */
@Mixin(value = FormRenderer.class, remap = false)
abstract class FormCubeMixin extends GeoObjectRenderer<FormAnimatable> {
    @Unique private final Matrix4f ssca$pose = new Matrix4f();
    @Unique private final Vector3f ssca$normal = new Vector3f();
    @Unique private final Vector4f ssca$vertex = new Vector4f();
    @Unique private final Quaternionf ssca$rotation = new Quaternionf();
    @Unique private boolean ssca$drawingCube;

    protected FormCubeMixin(GeoModel<FormAnimatable> model) {
        super(model);
    }

    @Override
    public void renderCube(MatrixStack matrices, GeoCube cube, VertexConsumer buffer, int light, int overlay,
                           float red, float green, float blue, float alpha) {
        // A vertex consumer may re-enter the same renderer while the outer normal is still live.
        if (!RenderSystem.isOnRenderThread() || ssca$drawingCube || !FormRenderer.class.equals(getClass())) {
            super.renderCube(matrices, cube, buffer, light, overlay, red, green, blue, alpha);
            return;
        }
        ssca$drawingCube = true;
        try {
            RenderUtils.translateToPivotPoint(matrices, cube);
            var rotation = cube.rotation();
            matrices.multiply(ssca$rotation.rotationXYZ(0, 0, (float) rotation.z));
            matrices.multiply(ssca$rotation.rotationXYZ(0, (float) rotation.y, 0));
            matrices.multiply(ssca$rotation.rotationXYZ((float) rotation.x, 0, 0));
            RenderUtils.translateAwayFromPivotPoint(matrices, cube);

            var entry = matrices.peek();
            ssca$pose.set(entry.getPositionMatrix());
            if (SandBody.capture(cube,ssca$pose)) return;
            for (GeoQuad face : cube.quads()) {
                if (face == null) continue;
                entry.getNormalMatrix().transform(ssca$normal.set(face.normal()));
                RenderUtils.fixInvertedFlatCube(cube, ssca$normal);
                createVerticesOfQuad(face, ssca$pose, ssca$normal, buffer, light, overlay, red, green, blue, alpha);
            }
        } finally {
            ssca$drawingCube = false;
        }
    }

    @Override
    public void createVerticesOfQuad(GeoQuad face, Matrix4f pose, Vector3f normal, VertexConsumer buffer,
                                     int light, int overlay, float red, float green, float blue, float alpha) {
        if (pose != ssca$pose) {
            super.createVerticesOfQuad(face, pose, normal, buffer, light, overlay, red, green, blue, alpha);
            return;
        }
        for (var vertex : face.vertices()) {
            pose.transform(ssca$vertex.set(vertex.position(), 1f));
            buffer.vertex(ssca$vertex.x, ssca$vertex.y, ssca$vertex.z, red, green, blue, alpha,
                    vertex.texU(), vertex.texV(), overlay, light, normal.x, normal.y, normal.z);
        }
    }
}
