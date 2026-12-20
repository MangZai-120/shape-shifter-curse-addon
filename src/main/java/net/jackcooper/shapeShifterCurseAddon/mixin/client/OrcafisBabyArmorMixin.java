package net.jackcooper.shapeShifterCurseAddon.mixin.client;

import com.llamalad7.mixinextras.sugar.Local;
import net.jackcooper.shapeShifterCurseAddon.client.model.OrcafisBabyArmorModel;
import net.jackcooper.shapeShifterCurseAddon.forms.OrcafisBabyForm;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.entity.feature.ArmorFeatureRenderer;
import net.minecraft.client.render.entity.model.BipedEntityModel;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ArmorItem;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(ArmorFeatureRenderer.class)
abstract class OrcafisBabyArmorMixin {
    @Unique private OrcafisBabyArmorModel ssca$orcaArmor;

    @ModifyVariable(method = "renderArmor", at = @At("HEAD"), argsOnly = true)
    private BipedEntityModel<?> ssca$fitOrcafisArmor(BipedEntityModel<?> original,
                                                      @Local(argsOnly = true) LivingEntity entity,
                                                      @Local(argsOnly = true) EquipmentSlot slot) {
        if (!(entity instanceof PlayerEntity player) || !(player.getEquippedStack(slot).getItem() instanceof ArmorItem)
                || !OrcafisBabyForm.is(player)) return original;
        if (ssca$orcaArmor == null) ssca$orcaArmor = new OrcafisBabyArmorModel();
        ssca$orcaArmor.fit(player, slot, MinecraftClient.getInstance().getTickDelta());
        return ssca$orcaArmor;
    }
}
