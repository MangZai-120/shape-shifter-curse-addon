package net.jackcooper.shapeShifterCurseAddon.spell;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.resource.ResourceManagerHelper;
import net.jackcooper.shapeShifterCurseAddon.anomaly.AnomalyManager;
import net.jackcooper.shapeShifterCurseAddon.anomaly.AnomalyNetwork;
import net.jackcooper.shapeShifterCurseAddon.anomaly.AnomalyRules;
import net.jackcooper.shapeShifterCurseAddon.effect.CollapseStatusEffects;
import net.jackcooper.shapeShifterCurseAddon.item.MoonDustReliefItem;
import net.jackcooper.shapeShifterCurseAddon.item.PotionTestTubes;
import net.jackcooper.shapeShifterCurseAddon.network.NeoNetwork;
import net.jackcooper.shapeShifterCurseAddon.network.visual.ParametricVisuals;
import net.jackcooper.shapeShifterCurseAddon.recipe.TestTubeFillingRecipe;
import net.jackcooper.shapeShifterCurseAddon.tutorial.SpellTutorialManager;
import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.resource.ResourceType;
import net.minecraft.text.MutableText;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** 正式法术书共用的崩解度后端与月尘恢复药水。 */
public final class NeoMagic implements ModInitializer {
    public static final Logger LOG = LoggerFactory.getLogger("ssc_addon");
    public static final StatusEffect DISORDER = CollapseStatusEffects.DISORDER;
    public static final StatusEffect DISINTEGRATION = CollapseStatusEffects.DISINTEGRATION;
    public static final StatusEffect BREAKDOWN = CollapseStatusEffects.BREAKDOWN;

    public static Identifier id(String path) {
        return new Identifier("ssc_addon", path);
    }

    public static MutableText text(String key, Object... args) {
        return Text.translatable("neomagic." + key, args);
    }

    /** 供已引用 NeoMagic.CollapseEffect 的调用方沿用原类型和构造器。 */
    public static class CollapseEffect extends CollapseStatusEffects.MovementPenalty {
        public CollapseEffect(int color, double slow) {
            super(color, slow);
        }
    }

    @Override
    public void onInitialize() {
        MoonDustReliefItem.register();
        PotionTestTubes.register();
        TestTubeFillingRecipe.register();
        CollapseStatusEffects.register();
        ResourceManagerHelper.get(ResourceType.SERVER_DATA).registerReloadListener(new NeoRules());
        ResourceManagerHelper.get(ResourceType.SERVER_DATA).registerReloadListener(new AnomalyRules());
        NeoNetwork.register();
        NeoRuntime.register();
        NeoEffects.register();
        SpellTutorialManager.register();
        FormSpellStyle.register();
        AnomalyNetwork.init();
        AnomalyManager.init();
        ParametricVisuals.init();
    }
}
