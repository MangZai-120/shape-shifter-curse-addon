package net.jackcooper.shapeShifterCurseAddon.item;

import java.util.List;
import net.jackcooper.shapeShifterCurseAddon.block.RegAddonBlocks;
import net.minecraft.client.item.TooltipContext;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.item.ItemStack;
import net.minecraft.item.PlaceableOnWaterItem;
import net.minecraft.registry.tag.FluidTags;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.util.TypedActionResult;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;

final class OrcafisBaitItem extends PlaceableOnWaterItem {
    OrcafisBaitItem(Settings settings) {
        super(RegAddonBlocks.ORCAFIS_BAIT, settings);
    }

    @Override public TypedActionResult<ItemStack> use(World world, PlayerEntity player, Hand hand) {
        if (!player.isSubmergedInWater()) return super.use(world, player, hand);
        BlockPos pos = BlockPos.ofFloored(player.getEyePos());
        while (world.getFluidState(pos).isIn(FluidTags.WATER)) {
            if (!world.getBlockState(pos).getCollisionShape(world, pos).isEmpty())
                return TypedActionResult.fail(player.getStackInHand(hand));
            pos = pos.up();
        }
        if (!world.getBlockState(pos).isAir() || !world.canPlayerModifyAt(player, pos))
            return TypedActionResult.fail(player.getStackInHand(hand));
        BlockHitResult hit = new BlockHitResult(Vec3d.ofBottomCenter(pos), Direction.UP, pos, false);
        var context = new ItemPlacementContext(player, hand, player.getStackInHand(hand), hit);
        return new TypedActionResult<>(place(context), player.getStackInHand(hand));
    }

    @Override public void appendTooltip(ItemStack stack, @Nullable World world, List<Text> tooltip, TooltipContext context) {
        tooltip.add(Text.translatable(getTranslationKey() + ".tooltip").formatted(Formatting.GRAY));
        tooltip.add(Text.translatable(getTranslationKey() + ".warning").formatted(Formatting.RED));
    }
}
