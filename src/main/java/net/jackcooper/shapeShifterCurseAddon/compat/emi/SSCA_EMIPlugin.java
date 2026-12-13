package net.jackcooper.shapeShifterCurseAddon.compat.emi;

import dev.emi.emi.api.EmiPlugin;
import dev.emi.emi.api.EmiRegistry;
import dev.emi.emi.api.recipe.*;
import dev.emi.emi.api.recipe.handler.*;
import dev.emi.emi.api.stack.*;
import dev.emi.emi.api.widget.*;
import dev.emi.emi.api.render.EmiTexture;
import dev.emi.emi.recipe.EmiBrewingRecipe;
import net.jackcooper.shapeShifterCurseAddon.block.RegAddonBlockEntities;
import net.jackcooper.shapeShifterCurseAddon.block.RegAddonBlocks;
import net.jackcooper.shapeShifterCurseAddon.client.screen.SlottedFormationScreen;
import net.jackcooper.shapeShifterCurseAddon.compat.recipeviewer.SscGridClickTransfer;
import net.jackcooper.shapeShifterCurseAddon.compat.recipeviewer.SscViewerRecipes;
import net.jackcooper.shapeShifterCurseAddon.compat.recipeviewer.AltarViewerRecipe;
import net.jackcooper.shapeShifterCurseAddon.screen.EnergyBottlerScreenHandler;
import net.minecraft.recipe.Ingredient;
import net.minecraft.recipe.SmithingTransformRecipe;
import net.minecraft.text.Text;
import net.onixary.shapeShifterCurseFabric.blocks.RegCustomBlock;
import net.onixary.shapeShifterCurseFabric.custom_ui.AltarCraftUIHandler;
import net.onixary.shapeShifterCurseFabric.custom_ui.RegMenuType;
import net.jackcooper.shapeShifterCurseAddon.compat.recipeviewer.SscViewerRecipes.Crafting;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.screen.BrewingStandScreenHandler;
import net.minecraft.screen.PlayerScreenHandler;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.screen.ScreenHandlerType;
import net.minecraft.screen.SmithingScreenHandler;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Identifier;
import java.util.List;
import java.util.ArrayList;
import net.jackcooper.shapeShifterCurseAddon.SscAddon;
import net.jackcooper.shapeShifterCurseAddon.compat.recipeviewer.SscTransferPlan;
import net.jackcooper.shapeShifterCurseAddon.item.PortableMoisturizerItem;
import net.jackcooper.shapeShifterCurseAddon.item.PotionTestTubes;
import net.minecraft.item.Items;

public final class SSCA_EMIPlugin implements EmiPlugin {
    private static final EmiRecipeCategory ALTAR = new EmiRecipeCategory(new Identifier("ssc_addon", "altar"), EmiStack.of(RegCustomBlock.ALTAR_BLOCK)) {
        @Override public Text getName() { return RegCustomBlock.ALTAR_BLOCK.getName(); }
    };
    public static final EmiRecipeCategory SPECIAL_CRAFTING = new EmiRecipeCategory(new Identifier("ssc_addon", "special_crafting"), EmiStack.of(Items.CRAFTING_TABLE));
    public static final EmiRecipeCategory PROCESSING = new EmiRecipeCategory(new Identifier("ssc_addon", "processing"), EmiStack.of(RegAddonBlocks.ENERGY_BOTTLER));
    @Override public void register(EmiRegistry registry) {
        registry.addCategory(ALTAR);
        registry.addWorkstation(ALTAR, EmiStack.of(RegCustomBlock.ALTAR_BLOCK));
        for (AltarViewerRecipe recipe : AltarViewerRecipe.list(registry.getRecipeManager())) {
            registry.addRecipe(new AltarEmiRecipe(recipe));
        }
        registry.setDefaultComparison(PotionTestTubes.FILLED,
            Comparison.compareData(s -> PotionTestTubes.subtypeData(s.getItemStack())));
        for (var stack : PotionTestTubes.viewerStacks()) registry.addEmiStack(EmiStack.of(stack));
        registry.addCategory(SPECIAL_CRAFTING);
        registry.addWorkstation(SPECIAL_CRAFTING, EmiStack.of(Items.CRAFTING_TABLE));
        registry.addCategory(PROCESSING);
        registry.addWorkstation(PROCESSING, EmiStack.of(RegAddonBlocks.ENERGY_BOTTLER));
        for (var recipe : SscViewerRecipes.crafting(registry.getRecipeManager())) registry.addRecipe(new CraftingRecipe(recipe));
        for (var recipe : SscViewerRecipes.brewing()) registry.addRecipe(new BrewingRecipe(recipe));
        for (var recipe : SscViewerRecipes.processes()) registry.addRecipe(new ProcessingRecipe(recipe));
        int index = 0;
        for (var info : SscViewerRecipes.information()) registry.addRecipe(new EmiInfoRecipe(
            info.stacks().stream().map(stack -> (EmiIngredient) EmiStack.of(stack)).toList(), List.of(info.description()), new Identifier("ssc_addon", "info/" + index++)));
        registry.addRecipeHandler(ScreenHandlerType.CRAFTING, new TransferHandler<>(ScreenHandlerType.CRAFTING));
        // EMI 1.1 uses the null type key for vanilla's player menu (verified against the bundled API).
        registry.addRecipeHandler(null, new TransferHandler<PlayerScreenHandler>(null));
        registry.addRecipeHandler(RegMenuType.AltarCraftUI, new TransferHandler<>(RegMenuType.AltarCraftUI));
        registry.addRecipeHandler(RegAddonBlockEntities.ENERGY_BOTTLER_SH, new TransferHandler<>(RegAddonBlockEntities.ENERGY_BOTTLER_SH));
        registry.addRecipeHandler(ScreenHandlerType.BREWING_STAND, new TransferHandler<>(ScreenHandlerType.BREWING_STAND));
        registry.addRecipeHandler(ScreenHandlerType.SMITHING, new TransferHandler<>(ScreenHandlerType.SMITHING));
        registry.setDefaultComparison(SscAddon.PORTABLE_MOISTURIZER,
            Comparison.compareData(s -> PortableMoisturizerItem.getLevel(s.getItemStack())));
        for (var stack : SscViewerRecipes.upgradedMoisturizers()) registry.addEmiStack(EmiStack.of(stack));
        for (var stack : SscViewerRecipes.familiarItems()) registry.addEmiStack(EmiStack.of(stack));
        registry.addExclusionArea(SlottedFormationScreen.class, (screen, consumer) -> consumer.accept(new Bounds(0, 0, screen.width, screen.height)));
    }

    public static final class CraftingRecipe extends EmiCraftingRecipe {
        private final Crafting recipe;
        public CraftingRecipe(Crafting recipe) {
            super(recipe.grid().stream().map(CraftingRecipe::ingredient).toList(),
                EmiStack.of(recipe.output()), recipe.id(), recipe.shapeless());
            this.recipe = recipe;
            // Compare only the level for upgrades, retaining arbitrary charge/name/custom NBT.
            for (var ingredient : input) for (var stack : ingredient.getEmiStacks()) {
                var item = stack.getItemStack();
                if (item.isOf(SscAddon.PORTABLE_MOISTURIZER))
                    stack.comparison(Comparison.compareData(s -> PortableMoisturizerItem.getLevel(s.getItemStack())));
            }
        }
        private static EmiIngredient ingredient(List<ItemStack> alternatives) {
            var stacks = alternatives.stream().map(EmiStack::of).toList();
            // Tag compression compares item keys and can replace potion variants with water bottles.
            if (alternatives.stream().anyMatch(ItemStack::hasNbt))
                return stacks.size() == 1 ? stacks.get(0) : new ListEmiIngredient(stacks, 1);
            return EmiIngredient.of(stacks);
        }
        public Crafting recipe() { return recipe; }
        @Override public EmiRecipeCategory getCategory() { return SPECIAL_CRAFTING; }
        @Override public boolean supportsRecipeTree() { return !recipe.dynamic(); }
        @Override public int getDisplayWidth() { return 144; }
        @Override public int getDisplayHeight() { return 166; }
        @Override public void addWidgets(WidgetHolder widgets) {
            super.addWidgets(widgets);
            widgets.addDrawable(0, 64, 144, 102, (context, mouseX, mouseY, delta) -> {
                var font = MinecraftClient.getInstance().textRenderer;
                int y = 0;
                for (var line : font.wrapLines(recipe.description(), 140)) {
                    context.drawText(font, line, 1, y, 0xFF555555, false); y += 10;
                }
            });
        }
    }

    private static final class BrewingRecipe extends EmiBrewingRecipe {
        private final SscViewerRecipes.Brewing recipe;

        BrewingRecipe(SscViewerRecipes.Brewing recipe) {
            super(EmiStack.of(recipe.input()), EmiStack.of(recipe.ingredient()), EmiStack.of(recipe.output()), recipe.id());
            this.recipe = recipe;
        }
    }

    private static final class TransferHandler<T extends ScreenHandler> implements EmiRecipeHandler<T> {
        private final ScreenHandlerType<T> menu;
        TransferHandler(ScreenHandlerType<T> menu) { this.menu = menu; }
        @Override public EmiPlayerInventory getInventory(HandledScreen<T> screen) {
            var handler = screen.getScreenHandler();
            var stacks = new ArrayList<EmiStack>();
            int first = menu == null || menu == ScreenHandlerType.CRAFTING ? 1 : 0;
            int end;
            if (handler instanceof BrewingStandScreenHandler) end = 4;
            else if (handler instanceof SmithingScreenHandler) end = SmithingScreenHandler.OUTPUT_ID;
            else if (handler instanceof EnergyBottlerScreenHandler) end = 0;
            else if (handler instanceof PlayerScreenHandler) end = 5;
            else end = 10;
            for (int i = first; i < end; i++) stacks.add(EmiStack.of(handler.getSlot(i).getStack()));
            var player = MinecraftClient.getInstance().player;
            if (player != null) for (var stack : player.getInventory().main) stacks.add(EmiStack.of(stack));
            return new EmiPlayerInventory(stacks);
        }
        @Override public boolean supportsRecipe(EmiRecipe recipe) {
            if (recipe instanceof CraftingRecipe crafting)
                return menu == ScreenHandlerType.CRAFTING || menu == null && crafting.recipe().shapeless();
            if (recipe instanceof AltarEmiRecipe) return menu == RegMenuType.AltarCraftUI;
            if (recipe instanceof BrewingRecipe) return menu == ScreenHandlerType.BREWING_STAND;
            if (menu == ScreenHandlerType.SMITHING) {
                return recipe.getCategory() == VanillaEmiRecipeCategories.SMITHING && recipe.getId() != null
                        && recipe.getId().getNamespace().equals("ssc_addon")
                        && recipe.getBackingRecipe() instanceof SmithingTransformRecipe;
            }
            return recipe instanceof ProcessingRecipe && menu == RegAddonBlockEntities.ENERGY_BOTTLER_SH;
        }
        private boolean transfer(EmiRecipe recipe, T handler, boolean checkOnly) {
            SscTransferPlan.Outcome outcome;
            if (recipe instanceof CraftingRecipe crafting) {
                outcome = SscGridClickTransfer.transfer(handler, crafting.recipe(), checkOnly);
            } else if (recipe instanceof AltarEmiRecipe altar && handler instanceof AltarCraftUIHandler screen) {
                outcome = SscGridClickTransfer.transfer(screen, altar.recipe, checkOnly);
            } else if (recipe instanceof ProcessingRecipe && handler instanceof EnergyBottlerScreenHandler screen) {
                outcome = SscGridClickTransfer.transferBottle(screen, checkOnly);
            } else if (recipe instanceof BrewingRecipe brew && handler instanceof BrewingStandScreenHandler stand) {
                outcome = SscGridClickTransfer.brew(stand, brew.recipe.input(), brew.recipe.ingredient(), checkOnly);
            } else if (handler instanceof SmithingScreenHandler smith && recipe.getBackingRecipe() instanceof SmithingTransformRecipe transform) {
                outcome = SscGridClickTransfer.transfer(smith, transform, checkOnly);
            } else return false;
            return outcome == SscTransferPlan.Outcome.SUCCESS;
        }
        @Override public boolean canCraft(EmiRecipe recipe, EmiCraftContext<T> context) {
            return transfer(recipe, context.getScreenHandler(), true);
        }
        @Override public boolean craft(EmiRecipe recipe, EmiCraftContext<T> context) {
            if (!transfer(recipe, context.getScreenHandler(), false)) return false;
            MinecraftClient.getInstance().setScreen(context.getScreen());
            return true;
        }
    }

    private static final class AltarEmiRecipe extends BasicEmiRecipe {
        private final AltarViewerRecipe recipe;
        private final List<EmiIngredient> grid;
        private final EmiStack fuel;

        AltarEmiRecipe(AltarViewerRecipe recipe) {
            super(ALTAR, recipe.id(), 142, 70);
            this.recipe = recipe;
            grid = recipe.grid().stream().map(AltarEmiRecipe::ingredient).toList();
            inputs = new ArrayList<>();
            for (EmiIngredient slot : grid) if (!slot.isEmpty()) inputs.add(slot);
            fuel = EmiStack.of(recipe.fuel());
            if (!fuel.isEmpty()) inputs.add(fuel);
            if (!recipe.catalyst().isEmpty()) catalysts = List.of(ingredient(recipe.catalyst()));
            outputs = List.of(EmiStack.of(recipe.output()));
        }

        private static EmiIngredient ingredient(Ingredient ingredient) {
            return CraftingRecipe.ingredient(List.of(ingredient.getMatchingStacks()));
        }

        @Override public void addWidgets(WidgetHolder widgets) {
            for (int i = 0; i < grid.size(); i++) widgets.addSlot(grid.get(i), i % 3 * 18, i / 3 * 18);
            widgets.addSlot(catalysts.isEmpty() ? EmiStack.EMPTY : catalysts.get(0), 70, 0);
            widgets.addTexture(EmiTexture.EMPTY_ARROW, 68, 20);
            widgets.addSlot(fuel, 70, 36);
            widgets.addSlot(outputs.get(0), 112, 18).recipeContext(this);
            widgets.addText(recipe.time(), 0, 59, 0xff555555, false);
            if (recipe.shapeless()) widgets.addTexture(EmiTexture.SHAPELESS, 128, 0);
        }
    }

    private static final class ProcessingRecipe extends BasicEmiRecipe {
        private final SscViewerRecipes.Process recipe;
        ProcessingRecipe(SscViewerRecipes.Process recipe) {
            super(PROCESSING, recipe.id(), 160, 140);
            this.recipe = recipe;
            inputs = recipe.inputs().stream().map(stack -> (EmiIngredient) EmiStack.of(stack)).toList();
            catalysts = List.of(EmiStack.of(recipe.workstation()));
            outputs = List.of(EmiStack.of(recipe.output()));
        }
        @Override public boolean supportsRecipeTree() { return false; } // network energy is an additional cost
        @Override public void addWidgets(WidgetHolder widgets) {
            widgets.addSlot(catalysts.get(0), 0, 0);
            widgets.addSlot(inputs.get(0), 36, 0);
            widgets.addTexture(EmiTexture.EMPTY_ARROW, 72, 1);
            widgets.addSlot(outputs.get(0), 110, 0).recipeContext(this);
            widgets.addDrawable(0, 28, 160, 112, (context, mouseX, mouseY, delta) -> {
                var font = MinecraftClient.getInstance().textRenderer;
                int y = 0;
                for (var line : font.wrapLines(recipe.description(), 156)) {
                    context.drawText(font, line, 1, y, 0xFF555555, false); y += 10;
                }
            });
        }
    }
}
