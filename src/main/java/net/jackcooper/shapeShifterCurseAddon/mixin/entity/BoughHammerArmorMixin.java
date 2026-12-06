package net.jackcooper.shapeShifterCurseAddon.mixin.entity;

import com.llamalad7.mixinextras.sugar.Local;
import net.jackcooper.shapeShifterCurseAddon.ability.BoughStance;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.damage.DamageTypes;
import net.minecraft.entity.player.PlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(LivingEntity.class)
abstract class BoughHammerArmorMixin {
    @ModifyArg(method = "applyArmorToDamage", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/entity/DamageUtil;getDamageLeft(FFF)F"), index = 1)
    private float ssca$hammerSlashArmor(float armor, @Local(argsOnly = true) DamageSource source) {
        return source.isOf(DamageTypes.PLAYER_ATTACK) && source.getSource() instanceof PlayerEntity player
                && BoughStance.piercingHammerContact(player) ? armor * .5f : armor;
    }
}
