package net.jackcooper.shapeShifterCurseAddon.mixin.client;

import net.jackcooper.shapeShifterCurseAddon.client.WebHighlightClient;
import net.jackcooper.shapeShifterCurseAddon.client.DeathDomainOutlineClient;
import net.jackcooper.shapeShifterCurseAddon.client.DeerPerkClient;
import net.minecraft.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import net.jackcooper.shapeShifterCurseAddon.client.SpellcastClient;
import net.jackcooper.shapeShifterCurseAddon.client.WrathAimPreview;
import net.jackcooper.shapeShifterCurseAddon.client.WrathMarkClient;
import net.jackcooper.shapeShifterCurseAddon.client.renderer.DomainRenderer;
import net.jackcooper.shapeShifterCurseAddon.spell.spells.LunarPhaseSpell;
import net.minecraft.util.Formatting;

/**
 * 客户端专属：让「踩网蓝色高亮」表中的实体在本机描蓝边。
 * 只有施法者客户端持有该表（由 S2C 包填充）→ 实现「仅施法者可见的蓝色高亮」。
 * isGlowing 返回 true 触发原版实体描边渲染；getTeamColorValue 返回蓝色决定描边颜色。
 */
@Mixin(Entity.class)
public class EntityWebGlowMixin {

	@Inject(method = "isGlowing", at = @At("RETURN"), cancellable = true, require = 0)
	private void ssca$webHighlightGlow(CallbackInfoReturnable<Boolean> cir) {
		Entity entity = (Entity) (Object) this;
		// 集成服务器与客户端共享 Entity 类。服务端要用此返回值更新所有观察者的发光位。
		if (!entity.getWorld().isClient) return;
		if (DomainRenderer.blocksTargetingClient(entity)) {
			cir.setReturnValue(false);
			return;
		}
		if (!cir.getReturnValueZ() && WebHighlightClient.isHighlighted(entity)) {
			cir.setReturnValue(true);
		}
	}

	@Inject(method = "getTeamColorValue", at = @At("HEAD"), cancellable = true, require = 0)
	private void ssca$webHighlightColor(CallbackInfoReturnable<Integer> cir) {
		Entity entity = (Entity) (Object) this;
		if (!entity.getWorld().isClient) return;
		if (WrathMarkClient.hasOutline(entity) || WrathAimPreview.isTarget(entity)) {
			cir.setReturnValue(0xFFFFFF);
			return;
		}
		if (SpellcastClient.isLunarTarget(entity)) {
			cir.setReturnValue(LunarPhaseSpell.HIGHLIGHT_COLOR);
			return;
		}
		int deer = DeerPerkClient.color(entity);
		if (deer != 0) {
			cir.setReturnValue(deer);
		} else if (WebHighlightClient.isHighlighted(entity)) {
			cir.setReturnValue(WebHighlightClient.getHighlightColor(entity));
		} else if (DeathDomainOutlineClient.highlights(entity) && !entity.isGlowing()) {
			cir.setReturnValue(Formatting.DARK_PURPLE.getColorValue());
		}
	}
}
