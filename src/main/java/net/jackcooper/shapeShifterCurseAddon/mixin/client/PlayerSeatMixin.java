package net.jackcooper.shapeShifterCurseAddon.mixin.client;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.jackcooper.shapeShifterCurseAddon.client.DeerSeat;
import net.jackcooper.shapeShifterCurseAddon.client.OrcafisBabyAnimation;
import net.jackcooper.shapeShifterCurseAddon.client.OrcafisBabyEffects;
import net.jackcooper.shapeShifterCurseAddon.forms.OrcafisBabyForm;
import net.jackcooper.shapeShifterCurseAddon.util.FormUtils;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.entity.EntityRenderDispatcher;
import net.minecraft.entity.Entity;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.Vec3d;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(EntityRenderDispatcher.class)
abstract class PlayerSeatMixin {
    // SSC resets the renderer's position offset for feral forms. Apply the seat after that reset.
    @ModifyExpressionValue(method = "render", at = @At(value = "INVOKE", target =
            "Lnet/minecraft/client/render/entity/EntityRenderer;getPositionOffset(Lnet/minecraft/entity/Entity;F)Lnet/minecraft/util/math/Vec3d;"))
    private Vec3d ssca$backSeat(Vec3d offset, Entity entity, double x, double y, double z, float yaw, float delta) {
        if (entity instanceof MobEntity prey) return OrcafisBabyEffects.mouthOffset(prey, delta, offset);
        if (!(entity instanceof PlayerEntity rider) || !(rider.getVehicle() instanceof AbstractClientPlayerEntity mount)) {
            return offset;
        }
        if (OrcafisBabyForm.is(mount)) {
            return offset.add(OrcafisBabyAnimation.riderOffset(rider, mount, delta));
        }
        if (FormUtils.isAdultDeer(FormUtils.getCurrentFormId(mount))) {
            return offset.add(DeerSeat.riderOffset(rider, mount, delta));
        }
        return offset;
    }
}
