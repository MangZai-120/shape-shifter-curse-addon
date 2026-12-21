package net.jackcooper.shapeShifterCurseAddon.mixin.entity;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.jackcooper.shapeShifterCurseAddon.ability.OrcafisBabyTargets;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.registry.tag.FluidTags;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(Entity.class)
abstract class OrcafisIceOpeningMixin {
    // Keep the narrow walking box. Only test the chest clearance when crossing an ice sheet.
    @ModifyExpressionValue(method = "move", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/entity/Entity;adjustMovementForCollisions(Lnet/minecraft/util/math/Vec3d;)Lnet/minecraft/util/math/Vec3d;"))
    private Vec3d ssca$fitThroughIce(Vec3d movement) {
        if (movement.y == 0 || !((Object) this instanceof PlayerEntity player)
                || player.noClip || player.hasVehicle()) return movement;
        Box body = player.getBoundingBox();
        boolean rising = movement.y > 0;
        int plane = rising ? MathHelper.ceil(body.maxY - 1e-7) : MathHelper.floor(body.minY + 1e-7);
        double limit = plane - (rising ? body.maxY : body.minY);
        if (rising ? movement.y <= limit : movement.y >= limit) return movement;
        if (!OrcafisBabyTargets.active(player)) return movement;
        World world = player.getWorld();
        BlockPos cell = player.getBlockPos().withY(rising ? plane : plane - 1);
        if (!world.getFluidState(cell).isIn(FluidTags.WATER)) return movement;
        if (world.getBlockState(cell.west()).isIn(BlockTags.ICE) && world.getBlockState(cell.east()).isIn(BlockTags.ICE)
                || world.getBlockState(cell.north()).isIn(BlockTags.ICE) && world.getBlockState(cell.south()).isIn(BlockTags.ICE)) {
            return new Vec3d(movement.x, limit, movement.z);
        }
        return movement;
    }
}
