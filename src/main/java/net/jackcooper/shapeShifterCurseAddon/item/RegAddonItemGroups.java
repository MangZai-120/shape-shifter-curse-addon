package net.jackcooper.shapeShifterCurseAddon.item;

import net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroup;
import net.jackcooper.shapeShifterCurseAddon.block.Figurine;
import net.jackcooper.shapeShifterCurseAddon.block.RegAddonBlocks;
import net.minecraft.item.ItemGroup;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

/** Central registration for SSCA creative item groups. */
public final class RegAddonItemGroups {
    private RegAddonItemGroups() {}

    public static final ItemGroup SSC_ADDON_GROUP = AddonItemGroups.general();
    public static final ItemGroup SSC_SPELL_GROUP = AddonItemGroups.spells();
    public static final ItemGroup FIGURINES = FabricItemGroup.builder()
            .displayName(Text.translatable("itemGroup.ssc_addon.figurines"))
            .icon(() -> RegAddonBlocks.FORM_FIGURINE.stackFor(Figurine.DEFAULT))
            .entries((context, entries) -> {
                entries.add(RegAddonItems.FIGURINE_BLIND_BOX);
                for (Figurine form : Figurine.COLLECTION) entries.add(RegAddonBlocks.FORM_FIGURINE.stackFor(form));
            })
            .build();

    public static void register() {
        Registry.register(Registries.ITEM_GROUP, new Identifier("ssc_addon", "group"), SSC_ADDON_GROUP);
        Registry.register(Registries.ITEM_GROUP, new Identifier("ssc_addon", "spells"), SSC_SPELL_GROUP);
        Registry.register(Registries.ITEM_GROUP, new Identifier("ssc_addon", "figurines"), FIGURINES);
    }
}
