package net.jackcooper.shapeShifterCurseAddon.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import java.util.function.Consumer;
import java.util.function.Predicate;
import net.jackcooper.shapeShifterCurseAddon.spell.banishment.Banishment;
import net.jackcooper.shapeShifterCurseAddon.spell.banishment.BanishmentInteractions;
import net.jackcooper.shapeShifterCurseAddon.spell.pocket.PocketSpaceManager;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.entity.Entity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.WorldAccess;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(World.class)
public abstract class WorldBoundaryMixin {
    @WrapOperation(method = "tickEntity", at = @At(value = "INVOKE", target = "Ljava/util/function/Consumer;accept(Ljava/lang/Object;)V"))
    private void ssca$withTickingEntity(Consumer<?> tick, Object entity, Operation<Void> original) {
        if (!(entity instanceof Entity actor) || ((WorldAccess) this).isClient() || !Banishment.activeOnServer()) {
            original.call(tick, entity);
            return;
        }
        BanishmentInteractions.withActor(actor, () -> original.call(tick, entity));
    }

    @ModifyVariable(method = "getOtherEntities", at = @At("HEAD"), argsOnly = true)
    private Predicate<? super Entity> ssca$phaseContacts(Predicate<? super Entity> predicate,
                                                          @Local(argsOnly = true) Entity except) {
        return BanishmentInteractions.targets((World) (Object) this, except, predicate);
    }

    @ModifyVariable(method = "getEntitiesByType", at = @At("HEAD"), argsOnly = true)
    private <T extends Entity> Predicate<? super T> ssca$phaseAreaTargets(Predicate<? super T> predicate) {
        return BanishmentInteractions.targets((World) (Object) this, null, predicate);
    }

    @Inject(method = "setBlockState(Lnet/minecraft/util/math/BlockPos;Lnet/minecraft/block/BlockState;II)Z",
            at = @At("HEAD"), cancellable = true)
    private void ssca$protectTerrain(BlockPos pos, BlockState state, int flags, int depth, CallbackInfoReturnable<Boolean> result) {
        WorldAccess world = (WorldAccess) this;
        if (world.isClient()) return;
        if (Banishment.activeOnServer() && Banishment.phase(BanishmentInteractions.actor()) != null) {
            BlockState before = world.getBlockState(pos);
            if (!before.isOf(state.getBlock()) || before.getFluidState() != state.getFluidState()) {
                result.setReturnValue(false);
                return;
            }
        }
        if (world instanceof ServerWorld server && !PocketSpaceManager.canChangeBlock(server, pos)) {
            BlockState current = world.getBlockState(pos);
            server.updateListeners(pos, current, current, Block.NOTIFY_ALL);
            result.setReturnValue(false);
        }
    }

    @Inject(method = "breakBlock(Lnet/minecraft/util/math/BlockPos;ZLnet/minecraft/entity/Entity;I)Z",
            at = @At("HEAD"), cancellable = true)
    private void ssca$preventDuelistDrops(BlockPos pos, boolean drop, Entity breaker, int depth, CallbackInfoReturnable<Boolean> result) {
        WorldAccess world = (WorldAccess) this;
        if (!world.isClient() && Banishment.activeOnServer()
                && Banishment.phase(breaker != null ? breaker : BanishmentInteractions.actor()) != null) result.setReturnValue(false);
    }
}
