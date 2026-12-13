package net.jackcooper.shapeShifterCurseAddon.client.renderer;

import net.fabricmc.fabric.api.client.rendering.v1.BuiltinItemRendererRegistry;
import net.jackcooper.shapeShifterCurseAddon.SscAddon;
import net.jackcooper.shapeShifterCurseAddon.client.model.BrainFruitModel;
import net.jackcooper.shapeShifterCurseAddon.entity.BrainFruitEntity;
import net.jackcooper.shapeShifterCurseAddon.entity.BrainFruitOccupant;
import net.jackcooper.shapeShifterCurseAddon.item.RegAddonItems;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.client.render.model.json.ModelTransformationMode;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.item.ItemStack;
import org.joml.Vector3f;
import org.joml.Vector4f;
import software.bernie.geckolib.cache.object.GeoCube;
import software.bernie.geckolib.renderer.GeoEntityRenderer;
import software.bernie.geckolib.util.RenderUtils;

import static net.jackcooper.shapeShifterCurseAddon.client.BoughTransformView.ease;

public final class BrainFruitRenderer extends GeoEntityRenderer<BrainFruitEntity> {
    private final Vector3f normal = new Vector3f();
    private final Vector4f position = new Vector4f();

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
        float scale = fruit.packScale(delta);
        shadowRadius = fruit.underground() ? 0 : .65f * scale;
        if (fruit.underground()) return;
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

    @Override public void renderCube(MatrixStack matrices, GeoCube cube, VertexConsumer buffer, int light,
                                     int overlay, float red, float green, float blue, float alpha) {
        // Petals rotate at the bone. Resource packs can still add cube-local transforms.
        if (cube.rotation().lengthSquared() != 0 || cube.pivot().lengthSquared() != 0) {
            super.renderCube(matrices, cube, buffer, light, overlay, red, green, blue, alpha);
            return;
        }
        var entry = matrices.peek();
        for (var face : cube.quads()) {
            if (face == null) continue;
            entry.getNormalMatrix().transform(face.normal(), normal);
            RenderUtils.fixInvertedFlatCube(cube, normal);
            for (var vertex : face.vertices()) {
                entry.getPositionMatrix().transform(position.set(vertex.position(), 1f));
                buffer.vertex(position.x, position.y, position.z, red, green, blue, alpha, vertex.texU(),
                        vertex.texV(), overlay, light, normal.x, normal.y, normal.z);
            }
        }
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
