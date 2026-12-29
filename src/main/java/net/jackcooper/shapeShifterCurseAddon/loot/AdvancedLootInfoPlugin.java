package net.jackcooper.shapeShifterCurseAddon.loot;

import com.yanny.ali.api.IPlugin;
import com.yanny.ali.api.IServerRegistry;
import com.yanny.ali.api.ITooltipNode;
import java.lang.reflect.Constructor;
import net.jackcooper.shapeShifterCurseAddon.SscAddon;
import net.jackcooper.shapeShifterCurseAddon.spell.ArcaneAnalysis;
import net.minecraft.text.Text;

/** Loaded by Advanced Loot Info through its optional Fabric entrypoint. */
public final class AdvancedLootInfoPlugin implements IPlugin {
    private static final String VARIANTS = "tooltip.ssc_addon.loot.weighted_variants";

    @Override
    public String getModId() {
        return "ssc_addon";
    }

    @Override
    public void registerServer(IServerRegistry registry) {
        // ALI starts from the blank item. Show the shared analysis requirement without rolling a spell.
        registry.registerItemStackModifier(WeightedNbtLootFunction.class, (utils, function, stack) -> {
            if ((stack.isOf(SscAddon.MAGIC_SCROLL) || stack.isOf(SscAddon.FORMATION))
                    && function.alwaysRequiresAnalysis()) {
                return ArcaneAnalysis.markUnanalyzed(stack.copy());
            }
            return stack;
        });

        // ALI 1.2.1 exposes a Text constructor. ALI 1.7.0 replaced it with value builders.
        Class<? extends ITooltipNode> legacy;
        try {
            legacy = Class.forName("com.yanny.ali.api.TooltipNode").asSubclass(ITooltipNode.class);
        } catch (ClassNotFoundException modernApi) {
            registry.registerFunctionTooltip(WeightedNbtLootFunction.class, (utils, function) ->
                    utils.getValueTooltip(utils, function.variantCount()).build(VARIANTS));
            return;
        }

        try {
            Constructor<? extends ITooltipNode> constructor = legacy.getConstructor(Text.class);
            registry.registerFunctionTooltip(WeightedNbtLootFunction.class, (utils, function) ->
                    legacyTooltip(constructor, function.variantCount()));
        } catch (NoSuchMethodException e) {
            throw new IllegalStateException("ALI TooltipNode is missing its public Text constructor", e);
        }
    }

    private static ITooltipNode legacyTooltip(Constructor<? extends ITooltipNode> constructor, int variants) {
        try {
            return constructor.newInstance(Text.translatable(VARIANTS, variants));
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Cannot create the ALI tooltip for ssc_addon:weighted_nbt", e);
        }
    }
}
