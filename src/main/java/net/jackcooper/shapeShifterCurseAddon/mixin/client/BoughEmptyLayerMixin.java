package net.jackcooper.shapeShifterCurseAddon.mixin.client;

import net.jackcooper.shapeShifterCurseAddon.client.renderer.SandBody;
import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import com.llamalad7.mixinextras.sugar.Local;
import net.jackcooper.shapeShifterCurseAddon.client.BoughAnimation;
import net.jackcooper.shapeShifterCurseAddon.client.OrcafisBabyAnimation;
import net.jackcooper.shapeShifterCurseAddon.client.model.BoughGeometry;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.util.math.MatrixStack;
import net.onixary.shapeShifterCurseFabric.render.form_render.FormRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Desc;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.renderer.GeoRenderer;

@Mixin(value = GeoRenderer.class, remap = false)
public interface BoughEmptyLayerMixin {
    // SSC uses this light for its fullbright pass. Keep bone transforms and layer callbacks intact.
    @WrapWithCondition(method = "renderRecursively", at = @At(value = "INVOKE",
            desc = @Desc(owner = GeoRenderer.class, value = "renderCubesOfBone",
                    args = {MatrixStack.class, GeoBone.class, VertexConsumer.class, int.class, int.class,
                            float.class, float.class, float.class, float.class})), require = 1)
    private boolean ssca$drawBoughCubes(GeoRenderer<?> renderer, MatrixStack matrices, GeoBone bone,
                                       VertexConsumer buffer, int light, int overlay, float r, float g, float b, float a,
                                       @Local(argsOnly = true) RenderLayer layer) {
        SandBody.selectBone(renderer, bone);
        return light != Integer.MAX_VALUE - 1 || !(renderer instanceof FormRenderer form)
                || !(form.realModel.AnimationSystem instanceof BoughAnimation
                     || form.realModel.AnimationSystem instanceof OrcafisBabyAnimation)
                || !BoughGeometry.INSTANCE.isEmptyLayer(layer);
    }
}
