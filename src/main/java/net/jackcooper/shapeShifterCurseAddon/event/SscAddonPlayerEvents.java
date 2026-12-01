package net.jackcooper.shapeShifterCurseAddon.event;

import io.github.apace100.apoli.component.PowerHolderComponent;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.text.ClickEvent;
import net.minecraft.text.MutableText;
import net.minecraft.text.Style;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.onixary.shapeShifterCurseFabric.additional_power.VirtualTotemPower;
import net.jackcooper.shapeShifterCurseAddon.SscAddon;
import net.jackcooper.shapeShifterCurseAddon.ability.AllaySPJukebox;
import net.jackcooper.shapeShifterCurseAddon.ability.AllaySPTotem;
import net.jackcooper.shapeShifterCurseAddon.ability.AnubisWolfSpDeathDomain;
import net.jackcooper.shapeShifterCurseAddon.ability.AnubisWolfSpSummonWolves;
import net.jackcooper.shapeShifterCurseAddon.ability.GoldenSandstormErosionBrand;
import net.jackcooper.shapeShifterCurseAddon.ability.GoldenSandstormRegen;
import net.jackcooper.shapeShifterCurseAddon.ability.GoldenSandstormWitherSand;
import net.jackcooper.shapeShifterCurseAddon.ability.SnowFoxSpFrostStorm;
import net.jackcooper.shapeShifterCurseAddon.ability.SnowFoxSpMeleeAbility;
import net.jackcooper.shapeShifterCurseAddon.ability.SnowFoxSpTeleportAttack;
import net.jackcooper.shapeShifterCurseAddon.item.ErosionSandPrismItem;
import net.jackcooper.shapeShifterCurseAddon.item.WitheredSandRingItem;
import net.jackcooper.shapeShifterCurseAddon.util.FormUtils;
import net.jackcooper.shapeShifterCurseAddon.util.UndeadNeutralState;
import java.util.Locale;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.fabricmc.fabric.api.networking.v1.EntityTrackingEvents;
import net.jackcooper.shapeShifterCurseAddon.ability.AxolotlWaterSpurtHandler;
import net.jackcooper.shapeShifterCurseAddon.ability.FluorescentLaserManager;
import net.jackcooper.shapeShifterCurseAddon.ability.FluorescentTidalManager;
import net.jackcooper.shapeShifterCurseAddon.ability.FrostArmorManager;
import net.jackcooper.shapeShifterCurseAddon.ability.JumpKillManager;
import net.jackcooper.shapeShifterCurseAddon.ability.MancianimaMarkManager;
import net.jackcooper.shapeShifterCurseAddon.ability.MancianimaPassive;
import net.jackcooper.shapeShifterCurseAddon.ability.NightmareDreamManager;
import net.jackcooper.shapeShifterCurseAddon.ability.NightmareFearManager;
import net.jackcooper.shapeShifterCurseAddon.ability.VenomSkillManager;
import net.jackcooper.shapeShifterCurseAddon.ability.VortexChargeManager;
import net.jackcooper.shapeShifterCurseAddon.ability.VortexGuideManager;
import net.jackcooper.shapeShifterCurseAddon.ability.WaterSpearLeapManager;
import net.jackcooper.shapeShifterCurseAddon.ability.WildCatPaceManager;
import net.jackcooper.shapeShifterCurseAddon.ability.WindDashManager;
import net.jackcooper.shapeShifterCurseAddon.ability.WindSpiritClawManager;
import net.jackcooper.shapeShifterCurseAddon.ability.WindSpiritLandingSurgeManager;
import net.jackcooper.shapeShifterCurseAddon.action.SscAddonActions;
import net.jackcooper.shapeShifterCurseAddon.balance.BalanceIntegration;
import net.jackcooper.shapeShifterCurseAddon.cooldown.SkillCastManager;
import net.jackcooper.shapeShifterCurseAddon.network.SscAddonNetworking;
import net.jackcooper.shapeShifterCurseAddon.util.StaleManaCleaner;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayNetworkHandler;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.ActionResult;
import net.minecraft.util.TypedActionResult;
import net.onixary.shapeShifterCurseFabric.player_form.utils.RegPlayerFormComponent;

/**
 * SSCA 玩家生命周期事件注册（从 SscAddon.registerPlayerEventHandlers 拆分而来）：
 * - 重生后清理特定物品冷却 + SP阿努比斯亡灵不死冷却
 * - 首次进入世界的欢迎消息（延迟按语言发送）
 * - 客机开始追踪玩家时补发形态组件（修复远程玩家显示原版模型）
 * - 进化美西螈投掷水矛蓄力期禁交互
 * - 断线时清理各技能静态状态 Map
 */
public final class SscAddonPlayerEvents {

	private SscAddonPlayerEvents() {}

	public static void register() {
		// 兜底：玩家加入服务器时清理孤儿 mana 数据，修复老存档残留导致能量条不消失的 bug
		StaleManaCleaner.register();

		ServerPlayerEvents.AFTER_RESPAWN.register((oldPlayer, newPlayer, alive) -> {
			if (!alive) {
				newPlayer.getItemCooldownManager().remove(SscAddon.LIFESAVING_CAT_TAIL);
				newPlayer.getItemCooldownManager().remove(SscAddon.PHANTOM_BELL);

				// SP阿努比斯之狼：死亡后重置亡灵不死被动冷却
				if (FormUtils.isAnubisWolfSP(newPlayer)) {
					for (VirtualTotemPower power : PowerHolderComponent.getPowers(newPlayer, VirtualTotemPower.class)) {
						if (power.getRemainingTicks() > 0) {
							power.modify(-power.getRemainingTicks());
							PowerHolderComponent.syncPower(newPlayer, power.getType());
						}
					}
				}
			}
		});

		// 玩家首次进入世界时发送欢迎消息（延迟3秒，等待客户端语言设置到达服务端后根据语言发送对应文本）
		ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
            SkillCastManager.get(handler.player.getServerWorld())
                    .onPlayerJoined(handler.player.getUuid(), server.getOverworld().getTime());
			var player = handler.player;
			// balance 数据包数值（阶段 3）：登录即推送权威快照（未 ACK 前服务端就绪门控拒新施法）
			server.execute(() -> BalanceIntegration.onPlayerReady(player));
			// 重连/换维度回归后：强制把契灵标记 + 金沙岚侵蚀印记状态重新同步给客户端，
			// 避免重连后客户端 HUD/渲染缓存为空，直到下一次状态变更才被动恢复。
			server.execute(() -> {
				try { MancianimaMarkManager.resyncToPlayer(player); } catch (Throwable ignored) {}
				try { GoldenSandstormErosionBrand.resyncToPlayer(player); } catch (Throwable ignored) {}
			});
			String welcomeTag = "ssc_addon_welcomed";
			if (!player.getCommandTags().contains(welcomeTag)) {
				player.addCommandTag(welcomeTag);
				final UUID playerUuid = player.getUuid();
				CompletableFuture.delayedExecutor(3, TimeUnit.SECONDS)
						.execute(() -> {
							// 3 秒延迟到达时服务端可能已关闭/重启 —— 防御性检查，避免 IllegalStateException
							if (!server.isRunning()) return;
							server.execute(() -> {
							var p = server.getPlayerManager().getPlayer(playerUuid);
							if (p == null) return;
							String url = "https://github.com/MangZai-120/shape-shifter-curse-addon/issues";
							String wikiUrl = "https://www.mcmod.cn/class/24327.html";
							// 根据玩家客户端语言选择显示文本
							String lang = SscAddon.PLAYER_LANGUAGES.getOrDefault(playerUuid, "en_us");
							boolean isChinese = lang.toLowerCase(Locale.ROOT).startsWith("zh");
							MutableText githubLink = Text.literal(url)
									.setStyle(Style.EMPTY
											.withColor(Formatting.AQUA)
											.withUnderline(true)
											.withClickEvent(new ClickEvent(ClickEvent.Action.OPEN_URL, url)));
							MutableText wikiLink = Text.literal(wikiUrl)
									.setStyle(Style.EMPTY
											.withColor(Formatting.AQUA)
											.withUnderline(true)
											.withClickEvent(new ClickEvent(ClickEvent.Action.OPEN_URL, wikiUrl)));
							if (isChinese) {
								// 第一行：欢迎+百科链接+bug说明+GitHub链接+崩溃说明
								p.sendMessage(Text.empty()
										.append(Text.literal("欢迎游玩幻形者诅咒扩展，游玩教程在MC百科上：").formatted(Formatting.GOLD))
										.append(wikiLink)
										.append(Text.literal("。由于作者水平有限，模组难免会有bug，如有bug请将日志发到GitHub上：").formatted(Formatting.GOLD))
										.append(githubLink)
										.append(Text.literal("；若后续更新版本导致崩溃请将崩溃日志以及必要信息文件发到模组的GitHub上，谢谢！").formatted(Formatting.GOLD)));
								// 第二行：请不要只发送照片（蓄意空格）
								p.sendMessage(Text.literal("请 不 要 只 发 送 照 片 过 来 谢 谢！").formatted(Formatting.RED));
								// 第三行：ps提示
								p.sendMessage(Text.literal("ps：此对话只显示这一次").formatted(Formatting.GRAY));
							} else {
								p.sendMessage(Text.empty()
										.append(Text.literal("Welcome to Shape Shifter's Curse Addon! Tutorial is available on MCMOD Wiki: ").formatted(Formatting.GOLD))
										.append(wikiLink)
										.append(Text.literal(". Due to the author's limited expertise, the mod may have bugs. If you encounter any, please submit your logs on GitHub: ").formatted(Formatting.GOLD))
										.append(githubLink)
										.append(Text.literal("; If a future update causes a crash, please submit the crash log and necessary info files to the mod's GitHub, thank you!").formatted(Formatting.GOLD)));
								p.sendMessage(Text.literal("Please do NOT only send screenshots, thank you!").formatted(Formatting.RED));
								p.sendMessage(Text.literal("PS: This message will only be shown once.").formatted(Formatting.GRAY));
							}
							});
						});
			}
		});

		// #13 修复：后加入的客机看「先在场玩家(含主机)」是 vanilla 玩家模型而非形态模型。
		// 根因：主包 PlayerFormComponent 是 Cardinal Components 的「玩家组件」(registerForPlayers)，
		// CCA 只在玩家「自己登录」时做一次初始同步，不会在其它玩家开始追踪该玩家时自动补发，
		// 导致新观察者追踪到先在场玩家时拿不到其形态数据，于是渲染成原版模型。
		// 方案：监听实体「开始追踪」事件——任一玩家开始追踪另一名玩家时，对被追踪玩家重发其形态组件，
		// 让新观察者(以及跨维度/远距离重新进入视野的玩家)及时拿到正确形态。
		EntityTrackingEvents.START_TRACKING.register((trackedEntity, player) -> {
			if (trackedEntity instanceof ServerPlayerEntity tracked) {
				try {
					RegPlayerFormComponent.PLAYER_FORM.sync(tracked);
				} catch (Throwable ignored) {
					// 极端时序下组件容器可能尚未就绪，忽略即可，下次状态变更会自动同步
				}
			}
		});

		// 进化美西螈「投掷水矛」蓄力期：服务端禁用右键放置方块 / 使用方块与物品（蓄力时不能做其它交互）
		UseBlockCallback.EVENT.register((player, world, hand, hitResult) -> {
			if (!world.isClient && WaterSpearLeapManager.isCharging(player.getUuid())) {
				return ActionResult.FAIL;
			}
			return ActionResult.PASS;
		});
		UseItemCallback.EVENT.register((player, world, hand) -> {
			if (!world.isClient && WaterSpearLeapManager.isCharging(player.getUuid())) {
				return TypedActionResult.fail(player.getStackInHand(hand));
			}
			return TypedActionResult.pass(player.getStackInHand(hand));
		});


		// 玩家断线时清理所有静态状态Map，防止内存泄漏和重连后状态错乱
		PlayerSessionCleanup.register((handler, server) ->
                server.execute(() -> cleanupDisconnectedPlayer(handler, server)));
    }

    /** Fabric can fire channelInactive on Netty; never clean world/UUID state from that thread. */
    private static void cleanupDisconnectedPlayer(ServerPlayNetworkHandler handler,
                                                  MinecraftServer server) {
            UUID uuid = handler.player.getUuid();
            var online = server.getPlayerManager().getPlayer(uuid);
            // A respawn may replace the entity while retaining the handler. A reconnect replaces the handler.
            if (online != null && online.networkHandler != handler) return;
			// 食梦魔「恐惧」：梦魔断线结束其恐惧；目标断线清恐惧/免疫表
			NightmareFearManager.onCasterRemoved(handler.player);
			NightmareFearManager.onTargetDisconnect(handler.player);
			SnowFoxSpMeleeAbility.clearPlayer(uuid);
			SnowFoxSpTeleportAttack.clearPlayer(uuid);
			SnowFoxSpFrostStorm.clearPlayer(uuid);
			// 寒棘狐「寒棘护体」：攻击者断线清反刺层
			FrostArmorManager.clearPlayer(uuid);
			// 跳蛛「跳杀」：断线清蓄力/跳跃状态
			JumpKillManager.cancel(handler.player);
			// 跳蛛「毒液」：断线清冲刺状态
			VenomSkillManager.clearPlayer(uuid);
			WindSpiritClawManager.onPlayerDisconnect(handler.player);
			WindDashManager.onPlayerDisconnect(handler.player);
			WindSpiritLandingSurgeManager.onPlayerDisconnect(handler.player);
			WaterSpearLeapManager.onPlayerDisconnect(handler.player);
			VortexGuideManager.onPlayerDisconnect(uuid);
			AxolotlWaterSpurtHandler.onPlayerDisconnect(uuid);
			NightmareDreamManager.onPlayerDisconnect(handler.player);
			AnubisWolfSpDeathDomain.restoreOnDisconnect(handler.player);
			AnubisWolfSpSummonWolves.clearPlayer(uuid);
			AllaySPTotem.clearPlayer(handler.player);
			GoldenSandstormErosionBrand.clearPlayer(handler.player);
			GoldenSandstormWitherSand.clearPlayer(handler.player);
			GoldenSandstormRegen.clearPlayer(uuid);
			// 灵魂能量：Apoli resource 本身会随玩家NBT持久化，不再在断线时清零
			ErosionSandPrismItem.clearPlayer(uuid);
			WitheredSandRingItem.clearPlayer(uuid);
			AllaySPJukebox.onPlayerDisconnect(handler.player);
			UndeadNeutralState.clearPlayer(uuid);
			SscAddonActions.clearPlayer(uuid);
			SscAddon.PLAYER_LANGUAGES.remove(uuid);
			// 契灵：清理袭击 bossBar + raid 状态，防止 bossBar 残留与 Map 泄漏
			MancianimaPassive.onPlayerDisconnect(uuid);
			// 白名单 GUI 限频表：移除退出玩家的时间戳，防止僵尸 UUID 积累
			SscAddonNetworking.onPlayerDisconnect(uuid);
			// 野猫昼夜移速：断线摘修饰符（重连由 tick 重挂）
			WildCatPaceManager.clearPlayer(handler.player);
			// 海晶荧光坠增强激光：combo 中途断线时清理待机法阵实体 + 移速 modifier，防止残留
			FluorescentLaserManager.onPlayerDisconnect(handler.player);
			// 荧光幼灵潮汐波动：断线清 session + 法球实体，防 orb 残留
			FluorescentTidalManager.onPlayerDisconnect(uuid);
			// 统一冷却服务：断线结算（on_end 未起算的效果立即结算 CD；蓄力中按 fail；修审查#4 防绕过）
			SkillCastManager castMgr =
					SkillCastManager.instanceOrNull();
			if (castMgr != null) {
				ServerPlayerEntity removed = handler.player;
				castMgr.onPlayerRemoved(uuid,
						removed != null && removed.getServer() != null && removed.getServer().getOverworld() != null
								? removed.getServer().getOverworld().getTime() : 0L,
						id -> removed);
			}
			// 美西螈漩涡蓄力：断线清蓄力状态
			VortexChargeManager.onPlayerDisconnect(uuid);
			// balance 数据包数值（阶段 3）：清该连接的 ACK/就绪状态
			BalanceIntegration.onPlayerLeft(handler.player);
	}
}
