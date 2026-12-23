package net.jackcooper.shapeShifterCurseAddon.mixin.client;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.jackcooper.shapeShifterCurseAddon.client.OrcafisBabyAnimation;
import net.jackcooper.shapeShifterCurseAddon.forms.OrcafisBabyForm;
import net.minecraft.client.render.entity.EntityRenderDispatcher;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.Vec3d;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(EntityRenderDispatcher.class)
abstract class OrcafisSeatMixin {
    // SSC resets the renderer's position offset for feral forms. Apply the seat after that reset.
    @ModifyExpressionValue(method = "render", at = @At(value = "INVOKE", target =
            "Lnet/minecraft/client/render/entity/EntityRenderer;getPositionOffset(Lnet/minecraft/entity/Entity;F)Lnet/minecraft/util/math/Vec3d;"))
    private Vec3d ssca$backSeat(Vec3d offset, Entity entity, double x, double y, double z, float yaw, float delta) {
        if (entity instanceof PlayerEntity rider && rider.getVehicle() instanceof PlayerEntity mount
                && OrcafisBabyForm.is(mount)) {
            return offset.add(OrcafisBabyAnimation.riderOffset(rider, mount, delta));
        }
        return offset;
    }
}
