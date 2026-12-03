package net.jackcooper.shapeShifterCurseAddon.item;

import net.jackcooper.shapeShifterCurseAddon.familiar.FamiliarSoul;
import net.jackcooper.shapeShifterCurseAddon.familiar.FamiliarSouls;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Hand;
import net.minecraft.util.TypedActionResult;
import net.minecraft.util.math.GlobalPos;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;

public final class SoulCompassItem extends Item {
    public SoulCompassItem(Settings settings) { super(settings); }

    @Nullable public static GlobalPos target(ItemStack stack, Entity holder) {
        NbtCompound target = stack.getSubNbt("SoulTarget");
        return target != null && holder.getUuid().equals(FamiliarSoul.owner(stack)) ? FamiliarSoul.position(target) : null;
    }

    @Override public TypedActionResult<ItemStack> use(World world, PlayerEntity user, Hand hand) {
        ItemStack stack = user.getStackInHand(hand);
        if (!user.getUuid().equals(FamiliarSoul.owner(stack))) return TypedActionResult.fail(stack);
        if (user instanceof ServerPlayerEntity player && !FamiliarSouls.get(player.getServerWorld()).activate(player, stack))
            return TypedActionResult.fail(stack);
        return TypedActionResult.success(stack, world.isClient);
    }

    @Override public void inventoryTick(ItemStack stack, World world, Entity entity, int slot, boolean selected) {
        if (entity instanceof ServerPlayerEntity player && player.age % 5 == 0) {
            FamiliarSouls.get(player.getServerWorld()).updateCompass(stack, player);
        }
    }
}
