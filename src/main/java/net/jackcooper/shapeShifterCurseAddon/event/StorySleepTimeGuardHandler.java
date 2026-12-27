package net.jackcooper.shapeShifterCurseAddon.event;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.BiConsumer;
import java.util.function.Function;
import java.util.function.Predicate;
import net.fabricmc.fabric.api.entity.event.v1.EntitySleepEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;
import net.minecraft.world.PersistentState;
import net.onixary.shapeShifterCurseFabric.cursed_moon.CursedMoon;

/** 统一推进剧情睡眠。每个故事保留自己的进度、提示存档和变身处理。 */
public final class StorySleepTimeGuardHandler {
	private static final int TIP_INTERVAL = 20;
	private static final int SLEEP_DURATION = 100;
	private static final List<Story<?>> STORIES = new ArrayList<>(2);
	private static int activeSleeps;

	private StorySleepTimeGuardHandler() {}

	/** 保留原版跳夜事件在初始化器中的独立注册位置。 */
	public static void register() {
		EntitySleepEvents.ALLOW_RESETTING_TIME.register(player -> !isStorySleeping(player.getUuid()));
	}

	public static boolean isStorySleeping(UUID player) {
		if (activeSleeps == 0) return false;
		for (int i = 0; i < STORIES.size(); i++) {
			if (STORIES.get(i).isSleeping(player)) return true;
		}
		return false;
	}

	private static void registerSleepEvents() {
		EntitySleepEvents.START_SLEEPING.register((entity, pos) -> {
			if (!(entity instanceof ServerPlayerEntity player) || player.getWorld().isClient) return;
			for (Story<?> story : STORIES) {
				if (story.eligible(player) && CursedMoon.isCursedMoonDay(player.getWorld())
						&& CursedMoon.isNight(player.getWorld())
						&& story.sleeping.putIfAbsent(player.getUuid(), 0) == null) activeSleeps++;
			}
		});
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			boolean tips = server.getTicks() % TIP_INTERVAL == 0;
			if (activeSleeps == 0 && !tips) return;
			// 保持两个原回调的先后关系。先完成月痕计时与全员提示，再处理潮汐。
			for (int i = 0; i < STORIES.size(); i++) {
				Story<?> story = STORIES.get(i);
				if (!story.sleeping.isEmpty()) story.advance(server);
				if (tips) story.sendTips(server);
			}
		});
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
			for (Story<?> story : STORIES) story.sleeping.clear();
			activeSleeps = 0;
		});
	}

	public static final class Story<S extends PersistentState> {
		private final Identifier advancement;
		private final Predicate<ServerPlayerEntity> matches;
		private final Function<MinecraftServer, S> state;
		private final Function<S, Set<UUID>> tipped;
		private final String message;
		private final Formatting color;
		private final BiConsumer<MinecraftServer, ServerPlayerEntity> finish;
		private final Map<UUID, Integer> sleeping = new HashMap<>();

		public Story(Identifier advancement, Predicate<ServerPlayerEntity> matches,
				Function<MinecraftServer, S> state, Function<S, Set<UUID>> tipped,
				String message, Formatting color, BiConsumer<MinecraftServer, ServerPlayerEntity> finish) {
			this.advancement = advancement;
			this.matches = matches;
			this.state = state;
			this.tipped = tipped;
			this.message = message;
			this.color = color;
			this.finish = finish;
		}

		public void register() {
			if (STORIES.contains(this)) return;
			if (STORIES.isEmpty()) registerSleepEvents();
			STORIES.add(this);
		}

		public boolean isSleeping(UUID player) {
			return sleeping.containsKey(player);
		}

		private boolean eligible(ServerPlayerEntity player) {
			if (!matches.test(player)) return false;
			MinecraftServer server = player.getServer();
			if (server == null) return false;
			var required = server.getAdvancementLoader().get(advancement);
			return required != null && player.getAdvancementTracker().getProgress(required).isDone();
		}

		private void sendTips(MinecraftServer server) {
			S save = state.apply(server);
			Set<UUID> seen = tipped.apply(save);
			for (ServerPlayerEntity player : server.getPlayerManager().getPlayerList()) {
				UUID id = player.getUuid();
				if (seen.contains(id) || !eligible(player)) continue;
				player.sendMessage(Text.translatable(message).formatted(color, Formatting.ITALIC), false);
				seen.add(id);
				save.markDirty();
			}
		}

		private void advance(MinecraftServer server) {
			var iterator = sleeping.entrySet().iterator();
			while (iterator.hasNext()) {
				var entry = iterator.next();
				ServerPlayerEntity player = server.getPlayerManager().getPlayer(entry.getKey());
				boolean asleep = player != null && player.isSleeping();
				int elapsed = entry.getValue() + 1;
				if (asleep && elapsed < SLEEP_DURATION) {
					entry.setValue(elapsed);
					continue;
				}
				// 先解除唤醒拦截，再主动叫醒。离线、提前下床或期间换形均不能获得剧情变身。
				iterator.remove();
				activeSleeps--;
				if (!asleep) continue;
				player.wakeUp(true, true);
				if (matches.test(player)) finish.accept(server, player);
			}
		}
	}
}
