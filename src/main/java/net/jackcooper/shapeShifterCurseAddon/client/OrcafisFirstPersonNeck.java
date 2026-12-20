package net.jackcooper.shapeShifterCurseAddon.client;

import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.MathHelper;
import net.onixary.shapeShifterCurseFabric.render.form_render.FormRenderer;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import software.bernie.geckolib.cache.object.GeoBone;

/** Local body pass only. Reuse the middle neck cubes without changing the animated rig or mouth anchors. */
final class OrcafisFirstPersonNeck {
    private final Matrix4f inverse = new Matrix4f();
    private final Vector3f eye = new Vector3f(), root = new Vector3f(), tip = new Vector3f();
    private final Vector3f lower = new Vector3f(), upper = new Vector3f();
    private final Quaternionf rotation = new Quaternionf();

    void draw(FormRenderer form, OrcafisBabyRig rig, PlayerEntity player, MatrixStack matrices,
              VertexConsumerProvider buffers, int light, float delta) {
        Matrix4f socket = rig.attachment("neck_2_front");
        if (socket == null) return;
        matrices.push();
        try {
            // GeoObjectRenderer.preRender translates the model after SSC's feature transform.
            // Read the actual eye in this space, including the first-person mod's pose offset.
            matrices.translate(.5f, .51f, .5f);
            matrices.peek().getPositionMatrix().invertAffine(inverse).getTranslation(eye);
            // The pivot is on the lower edge. The centre of the six-pixel end face
            // is the exact joint shared with the first segment in the full model.
            socket.transformPosition(0, 3, 0, root).mul(1f / 16);
            float upright = MathHelper.clamp((eye.y - .9f) / 1.8f, 0, 1);
            // The camera's horizontal right vector stays defined even when looking straight down.
            float rx = inverse.m00(), rz = inverse.m02();
            float reach = (.28f + .25f * upright) / Math.max(.001f, MathHelper.sqrt(rx * rx + rz * rz));
            tip.set(eye).add(-rz * reach, -.10f, rx * reach);
            float sway = .014f * MathHelper.sin((player.age + delta) * .14f);
            float bow = upright * .04f;
            lower.set(root).lerp(tip, .34f).add(sway, 0, bow);
            upper.set(root).lerp(tip, .68f).add(sway * .55f, 0, bow * .72f);
            var layer = RenderLayer.getEntityTranslucent(form.realModel.getTextureResource(form.realAnimatable));
            VertexConsumer vertices = buffers.getBuffer(layer);
            int overlay = OverlayTexture.packUv(0, OverlayTexture.getV(player.hurtTime > 0));
            segment(form, matrices, vertices, light, overlay, "neck_2_front", root, lower, 1);
            segment(form, matrices, vertices, light, overlay, "neck_3_front", lower, upper, .84f);
            segment(form, matrices, vertices, light, overlay, "neck_4_front", upper, tip, .65f);
        } finally {
            matrices.pop();
        }
    }

    private void segment(FormRenderer form, MatrixStack matrices, VertexConsumer out, int light, int overlay,
                         String name, Vector3f a, Vector3f b, float width) {
        GeoBone bone = form.realModel.getCachedGeoBone(name);
        if (bone == null) return;
        float x = b.x - a.x, y = b.y - a.y, z = b.z - a.z;
        float yz = MathHelper.sqrt(y * y + z * z);
        float length = MathHelper.sqrt(x * x + yz * yz);
        if (length < .015f) return;
        // Each straight section runs eight pixels along -Z, three pixels above its pivot.
        rotation.rotationY(MathHelper.PI).rotateX((float)Math.atan2(y, z)).rotateY((float)Math.atan2(x, yz));
        matrices.push();
        matrices.translate(a.x, a.y, a.z);
        matrices.multiply(rotation);
        matrices.scale(width, width, 2 * length);
        matrices.translate(-bone.getPivotX() / 16, -(bone.getPivotY() + 3) / 16, -bone.getPivotZ() / 16);
        form.renderCubesOfBone(matrices, bone, out, light, overlay, 1, 1, 1, 1);
        matrices.pop();
    }
}
