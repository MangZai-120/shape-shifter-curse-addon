package net.jackcooper.shapeShifterCurseAddon.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.jackcooper.shapeShifterCurseAddon.loot.FigurineChestLoot;
import net.minecraft.inventory.Inventory;
import net.minecraft.item.ItemStack;
import net.minecraft.loot.LootTable;
import net.minecraft.loot.context.LootContextParameterSet;
import net.minecraft.util.math.random.Random;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(LootTable.class)
public abstract class FigurineChestLootMixin {
    // One top-level fill, after all nested pools and before vanilla splits stacks into spare slots.
    @WrapOperation(method = "supplyInventory", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/loot/LootTable;shuffle(Lit/unimi/dsi/fastutil/objects/ObjectArrayList;ILnet/minecraft/util/math/random/Random;)V"))
    private void ssca$rollFigurineBox(LootTable table, ObjectArrayList<ItemStack> drops, int freeSlots, Random random,
                                      Operation<Void> original, @Local(argsOnly = true) Inventory inventory,
                                      @Local(argsOnly = true) LootContextParameterSet parameters) {
        FigurineChestLoot.addBox(table, inventory, parameters, drops, freeSlots, random);
        original.call(table, drops, freeSlots, random);
    }
}
