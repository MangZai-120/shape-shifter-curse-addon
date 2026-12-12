package net.jackcooper.shapeShifterCurseAddon.mixin.render;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.jackcooper.shapeShifterCurseAddon.SscAddon;
import net.jackcooper.shapeShifterCurseAddon.block.RegAddonBlocks;
import net.jackcooper.shapeShifterCurseAddon.client.FigurineIcon;
import net.jackcooper.shapeShifterCurseAddon.util.RenderContextTracker;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;

/** Only the spear and the static figurine icons need the GUI model selection context. */
@Mixin(DrawContext.class)
public class WaterSpearInventoryMixin {
    @WrapMethod(method = "drawItem(Lnet/minecraft/entity/LivingEntity;Lnet/minecraft/world/World;Lnet/minecraft/item/ItemStack;IIII)V")
    private void ssca$inventoryModel(LivingEntity entity, World world, ItemStack stack, int x, int y,
                                    int seed, int z, Operation<Void> original) {
        boolean figurine = stack.isOf(RegAddonBlocks.FORM_FIGURINE.asItem());
        if (!figurine && !stack.isOf(SscAddon.WATER_SPEAR)) {
            original.call(entity, world, stack, x, y, seed, z);
            return;
        }
        boolean previous = RenderContextTracker.isGuiContext();
        RenderContextTracker.setGuiContext(!figurine || FigurineIcon.supports(((DrawContext)(Object)this).getMatrices()));
        try {
            original.call(entity, world, stack, x, y, seed, z);
        } finally {
            RenderContextTracker.setGuiContext(previous);
        }
    }
}
