package net.jackcooper.shapeShifterCurseAddon.mixin.player;

import net.jackcooper.shapeShifterCurseAddon.forms.OrcafisBabyForm;
import net.jackcooper.shapeShifterCurseAddon.item.OrcafisScaleArmorItem;
import net.minecraft.entity.player.PlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(PlayerEntity.class)
abstract class OrcafisSwimmingMixin {
    // 此时原版已按俯仰角选好转向系数。只调高目标垂直速度，保留原有惯性和水面检查。
    @ModifyVariable(method = "travel", ordinal = 3, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/entity/player/PlayerEntity;getVelocity()Lnet/minecraft/util/math/Vec3d;", ordinal = 0))
    private double ssca$scaleSwimTargetY(double targetY) {
        PlayerEntity player = (PlayerEntity) (Object) this;
        // During sprint swimming, looking around must not undo the depth set by the fins.
        if (player.isTouchingWater() && !player.getAbilities().flying && OrcafisBabyForm.is(player)) {
            return player.getVelocity().y;
        }
        return OrcafisScaleArmorItem.swimTargetY(player, targetY);
    }
}
