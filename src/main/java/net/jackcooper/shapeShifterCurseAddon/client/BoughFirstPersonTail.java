package net.jackcooper.shapeShifterCurseAddon.client;

import com.mojang.blaze3d.systems.RenderSystem;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.jackcooper.shapeShifterCurseAddon.ability.BoughTailStrike;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.entity.PlayerEntityRenderer;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.client.texture.SpriteAtlasTexture;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.projectile.ProjectileUtil;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.onixary.shapeShifterCurseFabric.render.form_render.FormRenderUtils;
import org.joml.Matrix4f;
import virtuoel.pehkui.util.ScaleUtils;

final class BoughFirstPersonTail {
    private static final float MAX_VIEW_SWEEP_YAW = 12f;
    static final float VIEW_SCALE = .20f;
    private static final Identifier ORIGIN_LAYER = new Identifier("origins", "origin");
    private static final Identifier FORM_MODEL = new Identifier("ssc_addon", "form_bough");
    private static final Matrix4f ROOT = new Matrix4f();
    private static final Matrix4f CLIP_TO_WORLD = new Matrix4f();
    private static boolean contactView;

    static boolean needsContactView(PlayerEntity player, Camera camera, float delta) {
        // Query only during the local swing. The vanilla crosshair can miss a mob once its
        // surface passes the eye, so include a living target containing the optical ray's origin.
        Vec3d eye = camera.getPos();
        float scale = Math.max(ScaleUtils.getModelWidthScale(player, delta), ScaleUtils.getModelHeightScale(player, delta));
        double reach = .85 * scale;
        Vec3d end = eye.add(Vec3d.fromPolar(camera.getPitch(), camera.getYaw()).multiply(reach));
        Box rayBounds = new Box(eye, end);
        var hit = ProjectileUtil.raycast(player, eye, end, rayBounds.expand(.22 * scale),
                e -> e instanceof LivingEntity && e.isAlive() && e.canHit() && e.isAttackable() && !e.isSpectator(),
                reach * reach);
        if (hit == null) return false;
        // The tail enters above the eye and crosses either side. Nearby ceilings, wall corners
        // and slabs must retain normal depth even when the crosshair itself clears them.
        Box clearance = rayBounds.expand(.40 * scale, .15 * scale, .40 * scale).stretch(0, .27 * scale, 0);
        return !player.getWorld().getBlockCollisions(player, clearance).iterator().hasNext();
    }

    static void setContactView(boolean value) { contactView = value; }

    static Matrix4f workRoot(Camera camera) {
        // Turn the entire rig about the raised grip so a flat pickaxe is visible in profile.
        return ROOT.rotationY(-camera.getYaw() * MathHelper.RADIANS_PER_DEGREE)
                .rotateX(camera.getPitch() * MathHelper.RADIANS_PER_DEGREE)
                .scale(VIEW_SCALE).translate(-.98f, -.36f, 2.04f)
                .rotateY(41 * MathHelper.RADIANS_PER_DEGREE).translate(.375f, -1.27f, -1.84f);
    }

    static RenderLayer trailLayer() {
        return contactView ? BoughContactLayers.TRAIL
                : RenderLayer.getEntityTranslucentEmissive(SpriteAtlasTexture.PARTICLE_ATLAS_TEXTURE);
    }

    static void translateToViewCenter(MatrixStack matrices, float fraction) {
        // Walking adds a translation to the projection. At hand-rendering distances this
        // can move the eye into a thick tail joint even when the joint is above Camera.getPos().
        // Inverse-project the optical center (0, 0, 1, 0), retaining the camera's rotation and FOV.
        CLIP_TO_WORLD.set(RenderSystem.getProjectionMatrix()).mul(RenderSystem.getModelViewMatrix())
                .mul(matrices.peek().getPositionMatrix()).invert();
        float w = CLIP_TO_WORLD.m23();
        if (Float.isFinite(w) && Math.abs(w) > 1e-6f) {
            matrices.translate(fraction * CLIP_TO_WORLD.m20() / w, fraction * CLIP_TO_WORLD.m21() / w,
                    fraction * CLIP_TO_WORLD.m22() / w);
        }
    }

    // The textured tail and its trail share the same overhead mount and attack keyframes.
    static void root(Matrix4f out, PlayerEntity player, Camera camera, float delta, BoughAction action, float sweepPitch) {
        float yaw = MathHelper.lerpAngleDegrees(delta, player.prevBodyYaw, player.bodyYaw);
        float pitch = sweepPitch;
        if (action == BoughAction.THRUST) {
            Vec3d aim = BoughTailStrike.direction(yaw, camera.getYaw(), camera.getPitch());
            yaw = (float)Math.atan2(-aim.x, aim.z) * MathHelper.DEGREES_PER_RADIAN;
            pitch = (float)Math.asin(-aim.y) * MathHelper.DEGREES_PER_RADIAN;
        } else {
            // Retain some torso turn during strafing while the swipe crosses the owner's view.
            float turn = MathHelper.wrapDegrees(yaw - camera.getYaw());
            yaw = camera.getYaw() + MathHelper.clamp(turn, -MAX_VIEW_SWEEP_YAW, MAX_VIEW_SWEEP_YAW);
        }
        Vec3d eye = camera.getPos().subtract(player.getLerpedPos(delta));
        float width = ScaleUtils.getModelWidthScale(player, delta);
        float height = ScaleUtils.getModelHeightScale(player, delta);
        // Parries aim at the world-space arrow first. The draw pass compresses both tail and ribbon about the eye.
        float scale = action.isBlock() ? 1f : VIEW_SCALE;
        out.translation((float)eye.x, (float)eye.y, (float)eye.z)
                .rotateY(-yaw * MathHelper.RADIANS_PER_DEGREE).rotateX(pitch * MathHelper.RADIANS_PER_DEGREE)
                // Compress depth about the eye so a nearby target does not swallow the approaching blade.
                .scale(scale * width, scale * height, scale * width)
                .translate(action.isBlock() ? -.28f : -.055f, .47f, .13f)
                .rotateX((action == BoughAction.THRUST ? 23f : 30f) * MathHelper.RADIANS_PER_DEGREE)
                .rotateY(-7f * MathHelper.RADIANS_PER_DEGREE)
                .scale(.42f, .35f, .64f).translate(0f, -.9f, -.2f);
    }

    static void draw(WorldRenderContext ctx, AbstractClientPlayerEntity player, float seconds,
                     BoughAction action, float sweepPitch) {
        var strike = BoughClips.INSTANCE.get(action.clip);
        var form = FormRenderUtils.getFormRenderer(ORIGIN_LAYER, FORM_MODEL);
        var rig = BoughStingerTrail.unrenderedRig();
        if (form == null || rig == null || !rig.canTrace(BoughClips.INSTANCE.bones) || strike == null) return;
        var renderer = (PlayerEntityRenderer) MinecraftClient.getInstance().getEntityRenderDispatcher().getRenderer(player);
        var matrices = ctx.matrixStack();
        Vec3d pos = player.getLerpedPos(ctx.tickDelta()).subtract(ctx.camera().getPos());
        root(ROOT, player, ctx.camera(), ctx.tickDelta(), action, sweepPitch);
        matrices.push();
        form.setPlayer(player, "slim".equals(player.getModel()));
        try {
            matrices.translate(pos.x, pos.y, pos.z);
            var texture = form.realModel.getTextureResource(form.realAnimatable);
            var layer = contactView ? BoughContactLayers.TAIL.apply(texture) : RenderLayer.getEntityTranslucent(texture);
            int overlay = OverlayTexture.packUv(0, OverlayTexture.getV(player.hurtTime > 0));
            rig.drawFirstPerson(strike, seconds, ROOT, form, ctx, player, layer, renderer.getLight(player, ctx.tickDelta()), overlay);
        } finally {
            form.clearPlayer();
            matrices.pop();
        }
    }
}
