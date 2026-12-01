package net.jackcooper.shapeShifterCurseAddon.story;

import net.jackcooper.shapeShifterCurseAddon.util.UuidStringList;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.PersistentState;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/**
 * 「月痕之力」剧情链的持久化存储（attach 到主世界 dat），跨重连 / 死亡重生 / 重启服务器均保留。
 * <ul>
 *     <li>storyRedPlayers：当前处于"剧情触发的 red 形态"的玩家，可用月髓环随时免费变回 sp 使魔。</li>
 *     <li>tippedPlayers：已收到过"月痕之力"低语提示的玩家（每名玩家仅提示一次）。</li>
 * </ul>
 */
public final class MoonScarStoryState extends PersistentState {
	public static final String KEY = "ssc_addon_moon_scar_story";

	public final Set<UUID> storyRedPlayers = new HashSet<>();
	public final Set<UUID> tippedPlayers = new HashSet<>();

	public static MoonScarStoryState get(MinecraftServer server) {
		return server.getOverworld().getPersistentStateManager().getOrCreate(
				MoonScarStoryState::fromNbt,
				MoonScarStoryState::new,
				KEY);
	}

	public static MoonScarStoryState fromNbt(NbtCompound nbt) {
		MoonScarStoryState s = new MoonScarStoryState();
		UuidStringList.read(nbt, "story_red", s.storyRedPlayers);
		UuidStringList.read(nbt, "tipped", s.tippedPlayers);
		return s;
	}

	@Override
	public NbtCompound writeNbt(NbtCompound nbt) {
		UuidStringList.write(nbt, "story_red", storyRedPlayers);
		UuidStringList.write(nbt, "tipped", tippedPlayers);
		return nbt;
	}
}
