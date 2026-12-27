package net.jackcooper.shapeShifterCurseAddon.forms;

import net.jackcooper.shapeShifterCurseAddon.compat.FormAnimationCompat;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.Identifier;
import net.onixary.shapeShifterCurseFabric.ShapeShifterCurseFabric;
import net.onixary.shapeShifterCurseFabric.player_animation.AnimationHolder;
import net.onixary.shapeShifterCurseFabric.player_animation.v2.PlayerAnimState;
import net.onixary.shapeShifterCurseFabric.player_animation.v3.AbstractAnimStateController;
import net.onixary.shapeShifterCurseFabric.player_animation.v3.AnimStateControllerDP.OneAnimController;
import net.onixary.shapeShifterCurseFabric.player_animation.v3.AnimStateControllerDP.RushJumpAnimController;
import net.onixary.shapeShifterCurseFabric.player_animation.v3.AnimStateControllerDP.SwimAnimController;
import net.onixary.shapeShifterCurseFabric.player_animation.v3.AnimStateControllerDP.WithSneakAnimController;
import net.onixary.shapeShifterCurseFabric.player_animation.v3.AnimStateEnum;
import net.onixary.shapeShifterCurseFabric.player_animation.v3.AnimUtils.AnimationHolderData;
import org.jetbrains.annotations.Nullable;

import static net.onixary.shapeShifterCurseFabric.ShapeShifterCurseFabric.MOD_ID;

/** A separate set for each axolotl form class, including its mutable legacy holders. */
final class AxolotlAnimations {
	final AbstractAnimStateController swim = new SwimAnimController(clip("axolotl_2_swimming_idle"), clip("axolotl_2_swimming"));
	final AbstractAnimStateController idle = new WithSneakAnimController(clip("axolotl_3_idle"), clip("axolotl_3_crawling_idle"));
	final AbstractAnimStateController walk = new WithSneakAnimController(clip("axolotl_3_walk"), clip("axolotl_3_crawling"));
	final AbstractAnimStateController sprint = new WithSneakAnimController(clip("axolotl_3_run"), clip("axolotl_3_crawling"));
	final AbstractAnimStateController jump = new RushJumpAnimController(
			clip("axolotl_3_jump"),
			clip("axolotl_2_crawling_jump"),
			new AnimationHolderData(ShapeShifterCurseFabric.identifier("axolotl_3_rush_jump"), 1.0f, 10),
			clip("axolotl_2_crawling_jump"));
	final AbstractAnimStateController fall = new WithSneakAnimController(clip("axolotl_3_jump"), clip("axolotl_3_crawling_idle"));
	final AbstractAnimStateController attack = new WithSneakAnimController(null, clip("axolotl_2_crawling_attack_once"));
	final AbstractAnimStateController mining = new WithSneakAnimController(null, clip("axolotl_2_crawling_tool_swing"));
	final AbstractAnimStateController sleep = new OneAnimController(clip("axolotl_3_sleep"));
	final AbstractAnimStateController flying = new WithSneakAnimController(
			clip("axolotl_3_creative_flight"),
			clip("axolotl_3_crawling_idle"));
	final AbstractAnimStateController crawl = new OneAnimController(clip("axolotl_3_idle"));

	private static AnimationHolderData clip(String id) {
		return new AnimationHolderData(ShapeShifterCurseFabric.identifier(id));
	}

	@Nullable AbstractAnimStateController controller(PlayerEntity player, AnimStateEnum state) {
		if (FormAnimationCompat.shouldUseAxolotlVanillaAnimation(player, state)) {
			return FormAnimationCompat.VANILLA_CONTROLLER;
		}
		return switch (state) {
			case ANIM_STATE_SWIM -> swim;
			case ANIM_STATE_IDLE -> idle;
			case ANIM_STATE_WALK -> walk;
			case ANIM_STATE_SPRINT -> sprint;
			case ANIM_STATE_JUMP -> jump;
			case ANIM_STATE_FALL -> fall;
			case ANIM_STATE_ATTACK -> attack;
			case ANIM_STATE_MINING -> mining;
			case ANIM_STATE_SLEEP -> sleep;
			case ANIM_STATE_FLYING -> flying;
			case ANIM_STATE_CRAWL -> crawl;
			case ANIM_STATE_USE_ITEM, ANIM_STATE_BLOCK_SHIELD -> FormAnimationCompat.VANILLA_CONTROLLER;
			default -> null;
		};
	}

	// Preserve v2 calls made directly by older integrations.
	private AnimationHolder anim_idle = new AnimationHolder();
	private AnimationHolder anim_walking = AnimationHolder.EMPTY;
	private AnimationHolder anim_running = AnimationHolder.EMPTY;
	private AnimationHolder anim_jump = AnimationHolder.EMPTY;
	private AnimationHolder anim_swimming = AnimationHolder.EMPTY;
	private AnimationHolder anim_swimming_idle = AnimationHolder.EMPTY;
	private AnimationHolder anim_crawling = AnimationHolder.EMPTY;
	private AnimationHolder anim_crawling_idle = AnimationHolder.EMPTY;
	private AnimationHolder anim_crawling_attack_once = AnimationHolder.EMPTY;
	private AnimationHolder anim_crawling_tool_swing = AnimationHolder.EMPTY;
	private AnimationHolder anim_crawling_jump = AnimationHolder.EMPTY;
	private AnimationHolder anim_rush_jump = AnimationHolder.EMPTY;
	private AnimationHolder anim_sleep = AnimationHolder.EMPTY;

	@Nullable AnimationHolder legacyAnimation(PlayerAnimState currentState) {
		return switch (currentState) {
			case ANIM_JUMP, ANIM_FALL -> anim_jump;
			case ANIM_SNEAK_JUMP, ANIM_SNEAK_RUSH_JUMP -> anim_crawling_jump;
			case ANIM_SNEAK_FALL, ANIM_SNEAK_IDLE -> anim_crawling_idle;
			case ANIM_RUSH_JUMP -> anim_rush_jump;
			case ANIM_WALK -> anim_walking;
			case ANIM_RUN -> anim_running;
			case ANIM_IDLE -> anim_idle;
			case ANIM_SWIM -> anim_swimming;
			case ANIM_SWIM_IDLE -> anim_swimming_idle;
			case ANIM_SNEAK_WALK -> anim_crawling;
			case ANIM_SLEEP -> anim_sleep;
			case ANIM_SNEAK_ATTACK_ONCE -> anim_crawling_attack_once;
			case ANIM_SNEAK_TOOL_SWING -> anim_crawling_tool_swing;
			default -> null;
		};
	}

	void registerLegacyAnimations() {
		anim_swimming = new AnimationHolder(new Identifier(MOD_ID, "axolotl_2_swimming"), true);
		anim_swimming_idle = new AnimationHolder(new Identifier(MOD_ID, "axolotl_2_swimming_idle"), true);
		anim_crawling = new AnimationHolder(new Identifier(MOD_ID, "axolotl_3_crawling"), true);
		anim_crawling_idle = new AnimationHolder(new Identifier(MOD_ID, "axolotl_3_crawling_idle"), true);
		anim_crawling_attack_once = new AnimationHolder(new Identifier(MOD_ID, "axolotl_2_crawling_attack_once"), true);
		anim_crawling_tool_swing = new AnimationHolder(new Identifier(MOD_ID, "axolotl_2_crawling_tool_swing"), true);
		anim_crawling_jump = new AnimationHolder(new Identifier(MOD_ID, "axolotl_2_crawling_jump"), true);
		anim_walking = new AnimationHolder(new Identifier(MOD_ID, "axolotl_3_walk"), true);
		anim_running = new AnimationHolder(new Identifier(MOD_ID, "axolotl_3_run"), true);
		anim_jump = new AnimationHolder(new Identifier(MOD_ID, "axolotl_3_jump"), true);
		anim_idle = new AnimationHolder(new Identifier(MOD_ID, "axolotl_3_idle"), true);
		anim_rush_jump = new AnimationHolder(new Identifier(MOD_ID, "axolotl_3_rush_jump"), true, 1, 10);
		anim_sleep = new AnimationHolder(new Identifier(MOD_ID, "axolotl_3_idle"), true, 0f);
	}
}
