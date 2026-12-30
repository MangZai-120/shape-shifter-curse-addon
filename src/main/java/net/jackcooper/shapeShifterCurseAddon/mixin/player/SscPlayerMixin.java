package net.jackcooper.shapeShifterCurseAddon.mixin.player;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.jackcooper.shapeShifterCurseAddon.ability.fruit.GrudgeVines;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.entity.Entity;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.raid.RaiderEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtList;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.SoundEvents;
import net.minecraft.world.GameRules;
import net.jackcooper.shapeShifterCurseAddon.SscAddon;
import net.jackcooper.shapeShifterCurseAddon.ability.MancianimaAggroTracker;
import net.jackcooper.shapeShifterCurseAddon.util.FormIdentifiers;
import net.jackcooper.shapeShifterCurseAddon.util.FormUtils;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import net.jackcooper.shapeShifterCurseAddon.compat.MoistureTickSnapshot;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import net.jackcooper.shapeShifterCurseAddon.ability.NpcCombatEnhancements;
import net.jackcooper.shapeShifterCurseAddon.ability.DreamSpirit;
import net.jackcooper.shapeShifterCurseAddon.event.StorySleepTimeGuardHandler;

@Mixin(PlayerEntity.class)
public abstract class SscPlayerMixin implements MoistureTickSnapshot {
    @ModifyExpressionValue(method = "applyDamage", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/entity/player/PlayerEntity;modifyAppliedDamage(Lnet/minecraft/entity/damage/DamageSource;F)F"))
    private float ssca$dreamStar(float mitigated, DamageSource source, float amount) {
        return (Object) this instanceof ServerPlayerEntity player ? DreamSpirit.guard(player, source, mitigated) : mitigated;
    }

    @ModifyExpressionValue(method = "attack", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/entity/damage/DamageSources;playerAttack(Lnet/minecraft/entity/player/PlayerEntity;)Lnet/minecraft/entity/damage/DamageSource;"))
    private DamageSource ssca$meleeSource(DamageSource source) {
        return NpcCombatEnhancements.meleeSource(source);
    }

    @Inject(method="attack",at=@At("HEAD"),cancellable=true)
    private void ssca$vineAttack(Entity victim,CallbackInfo ci) {
        if (GrudgeVines.bound((PlayerEntity)(Object)this)) ci.cancel();
    }


    @Unique private long ssca$moistureEpoch = Long.MIN_VALUE;
    @Unique private int ssca$moistureBefore = Integer.MIN_VALUE;

    @Override public int ssca$moistureBefore(long epoch) {
        return ssca$moistureEpoch == epoch ? ssca$moistureBefore : Integer.MIN_VALUE;
    }

    @Override public void ssca$moistureBefore(long epoch, int air) {
        ssca$moistureEpoch = epoch;
        ssca$moistureBefore = air;
    }

	/** 只拦截 SSC 对玩家的无参强制唤醒。玩家主动起床和剧情结束走带参数的入口。 */
	@Inject(method = "wakeUp()V", at = @At("HEAD"), cancellable = true)
	private void ssc_addon$keepStorySleeping(CallbackInfo ci) {
		if ((Object) this instanceof ServerPlayerEntity player
				&& StorySleepTimeGuardHandler.isStorySleeping(player.getUuid())) ci.cancel();
	}

	@ModifyVariable(method = "attack", at = @At(value = "STORE", ordinal = 0), ordinal = 2)
	private boolean forceCrit(boolean isCritical) {
		if (((PlayerEntity) (Object) this).hasStatusEffect(SscAddon.GUARANTEED_CRIT)) {
			return true;
		}
		return isCritical;
	}

	/**
	 * 契灵基础攻击设定（用 @WrapOperation 兼容 SSC 主包同位置的 @Redirect）：
	 * - 无法攻击劫掠阵营生物
	 * - 空手：固定 1 颗心（2.0F），无视护甲（indirectMagic 伤害源）
	 * - 持武器：总伤害 -20%（暴击通过 base*0.8*1.5 = base*1.2 自动 -20%）
	 * - 主动攻击 mob → 激怒该 mob（之后 mob 才能将契灵设为目标）
	 */
	@WrapOperation(method = "attack", at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/Entity;damage(Lnet/minecraft/entity/damage/DamageSource;F)Z"))
	private boolean ssc_addon$mancianimaAttackScale(Entity target, DamageSource source, float amount, Operation<Boolean> original) {
		PlayerEntity self = (PlayerEntity) (Object) this;
		if (!FormUtils.isForm(self, FormIdentifiers.FAMILIAR_FOX_MANCIANIMA)) {
			return original.call(target, source, amount);
		}
		// 无法攻击劫掠阵营生物
		if (target instanceof RaiderEntity) {
			if (!self.getWorld().isClient()) {
				self.playSound(SoundEvents.BLOCK_FIRE_EXTINGUISH, 0.5f, 0.8f);
			}
			return false;
		}
		boolean bareHand = self.getMainHandStack().isEmpty();
		boolean result;
		if (bareHand) {
			DamageSource bypassSrc = self.getDamageSources().indirectMagic(self, self);
			result = original.call(target, bypassSrc, NpcCombatEnhancements.fixedDamage(self, target, 2.0F));
		} else {
			result = original.call(target, source, amount * 0.8F);
		}
		// 激怒被攻击的 mob（仅在伤害命中时记录；坚守者/铁傀儡 本就主动攻击，仍记录无副作用）
		if (result && target instanceof MobEntity mob && !self.getWorld().isClient()) {
			MancianimaAggroTracker.provoke(mob.getUuid(), self.getUuid());
		}
		return result;
	}
	/**
	 * 死亡时掉落药水袋内物品（仅当 keepInventory 关闭时）。（原 PotionBagDeathDropMixin 合并至此；行为不变。）
	 * 1.20.1 yarn：PlayerEntity 覆写了 dropInventory()，在 keepInventory 关闭时执行 inventory.dropAll()；
	 * 在 HEAD 注入：此时物品栏尚未 dropAll，可遍历找到药水袋并掉落其内物品。
	 */
	@Inject(method = "dropInventory()V", at = @At("HEAD"))
	private void ssc_addon$dropPotionBagItems(CallbackInfo ci) {
		PlayerEntity player = (PlayerEntity) (Object) this;
		boolean keepInventory = player.getWorld().getGameRules().getBoolean(GameRules.KEEP_INVENTORY);
		if (keepInventory) {
			return;
		}
		ItemStack potionBag = ItemStack.EMPTY;
		for (int i = 0; i < player.getInventory().size(); i++) {
			ItemStack stack = player.getInventory().getStack(i);
			if (stack.isOf(SscAddon.POTION_BAG)) {
				potionBag = stack;
				break;
			}
		}
		if (!potionBag.isEmpty() && potionBag.hasNbt()) {
			NbtCompound nbt = potionBag.getNbt();
			if (nbt != null && nbt.contains("Items", 9)) {
				NbtList list = nbt.getList("Items", 10);
				for (int i = 0; i < list.size(); ++i) {
					NbtCompound itemTag = list.getCompound(i);
					ItemStack stack = ItemStack.fromNbt(itemTag);
					if (!stack.isEmpty()) {
						player.dropItem(stack, true, false);
					}
				}
				nbt.remove("Items");
			}
		}
	}

	/**
	 * 禁止用 Q 键或任何方式丢弃药水袋。（原 PreventPotionBagDropMixin 合并至此；行为不变。）
	 */
	@Inject(method = "dropItem(Lnet/minecraft/item/ItemStack;ZZ)Lnet/minecraft/entity/ItemEntity;", at = @At("HEAD"), cancellable = true)
	private void ssc_addon$preventPotionBagDrop(ItemStack stack, boolean throwRandomly, boolean retainOwnership, CallbackInfoReturnable<?> cir) {
		if (stack.isOf(SscAddon.POTION_BAG)) {
			cir.setReturnValue(null);
		}
	}}
