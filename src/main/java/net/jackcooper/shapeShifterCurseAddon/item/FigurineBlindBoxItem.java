package net.jackcooper.shapeShifterCurseAddon.item;

import java.util.List;
import net.jackcooper.shapeShifterCurseAddon.block.Figurine;
import net.jackcooper.shapeShifterCurseAddon.state.PendingFigurine;
import net.minecraft.client.item.TooltipContext;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ItemUsage;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.stat.Stats;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.util.TypedActionResult;
import net.minecraft.util.UseAction;
import net.minecraft.util.Util;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;

final class FigurineBlindBoxItem extends Item {
    private static final Figurine[] FIGURINES = Figurine.values();

    FigurineBlindBoxItem(Settings settings) {
        super(settings);
    }

    @Override public TypedActionResult<ItemStack> use(World world, PlayerEntity player, Hand hand) {
        if (player instanceof ServerPlayerEntity serverPlayer && PendingFigurine.get(serverPlayer).hasReward()) {
            return TypedActionResult.fail(player.getStackInHand(hand));
        }
        return ItemUsage.consumeHeldItem(world, player, hand);
    }

    @Override public int getMaxUseTime(ItemStack stack) {
        return 32;
    }

    @Override public UseAction getUseAction(ItemStack stack) {
        return UseAction.BOW;
    }

    @Override public ItemStack finishUsing(ItemStack stack, World world, LivingEntity user) {
        if (!(user instanceof ServerPlayerEntity player) || stack.isEmpty() || !stack.isOf(this)) return stack;

        PendingFigurine pending = PendingFigurine.get(player);
        if (pending.hasReward()) return stack;
        Hand hand = player.getActiveHand();
        stack.decrement(1);
        player.incrementStat(Stats.USED.getOrCreateStat(this));
        player.getItemCooldownManager().set(this, 4);
        pending.open(player, Util.getRandom(FIGURINES, player.getRandom()), hand, stack.isEmpty());
        return stack.isEmpty() ? ItemStack.EMPTY : stack;
    }

    @Override public void appendTooltip(ItemStack stack, @Nullable World world, List<Text> tooltip, TooltipContext context) {
        tooltip.add(Text.translatable("item.ssc_addon.figurine_blind_box.tooltip", FIGURINES.length).formatted(Formatting.GRAY));
    }
}
