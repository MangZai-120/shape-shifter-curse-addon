package net.jackcooper.shapeShifterCurseAddon.mixin.client;

import com.mojang.authlib.GameProfile;
import net.jackcooper.shapeShifterCurseAddon.ability.OrcafisBabySkills;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.network.OtherClientPlayerEntity;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.util.math.MathHelper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The passenger camera and seat both follow the remote player's vanilla interpolation. */
@Mixin(OtherClientPlayerEntity.class)
abstract class OrcafisRideMixin extends AbstractClientPlayerEntity {
    protected OrcafisRideMixin(ClientWorld world, GameProfile profile) {
        super(world, profile);
    }

    @Inject(method = "tickMovement", at = @At("HEAD"))
    private void ssca$smoothRiddenRush(CallbackInfo ci) {
        if (bodyTrackingIncrements <= 0 || !hasPassengers()
                || getFirstPassenger() != MinecraftClient.getInstance().player || !OrcafisBabySkills.rushing(this)) return;
        double distance = squaredDistanceTo(serverX, serverY, serverZ);
        if (distance < .0025 || distance > 64) return;
        // Ease out the final step when the next position is late. Spread a burst
        // over a few more ticks, never predicting beyond the last server position.
        double step = isTouchingWater() ? .9 : .6;
        int ticks = MathHelper.clamp(MathHelper.ceil(Math.sqrt(distance) / step), 2, 8);
        bodyTrackingIncrements = Math.max(bodyTrackingIncrements, ticks);
    }
}
