package net.jackcooper.shapeShifterCurseAddon.mixin.entity;

import net.jackcooper.shapeShifterCurseAddon.event.AxolotlShifterSpawnHandler;
import net.minecraft.entity.EntityData;
import net.minecraft.entity.SpawnReason;
import net.minecraft.entity.passive.AxolotlEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.world.LocalDifficulty;
import net.minecraft.world.ServerWorldAccess;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(AxolotlEntity.class)
abstract class AxolotlNaturalSpawnMixin {
    @Inject(method = "initialize", at = @At("RETURN"))
    private void ssca$markNaturalSpawn(ServerWorldAccess world, LocalDifficulty difficulty, SpawnReason reason,
                                       EntityData data, NbtCompound nbt, CallbackInfoReturnable<EntityData> result) {
        if (reason == SpawnReason.NATURAL || reason == SpawnReason.CHUNK_GENERATION) {
            AxolotlShifterSpawnHandler.markNaturalSpawn((AxolotlEntity) (Object) this);
        }
    }
}
