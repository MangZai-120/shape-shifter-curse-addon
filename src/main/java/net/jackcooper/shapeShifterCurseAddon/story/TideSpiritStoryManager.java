package net.jackcooper.shapeShifterCurseAddon.story;

import java.util.UUID;
import net.jackcooper.shapeShifterCurseAddon.SscAddon;
import net.jackcooper.shapeShifterCurseAddon.event.StorySleepTimeGuardHandler.Story;
import net.jackcooper.shapeShifterCurseAddon.util.FormIdentifiers;
import net.jackcooper.shapeShifterCurseAddon.util.FormUtils;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;
import net.minecraft.world.World;
import net.onixary.shapeShifterCurseFabric.data.StaticParams;
import net.onixary.shapeShifterCurseFabric.player_form.IForm;
import net.onixary.shapeShifterCurseFabric.player_form.RegPlayerForms;
import net.onixary.shapeShifterCurseFabric.player_form.utils.TransformManager;

/** 阿澪按当前形态免费还原为荧光幼灵，回退动画期间定身。 */
public final class TideSpiritStoryManager {
	public static final Identifier TIDE_SPIRIT_POWER_ADV = new Identifier("ssc_addon", "tide_spirit_power");
	private static final Story<TideSpiritStoryState> STORY = new Story<>(
			TIDE_SPIRIT_POWER_ADV, FormUtils::isAxolotlFluorescent,
			TideSpiritStoryState::get, state -> state.tippedPlayers,
			"message.ssc_addon.tide_spirit.whisper", Formatting.AQUA, (server, player) -> finishSleep(player));

	private TideSpiritStoryManager() {}

	public static boolean isStorySleeping(UUID playerUuid) {
		return STORY.isSleeping(playerUuid);
	}

	public static void register() {
		STORY.register();
	}

	private static void finishSleep(ServerPlayerEntity player) {
		IForm alingForm = RegPlayerForms.getPlayerForm(FormIdentifiers.AXOLOTL_ALING);
		if (alingForm == null) return;
		// 起床即变：immediatelyTransform 瞬间换形态、不播放变身动画
		TransformManager.immediatelyTransform(player, alingForm);
		World world = player.getWorld();
		player.sendMessage(
				Text.translatable("message.ssc_addon.tide_spirit.become_aling").formatted(Formatting.AQUA, Formatting.ITALIC),
				false);
		world.playSound(null, player.getX(), player.getY(), player.getZ(),
				SoundEvents.AMBIENT_UNDERWATER_EXIT, SoundCategory.PLAYERS, 1.0F, 0.8F);
		world.playSound(null, player.getX(), player.getY(), player.getZ(),
				SoundEvents.ENTITY_PLAYER_LEVELUP, SoundCategory.PLAYERS, 0.7F, 1.2F);
	}

	/**
	 * 月髓环触发：若玩家当前为阿澪，免费变回荧光幼灵（不消耗物品），任意时间地点均可。
	 *
	 * <p>阿澪变身后为永久形态且无其它获取途径（仅剧情真睡），故直接以「当前形态=阿澪」判定，
	 * 无需持久化标记（与月痕之力 red 的标记式判定不同）。还原后若再次于诅咒之月夜入睡，
	 * 仍会重新变身阿澪（可逆循环）。</p>
	 *
	 * @return true 表示已处理（调用方应直接返回、不再走常规升级逻辑、不消耗物品）。
	 */
	public static boolean tryFreeRevertFromAling(PlayerEntity player) {
		if (player.getWorld().isClient) return false;
		if (!(player instanceof ServerPlayerEntity sp)) return false;

		if (!FormUtils.isForm(sp, FormIdentifiers.AXOLOTL_ALING)) return false;

		IForm fluorescentForm = RegPlayerForms.getPlayerForm(FormIdentifiers.AXOLOTL_FLUORESCENT);
		if (fluorescentForm == null) return false;

		// 月髓环免费变回荧光幼灵：带黑屏淡入淡出动画（startTransform），STUN 在动画期间定身
		TransformManager.startTransform(sp, fluorescentForm, null);
		sp.addStatusEffect(new StatusEffectInstance(
				SscAddon.STUN,
				StaticParams.TRANSFORM_FX_DURATION_IN + StaticParams.TRANSFORM_FX_DURATION_OUT,
				0, false, false, false));

		World world = sp.getWorld();
		sp.sendMessage(
				Text.translatable("message.ssc_addon.tide_spirit.revert_fluorescent")
						.formatted(Formatting.AQUA, Formatting.ITALIC),
				false);
		world.playSound(null, sp.getX(), sp.getY(), sp.getZ(),
				SoundEvents.AMBIENT_UNDERWATER_EXIT, SoundCategory.PLAYERS, 1.0F, 1.2F);
		world.playSound(null, sp.getX(), sp.getY(), sp.getZ(),
				SoundEvents.ENTITY_PLAYER_LEVELUP, SoundCategory.PLAYERS, 0.7F, 1.0F);
		return true;
	}
}
