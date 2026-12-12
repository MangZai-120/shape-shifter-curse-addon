package net.jackcooper.shapeShifterCurseAddon.client;

import java.util.Collection;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.function.Function;
import net.fabricmc.fabric.api.blockrenderlayer.v1.BlockRenderLayerMap;
import net.fabricmc.fabric.api.client.model.loading.v1.PreparableModelLoadingPlugin;
import net.jackcooper.shapeShifterCurseAddon.block.Figurine;
import net.jackcooper.shapeShifterCurseAddon.block.FormFigurineBlock;
import net.jackcooper.shapeShifterCurseAddon.util.RenderContextTracker;
import net.minecraft.block.BlockState;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.block.BlockModels;
import net.minecraft.client.render.model.BakedModel;
import net.minecraft.client.render.model.Baker;
import net.minecraft.client.render.model.BasicBakedModel;
import net.minecraft.client.render.model.ModelBakeSettings;
import net.minecraft.client.render.model.ModelRotation;
import net.minecraft.client.render.model.UnbakedModel;
import net.minecraft.client.render.model.json.JsonUnbakedModel;
import net.minecraft.client.render.model.json.ModelOverrideList;
import net.minecraft.client.texture.Sprite;
import net.minecraft.client.util.ModelIdentifier;
import net.minecraft.client.util.SpriteIdentifier;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.resource.ResourceManager;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.random.Random;
import org.slf4j.LoggerFactory;

/** Static block models are built on resource reload. A whole shelf needs no tickers or entity renderers. */
public final class FigurineModels {
    private static final Identifier SSC_BASE = new Identifier("ssc_addon", "block/form_figurine");
    private static final Identifier ADDON_BASE = new Identifier("ssc_addon", "block/addon_form_figurine");

    private FigurineModels() {}

    public static void register(FormFigurineBlock block) {
        BlockRenderLayerMap.INSTANCE.putBlock(block, RenderLayer.getCutout());
        var inventory = new ModelIdentifier(Registries.BLOCK.getId(block), "inventory");
        PreparableModelLoadingPlugin.register(
                (resources, executor) -> CompletableFuture.supplyAsync(() -> load(resources), executor),
                (families, context) -> {
                    context.registerBlockStateResolver(block, resolver -> {
                        for (BlockState state : block.getStateManager().getStates()) {
                            Figurine form = state.get(FormFigurineBlock.FORM);
                            Identifier base = form.formId().getNamespace().equals("ssc_addon") ? ADDON_BASE : SSC_BASE;
                            resolver.setModel(state, new Model(base, families.get(form.family()), form,
                                    state.get(FormFigurineBlock.FACING)));
                        }
                    });
                    context.modifyModelAfterBake().register((model, bake) -> {
                        if (!inventory.equals(bake.id()) || !(bake.sourceModel() instanceof JsonUnbakedModel parent)) return model;
                        var overrides = new ItemModels(bake.baker(), parent, block);
                        var builder = new BasicBakedModel.Builder(parent, overrides, true).setParticle(model.getParticleSprite());
                        overrides.items.get(Figurine.DEFAULT).getQuads(null, null, Random.create(0)).forEach(builder::addQuad);
                        return builder.build();
                    });
                });
    }

    private static Map<Figurine.Family, FigurineMesh.Family> load(ResourceManager resources) {
        var families = new EnumMap<Figurine.Family, FigurineMesh.Family>(Figurine.Family.class);
        for (Figurine form : Figurine.values()) {
            var family = families.computeIfAbsent(form.family(), key -> new FigurineMesh.Family());
            try {
                family.add(FigurineMesh.load(resources, form));
            } catch (RuntimeException exception) {
                // Isolate a broken resource-pack model to one plinth, including GeckoLib's wrapped IO errors.
                LoggerFactory.getLogger("ssc_addon").error("Cannot load figurine for {}", form.formId(), exception);
            }
        }
        return families;
    }

    private record Model(Identifier base, FigurineMesh.Family family, Figurine form, Direction facing) implements UnbakedModel {
        @Override public Collection<Identifier> getModelDependencies() { return List.of(base); }

        @Override public void setParents(Function<Identifier, UnbakedModel> loader) {
            loader.apply(base).setParents(loader);
        }

        @Override public BakedModel bake(Baker baker, Function<SpriteIdentifier, Sprite> textures,
                                         ModelBakeSettings settings, Identifier id) {
            BakedModel plinth = baker.bake(base, settings);
            var quads = family.bake(form, textures);
            return quads == null ? plinth : new FigurineBlockModel(plinth, quads, facing);
        }
    }

    private static final class ItemModels extends ModelOverrideList {
        private final Map<Figurine, BakedModel> items = new EnumMap<>(Figurine.class);
        private final Map<Figurine, BakedModel> icons = new EnumMap<>(Figurine.class);

        ItemModels(Baker baker, JsonUnbakedModel parent, FormFigurineBlock block) {
            super(baker, parent, List.of());
            BlockState south = block.getDefaultState().with(FormFigurineBlock.FACING, Direction.SOUTH);
            for (Figurine form : Figurine.values()) {
                var id = BlockModels.getModelId(south.with(FormFigurineBlock.FORM, form));
                BakedModel item = baker.bake(id, ModelRotation.X0_Y0);
                items.put(form, item);
                icons.put(form, FigurineIcon.bake(item));
            }
        }

        @Override public BakedModel apply(BakedModel model, ItemStack stack, ClientWorld world, LivingEntity entity, int seed) {
            var models = RenderContextTracker.isGuiContext() && !stack.hasGlint() ? icons : items;
            return models.get(Figurine.fromStack(stack));
        }
    }
}
