package net.jackcooper.shapeShifterCurseAddon.mixin.entity;

import net.jackcooper.shapeShifterCurseAddon.ability.NightmareSpookManager;
import net.jackcooper.shapeShifterCurseAddon.network.NetworkCompatibility;
import net.minecraft.entity.Entity;
import net.minecraft.server.network.ServerPlayerEntity;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(targets = "net.minecraft.server.world.ThreadedAnvilChunkStorage$EntityTracker")
public abstract class EntityTrackingRevisionMixin {
    @Shadow @Final
    Entity entity;

    // 旧存档的幽灵会读成普通苦力怕。ENTITY_LOAD 清理它之前，原版就会尝试向附近玩家发送生成包。
    @Inject(method = "updateTrackedStatus(Lnet/minecraft/server/network/ServerPlayerEntity;)V", at = @At("HEAD"), cancellable = true)
    private void ssca$waitForEntityRevision(ServerPlayerEntity player, CallbackInfo ci) {
        if (NetworkCompatibility.awaitingEntityRevision(player, entity)
                || (NightmareSpookManager.isGhostCreeperEntity(entity)
                    && !NightmareSpookManager.ownsGhost(entity.getUuid()))) {
            ci.cancel();
        }
    }
}
