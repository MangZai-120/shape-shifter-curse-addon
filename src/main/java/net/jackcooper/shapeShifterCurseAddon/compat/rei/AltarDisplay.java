package net.jackcooper.shapeShifterCurseAddon.compat.rei;

import me.shedaniel.math.Point;
import me.shedaniel.math.Rectangle;
import me.shedaniel.rei.api.client.gui.Renderer;
import me.shedaniel.rei.api.client.gui.widgets.Widget;
import me.shedaniel.rei.api.client.gui.widgets.Widgets;
import me.shedaniel.rei.api.client.registry.display.DisplayCategory;
import me.shedaniel.rei.api.common.category.CategoryIdentifier;
import me.shedaniel.rei.api.common.display.basic.BasicDisplay;
import me.shedaniel.rei.api.common.entry.EntryIngredient;
import me.shedaniel.rei.api.common.util.EntryIngredients;
import me.shedaniel.rei.api.common.util.EntryStacks;
import net.jackcooper.shapeShifterCurseAddon.compat.recipeviewer.AltarViewerRecipe;
import net.minecraft.text.Text;
import net.onixary.shapeShifterCurseFabric.blocks.RegCustomBlock;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

final class AltarDisplay extends BasicDisplay {
    static final CategoryIdentifier<AltarDisplay> ID = CategoryIdentifier.of("ssc_addon", "altar");
    private final AltarViewerRecipe recipe;

    AltarDisplay(AltarViewerRecipe recipe) {
        super(inputs(recipe), List.of(EntryIngredients.of(recipe.output())), Optional.of(recipe.id()));
        this.recipe = recipe;
    }

    private static List<EntryIngredient> inputs(AltarViewerRecipe recipe) {
        List<EntryIngredient> inputs = new ArrayList<>();
        recipe.grid().forEach(ingredient -> inputs.add(EntryIngredients.ofIngredient(ingredient)));
        inputs.add(EntryIngredients.ofIngredient(recipe.catalyst()));
        inputs.add(EntryIngredients.of(recipe.fuel()));
        return inputs;
    }

    @Override public CategoryIdentifier<AltarDisplay> getCategoryIdentifier() { return ID; }

    AltarViewerRecipe recipe() { return recipe; }

    static final class Category implements DisplayCategory<AltarDisplay> {
        @Override public CategoryIdentifier<AltarDisplay> getCategoryIdentifier() { return ID; }
        @Override public Text getTitle() { return RegCustomBlock.ALTAR_BLOCK.getName(); }
        @Override public Renderer getIcon() { return EntryStacks.of(RegCustomBlock.ALTAR_BLOCK); }
        @Override public int getDisplayHeight() { return 83; }

        @Override
        public List<Widget> setupDisplay(AltarDisplay display, Rectangle bounds) {
            List<Widget> widgets = new ArrayList<>();
            widgets.add(Widgets.createRecipeBase(bounds));
            Point origin = new Point(bounds.getCenterX() - 64, bounds.y + 8);
            for (int i = 0; i < 9; i++) {
                widgets.add(Widgets.createSlot(new Point(origin.x + i % 3 * 18, origin.y + i / 3 * 18))
                        .entries(display.getInputEntries().get(i)).markInput());
            }
            widgets.add(Widgets.createSlot(new Point(origin.x + 70, origin.y))
                    .entries(display.getInputEntries().get(9)).markInput());
            widgets.add(Widgets.createSlot(new Point(origin.x + 70, origin.y + 36))
                    .entries(display.getInputEntries().get(10)).markInput());
            widgets.add(Widgets.createArrow(new Point(origin.x + 68, origin.y + 18)));
            widgets.add(Widgets.createSlot(new Point(origin.x + 112, origin.y + 18))
                    .entries(display.getOutputEntries().get(0)).markOutput());
            widgets.add(Widgets.createLabel(new Point(bounds.getCenterX(), bounds.y + 65), display.recipe.time())
                    .noShadow().color(0xff555555, 0xffaaaaaa));
            if (display.recipe.shapeless()) widgets.add(Widgets.createShapelessIcon(new Point(bounds.getMaxX() - 15, bounds.y + 5)));
            return widgets;
        }
    }
}
