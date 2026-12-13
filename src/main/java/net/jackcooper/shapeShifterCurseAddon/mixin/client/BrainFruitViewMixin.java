package net.jackcooper.shapeShifterCurseAddon.mixin.client;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.jackcooper.shapeShifterCurseAddon.client.BrainFruitView;
import net.jackcooper.shapeShifterCurseAddon.client.BoughTransformView;
import net.jackcooper.shapeShifterCurseAddon.client.BrainFruitCamera;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.Camera;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.BlockView;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

@Mixin(value = Camera.class, priority = 1200)
abstract class BrainFruitViewMixin {
    @Shadow protected abstract void setPos(Vec3d pos);
    @Shadow protected abstract void setRotation(float yaw, float pitch);
    @Shadow protected abstract void moveBy(double x, double y, double z);
    @Shadow private double clipToSpace(double distance) { throw new AssertionError(); }
    @Shadow private boolean thirdPerson;
    @Shadow private Entity focusedEntity;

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
