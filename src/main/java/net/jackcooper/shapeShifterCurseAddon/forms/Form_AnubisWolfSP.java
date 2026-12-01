package net.jackcooper.shapeShifterCurseAddon.forms;

import net.minecraft.util.Identifier;
import net.onixary.shapeShifterCurseFabric.player_animation.AnimationHolder;
import net.onixary.shapeShifterCurseFabric.player_animation.v2.PlayerAnimState;
import net.onixary.shapeShifterCurseFabric.player_animation.v3.AbstractAnimStateController;
import net.onixary.shapeShifterCurseFabric.player_form.forms.Form_SnowFox3;

public class Form_AnubisWolfSP extends AbstractFeralForm {
	public Form_AnubisWolfSP(Identifier formID) {
		super(formID);
	}

	@Override
	protected AnimationHolder getAnimStateMapping(PlayerAnimState currentState) {
		return switch (currentState) {
			case ANIM_SNEAK_RUSH -> anim_run;
			case ANIM_FALL, ANIM_SNEAK_FALL -> anim_jump;
			default -> super.getAnimStateMapping(currentState);
		};
	}

	@Override
	protected AbstractAnimStateController createRideController() {
		return Form_SnowFox3.RIDE_CONTROLLER;
	}
}
