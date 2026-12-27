package net.jackcooper.shapeShifterCurseAddon.forms;

import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.Identifier;
import net.onixary.shapeShifterCurseFabric.player_animation.AnimationHolder;
import net.onixary.shapeShifterCurseFabric.player_animation.v2.PlayerAnimState;
import net.onixary.shapeShifterCurseFabric.player_animation.v3.AbstractAnimStateController;
import net.onixary.shapeShifterCurseFabric.player_animation.v3.AnimStateEnum;
import net.onixary.shapeShifterCurseFabric.player_animation.v3.AnimSystem;
import net.onixary.shapeShifterCurseFabric.player_form.NormalForm;
import org.jetbrains.annotations.Nullable;
import org.jetbrains.annotations.NotNull;

/**
 * 荧光幼灵（Axolotl Fluorescent）形态 —— 复用美西螈三阶段模型/动画。
 * 由 SP美西螈经进化石进化获得；定位为辅助+控场+照明。
 * 与原美西螈 SP 唯一区别：scale=0.75（更小体型），技能集替换为潮汐波动/水盾/闪避等。
 */
public class Form_AxolotlFluorescent extends NormalForm {
	private static final AxolotlAnimations ANIMATIONS = new AxolotlAnimations();
	public static final AbstractAnimStateController SWIM_CONTROLLER = ANIMATIONS.swim;
	public static final AbstractAnimStateController IDLE_CONTROLLER = ANIMATIONS.idle;
	public static final AbstractAnimStateController WALK_CONTROLLER = ANIMATIONS.walk;
	public static final AbstractAnimStateController SPRINT_CONTROLLER = ANIMATIONS.sprint;
	public static final AbstractAnimStateController JUMP_CONTROLLER = ANIMATIONS.jump;
	public static final AbstractAnimStateController FALL_CONTROLLER = ANIMATIONS.fall;
	public static final AbstractAnimStateController ATTACK_CONTROLLER = ANIMATIONS.attack;
	public static final AbstractAnimStateController MINING_CONTROLLER = ANIMATIONS.mining;
	public static final AbstractAnimStateController SLEEP_CONTROLLER = ANIMATIONS.sleep;
	public static final AbstractAnimStateController FLYING_CONTROLLER = ANIMATIONS.flying;
	public static final AbstractAnimStateController CRAWL_CONTROLLER = ANIMATIONS.crawl;

	public Form_AxolotlFluorescent(Identifier formID) {
		super(formID);
	}
	public AnimationHolder Anim_getFormAnimToPlay(PlayerAnimState currentState) {
		return ANIMATIONS.legacyAnimation(currentState);
	}

	public void Anim_registerAnims() {
		ANIMATIONS.registerLegacyAnimations();
	}

	@Override
	public @Nullable AbstractAnimStateController getAnimStateController(PlayerEntity player, AnimSystem.AnimSystemData animSystemData, @NotNull Identifier animStateID) {
		AnimStateEnum state = AnimStateEnum.getStateEnum(animStateID);
		return state == null ? super.getAnimStateController(player, animSystemData, animStateID)
				: ANIMATIONS.controller(player, state);
	}
}
