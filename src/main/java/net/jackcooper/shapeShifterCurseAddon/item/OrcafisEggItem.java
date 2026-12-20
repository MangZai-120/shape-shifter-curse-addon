package net.jackcooper.shapeShifterCurseAddon.item;

import java.util.List;
import net.jackcooper.shapeShifterCurseAddon.evolution.EvolutionManager;
import net.jackcooper.shapeShifterCurseAddon.evolution.RegEvolutionComponent;
import net.jackcooper.shapeShifterCurseAddon.forms.OrcafisBabyForm;
import net.jackcooper.shapeShifterCurseAddon.util.AbilityUseGuard;
import net.minecraft.client.item.TooltipContext;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.util.TypedActionResult;
import net.minecraft.util.UseAction;
import net.minecraft.world.World;
import net.onixary.shapeShifterCurseFabric.player_form.RegPlayerForms;
import org.jetbrains.annotations.Nullable;

/** The egg calls the ordinary start/transfer transaction, so cancellation can return the actual payment. */
public final class OrcafisEggItem extends Item {
    public OrcafisEggItem(Settings settings) { super(settings); }

    @Override public UseAction getUseAction(ItemStack stack) { return UseAction.BOW; }
    @Override public int getMaxUseTime(ItemStack stack) { return 60; }

    private static boolean allowed(PlayerEntity p) {
        return p.isTouchingWater() && !p.hasVehicle() && !p.hasPassengers() && !p.isSpectator()
                && !AbilityUseGuard.cannotStart(p) && !OrcafisBabyForm.is(p)
                && !RegEvolutionComponent.EVOLUTION.get(p).isJobChanging()
                && (RegPlayerForms.ORIGINAL_BEFORE_ENABLE.isPlayerForm(p) || RegEvolutionComponent.EVOLUTION.get(p).isOnSscaRoute());
    }

    @Override public TypedActionResult<ItemStack> use(World world, PlayerEntity player, Hand hand) {
        ItemStack stack = player.getStackInHand(hand);
        if (!allowed(player)) {
            if (!world.isClient) player.sendMessage(Text.translatable("message.ssc_addon.orca.egg_water"), true);
            return TypedActionResult.fail(stack);
        }
        player.setCurrentHand(hand);
        return TypedActionResult.consume(stack);
    }

    @Override public void usageTick(World world, LivingEntity user, ItemStack stack, int left) {
        if (!(world instanceof ServerWorld server) || !(user instanceof ServerPlayerEntity p)) return;
        if (!allowed(p)) { p.stopUsingItem(); return; }
        if (left % 4 == 0) server.spawnParticles(ParticleTypes.BUBBLE_COLUMN_UP,
                p.getX(), p.getY() + .25, p.getZ(), 5, .32, .18, .32, .02);
        if (left % 20 == 0) server.playSound(null,p.getBlockPos(),SoundEvents.ENTITY_TURTLE_EGG_CRACK,
                p.getSoundCategory(), .8f, 1.5f - left / 100f);
    }

    @Override public ItemStack finishUsing(ItemStack stack, World world, LivingEntity user) {
        if (user instanceof ServerPlayerEntity p && stack.isOf(this) && allowed(p)) {
            if (RegPlayerForms.ORIGINAL_BEFORE_ENABLE.isPlayerForm(p)) {
                if (EvolutionManager.get(p).isOnSscaRoute()) return stack;
                EvolutionManager.startSscaRoute(p, OrcafisBabyForm.ID.toString());
                if (!"orcafis_baby".equals(EvolutionManager.get(p).getRoute())) return stack;
                if (!p.isCreative()) stack.decrement(1);
            } else {
                EvolutionManager.hatchOrcafis(p, stack);
                if (!EvolutionManager.get(p).isJobChanging() && !OrcafisBabyForm.is(p)) return stack;
            }
            world.playSound(null, p.getBlockPos(), SoundEvents.ENTITY_TURTLE_EGG_HATCH, p.getSoundCategory(), 1, .85f);
        }
        return stack;
    }

    @Override public void appendTooltip(ItemStack stack, @Nullable World world, List<Text> lines, TooltipContext ctx) {
        lines.add(Text.translatable("tooltip.ssc_addon.orcafis_egg", EvolutionManager.JOB_CHANGE_COST).formatted(Formatting.AQUA));
    }
}
