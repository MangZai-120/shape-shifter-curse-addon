package net.jackcooper.shapeShifterCurseAddon.item;

import net.minecraft.item.Item;
import net.minecraft.item.ToolMaterial;

public final class BoughTailBladeItem extends BoughTailWeaponItem {
    BoughTailBladeItem(String metal, int damage, ToolMaterial material, Item repairIngredient) {
        this(metal, damage, material.getDurability(), material.getEnchantability(), repairIngredient);
    }

    BoughTailBladeItem(String metal, int damage, int durability, int enchantability, Item repairIngredient) {
        super(metal + "_tail_blade", Head.SPEAR, damage, durability, enchantability, repairIngredient);
    }
}
