package net.jackcooper.shapeShifterCurseAddon.mixin.player;

import net.jackcooper.shapeShifterCurseAddon.ability.bough.BrainFruitLife;
import net.minecraft.registry.RegistryKey;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ServerPlayerEntity.class)
abstract class BrainFruitSpawnMixin {
    @Inject(method = "setSpawnPoint", at = @At("HEAD"), cancellable = true)
    private void ssca$fruitOwnsSpawn(RegistryKey<World> world, BlockPos pos, float angle, boolean forced, boolean message, CallbackInfo ci) {
        if (BrainFruitLife.isBough((ServerPlayerEntity)(Object)this)) ci.cancel();
    }
    @Inject(method = "getSpawnPointPosition", at = @At("HEAD"), cancellable = true)
    private void ssca$fruitPosition(CallbackInfoReturnable<BlockPos> cir) {
        ServerPlayerEntity player = (ServerPlayerEntity)(Object)this;
        if (BrainFruitLife.isBough(player)) cir.setReturnValue(BrainFruitLife.spawnPos(player));
    }
    @Inject(method = "getSpawnPointDimension", at = @At("HEAD"), cancellable = true)
    private void ssca$fruitWorld(CallbackInfoReturnable<RegistryKey<World>> cir) {
        ServerPlayerEntity player = (ServerPlayerEntity)(Object)this;
        if (BrainFruitLife.isBough(player)) cir.setReturnValue(BrainFruitLife.spawnDimension(player));
    }
    @Inject(method = "isSpawnForced", at = @At("HEAD"), cancellable = true)
    private void ssca$withoutBed(CallbackInfoReturnable<Boolean> cir) {
        ServerPlayerEntity player = (ServerPlayerEntity)(Object)this;
        if (BrainFruitLife.isBough(player)) cir.setReturnValue(BrainFruitLife.spawnPos(player) != null);
    }
}
