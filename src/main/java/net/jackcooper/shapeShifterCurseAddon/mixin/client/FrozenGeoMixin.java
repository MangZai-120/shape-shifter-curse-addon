package net.jackcooper.shapeShifterCurseAddon.mixin.client;

import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import net.jackcooper.shapeShifterCurseAddon.client.FrozenAnimationState;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Desc;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.core.animatable.GeoAnimatable;
import software.bernie.geckolib.renderer.GeoRenderer;

@Mixin(value = GeoRenderer.class, remap = false)
public interface FrozenGeoMixin {
    // Unfrozen root and child draws keep GeckoLib's original virtual call on this recursive hot path.
    @WrapWithCondition(method = {"actuallyRender", "renderChildBones"}, at = @At(value = "INVOKE",
            desc = @Desc(owner = GeoRenderer.class, value = "renderRecursively",
                    args = {MatrixStack.class, GeoAnimatable.class, GeoBone.class, RenderLayer.class,
                            VertexConsumerProvider.class, VertexConsumer.class, boolean.class, float.class,
                            int.class, int.class, float.class, float.class, float.class, float.class})), require = 2)
    private boolean ssca$drawLiveBone(GeoRenderer<GeoAnimatable> renderer, MatrixStack matrices, GeoAnimatable animatable,
                                      GeoBone bone, RenderLayer layer, VertexConsumerProvider consumers, VertexConsumer buffer,
                                      boolean rerender, float delta, int light, int overlay, float r, float g, float b, float a) {
        if (!FrozenAnimationState.hasActivePose()) return true;
        FrozenAnimationState.renderBone(bone, matrices, () -> renderer.renderRecursively(matrices, animatable, bone,
                layer, consumers, buffer, rerender, delta, light, overlay, r, g, b, a));
        return false;
    }
}
