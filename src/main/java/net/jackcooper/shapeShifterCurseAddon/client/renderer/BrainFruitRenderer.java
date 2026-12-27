package net.jackcooper.shapeShifterCurseAddon.client.renderer;

import net.jackcooper.shapeShifterCurseAddon.client.BrainFruitView;
import net.jackcooper.shapeShifterCurseAddon.client.BoughTransformView;
import net.fabricmc.fabric.api.client.rendering.v1.BuiltinItemRendererRegistry;
import net.jackcooper.shapeShifterCurseAddon.SscAddon;
import net.jackcooper.shapeShifterCurseAddon.client.model.BrainFruitModel;
import net.jackcooper.shapeShifterCurseAddon.entity.BrainFruitEntity;
import net.jackcooper.shapeShifterCurseAddon.entity.BrainFruitOccupant;
import net.jackcooper.shapeShifterCurseAddon.item.RegAddonItems;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.client.render.model.json.ModelTransformationMode;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.item.ItemStack;

import static net.jackcooper.shapeShifterCurseAddon.client.BoughTransformView.ease;

public final class BrainFruitRenderer extends FruitRenderer<BrainFruitEntity> {
    private static BrainFruitEntity preview;

    public static void clearItemPreview() {
        preview = null;
    }

    public BrainFruitRenderer(EntityRendererFactory.Context context) {
        super(context, new BrainFruitModel());
        shadowRadius = 0.65F;
    }

    static void prepareAnimations(MinecraftClient client) {
        var sample = new BrainFruitEntity(SscAddon.BRAIN_FRUIT_ENTITY, client.world);
        if (client.getEntityRenderDispatcher().getRenderer(sample) instanceof BrainFruitRenderer renderer) {
            sample.getAnimatableInstanceCache().getManagerForId(renderer.getInstanceId(sample));
            prepareModel(renderer.getGeoModel(), sample);
        }
    }

    @Override public void render(BrainFruitEntity fruit, float yaw, float delta, MatrixStack matrices, VertexConsumerProvider vertices, int light) {
        float mound = fruit.moundStrength(delta);
        if (mound > 0) {
            float age = fruit.age + delta;
            OrcafisBurrowRenderer.render(fruit, matrices, vertices, OrcafisRenderer.WAKE, age, delta,
                    ((int)(age/2) % 12)/12f, light, fruit.burrowYaw(), mound, BrainFruitEntity.MOUND_SCALE);
        }
        float scale = fruit.packScale(delta);
        shadowRadius = fruit.underground() ? 0 : .65f * scale;
        if (fruit.underground()) return;
        if (insideCore(fruit, scale)) {
            shadowRadius = 0;
            return;
        }
        matrices.push();
        if (fruit.sprouting()) {
            // The folded tip breaks the surface first. Widen the bud as the base reaches the soil.
            float t = fruit.sproutAge(delta) / BrainFruitOccupant.SPROUT;
            float rise = ease(t, 0, .82f);
            float fill = ease(t, 0, 1);
            float width = .14f + .86f * fill;
            float height = .20f + .80f * rise + .16f * (rise - fill);
            matrices.translate(0, -.90f * (1 - rise), 0);
            matrices.scale(width, height, width);
            shadowRadius *= fill;
        } else {
            matrices.scale(scale, scale, scale);
        }
        super.render(fruit, yaw, delta, matrices, vertices, light);
        matrices.pop();
    }

    // A freshly planted fruit can still share its owner's position. Do not draw its inner
    // faces over the first-person camera. Birth, projection and item renders keep their own views.
    private static boolean insideCore(BrainFruitEntity fruit, float scale) {
        if (fruit == preview || fruit.hideCore() || fruit.busy() || fruit.sprouting() || fruit.regrowing()) return false;
        var client = MinecraftClient.getInstance();
        var camera = client.gameRenderer.getCamera();
        if (client.player == null || camera.isThirdPerson() || camera.getFocusedEntity() != client.player
                || BrainFruitView.watching() || BoughTransformView.watching()) return false;
        var eye = camera.getPos();
        // Brain_Fruit_Main spans [-5.5, 5.5] horizontally and [11, 20] vertically in model pixels.
        double halfWidth = 5.5 * scale / 16.0;
        double y = eye.y - fruit.getY();
        return Math.abs(eye.x - fruit.getX()) <= halfWidth && Math.abs(eye.z - fruit.getZ()) <= halfWidth
                && y >= 11 * scale / 16.0 && y <= 20 * scale / 16.0;
    }

    public static void registerItemRenderer() {
        BuiltinItemRendererRegistry.INSTANCE.register(RegAddonItems.BRAIN_FRUIT, new BuiltinItemRendererRegistry.DynamicItemRenderer() {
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
