package net.jackcooper.shapeShifterCurseAddon.mixin.entity;

import net.minecraft.block.FireBlock;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.WorldView;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(FireBlock.class)
public interface BoughFireBlockAccessor {
    @Invoker("getBurnChance") int ssca$burnChance(WorldView world, BlockPos pos);
}
