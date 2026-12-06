package net.jackcooper.shapeShifterCurseAddon.item;

import net.minecraft.enchantment.Enchantment;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.enchantment.Enchantments;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.registry.Registries;
import net.minecraft.item.Item;
import net.minecraft.item.ToolMaterial;

import java.util.LinkedHashMap;
import java.util.Map;

public final class BoughTailBladeItem extends BoughTailWeaponItem {
    public static boolean rejects(Item item, Enchantment enchantment) {
        return enchantment == Enchantments.SWEEPING && item instanceof BoughTailBladeItem;
    }

    public static Map<Enchantment, Integer> allowedEnchantments(ItemStack target, Map<Enchantment, Integer> offered) {
        if (!(target.getItem() instanceof BoughTailBladeItem) || !offered.containsKey(Enchantments.SWEEPING)) return offered;
        var allowed = new LinkedHashMap<>(offered);
        allowed.remove(Enchantments.SWEEPING);
        return allowed;
    }

    @Override
    public void postProcessNbt(NbtCompound nbt) {
        super.postProcessNbt(nbt);
        if (!nbt.contains(ItemStack.ENCHANTMENTS_KEY, NbtElement.LIST_TYPE)) return;
        var tags = nbt.getList(ItemStack.ENCHANTMENTS_KEY, NbtElement.COMPOUND_TYPE);
        var sweeping = Registries.ENCHANTMENT.getId(Enchantments.SWEEPING);
        if (tags.removeIf(tag -> sweeping.equals(EnchantmentHelper.getIdFromNbt((NbtCompound)tag))) && tags.isEmpty()) {
            nbt.remove(ItemStack.ENCHANTMENTS_KEY);
        }
    }

    BoughTailBladeItem(String metal, int damage, ToolMaterial material, Item repairIngredient) {
        this(metal, damage, material.getDurability(), material.getEnchantability(), repairIngredient);
    }

    BoughTailBladeItem(String metal, int damage, int durability, int enchantability, Item repairIngredient) {
        super(metal + "_tail_blade", Head.SPEAR, damage, durability, enchantability, repairIngredient);
    }
}
