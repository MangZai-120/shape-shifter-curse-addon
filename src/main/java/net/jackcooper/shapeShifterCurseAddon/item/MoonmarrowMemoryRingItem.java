package net.jackcooper.shapeShifterCurseAddon.item;

import net.jackcooper.shapeShifterCurseAddon.skill.FormSkillLoadout;
import net.jackcooper.shapeShifterCurseAddon.skill.FormSkills;
import net.jackcooper.shapeShifterCurseAddon.util.FormUtils;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Hand;
import net.minecraft.util.TypedActionResult;
import net.minecraft.world.World;

final class MoonmarrowMemoryRingItem extends Item {
    MoonmarrowMemoryRingItem(Settings settings) { super(settings); }

    @Override public TypedActionResult<ItemStack> use(World world, PlayerEntity user, Hand hand) {
        if (user instanceof ServerPlayerEntity player) {
            if (FormSkillLoadout.hasMemories(FormUtils.getCurrentFormId(player))) FormSkills.open(player, hand);
            else player.sendMessage(Text.translatable("gui.ssc_addon.form_skills.no_memories"), true);
        }
        return TypedActionResult.success(user.getStackInHand(hand), world.isClient);
    }
}
