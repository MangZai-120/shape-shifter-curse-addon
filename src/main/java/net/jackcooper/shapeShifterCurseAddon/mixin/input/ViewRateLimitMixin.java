package net.jackcooper.shapeShifterCurseAddon.mixin.input;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.Vec2f;
import net.minecraft.util.math.Vec3d;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.jackcooper.shapeShifterCurseAddon.ability.FluorescentLaserAim;
import java.lang.ref.WeakReference;
import net.jackcooper.shapeShifterCurseAddon.entity.LaserBeamEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import net.jackcooper.shapeShifterCurseAddon.anomaly.FrozenControl;

/** 只有荧光幼灵的普通激光限制镜头范围。凝棘只转动法阵，不接管鼠标。 */
@Mixin(Entity.class)
public abstract class ViewRateLimitMixin {

	@Unique private static final double SSCA_MOUSE_DEGREES = 0.15f;
	@Unique private static WeakReference<ClientPlayerEntity> ssca$checkedPlayer = new WeakReference<>(null);
	@Unique private static int ssca$checkedAge = -1;
	@Unique private static int ssca$beamId = -1;

	@WrapMethod(method = "changeLookDirection")
	private void ssca$smoothView(double cursorDeltaX, double cursorDeltaY, Operation<Void> original) {
		MinecraftClient mc = MinecraftClient.getInstance();
		if (mc == null || (Object)this != mc.player) {
			original.call(cursorDeltaX, cursorDeltaY);
			return;
		}
		ClientPlayerEntity player = mc.player;
		if (FrozenControl.blocked(player)) return;
		LaserBeamEntity laser = ssca$activeBeam(player);
		if (laser != null) {
			Vec3d aim = laser.getBeamAim(mc.getTickDelta());
			if (aim.lengthSquared() > 0) {
				Vec2f look = FluorescentLaserAim.limitLook(aim, player.getYaw(), player.getPitch(),
						cursorDeltaX * SSCA_MOUSE_DEGREES, cursorDeltaY * SSCA_MOUSE_DEGREES);
				cursorDeltaX = (look.y - (double)player.getYaw()) / SSCA_MOUSE_DEGREES;
				cursorDeltaY = (look.x - (double)player.getPitch()) / SSCA_MOUSE_DEGREES;
			}
		}
		original.call(cursorDeltaX, cursorDeltaY);
	}

	/** Mouse input may arrive hundreds of times per tick. Cache the owner's normal beam. */
	@Unique
	private static LaserBeamEntity ssca$activeBeam(ClientPlayerEntity player) {
		if (ssca$checkedPlayer.get() == player) {
			if (ssca$beamId >= 0 && player.getWorld().getEntityById(ssca$beamId) instanceof LaserBeamEntity beam
					&& !beam.isRemoved() && !beam.isEnhanced() && beam.getTrackedOwnerId() == player.getId()) return beam;
			if (ssca$checkedAge == player.age) return null;
		} else {
			ssca$checkedPlayer = new WeakReference<>(player);
		}
		ssca$checkedAge = player.age;
		LaserBeamEntity beam = LaserBeamEntity.getActiveForClient(player);
		ssca$beamId = beam == null ? -1 : beam.getId();
		return beam;
	}
}
