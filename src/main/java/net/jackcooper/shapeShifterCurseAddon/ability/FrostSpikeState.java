package net.jackcooper.shapeShifterCurseAddon.ability;

import net.jackcooper.shapeShifterCurseAddon.item.FrostSpineCollarItem;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtList;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.PersistentState;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** 在主世界存档保存每枚冰锥的寿命和每个空槽的恢复进度。离线期间两者都暂停。 */
public final class FrostSpikeState extends PersistentState {
	public static final String KEY = "ssc_addon_frost_spike";
	private static final int MAX_INTERVAL = 200 + FrostSpineCollarItem.EXTRA_RECHARGE_TICKS; // 平衡表的基础间隔上限加项圈延时

	record Saved(int[] ages, int[] progress) {}

	final Map<UUID, Saved> thorns = new HashMap<>();

	public static FrostSpikeState get(MinecraftServer server) {
		return server.getOverworld().getPersistentStateManager().getOrCreate(
				FrostSpikeState::fromNbt,
				FrostSpikeState::new,
				KEY);
	}

	public static FrostSpikeState fromNbt(NbtCompound nbt) {
		FrostSpikeState s = new FrostSpikeState();
		NbtList players = nbt.getList("players", NbtElement.COMPOUND_TYPE);
		for (NbtElement e : players) {
			NbtCompound p = (NbtCompound) e;
			try {
				UUID uuid = UUID.fromString(p.getString("uuid"));
				int[] ages = new int[FrostSpikeManager.MAX_THORNS];
				int[] progress = new int[ages.length];
				for (int i = 0; i < ages.length; i++) {
					// 兼容只有 t0..t4 的旧存档。空槽未记录进度时从零开始。
					ages[i] = p.contains("t" + i, NbtElement.INT_TYPE) ? p.getInt("t" + i) : -1;
					int elapsed = p.getInt("r" + i);
					if (ages[i] < 0 && elapsed > 0 && elapsed < MAX_INTERVAL) progress[i] = elapsed;
				}
				s.thorns.put(uuid, new Saved(ages, progress));
			} catch (IllegalArgumentException ignored) {
				// 跳过非法 UUID，避免存档损坏导致加载失败
			}
		}
		return s;
	}

	@Override
	public NbtCompound writeNbt(NbtCompound nbt) {
		NbtList players = new NbtList();
		for (var en : thorns.entrySet()) {
			NbtCompound p = new NbtCompound();
			p.putString("uuid", en.getKey().toString());
			Saved saved = en.getValue();
			for (int i = 0; i < saved.ages.length; i++) {
				if (saved.ages[i] >= 0) p.putInt("t" + i, saved.ages[i]);
				else if (saved.progress[i] > 0) p.putInt("r" + i, saved.progress[i]);
			}
			players.add(p);
		}
		nbt.put("players", players);
		return nbt;
	}
}
