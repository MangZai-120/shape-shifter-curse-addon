package net.jackcooper.shapeShifterCurseAddon.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.jackcooper.shapeShifterCurseAddon.compat.ConnectorCompat;
import net.jackcooper.shapeShifterCurseAddon.spell.DomainManager;
import net.jackcooper.shapeShifterCurseAddon.spell.banishment.Banishment;
import net.minecraft.entity.Entity;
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
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import java.util.Set;
import net.minecraft.entity.projectile.ProjectileEntity;
import net.minecraft.network.packet.s2c.play.PositionFlag;

@Mixin(Entity.class)
public abstract class DomainEntityBoundaryMixin {
	@Shadow protected abstract TeleportTarget getTeleportTarget(ServerWorld destination);

	@ModifyVariable(method = "move", at = @At("HEAD"), argsOnly = true)
	private Vec3d ssca$domainMovement(Vec3d movement) {
		return DomainManager.limitMovement((Entity) (Object) this, movement);
	}

	@ModifyExpressionValue(method = "move", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/entity/Entity;adjustMovementForCollisions(Lnet/minecraft/util/math/Vec3d;)Lnet/minecraft/util/math/Vec3d;"))
	private Vec3d ssca$domainFinalMovement(Vec3d movement) {
		return DomainManager.finishMovement((Entity) (Object) this, movement);
	}

	@Inject(method = "setPosition(DDD)V", at = @At("HEAD"), cancellable = true)
	private void ssca$domainPosition(double x, double y, double z, CallbackInfo ci) {
		Entity entity = (Entity) (Object) this;
		if (entity.getWorld() instanceof ServerWorld world && (DomainManager.hasFields(world) || Banishment.arena(entity) != null) && world.getEntityById(entity.getId()) == entity
				&& DomainManager.blocksTeleport(entity, world, new Vec3d(x, y, z))) {
			if (entity instanceof ProjectileEntity) entity.discard();
			ci.cancel();
		}
	}

	@Inject(method = "teleport(Lnet/minecraft/server/world/ServerWorld;DDDLjava/util/Set;FF)Z", at = @At("HEAD"), cancellable = true)
	private void ssca$domainTeleport(ServerWorld world, double x, double y, double z,
	                                 Set<PositionFlag> flags,
	                                 float yaw, float pitch, CallbackInfoReturnable<Boolean> cir) {
		if (DomainManager.blocksTeleport((Entity) (Object) this, world, new Vec3d(x, y, z))) cir.setReturnValue(false);
	}

	// Connector adds ITeleporter to @Inject handlers using the local variable table.
	// Wrap the vanilla entry and handle Forge's two-argument entry directly.
	@Group(name = "sscaEntityDimension", min = 1)
	@WrapMethod(method = "moveToWorld", require = 0)
	private Entity ssca$vanillaEntityDimension(ServerWorld world, Operation<Entity> original) {
		if (!ConnectorCompat.isConnector() && ssca$blockEntityDimension(world)) return null;
		return original.call(world);
	}

	@Group(name = "sscaEntityDimension", min = 1)
	@Inject(method = "changeDimension", remap = false, at = @At("HEAD"), cancellable = true, require = 0)
	private void ssca$forgeEntityDimension(ServerWorld world, @Coerce Object teleporter, CallbackInfoReturnable<Entity> cir) {
		if (ssca$blockEntityDimension(world)) cir.setReturnValue(null);
	}

	@Unique
	private boolean ssca$blockEntityDimension(ServerWorld world) {
		Entity entity = (Entity) (Object) this;
		if (DomainManager.enclosedTrapping(entity.getWorld(), entity.getPos())) return true;
		if (!DomainManager.hasActive(world)) return false;
		TeleportTarget target = getTeleportTarget(world);
		return target != null && DomainManager.blocksTeleport(entity, world, target.position);
	}
}
