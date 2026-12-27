package net.jackcooper.shapeShifterCurseAddon.item;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerEntityWorldChangeEvents;
import net.onixary.shapeShifterCurseFabric.event.SSCEvent;
import de.dafuqs.additionalentityattributes.AdditionalEntityAttributes;
import io.github.apace100.apoli.component.PowerHolderComponent;
import io.github.apace100.apoli.power.PowerType;
import io.github.apace100.apoli.power.PowerTypeRegistry;
import java.util.List;
import java.util.UUID;
import net.minecraft.client.item.TooltipContext;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.attribute.EntityAttributeInstance;
import net.minecraft.entity.attribute.EntityAttributeModifier;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ArmorItem;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.tag.FluidTags;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;

public final class OrcafisScaleArmorItem extends ArmorItem {
    private static final Identifier SET_SOURCE = new Identifier("ssc_addon", "orcafis_scale_armor");
    private static final Identifier AQUA_AFFINITY = new Identifier("shape-shifter-curse", "aqua_affinity");
    private static final EntityAttributeModifier SWIM_SPEED = new EntityAttributeModifier(
            UUID.fromString("41fe918d-f4f1-4c93-84af-8e14dccbd08f"), "Orcafis scale swimming",
            0.2, EntityAttributeModifier.Operation.MULTIPLY_TOTAL);

    OrcafisScaleArmorItem(Type type) {
        super(OrcafisScaleArmorMaterial.INSTANCE, type, new Settings().fireproof());
    }

    public static double swimTargetY(PlayerEntity player, double targetY) {
        return player.getAttributeInstance(AdditionalEntityAttributes.WATER_SPEED).hasModifier(SWIM_SPEED)
                ? targetY * (1.0 + SWIM_SPEED.getValue()) : targetY;
    }

    public static void registerSetBonus() {
        ServerEntityEvents.EQUIPMENT_CHANGE.register((entity, slot, before, after) -> {
            if (entity instanceof ServerPlayerEntity player && slot.getType() == EquipmentSlot.Type.ARMOR
                    && (before.getItem() instanceof OrcafisScaleArmorItem || after.getItem() instanceof OrcafisScaleArmorItem)) {
                reconcileSet(player);
            }
        });
        // Join and successful datapack reload can restore powers without changing equipment.
        ServerLifecycleEvents.SYNC_DATA_PACK_CONTENTS.register((player, joined) -> reconcileSet(player));
        ServerPlayerEvents.AFTER_RESPAWN.register((oldPlayer, player, alive) -> reconcileSet(player));
        ServerEntityWorldChangeEvents.AFTER_PLAYER_CHANGE_WORLD.register((player, from, to) -> reconcileSet(player));
        SSCEvent.FORM_CHANGE_END.register((player, before, after) -> {
            if (player instanceof ServerPlayerEntity serverPlayer) reconcileSet(serverPlayer);
        });
    }

    private static boolean wearingSet(ServerPlayerEntity player) {
        return player.getEquippedStack(EquipmentSlot.HEAD).isOf(RegAddonItems.ORCAFIS_SCALE_HELMET)
                && player.getEquippedStack(EquipmentSlot.CHEST).isOf(RegAddonItems.ORCAFIS_SCALE_CHESTPLATE)
                && player.getEquippedStack(EquipmentSlot.LEGS).isOf(RegAddonItems.ORCAFIS_SCALE_LEGGINGS)
                && player.getEquippedStack(EquipmentSlot.FEET).isOf(RegAddonItems.ORCAFIS_SCALE_BOOTS);
    }

    private static void reconcileSet(ServerPlayerEntity player) {
        boolean equipped = wearingSet(player);
        // 与美西螈形态共用同一能力。脱甲只移除套装提供的来源。
        PowerHolderComponent powers = PowerHolderComponent.KEY.get(player);
        PowerType<?> mining = PowerTypeRegistry.get(AQUA_AFFINITY);
        if (equipped != powers.hasPower(mining, SET_SOURCE)) {
            if (equipped) powers.addPower(mining, SET_SOURCE);
            else powers.removePower(mining, SET_SOURCE);
            powers.sync();
        }

        if (!equipped) updateSwimming(player, false);
    }

    public static void tickSetBonus(ServerPlayerEntity player) {
        if (!wearingSet(player)) return;
        updateSwimming(player, player.isSwimming() && player.isSubmergedIn(FluidTags.WATER));
        refreshWaterBreathing(player);
    }

    private static void updateSwimming(ServerPlayerEntity player, boolean swimming) {
        EntityAttributeInstance speed = player.getAttributeInstance(AdditionalEntityAttributes.WATER_SPEED);
        if (swimming != speed.hasModifier(SWIM_SPEED)) {
            if (swimming) speed.addTemporaryModifier(SWIM_SPEED);
            else speed.removeModifier(SWIM_SPEED);
        }
    }

    public static void refreshWaterBreathing(ServerPlayerEntity player) {
        StatusEffectInstance breathing = player.getStatusEffect(StatusEffects.WATER_BREATHING);
        if (breathing == null || (breathing.getAmplifier() == 0 && breathing.isDurationBelow(2))) {
            player.addStatusEffect(new StatusEffectInstance(StatusEffects.WATER_BREATHING, 20, 0, true, false, true));
        }
    }

    @Override
    public void appendTooltip(ItemStack stack, @Nullable World world, List<Text> tooltip, TooltipContext context) {
        super.appendTooltip(stack, world, tooltip, context);
        tooltip.add(Text.translatable("tooltip.ssc_addon.orcafis_scale_set").formatted(Formatting.AQUA));
        tooltip.add(Text.translatable("tooltip.ssc_addon.orcafis_scale_mining").formatted(Formatting.AQUA));
    }
}
