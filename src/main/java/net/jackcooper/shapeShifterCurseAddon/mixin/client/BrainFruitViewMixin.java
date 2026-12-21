package net.jackcooper.shapeShifterCurseAddon.mixin.client;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.jackcooper.shapeShifterCurseAddon.client.renderer.SandClient;
import net.jackcooper.shapeShifterCurseAddon.client.renderer.BatVisuals;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.jackcooper.shapeShifterCurseAddon.client.BrainFruitView;
import net.jackcooper.shapeShifterCurseAddon.client.BoughTransformView;
import net.jackcooper.shapeShifterCurseAddon.client.BrainFruitCamera;
import net.jackcooper.shapeShifterCurseAddon.ability.OrcafisIncubation;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.Camera;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.BlockView;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.Shadow;

@Mixin(value = Camera.class, priority = 1200)
abstract class BrainFruitViewMixin {
    @Shadow protected abstract void setPos(Vec3d pos);
    @Shadow protected abstract void setRotation(float yaw, float pitch);
    @Shadow protected abstract void moveBy(double x, double y, double z);
    @Shadow private double clipToSpace(double distance) { throw new AssertionError(); }
    @Shadow private boolean thirdPerson;
    @Shadow private Entity focusedEntity;

    // Replace only the eye anchor, before vanilla's third-person rotation and camera collision.
    @WrapOperation(method = "update", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/render/Camera;setPos(DDD)V"))
    private void ssca$skillView(Camera camera, double x, double y, double z, Operation<Void> original,
                                @Local(argsOnly = true) float delta) {
        var client = MinecraftClient.getInstance();
        if (client.player != null && focusedEntity == client.player && camera == client.gameRenderer.getCamera()) {
            Vec3d eye = BatVisuals.attachedEye(client.player, delta);
            if (eye != null) {
                original.call(camera, eye.x, eye.y, eye.z);
                return;
            }
            Vec3d feet = SandClient.crossingFeet(client.player, delta);
            if (feet != null) {
                original.call(camera, feet.x, feet.y + client.player.getStandingEyeHeight(), feet.z);
                return;
            }
        }
        original.call(camera, x, y, z);
    }

    @ModifyExpressionValue(method = "update", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/render/Camera;clipToSpace(D)D"))
    private double ssca$easeSandCamera(double distance, @Local(argsOnly = true) float delta) {
        var client=MinecraftClient.getInstance();
        return client.player != null && focusedEntity == client.player
                ? SandClient.cameraDistance(focusedEntity,delta,distance) : distance;
    }

    @WrapMethod(method = "update")
    private void ssca$orbitFruit(BlockView world, Entity focus, boolean third, boolean inverse, float delta, Operation<Void> original) {
        MinecraftClient client = MinecraftClient.getInstance();
        Camera camera = (Camera)(Object)this;
        if (camera == client.gameRenderer.getCamera() && focus instanceof BrainFruitCamera && client.player != null) {
            original.call(world, focus, false, false, delta);
            // WorldRenderer skips the local player's model unless it is the render camera's focus.
            // The client camera entity remains the projection for movement and destination selection.
            focusedEntity = client.player;
            thirdPerson = true;
            return;
        }
        if (camera != client.gameRenderer.getCamera()) {
            original.call(world, focus, third, inverse, delta);
            return;
        }
        if (client.player != null && focus == client.player && OrcafisIncubation.active(client.player)) {
            var captive = OrcafisIncubation.KEY.get(client.player);
            var mother = captive.guardian();
            if (mother != null) {
                // Keep the actual player as focus for blindness and sound. Override this frame only,
                // so releasing the player or laying the egg restores the original perspective.
                original.call(world, focus, false, false, delta);
                float angle = MathHelper.lerpAngleDegrees(delta, mother.prevBodyYaw, mother.bodyYaw);
                setPos(mother.getLerpedPos(delta).add(0, 2.8, 0));
                setRotation(angle + 48, 13);
                moveBy(-clipToSpace(8.75), 0, 0);
                thirdPerson = true;
                return;
            }
            if (third && !captive.held()) {
                original.call(world, focus, third, inverse, delta);
                // A wall or the ground can push the third-person camera inside a rolling shell.
                Vec3d eye = focus.getLerpedPos(delta).add(0, focus.getStandingEyeHeight(), 0);
                double clearance = 1.35 * captive.dimensions().width;
                if (camera.getPos().squaredDistanceTo(eye) < clearance * clearance) {
                    setPos(eye);
                    thirdPerson = false;
                }
                return;
            }
        }
        if (focus == client.player && BoughTransformView.watching()) {
            original.call(world, focus, false, false, delta);
            var shot = BoughTransformView.camera(client.player, delta);
            setPos(shot.center());
            setRotation(shot.yaw(), shot.pitch());
            moveBy(-clipToSpace(shot.distance()), 0, 0);
            thirdPerson = true;
            return;
        }
        if (!BrainFruitView.update(client, camera)) {
            float t = BrainFruitView.settleProgress(client, delta);
            if (t == 1) {
                original.call(world, focus, third, inverse, delta);
                return;
            }
            original.call(world, focus, false, false, delta);
            setPos(BrainFruitView.settlePosition(camera, t));
            setRotation(BrainFruitView.settleYaw(camera, t), BrainFruitView.settlePitch(camera, t));
            return;
        }
        original.call(world, focus, false, false, delta);
        Vec3d eye = camera.getPos();
        setPos(BrainFruitView.center(delta));
        setRotation(BrainFruitView.orbitYaw(), BrainFruitView.orbitPitch());
        moveBy(-clipToSpace(4), 0, 0);
        float progress = BrainFruitView.exitProgress(delta);
        Vec3d pos = BrainFruitView.position(camera.getPos(), eye, client.player, delta, progress);
        setRotation(BrainFruitView.viewYaw(progress), BrainFruitView.viewPitch(progress));
        setPos(pos);
        thirdPerson = progress == 0 || pos.squaredDistanceTo(eye) > .16;
    }
}
