package net.jackcooper.shapeShifterCurseAddon.item;

import net.jackcooper.shapeShifterCurseAddon.skill.FormSkillLoadout;
import net.jackcooper.shapeShifterCurseAddon.skill.FormSkills;
import net.jackcooper.shapeShifterCurseAddon.util.FormUtils;
import java.util.List;
import net.minecraft.client.item.TooltipContext;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.Formatting;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Hand;
import net.minecraft.util.TypedActionResult;
import net.minecraft.world.World;

final class FormMemoryItem extends Item {
    FormMemoryItem(Settings settings) { super(settings); }

    @Override
    public void appendTooltip(ItemStack stack, World world, List<Text> tooltip, TooltipContext context) {
        tooltip.add(Text.translatable(getTranslationKey() + ".tooltip").formatted(Formatting.GRAY));
    }

    @Override public TypedActionResult<ItemStack> use(World world, PlayerEntity user, Hand hand) {
        if (user instanceof ServerPlayerEntity player) {
            var form = FormUtils.getCurrentFormId(player);
            if (!FormSkillLoadout.hasMemories(form)) {
                player.sendMessage(Text.translatable("gui.ssc_addon.form_skills.no_memories"), true);
            } else if (this != FormSkillLoadout.learningItem(form)) {
                player.sendMessage(Text.translatable("gui.ssc_addon.form_skills.need_item",
                        FormSkillLoadout.learningItem(form).getName()), true);
            } else {
                FormSkills.open(player, hand);
            }
        }
        return TypedActionResult.success(user.getStackInHand(hand), world.isClient);
    }
}
