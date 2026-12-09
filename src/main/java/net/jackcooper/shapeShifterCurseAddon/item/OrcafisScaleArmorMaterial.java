package net.jackcooper.shapeShifterCurseAddon.item;

import net.minecraft.item.ArmorItem;
import net.minecraft.item.ArmorMaterial;
import net.minecraft.item.ArmorMaterials;
import net.minecraft.recipe.Ingredient;
import net.minecraft.sound.SoundEvent;

enum OrcafisScaleArmorMaterial implements ArmorMaterial {
    INSTANCE;

    @Override
    public int getDurability(ArmorItem.Type type) {
        return switch (type) {
            case HELMET -> 500;
            case CHESTPLATE -> 750;
            case LEGGINGS -> 680;
            case BOOTS -> 600;
        };
    }

    @Override
    public int getProtection(ArmorItem.Type type) {
        return ArmorMaterials.NETHERITE.getProtection(type);
    }

    @Override
    public int getEnchantability() {
        return ArmorMaterials.NETHERITE.getEnchantability();
    }

    @Override
    public SoundEvent getEquipSound() {
        return ArmorMaterials.NETHERITE.getEquipSound();
    }

    @Override
    public Ingredient getRepairIngredient() {
        return Ingredient.ofItems(RegAddonItems.ORCAFIS_SCALE);
    }

    @Override
    public String getName() {
        return "ssc_addon:orcafis_scale";
    }

    @Override
    public float getToughness() {
        return ArmorMaterials.NETHERITE.getToughness();
    }

    @Override
    public float getKnockbackResistance() {
        return ArmorMaterials.NETHERITE.getKnockbackResistance();
    }
}
