package net.jackcooper.shapeShifterCurseAddon.client.renderer;

import net.fabricmc.fabric.api.client.rendering.v1.BuiltinItemRendererRegistry;
import net.jackcooper.shapeShifterCurseAddon.SscAddon;
import net.jackcooper.shapeShifterCurseAddon.client.model.BrainFruitModel;
import net.jackcooper.shapeShifterCurseAddon.entity.BrainFruitEntity;
import net.jackcooper.shapeShifterCurseAddon.item.RegAddonItems;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.client.render.model.json.ModelTransformationMode;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.item.ItemStack;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

public final class BrainFruitRenderer extends GeoEntityRenderer<BrainFruitEntity> {
    public BrainFruitRenderer(EntityRendererFactory.Context context) {
        super(context, new BrainFruitModel());
        shadowRadius = 0.65F;
    }

    @Override public void render(BrainFruitEntity fruit, float yaw, float delta, MatrixStack matrices, VertexConsumerProvider vertices, int light) {
        float mound = fruit.moundStrength(delta);
        if (mound > 0) {
            float age = fruit.age + delta;
            OrcafisBurrowRenderer.render(fruit, matrices, vertices, OrcafisRenderer.WAKE, age, delta,
                    ((int)(age/2) % 12)/12f, light, fruit.burrowYaw(), mound, BrainFruitEntity.MOUND_SCALE);
        }
        shadowRadius = fruit.underground() ? 0 : .65f * fruit.packScale(delta);
        if (fruit.underground()) return;
        float scale = fruit.packScale(delta);
        matrices.push();
        matrices.scale(scale, scale, scale);
        super.render(fruit, yaw, delta, matrices, vertices, light);
        matrices.pop();
    }

    public static void registerItemRenderer() {
        BuiltinItemRendererRegistry.INSTANCE.register(RegAddonItems.BRAIN_FRUIT, new BuiltinItemRendererRegistry.DynamicItemRenderer() {
            private BrainFruitEntity preview;

            @Override public void render(ItemStack stack, ModelTransformationMode mode,
                    MatrixStack matrices, VertexConsumerProvider vertices, int light, int overlay) {
                MinecraftClient client = MinecraftClient.getInstance();
                if (client.world == null) return;
                if (preview == null || preview.getWorld() != client.world) preview = SscAddon.BRAIN_FRUIT_ENTITY.create(client.world);
                if (preview == null) return;
                matrices.push();
                matrices.translate(0.5, 0.12, 0.5);
                matrices.scale(0.28F, 0.28F, 0.28F);
                client.getEntityRenderDispatcher().getRenderer(preview).render(preview, 0, 0, matrices, vertices, light);
                matrices.pop();
            }
        });
    }
}
