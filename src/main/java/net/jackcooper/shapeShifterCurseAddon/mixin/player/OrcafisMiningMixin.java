package net.jackcooper.shapeShifterCurseAddon.mixin.player;

import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.jackcooper.shapeShifterCurseAddon.ability.OrcafisMining;
import net.minecraft.block.BlockState;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.network.ServerPlayerInteractionManager;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(ServerPlayerInteractionManager.class)
abstract class OrcafisMiningMixin {
    @Shadow @Final protected ServerPlayerEntity player;
    @Unique private OrcafisMining ssca$swing;

    // Fabric AFTER precedes wear and also fires for unrelated programmatic breaks.
    @WrapOperation(method = {"finishMining", "update"}, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/server/network/ServerPlayerInteractionManager;tryBreakBlock(Lnet/minecraft/util/math/BlockPos;)Z"))
    private boolean ssca$finishMining(ServerPlayerInteractionManager manager, BlockPos pos, Operation<Boolean> original) {
        OrcafisMining hit = OrcafisMining.take(player, pos);
        if (hit == null) return original.call(manager, pos);
        ssca$swing = hit;
        try {
            boolean broken = original.call(manager, pos);
            if (broken) hit.mineArea(player);
            return broken;
        } finally {
            ssca$swing = null;
        }
    }

    @WrapWithCondition(method = "tryBreakBlock", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/item/ItemStack;postMine(Lnet/minecraft/world/World;Lnet/minecraft/block/BlockState;Lnet/minecraft/util/math/BlockPos;Lnet/minecraft/entity/player/PlayerEntity;)V"))
    private boolean ssca$pickaxeWear(ItemStack stack, World world, BlockState state, BlockPos pos, PlayerEntity miner,
                                    @Local(ordinal = 0) boolean removed) {
        return ssca$swing == null || ssca$swing.postMine(player, stack, state, pos, removed);
    }
}
