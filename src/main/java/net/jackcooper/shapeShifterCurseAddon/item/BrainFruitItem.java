package net.jackcooper.shapeShifterCurseAddon.item;

import net.jackcooper.shapeShifterCurseAddon.ability.bough.BrainFruitLife;
import net.minecraft.item.Item;
import net.minecraft.entity.ItemEntity;
import net.minecraft.item.ItemUsageContext;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.ActionResult;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;

public final class BrainFruitItem extends Item {
    public BrainFruitItem(Settings settings) { super(settings); }

    @Override public void onItemEntityDestroyed(ItemEntity entity) { BrainFruitLife.lostItem(entity); }

    @Override public ActionResult useOnBlock(ItemUsageContext context) {
        if (context.getSide() != Direction.UP) return ActionResult.PASS;
        if (!(context.getPlayer() instanceof ServerPlayerEntity owner)) return ActionResult.SUCCESS;
        Vec3d at = new Vec3d(context.getBlockPos().getX() + 0.5, context.getHitPos().y, context.getBlockPos().getZ() + 0.5);
        return BrainFruitLife.replant(owner, context.getStack(), at) ? ActionResult.CONSUME : ActionResult.FAIL;
    }
}
