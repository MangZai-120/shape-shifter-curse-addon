package net.jackcooper.shapeShifterCurseAddon.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.jackcooper.shapeShifterCurseAddon.compat.ConnectorCompat;
import net.jackcooper.shapeShifterCurseAddon.spell.DomainManager;
import net.jackcooper.shapeShifterCurseAddon.spell.banishment.Banishment;
import net.minecraft.entity.Entity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.TeleportTarget;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Group;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import java.util.Set;
import net.minecraft.network.packet.s2c.play.PositionFlag;

@Mixin(ServerPlayerEntity.class)
public abstract class DomainPlayerBoundaryMixin {
	@Shadow protected abstract TeleportTarget getTeleportTarget(ServerWorld destination);

	@Inject(method = "teleport(Lnet/minecraft/server/world/ServerWorld;DDDFF)V", at = @At("HEAD"), cancellable = true)
	private void ssca$domainTeleport(ServerWorld world, double x, double y, double z, float yaw, float pitch, CallbackInfo ci) {
		if (DomainManager.blocksTeleport((Entity) (Object) this, world, new Vec3d(x, y, z))) ci.cancel();
	}

	@Inject(method = "teleport(Lnet/minecraft/server/world/ServerWorld;DDDLjava/util/Set;FF)Z", at = @At("HEAD"), cancellable = true)
	private void ssca$domainTeleportFlags(ServerWorld world, double x, double y, double z,
	                                      Set<PositionFlag> flags,
	                                      float yaw, float pitch, CallbackInfoReturnable<Boolean> cir) {
		if (DomainManager.blocksTeleport((Entity) (Object) this, world, new Vec3d(x, y, z))) cir.setReturnValue(false);
	}

	// Connector adds ITeleporter to @Inject handlers using the local variable table.
	// Wrap the vanilla entry and handle Forge's two-argument entry directly.
	@Group(name = "sscaPlayerDimension", min = 1)
	@WrapMethod(method = "moveToWorld", require = 0)
	private Entity ssca$vanillaPlayerDimension(ServerWorld world, Operation<Entity> original) {
		if (!ConnectorCompat.isConnector() && ssca$blockPlayerDimension(world)) return null;
		return original.call(world);
	}

	@Group(name = "sscaPlayerDimension", min = 1)
	@Inject(method = "changeDimension", remap = false, at = @At("HEAD"), cancellable = true, require = 0)
	private void ssca$forgePlayerDimension(ServerWorld world, @Coerce Object teleporter, CallbackInfoReturnable<Entity> cir) {
		if (ssca$blockPlayerDimension(world)) cir.setReturnValue(null);
	}

	@Unique
	private boolean ssca$blockPlayerDimension(ServerWorld world) {
		Entity entity = (Entity) (Object) this;
		if (Banishment.blocksTeleport(entity, world, entity.getPos()) || DomainManager.enclosedTrapping(entity.getWorld(), entity.getPos())) return true;
		if (!DomainManager.hasActive(world)) return false;
		TeleportTarget target = getTeleportTarget(world);
		return target != null && DomainManager.blocksTeleport(entity, world, target.position);
	}
}
