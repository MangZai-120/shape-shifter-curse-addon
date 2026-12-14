package net.jackcooper.shapeShifterCurseAddon.mixin.effect;

import net.jackcooper.shapeShifterCurseAddon.ability.NetherSever;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.damage.DamageSource;
import net.jackcooper.shapeShifterCurseAddon.ability.AllaySPTotem;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = LivingEntity.class, priority = 2000)
public class AllaySPTotemMixin {

    @WrapOperation(method = "tryUseTotem", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/item/ItemStack;isOf(Lnet/minecraft/item/Item;)Z"))
    private boolean ssca$allowHandTotem(ItemStack stack, Item item, Operation<Boolean> original, DamageSource source) {
        return !NetherSever.sealsTotem(source) && original.call(stack, item);
    }

	// VirtualTotemMixin uses priority 10.

	@Inject(method = "tryUseTotem", at = @At("RETURN"), cancellable = true, require = 0)
	private void tryUseTotem(DamageSource source, CallbackInfoReturnable<Boolean> cir) {
		if (!cir.getReturnValue() && !NetherSever.sealsTotem(source) && AllaySPTotem.tryUseAllayTotem((LivingEntity) (Object) this)) {
			cir.setReturnValue(true);
		}
	}
}
