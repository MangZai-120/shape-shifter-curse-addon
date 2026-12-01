package net.jackcooper.shapeShifterCurseAddon.spell.research;

import net.minecraft.item.ItemStack;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import java.util.*;
import net.jackcooper.shapeShifterCurseAddon.spell.ScrollData;
import net.minecraft.nbt.NbtElement;

public final class RuneTooltips {
    private RuneTooltips() {}
    public static Text stat(RuneModifiers.Stat stat,int value){
        String signed=value>0?"+"+value:Integer.toString(value);
        return Text.translatable("research.ssc_addon.runes.stat."+stat.name().toLowerCase(Locale.ROOT),signed);
    }
    public static Text stabilityCost(int stability) {
        return Text.translatable("research.ssc_addon.runes.stability_cost", RuneBuildEvaluator.stabilityCollapseCost(stability)).formatted(Formatting.GRAY);
    }
    public static void append(ItemStack stack,List<Text> lines){
        if(!RuneScheme.isModified(stack))return;
        var n=stack.getNbt().getCompound(RuneScheme.KEY);
        lines.add(Text.translatable("research.ssc_addon.runes.profile_level",ScrollData.researchScrollLevel(n)).formatted(Formatting.GOLD));
        lines.add(Text.translatable("research.ssc_addon.runes.stability",n.getInt("Stability")).formatted(Formatting.GRAY));
        if (n.contains("Stability", NbtElement.NUMBER_TYPE)) lines.add(stabilityCost(n.getInt("Stability")));
        var modifiers=RuneModifiers.read(n.getCompound("Modifiers"));
        if(n.contains("Summary"))lines.add(Text.translatable("research.ssc_addon.runes.summary.raw").formatted(Formatting.DARK_GRAY));
        for(var stat:RuneModifiers.Stat.values())if(modifiers.get(stat)!=0)
            lines.add(stat(stat,modifiers.get(stat)).copy().formatted(Formatting.GRAY));
        if(n.contains("Summary"))lines.addAll(RuneSummary.effects(n.getCompound("Summary"),false));
        lines.add(Text.translatable("research.ssc_addon.runes.lower_level_tip").formatted(Formatting.DARK_GRAY));
    }
}
