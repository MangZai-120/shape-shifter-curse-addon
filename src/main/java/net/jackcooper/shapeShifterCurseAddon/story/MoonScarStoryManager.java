package net.jackcooper.shapeShifterCurseAddon.story;

import java.util.UUID;
import net.jackcooper.shapeShifterCurseAddon.event.StorySleepTimeGuardHandler.Story;
import net.jackcooper.shapeShifterCurseAddon.util.FormIdentifiers;
import net.jackcooper.shapeShifterCurseAddon.util.FormUtils;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;
import net.minecraft.world.World;
import net.onixary.shapeShifterCurseFabric.player_form.IForm;
import net.onixary.shapeShifterCurseFabric.player_form.RegPlayerForms;
import net.onixary.shapeShifterCurseFabric.player_form.utils.TransformManager;

/** 剧情红使魔由专属标记决定是否允许免费还原。 */
public final class MoonScarStoryManager {
	public static final Identifier MOON_SCAR_POWER_ADV = new Identifier("ssc_addon", "moon_scar_power");
	private static final Story<MoonScarStoryState> STORY = new Story<>(
			MOON_SCAR_POWER_ADV, FormUtils::isFamiliarFoxSP,
			MoonScarStoryState::get, state -> state.tippedPlayers,
			"message.ssc_addon.moon_scar.whisper", Formatting.GRAY, MoonScarStoryManager::finishSleep);

	private MoonScarStoryManager() {}

	public static boolean isStorySleeping(UUID playerUuid) {
		return STORY.isSleeping(playerUuid);
	}

	public static void register() {
		STORY.register();
	}

	private static void finishSleep(MinecraftServer server, ServerPlayerEntity player) {
		IForm redForm = RegPlayerForms.getPlayerForm(FormIdentifiers.FAMILIAR_FOX_RED);
		if (redForm == null) return;
		// 起床即变：immediatelyTransform 瞬间换形态、不播放变身动画
		TransformManager.immediatelyTransform(player, redForm);
		MoonScarStoryState state = MoonScarStoryState.get(server);
		state.storyRedPlayers.add(player.getUuid());
		state.markDirty();
		World world = player.getWorld();
		player.sendMessage(
				Text.translatable("message.ssc_addon.moon_scar.become_red").formatted(Formatting.DARK_RED, Formatting.ITALIC),
				false);
		world.playSound(null, player.getX(), player.getY(), player.getZ(),
				SoundEvents.PARTICLE_SOUL_ESCAPE, SoundCategory.PLAYERS, 1.0F, 0.6F);
	}

	/**
	 * 月髓环触发：若玩家处于"剧情 red"，免费变回 sp 使魔（不消耗物品），任意时间地点均可。
	 *
	 * @return true 表示已处理（调用方应直接返回、不再走常规升级逻辑、不消耗物品）。
	 */
	public static boolean tryFreeRevertFromStoryRed(PlayerEntity player) {
		if (player.getWorld().isClient) return false;
		if (!(player instanceof ServerPlayerEntity sp)) return false;
		MinecraftServer server = sp.getServer();
		if (server == null) return false;

		MoonScarStoryState state = MoonScarStoryState.get(server);
		if (!state.storyRedPlayers.contains(sp.getUuid())) return false;

		if (!FormUtils.isFamiliarFoxRed(sp)) {
			// 标记与实际形态不一致（异常情况）：清理脏标记并放行常规逻辑，避免卡死
			state.storyRedPlayers.remove(sp.getUuid());
			state.markDirty();
			return false;
		}

		IForm spForm = RegPlayerForms.getPlayerForm(FormIdentifiers.FAMILIAR_FOX_SP);
		if (spForm == null) return false;

		// 月髓环免费变回 sp 使魔：带黑屏淡入淡出动画（原 handleDirectTransform(...,false)）
		TransformManager.startTransform(sp, spForm, null);
		state.storyRedPlayers.remove(sp.getUuid());
		state.markDirty();

		World world = sp.getWorld();
		sp.sendMessage(
				Text.translatable("message.ssc_addon.moon_scar.revert_sp").formatted(Formatting.GRAY, Formatting.ITALIC),
				false);
		world.playSound(null, sp.getX(), sp.getY(), sp.getZ(),
				SoundEvents.ENTITY_PLAYER_LEVELUP, SoundCategory.PLAYERS, 1.0F, 1.0F);
		return true;
	}
}
