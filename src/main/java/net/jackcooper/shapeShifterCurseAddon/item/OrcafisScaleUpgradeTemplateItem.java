package net.jackcooper.shapeShifterCurseAddon.item;

import java.util.List;
import net.fabricmc.fabric.api.loot.v2.LootTableEvents;
import net.jackcooper.shapeShifterCurseAddon.loot.ChestLootPools;
import net.minecraft.item.SmithingTemplateItem;
import net.minecraft.loot.LootTables;
import net.minecraft.loot.entry.ItemEntry;
import net.minecraft.screen.PlayerScreenHandler;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;

final class OrcafisScaleUpgradeTemplateItem extends SmithingTemplateItem {
    private static final String KEY = "item.ssc_addon.orcafis_scale_upgrade_smithing_template";

    OrcafisScaleUpgradeTemplateItem() {
        super(Text.translatable(KEY + ".applies_to").formatted(Formatting.BLUE),
                Text.translatable("item.ssc_addon.orcafis_scale").formatted(Formatting.BLUE),
                Text.translatable("item.minecraft.smithing_template").formatted(Formatting.GRAY),
                Text.translatable(KEY + ".base_slot"),
                Text.translatable(KEY + ".addition_slot"),
                List.of(PlayerScreenHandler.EMPTY_HELMET_SLOT_TEXTURE, PlayerScreenHandler.EMPTY_CHESTPLATE_SLOT_TEXTURE,
                        PlayerScreenHandler.EMPTY_LEGGINGS_SLOT_TEXTURE, PlayerScreenHandler.EMPTY_BOOTS_SLOT_TEXTURE),
                List.of(new Identifier("ssc_addon", "item/empty_slot_orcafis_scale")));
    }

    @Override
    public String getTranslationKey() {
        return KEY;
    }

    void registerBuriedTreasureLoot() {
        LootTableEvents.MODIFY.register((resources, manager, id, table, source) -> {
            if (LootTables.BURIED_TREASURE_CHEST.equals(id)) {
                table.pool(ChestLootPools.singleItem(ItemEntry.builder(this), 0.5F));
            }
        });
    }
}
