package net.jackcooper.shapeShifterCurseAddon.event;

import io.github.apace100.apoli.power.ActionOnEntityUsePower;
import io.github.apace100.apoli.power.PowerTypeRegistry;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.minecraft.entity.passive.MerchantEntity;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.Identifier;
import net.jackcooper.shapeShifterCurseAddon.util.FormIdentifiers;
import net.jackcooper.shapeShifterCurseAddon.util.FormUtils;

/** 进化使魔禁止与村民交易，灵界之主站立时可以交易。 */
public final class VillagerTradeGuardHandler {
	private static final Identifier SP_ABSORB = new Identifier("ssc_addon", "form_familiar_fox_sp_absorb");
	private static final Identifier UPGRADE_ABSORB = new Identifier("ssc_addon", "form_upgrade_familiar_fox_absorb");

	private VillagerTradeGuardHandler() {
	}

	public static void register() {
		UseEntityCallback.EVENT.register((player, world, hand, entity, hitResult) -> {
			if (!(entity instanceof VillagerEntity villager)) {
				return ActionResult.PASS;
			}
			Identifier formId = FormUtils.getCurrentFormId(player);
			if (FormIdentifiers.UPGRADE_FAMILIAR_FOX.equals(formId)) {
				return player.isSneaking() ? drainInsteadOfTrading(player, villager, hand, UPGRADE_ABSORB) : ActionResult.FAIL;
			}
			if (FormIdentifiers.FAMILIAR_FOX_SP.equals(formId) && player.isSneaking()) {
				return drainInsteadOfTrading(player, villager, hand, SP_ABSORB);
			}
			return ActionResult.PASS;
		});
	}

	static ActionResult drainInsteadOfTrading(PlayerEntity player, MerchantEntity target, Hand hand, Identifier powerId) {
		if (player.isSpectator()) return ActionResult.FAIL;
		// Fabric 在 Apoli 的 PlayerEntity.interact 之前回调。客户端仍需发包，服务端只结算汲取。
		if (player.getWorld().isClient()) return ActionResult.CONSUME;
		if (PowerTypeRegistry.get(powerId).get(player) instanceof ActionOnEntityUsePower drain
				&& drain.isActive() && drain.shouldExecute(target, hand, player.getStackInHand(hand))) {
			return drain.executeAction(target, hand);
		}
		return ActionResult.FAIL;
	}
}
