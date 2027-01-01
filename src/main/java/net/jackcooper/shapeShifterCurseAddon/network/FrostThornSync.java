/*
 * Copyright (c) 2027 MangZai-120
 * This file is part of the "shape shifter curse addon" project.
 * SPDX-License-Identifier: LicenseRef-AGPLNC-1.0
 */
package net.jackcooper.shapeShifterCurseAddon.network;

import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.jackcooper.shapeShifterCurseAddon.ability.FrostSpikeManager;
import net.jackcooper.shapeShifterCurseAddon.entity.FrostThornEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Identifier;

/** 本人接收恢复进度，观察者只接收汇聚和成形的槽位，粒子由各客户端生成。 */
public final class FrostThornSync {
	public static final Identifier ID = new Identifier("ssc_addon", "frost_thorn_slots");
	public static final Identifier GROWTH = new Identifier("ssc_addon", "frost_thorn_growth");
	// 低五位为可用冰锥，第六位表示全部恢复计时暂停。
	public static final int PAUSED = 1 << FrostSpikeManager.MAX_THORNS;
	public static final int SLOT_MASK = PAUSED - 1;
	private int ownerId = -1;
	private int lastFlags = -1;
	private int recoveringSlots;
	private int duration;

	public void update(ServerPlayerEntity player, FrostThornEntity[] slots, int[] progress, int interval, boolean paused) {
		int flags = paused ? PAUSED : 0;
		int recovering = 0;
		boolean started = false;
		for (int i = 0; i < slots.length; i++) {
			if (slots[i] != null) flags |= 1 << i;
			else if (progress[i] > 0) {
				recovering |= 1 << i;
				// 同一刻回补又射出时，空槽集合没变，但该槽必须从头计时。
				if (!paused && progress[i] == 1) started = true;
			}
		}
		if (recovering == 0) interval = 0;
		if (!started && ownerId == player.getId() && flags == lastFlags
				&& recovering == recoveringSlots && interval == duration) return;
		int growing = paused ? 0 : recovering;
		if (growing != growingSlots() || (lastFlags & SLOT_MASK) != (flags & SLOT_MASK)) {
			broadcastGrowth(player, growing, flags & SLOT_MASK);
		}
		ownerId = send(player, flags, interval, progress) ? player.getId() : -1;
		lastFlags = flags;
		recoveringSlots = recovering;
		duration = interval;
	}

	private int growingSlots() {
		return (lastFlags & PAUSED) == 0 ? recoveringSlots : 0;
	}

	public void syncGrowthTo(ServerPlayerEntity player, ServerPlayerEntity observer) {
		int growing = growingSlots();
		if (growing != 0) sendGrowth(player, observer, growing, lastFlags & SLOT_MASK);
	}

	private static void broadcastGrowth(ServerPlayerEntity player, int growing, int ready) {
		for (ServerPlayerEntity observer : PlayerLookup.tracking(player)) {
			sendGrowth(player, observer, growing, ready);
		}
	}

	private static void sendGrowth(ServerPlayerEntity player, ServerPlayerEntity observer, int growing, int ready) {
		if (player == observer || !ServerPlayNetworking.canSend(observer, GROWTH)) return;
		var buf = PacketByteBufs.create();
		buf.writeIdentifier(player.getWorld().getRegistryKey().getValue());
		buf.writeUuid(player.getUuid());
		buf.writeByte(growing);
		buf.writeByte(ready);
		ServerPlayNetworking.send(observer, GROWTH, buf);
	}

	public static void clear(ServerPlayerEntity player) {
		broadcastGrowth(player, 0, 0);
		send(player, 0, 0, new int[0]);
	}

	private static boolean send(ServerPlayerEntity player, int flags, int interval, int[] progress) {
		if (player.networkHandler == null || !player.networkHandler.isConnectionOpen()
				|| !ServerPlayNetworking.canSend(player, ID)) return false;
		var buf = PacketByteBufs.create();
		buf.writeIdentifier(player.getWorld().getRegistryKey().getValue());
		buf.writeVarInt(player.getId());
		buf.writeByte(flags);
		// 平衡表基础间隔至多 200 刻，项圈附加 40 刻，每格的进度用一个字节即可。
		buf.writeByte(interval);
		for (int i = 0; i < FrostSpikeManager.MAX_THORNS; i++) {
			buf.writeByte(i < progress.length ? Math.min(progress[i], interval) : 0);
		}
		ServerPlayNetworking.send(player, ID, buf);
		return true;
	}
}
