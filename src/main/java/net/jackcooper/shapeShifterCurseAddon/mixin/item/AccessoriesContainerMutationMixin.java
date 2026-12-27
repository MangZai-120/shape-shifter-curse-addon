package net.jackcooper.shapeShifterCurseAddon.mixin.item;

import net.jackcooper.shapeShifterCurseAddon.compat.OptionalAccessoryBridges;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "io.wispforest.accessories.impl.AccessoriesContainerImpl", remap = false)
public class AccessoriesContainerMutationMixin {
    // 完整读取和增量同步共用三参数入口。移除最后一个扩槽修饰符时可能不会触发 markChanged。
    @Inject(method = {
            "markChanged",
            "read(Lio/wispforest/endec/util/MapCarrier;Lio/wispforest/endec/SerializationContext;Z)V",
            "copyFrom"
    }, at = @At("RETURN"), require = 0)
    private void ssca$changed(CallbackInfo ci) {
        OptionalAccessoryBridges.accessoriesContainerChanged(this);
    }
}
