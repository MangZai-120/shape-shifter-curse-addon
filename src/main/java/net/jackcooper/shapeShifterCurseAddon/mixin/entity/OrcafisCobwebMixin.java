package net.jackcooper.shapeShifterCurseAddon.mixin.entity;

import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import com.llamalad7.mixinextras.sugar.Local;
import net.jackcooper.shapeShifterCurseAddon.ability.OrcafisBabySkills;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.CobwebBlock;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(CobwebBlock.class)
abstract class OrcafisCobwebMixin {
    // Vanilla slowMovement clears the entire velocity on the next move, even after the web is gone.
    @WrapWithCondition(method = "onEntityCollision", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/entity/Entity;slowMovement(Lnet/minecraft/block/BlockState;Lnet/minecraft/util/math/Vec3d;)V"))
    private boolean ssca$keepWebSlowdown(Entity entity, BlockState state, Vec3d multiplier,
                                        @Local(argsOnly = true) BlockPos pos) {
        return !(entity instanceof PlayerEntity player && state.isOf(Blocks.COBWEB)
                && OrcafisBabySkills.hitCobweb(player, pos, state));
    }
}
