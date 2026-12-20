package net.jackcooper.shapeShifterCurseAddon.mixin.client;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.sound.SoundEngine;
import net.minecraft.client.sound.SoundSystem;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/** OpenAL 枚举播放设备期间，渲染线程查询 ALC_CONNECTED 可能被同一把锁阻塞。 */
@Mixin(SoundSystem.class)
public abstract class SoundDevicePollMixin {
    @Unique private volatile boolean ssca$listingDevices;

    // 只标记原版已有的异步枚举任务，不改变它的调度、设备选择或重新加载流程。
    @ModifyArg(method = "shouldReloadSounds", index = 0, require = 0, at = @At(value = "INVOKE",
            target = "Ljava/util/concurrent/ExecutorService;execute(Ljava/lang/Runnable;)V", remap = false))
    private Runnable ssca$trackDeviceList(Runnable poll) {
        return () -> {
            ssca$listingDevices = true;
            try {
                poll.run();
            } finally {
                ssca$listingDevices = false;
            }
        };
    }

    @WrapOperation(method = "shouldReloadSounds", require = 0, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/sound/SoundEngine;isDeviceUnavailable()Z"))
    private boolean ssca$deferConnectionCheck(SoundEngine engine, Operation<Boolean> check) {
        // 枚举完成后的第一刻正常查询。已检测到切换时，原版仍可在本刻重载。
        return !ssca$listingDevices && check.call(engine);
    }
}
