package net.jackcooper.shapeShifterCurseAddon.client;

import net.jackcooper.shapeShifterCurseAddon.SscAddon;
import net.jackcooper.shapeShifterCurseAddon.item.AllayJukeboxItem;
import net.jackcooper.shapeShifterCurseAddon.sound.AddonSoundRange;
import net.jackcooper.shapeShifterCurseAddon.ability.AllaySPJukebox;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.sound.EntityTrackingSoundInstance;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvent;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.jackcooper.shapeShifterCurseAddon.ability.ErosionBrandClientState;
import net.jackcooper.shapeShifterCurseAddon.ability.GoldenSandstormErosionBrand;
import net.jackcooper.shapeShifterCurseAddon.ability.MancianimaMarkClientState;
import net.jackcooper.shapeShifterCurseAddon.ability.MancianimaMarkManager;
import net.jackcooper.shapeShifterCurseAddon.client.evolution.EvolutionScreen;
import net.jackcooper.shapeShifterCurseAddon.client.renderer.CurseMarkIconRenderer;
import net.jackcooper.shapeShifterCurseAddon.client.renderer.TidalTetherBeamRenderer;
import net.jackcooper.shapeShifterCurseAddon.client.screen.WhitelistManageScreen;
import net.jackcooper.shapeShifterCurseAddon.network.FigurineRevealPacket;
import net.jackcooper.shapeShifterCurseAddon.network.SscAddonNetworking;
import net.jackcooper.shapeShifterCurseAddon.spell.SpellChannelManager;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

final class AddonClientPackets {
	private AddonClientPackets() {}

	// Stop the instance attached to this owner, never all records with the same sound ID.
	private static final Map<UUID, JukeboxSound> JUKEBOXES = new HashMap<>();

	private static final class JukeboxSound extends EntityTrackingSoundInstance {
		private static final float VOLUME = .25f;

		private JukeboxSound(SoundEvent event, PlayerEntity source, long seed) {
			super(AddonSoundRange.extend(event, VOLUME), SoundCategory.RECORDS, VOLUME, 1f, source, seed);
			repeat = true;
		}

		private void stop() {
			setDone();
			MinecraftClient.getInstance().getSoundManager().stop(this);
		}
	}

	static void stopJukebox(UUID owner) {
		var sound = JUKEBOXES.remove(owner);
		if (sound != null) sound.stop();
	}

	static void clearJukeboxes() {
		JUKEBOXES.values().forEach(JukeboxSound::stop);
		JUKEBOXES.clear();
	}

	static void registerJukebox() {
		ClientPlayNetworking.registerGlobalReceiver(AllaySPJukebox.MUSIC, (client, handler, buf, sender) -> {
			var dimension = buf.readIdentifier();
			int entityId = buf.readVarInt();
			UUID owner = buf.readUuid();
			int mode = buf.readByte();
			if (mode != -1 && mode != AllayJukeboxItem.MODE_SPEED && mode != AllayJukeboxItem.MODE_HEAL) return;
			long seed = mode < 0 ? 0 : buf.readLong();
			AbilityVisualLifecycle.receive(client, handler, dimension, () -> {
				if (mode < 0) {
					stopJukebox(owner);
					return;
				}
				if (!(client.world.getEntityById(entityId) instanceof PlayerEntity source)
						|| !source.getUuid().equals(owner)) return;
				stopJukebox(owner);
				var event = mode == AllayJukeboxItem.MODE_SPEED
						? SscAddon.ALLAY_SPEED_MUSIC_EVENT : SscAddon.ALLAY_HEAL_MUSIC_EVENT;
				var sound = new JukeboxSound(event, source, seed);
				JUKEBOXES.put(owner, sound);
				client.getSoundManager().play(sound);
			});
		});
	}

	static void registerDisconnectCleanup() {
		AbilityVisualLifecycle.onDisconnect((handler, client) -> {
			SpellChannelManager.setClientImmobile(null);
			ErosionBrandClientState.clear();
			MancianimaMarkClientState.clear();
			TidalTetherBeamRenderer.clear();
			CurseMarkIconRenderer.clear();
		});
	}

	static void registerTidalTether() {
		ClientPlayNetworking.registerGlobalReceiver(
				SscAddonNetworking.PACKET_TIDAL_TETHER,
				(client, handler, buf, responseSender) -> {
					int orbId = buf.readVarInt();
					int count = buf.readVarInt();
					if (count < 0 || count > 64) return;
					int[] ids = new int[count];
					for (int i = 0; i < count; i++) ids[i] = buf.readVarInt();
					client.execute(() -> {
						if (client.getNetworkHandler() != handler || client.world == null) return;
						TidalTetherBeamRenderer.update(orbId, ids, client.world.getTime() + 60);
					});
				});
	}

	static void registerSpiderSwing() {
		ClientPlayNetworking.registerGlobalReceiver(
				SscAddonNetworking.PACKET_SPIDER_MOON_WEAVER_SWING_STATE,
				(client, handler, buf, responseSender) -> {
					UUID uuid = buf.readUuid();
					boolean active = buf.readBoolean();
					double ax = buf.readDouble();
					double ay = buf.readDouble();
					double az = buf.readDouble();
					double ropeLen = buf.readDouble();
					int state = buf.readVarInt();
					boolean canExtend = buf.readBoolean();
					int tetherEntityId = buf.readInt();
					var dimension = buf.isReadable() ? buf.readIdentifier() : null;
					AbilityVisualLifecycle.receive(client, handler, dimension, () ->
							SpiderMoonWeaverSwingClient.onStateSync(uuid, active, ax, ay, az, ropeLen, state, canExtend, tetherEntityId));
				});
	}

	static void registerEvolutionResult() {
		ClientPlayNetworking.registerGlobalReceiver(
				SscAddonNetworking.PACKET_EVO_RESULT,
				(client, handler, buf, responseSender) -> {
					int request = buf.readVarInt();
					int status = buf.readUnsignedByte();
					client.execute(() -> {
						if (client.getNetworkHandler() != handler) return;
						if (client.currentScreen instanceof EvolutionScreen screen) {
							screen.onPurchaseResult(request, status);
						}
					});
				});
	}

	static void registerMarks() {
		// 注册侵蚀烙印 S2C 同步包接收器
		ClientPlayNetworking.registerGlobalReceiver(GoldenSandstormErosionBrand.PACKET_BRAND_SYNC, (client, handler, buf, responseSender) -> {
			int count = buf.readInt();
			if (count < 0 || count > 10000) return;
			Map<UUID, String> brands = readMarkColors(buf, count);
			// A brand belongs to the connection and keeps its lifetime across world changes.
			client.execute(() -> {
				if (client.getNetworkHandler() == handler && client.world != null) ErosionBrandClientState.update(brands);
			});
		});

		// 注册契灵标记 S2C 同步包接收器
		ClientPlayNetworking.registerGlobalReceiver(MancianimaMarkManager.PACKET_MARK_SYNC, (client, handler, buf, responseSender) -> {
			int count = buf.readInt();
			if (count < 0 || count > 10000) return;
			Map<UUID, String> marks = readMarkColors(buf, count);
			int stageTicks = buf.readableBytes() >= Integer.BYTES
					? Math.max(0, Math.min(600, buf.readInt())) : 0;
			var dimension = buf.isReadable() ? buf.readIdentifier() : null;
			AbilityVisualLifecycle.receive(client, handler, dimension, () -> {
				MancianimaMarkClientState.update(marks);
				MancianimaMarkClientState.setStageEndTick(marks.isEmpty() ? 0 : client.world.getTime() + stageTicks);
			});
		});
	}

	private static Map<UUID, String> readMarkColors(PacketByteBuf buf, int count) {
		Map<UUID, String> colors = new HashMap<>();
		for (int i = 0; i < count; i++) {
			colors.put(buf.readUuid(), buf.readString());
		}
		return colors;
	}

	static void registerAbilityStates() {
		// 风灵「疾风连爪」：接收爪击阶段+准星条进度，更新客户端镜像
		ClientPlayNetworking.registerGlobalReceiver(SscAddonNetworking.PACKET_CLAW_STATE, (client, handler, buf, responseSender) -> {
			int phase = buf.readInt();
			float progress = buf.readFloat();
			boolean timed = buf.isReadable();
			float step = timed ? buf.readFloat() : 0;
			long serverTime = timed ? buf.readLong() : 0;
			var dimension = timed ? buf.readIdentifier() : null;
			int entityId = buf.isReadable() ? buf.readVarInt() : -1;
			AbilityVisualLifecycle.receiveOwner(client, handler, dimension, entityId,
					() -> ClawClientState.update(phase, progress, step, serverTime));
		});

		// 风灵「风之冲刺」：接收阶段+目标悬浮Y，更新客户端镜像（驱动悬浮期绿色落点预览）
		ClientPlayNetworking.registerGlobalReceiver(SscAddonNetworking.PACKET_DASH_STATE, (client, handler, buf, responseSender) -> {
			int phase = buf.readInt();
			double targetY = buf.readDouble();
			double range = buf.readableBytes() >= 16 ? buf.readDouble() : 16.0;
			double radius = buf.readableBytes() >= 8 ? buf.readDouble() : 3.0;
			var dimension = buf.isReadable() ? buf.readIdentifier() : null;
			int entityId = buf.isReadable() ? buf.readVarInt() : -1;
			int hoverElapsed = buf.isReadable() ? buf.readVarInt() : -1;
			AbilityVisualLifecycle.receiveOwner(client, handler, dimension, entityId,
					() -> DashClientState.update(phase, targetY, range, radius, hoverElapsed));
		});

		// 朔望「灵跃闪身」：接收第 2 段窗口时长（>0 开启倒数锚，0 关闭），驱动次技能辅助栏
		ClientPlayNetworking.registerGlobalReceiver(SscAddonNetworking.PACKET_NOVA_LEAP_WINDOW, (client, handler, buf, responseSender) -> {
			int windowTicks = buf.readVarInt();
			var dimension = buf.isReadable() ? buf.readIdentifier() : null;
			int entityId = buf.isReadable() ? buf.readVarInt() : -1;
			int totalTicks = buf.isReadable() ? buf.readVarInt() : windowTicks;
			AbilityVisualLifecycle.receiveOwner(client, handler, dimension, entityId,
					() -> NovaLeapClientState.update(windowTicks, totalTicks, client.world.getTime()));
		});

		// 堕落悦灵「召唤恼鬼」：接收召唤物存活窗口（>0 开启倒数锚，0 关闭），驱动主技能辅助栏
		ClientPlayNetworking.registerGlobalReceiver(SscAddonNetworking.PACKET_FALLEN_ALLAY_VEX_WINDOW, (client, handler, buf, responseSender) -> {
			int windowTicks = buf.readVarInt();
			var dimension = buf.isReadable() ? buf.readIdentifier() : null;
			int entityId = buf.isReadable() ? buf.readVarInt() : -1;
			AbilityVisualLifecycle.receiveOwner(client, handler, dimension, entityId,
					() -> FallenAllayVexClientState.update(windowTicks, client.world.getTime()));
		});

		// 进化美西螈「投掷水矛」蓄力期手持水矛渲染状态（主机 + 客机一致）
		ClientPlayNetworking.registerGlobalReceiver(SscAddonNetworking.PACKET_SPEAR_CHARGE_STATE, (client, handler, buf, responseSender) -> {
			UUID id = buf.readUuid();
			boolean charging = buf.readBoolean();
			var dimension = buf.isReadable() ? buf.readIdentifier() : null;

			AbilityVisualLifecycle.receive(client, handler, dimension,
					() -> UpgradeAxolotlSpearRenderState.set(id, charging));
		});

		// 寒棘狐主技能蓄力状态（事件级）：客户端本地自算下个冰锥位汇聚流（零网络粒子包）
		ClientPlayNetworking.registerGlobalReceiver(SscAddonNetworking.PACKET_FROST_SPIKE_CHARGE_STATE, (client, handler, buf, responseSender) -> {
			UUID id = buf.readUuid();
			boolean charging = buf.readBoolean();
			var dimension = buf.isReadable() ? buf.readIdentifier() : null;
			AbilityVisualLifecycle.receive(client, handler, dimension,
					() -> FrostSpikeChargeClientState.setCharging(id, charging));
		});
	}

	static void registerScreenAndDebugPackets() {
		ClientPlayNetworking.registerGlobalReceiver(FigurineRevealPacket.ID, (client, handler, buf, sender) -> {
			FigurineRevealPacket packet = FigurineRevealPacket.read(buf);
			if (packet == null) return;
			var world = client.world;
			var player = client.player;
			client.execute(() -> {
				if (client.getNetworkHandler() != handler || !handler.getConnection().isOpen()) return;
				Runnable closed = () -> {
					if (client.getNetworkHandler() != handler || !handler.getConnection().isOpen()) return;
					PacketByteBuf receipt = PacketByteBufs.create();
					receipt.writeUuid(packet.openingId());
					sender.sendPacket(FigurineRevealPacket.CLOSED, receipt);
				};
				if (client.world != world || client.player != player) closed.run();
				else FigurineRevealScreen.show(packet, closed);
			});
		});

		// 注册白名单 GUI S2C 同步包接收器：收到后打开/刷新 WhitelistManageScreen
		ClientPlayNetworking.registerGlobalReceiver(SscAddonNetworking.PACKET_WHITELIST_GUI_SYNC, (client, handler, buf, responseSender) -> {
			boolean customMode = buf.readBoolean();
			int playerCount = buf.readInt();
			if (playerCount < 0 || playerCount > 10000) return;
			Set<UUID> players = new HashSet<>();
			for (int i = 0; i < playerCount; i++) players.add(buf.readUuid());
			int mobCount = buf.readInt();
			if (mobCount < 0 || mobCount > 10000) return;
			List<WhitelistManageScreen.MobEntry> mobs = new ArrayList<>();
			for (int i = 0; i < mobCount; i++) {
				UUID u = buf.readUuid();
				String typeId = buf.readString();
				mobs.add(new WhitelistManageScreen.MobEntry(u, typeId.isEmpty() ? null : typeId));
			}
			if (buf.isReadable()) {
				int fixed = buf.readUnsignedByte();
				if (fixed > 3 || Integer.bitCount(fixed) > mobs.size() || buf.isReadable()) return;
				if ((fixed & 1) != 0) mobs.set(0, mobs.get(0).fixed("mother"));
				int fatherSlot = fixed & 1;
				if ((fixed & 2) != 0) mobs.set(fatherSlot, mobs.get(fatherSlot).fixed("father"));
			}
			client.execute(() -> {
				if (client.getNetworkHandler() != handler) return;
				if (client.currentScreen instanceof WhitelistManageScreen screen) {
					screen.updateState(players, customMode, mobs);
				} else {
					client.setScreen(new WhitelistManageScreen(players, customMode, mobs));
				}
			});
		});

		ClientPlayNetworking.registerGlobalReceiver(SscAddonNetworking.PACKET_WHITELIST_REMOVED, (client, handler, buf, responseSender) -> {
			if (buf.readableBytes() != 2 * Long.BYTES) return;
			UUID id = buf.readUuid();
			client.execute(() -> {
				if (client.getNetworkHandler() == handler && client.currentScreen instanceof WhitelistManageScreen screen) {
					screen.removeEntry(id);
				}
			});
		});

		// 灵能宝珠转职：服务端通知打开「转职选择形态」界面（jackcooper 独立类，当前形态灰显不可选）
		ClientPlayNetworking.registerGlobalReceiver(SscAddonNetworking.PACKET_OPEN_JOB_CHANGE, (client, handler, buf, responseSender) -> {
			client.execute(() -> {
				if (client.getNetworkHandler() == handler) client.setScreen(
						new JobChangeSelectScreen());
			});
		});

		// 动画调试记录开关：/ssc_addon debug anim 指令触发，客户端切换本地日志记录
		ClientPlayNetworking.registerGlobalReceiver(SscAddonNetworking.PACKET_ANIM_DEBUG_TOGGLE, (client, handler, buf, responseSender) -> {
			client.execute(() -> {
				if (client.getNetworkHandler() != handler) return;
				boolean now = SpiderMoonWeaverAnimDebugHud.toggleRecording();
				if (client.player != null) {
					client.player.sendMessage(Text.translatable(
							now ? "message.ssc_addon.anim_debug.on" : "message.ssc_addon.anim_debug.off")
							.formatted(now ? Formatting.GREEN : Formatting.RED), true);
				}
			});
		});
	}
}
