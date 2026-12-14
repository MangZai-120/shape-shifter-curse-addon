package net.jackcooper.shapeShifterCurseAddon.mixin.input;

import net.jackcooper.shapeShifterCurseAddon.ability.fruit.GrudgeVines;
import net.jackcooper.shapeShifterCurseAddon.effect.RegAddonEffects;
import java.util.Set;
import net.jackcooper.shapeShifterCurseAddon.anomaly.FrozenControl;
import net.jackcooper.shapeShifterCurseAddon.client.BoughTransformView;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.onixary.shapeShifterCurseFabric.player_form.utils.TransformManager;
import net.jackcooper.shapeShifterCurseAddon.SscAddon;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(KeyBinding.class)
public class StunnedKeyBindingMixin {

	@Shadow
	private int timesPressed;

	@Shadow
	private boolean pressed;

	@Unique private static final Set<String> SSCA_MOVEMENT_KEYS = Set.of(
			"key.forward", "key.back", "key.left",
			"key.right", "key.jump", "key.sneak",
			"key.sprint");

	@Unique private static final Set<String> SSCA_ACTION_KEYS = Set.of(
			"key.shape-shifter-curse.active_skill_1", "key.shape-shifter-curse.active_skill_2", "key.ssc_addon.sp_primary",
			"key.ssc_addon.sp_secondary", "key.use", "key.attack",
			"key.tacz.shoot.desc", "key.tacz.aim.desc", "key.tacz.inspect.desc",
			"key.tacz.reload.desc", "key.tacz.fire_select.desc", "key.tacz.crawl.desc",
			"key.tacz.refit.desc", "key.tacz.zoom.desc", "key.tacz.melee.desc");

	@Unique private static final Set<String> SSCA_FROZEN_ALLOWED_KEYS = Set.of(
			"key.chat", "key.command", "key.screenshot",
			"key.fullscreen", "key.togglePerspective", "key.playerlist");

	@Unique
	private boolean shouldBlock(String key) {
		MinecraftClient client = MinecraftClient.getInstance();
		if (client == null || client.player == null) return false;
		var player = client.player;
		if (FrozenControl.blocked(player)) return !SSCA_FROZEN_ALLOWED_KEYS.contains(key);

		boolean movement = SSCA_MOVEMENT_KEYS.contains(key);
		if (!movement && !SSCA_ACTION_KEYS.contains(key)) return false;
		if (player.hasStatusEffect(SscAddon.STUN) || player.hasStatusEffect(SscAddon.PLAYING_DEAD)
				|| TransformManager.transformTimer >= 0 || BoughTransformView.watching()) return true;
		// 变羊保留移动；定身保留技能与攻击。
		return movement ? GrudgeVines.bound(player) || player.hasStatusEffect(SscAddon.ROOTED) || player.hasStatusEffect(RegAddonEffects.SAND_BOUND)
                : player.hasStatusEffect(SscAddon.SHEEP_FORM);
	}

	@Inject(method = "wasPressed", at = @At("HEAD"), cancellable = true)
	private void onWasPressed(CallbackInfoReturnable<Boolean> cir) {
		KeyBinding binding = (KeyBinding) (Object) this;
		String key = binding.getTranslationKey();

		if (shouldBlock(key)) {
			// Clear any buffered input so it doesn't trigger later
			this.timesPressed = 0;
			cir.setReturnValue(false);
		}
	}

	@Inject(method = "isPressed", at = @At("HEAD"), cancellable = true)
	private void onIsPressed(CallbackInfoReturnable<Boolean> cir) {
		KeyBinding binding = (KeyBinding) (Object) this;
		String key = binding.getTranslationKey();

		if (shouldBlock(key)) {
			cir.setReturnValue(false);
		}
	}

	@Inject(method = "setPressed", at = @At("HEAD"), cancellable = true)
	private void onSetPressed(boolean pressed, CallbackInfo ci) {
		KeyBinding binding = (KeyBinding) (Object) this;
		String key = binding.getTranslationKey();

		// If trying to press the key (pressed=true) while stunned, block it AND ensure internal state is false
		if (pressed && shouldBlock(key)) {
			this.pressed = false;
			ci.cancel();
		}
	}

	@Inject(method = "matchesKey", at = @At("HEAD"), cancellable = true)
	private void onMatchesKey(int key, int scancode, CallbackInfoReturnable<Boolean> cir) {
		KeyBinding binding = (KeyBinding) (Object) this;
		String translationKey = binding.getTranslationKey();

		if (shouldBlock(translationKey)) {
			cir.setReturnValue(false);
		}
	}

	@Inject(method = "matchesMouse", at = @At("HEAD"), cancellable = true)
	private void onMatchesMouse(int button, CallbackInfoReturnable<Boolean> cir) {
		KeyBinding binding = (KeyBinding) (Object) this;
		String translationKey = binding.getTranslationKey();

		if (shouldBlock(translationKey)) {
			cir.setReturnValue(false);
		}
	}
}
