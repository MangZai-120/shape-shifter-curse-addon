package net.jackcooper.shapeShifterCurseAddon.client;

import net.fabricmc.fabric.api.event.player.AttackBlockCallback;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.jackcooper.shapeShifterCurseAddon.client.renderer.DomainRenderer;
import net.minecraft.util.ActionResult;
import net.minecraft.util.TypedActionResult;
import net.minecraft.util.math.Vec3d;

final class ClientInteractionPrediction {
	private ClientInteractionPrediction() {}

	static void register() {
		UseBlockCallback.EVENT.register((player, world, hand, hitResult) -> {
			if (world.isClient && UpgradeAxolotlSpearRenderState.isCharging(player.getUuid())) {
				return ActionResult.FAIL;
			}
			return ActionResult.PASS;
		});
		AttackBlockCallback.EVENT.register((player, world, hand, pos, direction) -> {
			if (world.isClient && DomainRenderer.blocksCrossBoundaryClient(player.getEyePos(), Vec3d.ofCenter(pos))) {
				return ActionResult.FAIL;
			}
			return ActionResult.PASS;
		});
		UseBlockCallback.EVENT.register((player, world, hand, hitResult) -> {
			if (world.isClient && DomainRenderer.blocksCrossBoundaryClient(player.getEyePos(),
					Vec3d.ofCenter(hitResult.getBlockPos()))) {
				return ActionResult.FAIL;
			}
			return ActionResult.PASS;
		});
		UseItemCallback.EVENT.register((player, world, hand) -> {
			if (world.isClient && UpgradeAxolotlSpearRenderState.isCharging(player.getUuid())) {
				return TypedActionResult.fail(player.getStackInHand(hand));
			}
			return TypedActionResult.pass(player.getStackInHand(hand));
		});
	}
}
