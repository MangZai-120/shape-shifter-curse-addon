package net.jackcooper.shapeShifterCurseAddon.forms;

import net.minecraft.util.Identifier;
import net.minecraft.entity.player.PlayerEntity;
import net.jackcooper.shapeShifterCurseAddon.compat.SpiderJumpAnimController;
import net.onixary.shapeShifterCurseFabric.player_animation.v3.AbstractAnimStateController;
import net.onixary.shapeShifterCurseFabric.player_animation.v3.AnimRegistries;
import net.onixary.shapeShifterCurseFabric.player_animation.v3.AnimSystem;
import net.onixary.shapeShifterCurseFabric.player_form.forms.Form_Spider3;

/** 月织蛛与跳蛛沿用 SSC 蜘蛛动画。跳跃控制器保存播放进度，每个形态实例各持一份。 */
final class Form_SpiderSP extends Form_Spider3 {
	private final AbstractAnimStateController jump = new SpiderJumpAnimController();

	Form_SpiderSP(Identifier formID) {
		super(formID);
	}

	@Override
	public AbstractAnimStateController getAnimStateController(PlayerEntity player,
			AnimSystem.AnimSystemData data, Identifier state) {
		return AnimRegistries.ANIM_STATE_JUMP.equals(state) ? jump
				: super.getAnimStateController(player, data, state);
	}
}
