package net.jackcooper.shapeShifterCurseAddon.compat.rei;

import dev.architectury.event.EventResult;
import me.shedaniel.rei.api.client.plugins.REIClientPlugin;
import me.shedaniel.rei.api.client.registry.display.DisplayRegistry;
import me.shedaniel.rei.api.client.registry.category.CategoryRegistry;
import me.shedaniel.rei.api.client.registry.screen.ScreenRegistry;
import me.shedaniel.rei.api.client.registry.transfer.TransferHandlerRegistry;
import me.shedaniel.rei.api.common.util.*;
import me.shedaniel.rei.plugin.common.displays.brewing.DefaultBrewingDisplay;
import me.shedaniel.rei.plugin.common.displays.crafting.DefaultCustomDisplay;
import me.shedaniel.rei.plugin.common.displays.DefaultInformationDisplay;
import net.jackcooper.shapeShifterCurseAddon.compat.recipeviewer.SscViewerRecipes;
import net.jackcooper.shapeShifterCurseAddon.compat.recipeviewer.AltarViewerRecipe;
import net.onixary.shapeShifterCurseFabric.blocks.RegCustomBlock;
import net.jackcooper.shapeShifterCurseAddon.item.PotionTestTubes;
import net.jackcooper.shapeShifterCurseAddon.item.PortableMoisturizerItem;
import net.jackcooper.shapeShifterCurseAddon.recipe.UpgradeMoisturizerRecipe;
import net.jackcooper.shapeShifterCurseAddon.SscAddon;
import me.shedaniel.rei.api.common.entry.comparison.EntryComparator;
import me.shedaniel.rei.api.common.entry.comparison.ItemComparatorRegistry;
import me.shedaniel.rei.api.client.registry.entry.EntryRegistry;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Identifier;
import me.shedaniel.rei.api.client.registry.screen.OverlayDecider;
import net.jackcooper.shapeShifterCurseAddon.block.RegAddonBlocks;
import net.jackcooper.shapeShifterCurseAddon.client.screen.SlottedFormationScreen;
import net.minecraft.client.gui.screen.Screen;

public class SSCA_REIPlugin implements REIClientPlugin {
    public Identifier getIdentifier() { return new Identifier("ssc_addon", "rei_plugin"); }
    @Override public void registerItemComparators(ItemComparatorRegistry registry) {
        var nbt = EntryComparator.nbt();
        registry.register((context, stack) -> nbt.hash(context, PotionTestTubes.subtypeData(stack)), PotionTestTubes.FILLED);
        registry.register((context, stack) -> PortableMoisturizerItem.getLevel(stack), SscAddon.PORTABLE_MOISTURIZER);
    }
    @Override public void registerEntries(EntryRegistry registry) {
        registry.addEntries(PotionTestTubes.viewerStacks().stream().map(EntryStacks::of).toList());
        registry.addEntries(SscViewerRecipes.upgradedMoisturizers().stream().map(EntryStacks::of).toList());
        registry.addEntries(SscViewerRecipes.familiarItems().stream().map(EntryStacks::of).toList());
    }
    @Override public void registerTransferHandlers(TransferHandlerRegistry registry) {
        registry.register(new SscSpecialRecipeTransferHandler());
    }
    @Override public void registerCategories(CategoryRegistry registry) {
        registry.add(new AltarDisplay.Category());
        registry.addWorkstations(AltarDisplay.ID, EntryStacks.of(RegCustomBlock.ALTAR_BLOCK));
        registry.add(new SscProcessingDisplay.Category());
        registry.addWorkstations(SscProcessingDisplay.ID, EntryStacks.of(RegAddonBlocks.ENERGY_BOTTLER));
    }
	@Override
	public void registerScreens(ScreenRegistry registry) {
		// 绘制法阵界面（FormationResearchScreen）是全屏画布，REI 物品侧栏会盖住画布：
		// 注册 OverlayDecider 对该屏幕返回 FAIL，REI 遍历 decider 时一票否决、不渲染 overlay
		//（反编译核实：RoughlyEnoughItemsCoreClient._shouldReturn 遇任何非 PASS 即隐藏）。
		// 对其它屏幕一律 PASS，行为不变。
		registry.registerDecider(new OverlayDecider() {
			@Override
			public <R extends Screen> boolean isHandingScreen(Class<R> screen) {
				return screen == SlottedFormationScreen.class;
			}

			@Override
			public <R extends Screen> ActionResult shouldScreenBeOverlaid(R screen) {
				return screen instanceof SlottedFormationScreen
						? ActionResult.FAIL : ActionResult.PASS;
			}
		});
	}

    @Override public void registerDisplays(DisplayRegistry registry) {
        for (AltarViewerRecipe recipe : AltarViewerRecipe.list(registry.getRecipeManager())) {
            registry.add(new AltarDisplay(recipe));
        }
        // REI also generates a generic display for each recipe-book upgrade. Keep our level-aware transfer display.
        registry.registerVisibilityPredicate((category, display) ->
            display.getClass() == DefaultCustomDisplay.class
                && registry.getDisplayOrigin(display) instanceof UpgradeMoisturizerRecipe upgrade
                && !upgrade.isIgnoredInRecipeBook()
                ? EventResult.interruptFalse() : EventResult.pass());
        for (var recipe : SscViewerRecipes.crafting(registry.getRecipeManager())) {
            registry.add(new SscSpecialCraftingDisplay(recipe));
            registry.add(DefaultInformationDisplay.createFromEntry(EntryStacks.of(recipe.output()), recipe.output().getName()).line(recipe.description()));
        }
        for (var recipe : SscViewerRecipes.brewing()) registry.add(new BrewingDisplay(recipe));
        for (var recipe : SscViewerRecipes.processes()) registry.add(new SscProcessingDisplay(recipe));
        for (var info : SscViewerRecipes.information()) registry.add(DefaultInformationDisplay.createFromEntries(
            EntryIngredients.ofItemStacks(info.stacks()), info.stacks().get(0).getName()).line(info.description()));
    }

    static final class BrewingDisplay extends DefaultBrewingDisplay {
        final SscViewerRecipes.Brewing recipe;

        BrewingDisplay(SscViewerRecipes.Brewing recipe) {
            super(EntryIngredients.of(recipe.input()), EntryIngredients.of(recipe.ingredient()), EntryStacks.of(recipe.output()));
            this.recipe = recipe;
        }
    }
}
