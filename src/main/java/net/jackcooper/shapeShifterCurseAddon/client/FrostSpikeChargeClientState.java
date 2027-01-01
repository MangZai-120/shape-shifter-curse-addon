package net.jackcooper.shapeShifterCurseAddon.client;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.jackcooper.shapeShifterCurseAddon.ability.FrostSpikeManager;
import net.jackcooper.shapeShifterCurseAddon.client.particle.FirstPersonParticles;
import net.jackcooper.shapeShifterCurseAddon.entity.FrostArrayEntity;
import net.jackcooper.shapeShifterCurseAddon.entity.FrostThornEntity;
import net.jackcooper.shapeShifterCurseAddon.network.FrostThornSync;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.player.PlayerEntity;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** 自动凝聚沿用原冰刺的汇聚粒子。每格只在实际从凝聚变为就绪时播放成形特效。 */
@Environment(EnvType.CLIENT)
public final class FrostSpikeChargeClientState {
	private static final int WAVE_PARTICLES = 18;
	private static final int FINISH_TICKS = 20;
	private static final Map<UUID, FrostSpikeChargeClientState> ACTIVE = new HashMap<>();

	private int growing;
	private final int[] finishing = new int[FrostSpikeManager.MAX_THORNS];

	private FrostSpikeChargeClientState() {}

	static void register() {
		ClientPlayNetworking.registerGlobalReceiver(FrostThornSync.GROWTH, (client, handler, buf, sender) -> {
			var dimension = buf.readIdentifier();
			UUID owner = buf.readUuid();
			if (buf.readableBytes() != 2) return;
			int growing = buf.readUnsignedByte();
			int ready = buf.readUnsignedByte();
			if (((growing | ready) & ~FrostThornSync.SLOT_MASK) != 0 || (growing & ready) != 0) return;
			AbilityVisualLifecycle.receive(client, handler, dimension, () -> update(owner, growing, ready));
		});
		ClientTickEvents.END_WORLD_TICK.register(FrostSpikeChargeClientState::tick);
	}

	static void update(UUID owner, int growing, int ready) {
		var state = ACTIVE.get(owner);
		if (state == null) {
			if (growing == 0) return;
			state = new FrostSpikeChargeClientState();
			ACTIVE.put(owner, state);
		}
		for (int slot = 0; slot < state.finishing.length; slot++) {
			int bit = 1 << slot;
			if ((ready & bit) == 0) state.finishing[slot] = 0;
			else if ((state.growing & bit) != 0) state.finishing[slot] = FINISH_TICKS;
		}
		state.growing = growing;
	}

	static void remove(UUID owner) {
		ACTIVE.remove(owner);
	}

	static void clear() {
		ACTIVE.clear();
	}

	private static void tick(ClientWorld world) {
		if (ACTIVE.isEmpty()) return;
		var entries = ACTIVE.entrySet().iterator();
		while (entries.hasNext()) {
			var entry = entries.next();
			PlayerEntity player = world.getPlayerByUuid(entry.getKey());
			var state = entry.getValue();
			if (player == null || !player.isAlive() || player.isSpectator() || !state.active()) {
				entries.remove();
				continue;
			}
			FirstPersonParticles.emit(entry.getKey(), () -> state.emit(world, player));
		}
	}

	private boolean active() {
		if (growing != 0) return true;
		for (int ticks : finishing) if (ticks > 0) return true;
		return false;
	}

	private void emit(ClientWorld world, PlayerEntity player) {
		// 仍是每四刻一波。多个空槽平分原来的粒子总量，避免五格同时补充时遮挡视野。
		int remaining = world.getTime() % 4 == 0 ? Integer.bitCount(growing) : 0;
		int particles = WAVE_PARTICLES;
		for (int slot = 0; slot < finishing.length; slot++) {
			int count;
			if (remaining > 0 && (growing & (1 << slot)) != 0) {
				count = particles / remaining;
				particles -= count;
				remaining--;
			} else if (finishing[slot] > 0) {
				finishing[slot]--;
				count = 2;
			} else continue;
			FrostArrayEntity.spawnInwardIceClient(world, world.random, FrostThornEntity.hoverTarget(player, slot), count);
		}
	}
}
