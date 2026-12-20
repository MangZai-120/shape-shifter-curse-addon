package net.jackcooper.shapeShifterCurseAddon.mixin.client;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.client.texture.Sprite;
import net.minecraft.util.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(HandledScreen.class)
abstract class SpellbookSlotBackgroundMixin {
    @WrapOperation(method = "drawSlot", require = 0, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/DrawContext;drawSprite(IIIIILnet/minecraft/client/texture/Sprite;)V"))
    private void ssca$drawSpellbookHint(DrawContext context, int x, int y, int z, int width, int height,
                                        Sprite sprite, Operation<Void> original) {
        Identifier icon = sprite.getContents().getId();
        if (icon.getNamespace().equals("ssc_addon") && (icon.getPath().equals("gui/slot/spellbook")
                || icon.getPath().equals("slot/spellbook"))) {
            // 1.20.1 的普通空槽绘制不启用混合，使用带颜色的重载保留贴图自身的透明度。
            context.drawSprite(x, y, z, width, height, sprite, 1f, 1f, 1f, .5f);
        } else {
            original.call(context, x, y, z, width, height, sprite);
        }
    }
}
