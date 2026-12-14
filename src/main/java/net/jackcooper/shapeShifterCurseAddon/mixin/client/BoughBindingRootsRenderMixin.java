package net.jackcooper.shapeShifterCurseAddon.mixin.client;

import net.jackcooper.shapeShifterCurseAddon.client.FruitGardenClient;
import net.jackcooper.shapeShifterCurseAddon.client.renderer.BatVisuals;
import net.jackcooper.shapeShifterCurseAddon.client.renderer.SandSurface;
import net.jackcooper.shapeShifterCurseAddon.client.renderer.SandBody;
import net.minecraft.client.render.entity.EntityRenderer;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.jackcooper.shapeShifterCurseAddon.client.BoughBindingRootsRenderer;
import net.jackcooper.shapeShifterCurseAddon.client.BoughDragRenderer;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.EntityRenderDispatcher;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(EntityRenderDispatcher.class)
abstract class BoughBindingRootsRenderMixin {
    @WrapOperation(method = "render", at = @At(value = "INVOKE", target =
            "Lnet/minecraft/client/render/entity/EntityRenderer;render(Lnet/minecraft/entity/Entity;FFLnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/VertexConsumerProvider;I)V"))
    private void ssca$sandForm(EntityRenderer<?> renderer, Entity entity, float yaw, float delta,
            MatrixStack matrices, VertexConsumerProvider consumers, int light, Operation<Void> original) {
        if (entity instanceof AbstractClientPlayerEntity player && SandBody.transitioning(player)) {
            SandBody.render(player,delta,matrices,consumers,
                    () -> original.call(renderer,entity,yaw,delta,matrices,consumers,light));
        } else original.call(renderer,entity,yaw,delta,matrices,consumers,light);
    }

    // Skipping only PlayerEntityRenderer leaves the dispatcher's ground shadow behind.
    @Inject(method = "render", at = @At("HEAD"), cancellable = true)
    private void ssca$hideBuriedPlayer(Entity entity, double x, double y, double z, float yaw, float delta,
                                        MatrixStack matrices, VertexConsumerProvider vertices, int light, CallbackInfo ci) {
        if (entity instanceof AbstractClientPlayerEntity player && (BoughDragRenderer.underground(player, delta)
                || BatVisuals.attached(player) || SandBody.hidden(player,delta))) ci.cancel();
    }

    @Inject(method = "render", at = @At(value = "INVOKE", target =
            "Lnet/minecraft/client/render/entity/EntityRenderer;render(Lnet/minecraft/entity/Entity;FFLnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/VertexConsumerProvider;I)V"))
    private void ssca$drawRoots(Entity entity, double x, double y, double z, float yaw, float delta,
                                MatrixStack matrices, VertexConsumerProvider vertices, int light, CallbackInfo ci) {
        if (entity instanceof LivingEntity target) {
            BoughBindingRootsRenderer.render(target, delta, matrices, vertices, light);
            SandSurface.binding(target,delta,matrices,vertices);
            FruitGardenClient.renderVines(target,delta,matrices,vertices,light);
        }
    }
}
