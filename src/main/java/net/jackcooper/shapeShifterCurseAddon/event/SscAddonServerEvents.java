package net.jackcooper.shapeShifterCurseAddon.event;

import net.jackcooper.shapeShifterCurseAddon.util.FormIdentifiers;
import net.onixary.shapeShifterCurseFabric.event.SSCEvent;
import net.onixary.shapeShifterCurseFabric.player_form.IForm;
import net.jackcooper.shapeShifterCurseAddon.ability.DeerSkills;
import net.jackcooper.shapeShifterCurseAddon.ability.PlayerMomentum;
import net.jackcooper.shapeShifterCurseAddon.ability.AnubisWolfSpSoulEnergy;
import net.fabricmc.api.EnvType;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.entity.attribute.EntityAttributeInstance;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.network.ServerPlayerEntity;
import net.jackcooper.shapeShifterCurseAddon.power.WaterSpearCraftPower;
import net.minecraft.world.World;
import net.jackcooper.shapeShifterCurseAddon.SscAddon;
import net.jackcooper.shapeShifterCurseAddon.action.SscAddonActions;
import net.jackcooper.shapeShifterCurseAddon.effect.StunEffect;
import net.jackcooper.shapeShifterCurseAddon.evolution.EvolutionManager;
import net.jackcooper.shapeShifterCurseAddon.util.FormUtils;
import net.jackcooper.shapeShifterCurseAddon.util.PowerUtils;
import net.jackcooper.shapeShifterCurseAddon.util.UndeadNeutralState;
import net.jackcooper.shapeShifterCurseAddon.ability.AllaySPGroupHeal;
import net.jackcooper.shapeShifterCurseAddon.ability.AllaySPJukebox;
import net.jackcooper.shapeShifterCurseAddon.ability.AllaySPTotem;
import net.jackcooper.shapeShifterCurseAddon.ability.AnubisWolfSpDeathDomain;
import net.jackcooper.shapeShifterCurseAddon.ability.AnubisWolfSpSummonWolves;
import net.jackcooper.shapeShifterCurseAddon.ability.AxolotlWaterSpurtHandler;
import net.jackcooper.shapeShifterCurseAddon.ability.BatDesmodusBloodThirst;
import net.jackcooper.shapeShifterCurseAddon.ability.FluorescentLaserManager;
import net.jackcooper.shapeShifterCurseAddon.ability.FluorescentTidalManager;
import net.jackcooper.shapeShifterCurseAddon.ability.GoldenSandstormErosionBrand;
import net.jackcooper.shapeShifterCurseAddon.ability.GoldenSandstormRegen;
import net.jackcooper.shapeShifterCurseAddon.ability.GoldenSandstormWitherSand;
import net.jackcooper.shapeShifterCurseAddon.ability.MancianimaPassive;
import net.jackcooper.shapeShifterCurseAddon.ability.PlayDeadAbsorptionManager;
import net.jackcooper.shapeShifterCurseAddon.ability.SnowFoxSpFrostStorm;
import net.jackcooper.shapeShifterCurseAddon.ability.SnowFoxSpMeleeAbility;
import net.jackcooper.shapeShifterCurseAddon.ability.SnowFoxSpTeleportAttack;
import net.jackcooper.shapeShifterCurseAddon.ability.VortexChargeManager;
import net.jackcooper.shapeShifterCurseAddon.ability.WildCatPaceManager;
import net.jackcooper.shapeShifterCurseAddon.ability.VortexGuideManager;
import net.jackcooper.shapeShifterCurseAddon.ability.WaterSpearLeapManager;
import net.jackcooper.shapeShifterCurseAddon.ability.WindDashManager;
import net.jackcooper.shapeShifterCurseAddon.ability.WindSpiritClawManager;
import net.jackcooper.shapeShifterCurseAddon.ability.WindSpiritLandingSurgeManager;
import net.jackcooper.shapeShifterCurseAddon.ability.WitherFrenzyManager;
import net.onixary.shapeShifterCurseFabric.util.CustomEdibleUtils;

import java.util.Collection;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.jackcooper.shapeShifterCurseAddon.ability.ControlledAbilityInterruption;
import net.jackcooper.shapeShifterCurseAddon.ability.DeathDomainRecovery;
import net.jackcooper.shapeShifterCurseAddon.ability.FrostArmorManager;
import net.jackcooper.shapeShifterCurseAddon.ability.FrostSpikeManager;
import net.jackcooper.shapeShifterCurseAddon.ability.JumpKillManager;
import net.jackcooper.shapeShifterCurseAddon.ability.NightmareDreamManager;
import net.jackcooper.shapeShifterCurseAddon.ability.NightmareFearManager;
import net.jackcooper.shapeShifterCurseAddon.ability.NightmareSpookManager;
import net.jackcooper.shapeShifterCurseAddon.ability.RedFormTickManager;
import net.jackcooper.shapeShifterCurseAddon.ability.SpiderMoonWeaverMoonPoisonManager;
import net.jackcooper.shapeShifterCurseAddon.ability.SpiderMoonWeaverSwingManager;
import net.jackcooper.shapeShifterCurseAddon.ability.SpiderMoonWeaverWebManager;
import net.jackcooper.shapeShifterCurseAddon.ability.VenomSkillManager;
import net.jackcooper.shapeShifterCurseAddon.block.WebMembraneOwners;
import net.jackcooper.shapeShifterCurseAddon.compat.ForcedSneakSync;
import net.jackcooper.shapeShifterCurseAddon.compat.MoistureWaterRecovery;
import net.jackcooper.shapeShifterCurseAddon.compat.TransformSessionCleanup;
import net.jackcooper.shapeShifterCurseAddon.effect.SheepFormRestoreHandler;
import net.jackcooper.shapeShifterCurseAddon.energy.EnergyNetwork;
import net.jackcooper.shapeShifterCurseAddon.item.OrcafisScaleArmorItem;
import net.jackcooper.shapeShifterCurseAddon.util.AbilityUseGuard;
import net.minecraft.screen.ScreenHandler;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * SSCA 服务端 tick / 生命周期相关事件注册（从 SscAddon 拆分而来）：
 * - registerTickHandlers：每 world/server tick 推进各形态被动与技能
 * - registerStunOrphanCleanup：水矛数量硬上限监测 + 定身(STUN)孤儿属性修正清理
 * - registerFeralBodyYawSync：多人下四足形态头身夹角收敛
 * - registerServerLifecycleHandlers：服务器启动/关闭/数据包重载时清理技能静态状态
 */
public final class SscAddonServerEvents {

	private static final Logger LOGGER = LoggerFactory.getLogger("ssc_addon/server_events");

	private SscAddonServerEvents() {}

	private static boolean hasCustomFood(IForm form) {
		return form != null && (FormIdentifiers.BAT_PARASITIC_FRUIT.equals(form.getFormID())
				|| FormIdentifiers.ALLAY_SP.equals(form.getFormID()));
	}

	public static void registerTickHandlers() {
		// SSC populates the food cache every 100 ticks. Its form event runs after powers
		// have changed, including for guests on an integrated server.
		SSCEvent.FORM_CHANGE_END.register((player, previous, current) -> {
			if (player instanceof ServerPlayerEntity && (hasCustomFood(previous) || hasCustomFood(current))) {
				CustomEdibleUtils.ReloadPlayerCustomEdible(player);
			}
		});
        EnergyNetwork.init();
        OrcafisScaleArmorItem.registerSetBonus();
        AllaySPJukebox.init();
        DeathDomainRecovery.init();
        RedFormTickManager.init();
        SkillStateMaintenance.init();
        TransformSessionCleanup.init();
		ServerTickEvents.START_SERVER_TICK.register(server -> {
			for (ServerPlayerEntity player : server.getPlayerManager().getPlayerList()) {
				MoistureWaterRecovery.capture(player);
				if (AbilityUseGuard.fullyControlled(player)) {
					ControlledAbilityInterruption.interrupt(player);
				}
			}
		});
		ServerTickEvents.START_WORLD_TICK.register(world -> {
			// 在服务器线程上处理断线玩家的领域方块还原
			if (world.getRegistryKey() == World.OVERWORLD) {
				AnubisWolfSpDeathDomain.tickCleanup();
				// 契灵：每秒清理过期的恐惧减速 modifier
				if (world.getServer().getTicks() % 20 == 0) {
					MancianimaPassive
							.serverGlobalFleeCleanup(world.getServer());
					// 契灵劫掠军组生命周期推进（LINGER → MARCH → 脱适清理）
					MancianimaPassive
							.tickRaiderGroups(world.getServer());
				}
			}
			// 冻雪智被动「寒棘护体」反刺层过期清理（世界级，每 tick 轻量）
			FrostArmorManager.tick(world);
			for (ServerPlayerEntity player : world.getPlayers()) {
				// A form change or a restored RootVehicle can leave an existing passenger attached.
				if (player.hasVehicle() && FormUtils.cannotRide(player)) player.stopRiding();
				DeerSkills.tick(player);
				OrcafisScaleArmorItem.tickSetBonus(player);
				// 修复局域网多人游戏中远程玩家的自定义可食用物品Map未在服务端刷新的问题
				// 原版mod在集成服务器(EnvType.CLIENT)环境下跳过了OnServerTick，导致非主机玩家无法食用自定义食物（如悦灵吃紫水晶）
				if (FabricLoader.getInstance().getEnvironmentType() == EnvType.CLIENT
						&& player.age % 100 == 0) {
					CustomEdibleUtils.ReloadPlayerCustomEdible(player);
				}
				SnowFoxSpMeleeAbility.tick(player);
				SnowFoxSpTeleportAttack.tick(player);
				SnowFoxSpFrostStorm.tick(player);
				AllaySPGroupHeal.tick(player);
				AllaySPJukebox.tick(player);
				AnubisWolfSpDeathDomain.tick(player);
				AnubisWolfSpSummonWolves.tick(player);
				GoldenSandstormErosionBrand.tick(player);
				GoldenSandstormWitherSand.tick(player);
				GoldenSandstormRegen.tick(player);
				BatDesmodusBloodThirst.tick(player);
                PlayerMomentum.sample(player);
				MancianimaPassive.tick(player);
				VortexChargeManager.tick(player);
				// 野猫系昼夜移速被动（代码实现：持久修饰符替代药水周期施加，消除 FOV 弹动）
				WildCatPaceManager.tick(player);
				FrostSpikeManager.tick(player);
				JumpKillManager.tick(player);
				VenomSkillManager.tick(player);
				// 跳蛛安全丝：纯锚点（跳杀已结束）6 秒倒计时推进，到时丝线消失
				JumpKillManager.tickAnchors(player);
				SpiderMoonWeaverWebManager.tick(player);
				SpiderMoonWeaverSwingManager.tick(player);			SpiderMoonWeaverMoonPoisonManager.tick(player);				WindSpiritClawManager.tick(player);
				WindDashManager.tick(player);
				WindSpiritLandingSurgeManager.tick(player);
				WaterSpearLeapManager.tick(player);
				VortexGuideManager.tick(player);
				AxolotlWaterSpurtHandler.tick(player);
				PlayDeadAbsorptionManager.tick(player);
				FluorescentTidalManager.tick(player);
				FluorescentLaserManager.tick(player);
				// 冥裁者凋零阶梯 / 凋零抗性追踪（凋零持续时长分层 + tick 跳过计数）
				AnubisWolfSpSoulEnergy.tick(player);
				WitherFrenzyManager.tick(player);
				// 食梦魔「入梦」状态推进（到期出梦清理 + 粉红描边同步）
			NightmareDreamManager.tick(player);
				// 食梦魔「恐惧」状态推进（入梦锁定/心跳/1s隐匿窗口/到期出梦+免疫）
				NightmareFearManager.tick(player);
				// 食梦魔「惊吓」幻影推进（复制品到期攻击结算）
				NightmareSpookManager.tick(player);
				EvolutionManager.tickPlayer(player);
			// 红使魔 / SP 形态周期逻辑（原 RedFormTickMixin 的 tick 注入迁来；内部自带 1 秒门控）
			RedFormTickManager.tick(player);
		}
	});

		// END_SERVER_TICK：荧光幼灵技能 pendingCd 补设（球/盾消失后回调无法直接拿到 player）
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			Collection<ServerPlayerEntity> players = server.getPlayerManager().getPlayerList();
			FluorescentTidalManager.tickPendingCd(players);
			for (ServerPlayerEntity player : players) {
				MoistureWaterRecovery.restore(player);
				ForcedSneakSync.tick(player);
			}
		});


		// 月织蛛「织网术」/「蛛丝荡漾」/ 食梦魔「惊吓」：玩家掉线清理状态，防僵尸 UUID 残留
		PlayerSessionCleanup.register((netHandler, server) -> {
			SscAddon.WS_LAST_SPEAR_COUNT.remove(netHandler.player.getUuid());
			DeerSkills.clear(netHandler.player);
			ForcedSneakSync.forget(netHandler.player);
			SpiderMoonWeaverWebManager.onDisconnect(netHandler.player);
			SpiderMoonWeaverSwingManager.onDisconnect(netHandler.player);
			NightmareSpookManager.onDisconnect(netHandler.player);
			// 寒棘狐冰刺：退出时环绕冰锥随玩家消失（存档保留各槽存在时间，重进由 JOIN 恢复）
			FrostSpikeManager.onDisconnect(netHandler.player);
		});
		// 寒棘狐冰刺：重进后按退出前存档重建环绕冰锥（存在时间延续）
		ServerPlayConnectionEvents.JOIN.register((handler, sender, server) ->
				server.execute(() -> FrostSpikeManager.onJoin(handler.player)));
		// 漩涡蓄力：VORTEX_STATE 资源随 NBT 持久化，但服务端 CHARGING 表断线即清——
		// 重进时若资源残留 >0 而 CHARGING 已空，客户端会一直认为"蓄力中"且 tick 无法自动释放，
		// 故 JOIN 时检测残留并复位为 0（刚进服不可能处于真蓄力，复位永远安全）。
		ServerPlayConnectionEvents.JOIN.register((handler, sender, server) ->
				server.execute(() -> {
					var player = handler.player;
					if (PowerUtils.getResourceValue(
							player, VortexChargeManager.VORTEX_STATE) > 0) {
						PowerUtils.setResourceValueAndSync(
								player, VortexChargeManager.VORTEX_STATE, 0);
					}
				}));
		// 食梦魔「惊吓」：服务端监听目标攻击幽灵苦力怕（真实体受击判定）
		NightmareSpookManager.registerEvents();

		// 减速蜘网施法者表：服务器停止时清空，防跨存档/重启残留
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
			WebMembraneOwners.clear();
			SscAddon.WS_LAST_SPEAR_COUNT.clear();
			MoistureWaterRecovery.clear();
			ForcedSneakSync.clear();
		});
	}

	/**
	 * 兜底：清除残留的「定身(STUN)」攻击力/移速孤儿属性修正。
	 * STUN 用固定 UUID 的属性修正实现「攻击力 -100% / 移速 -100%」。由于
	 * GENERIC_ATTACK_DAMAGE 不是被同步追踪的属性、且换形态时不会被重建，一旦 STUN 经
	 * 非正常路径（如换形态清状态效果）被移除而未触发 onStatusEffectRemoved，这个 -100%
	 * 修正会以孤儿形式残留在玩家身上，导致「任意武器0伤、无图标、跨形态保留、过会才自愈」的bug。
	 * 此处每 10 个服务端 tick 对在线玩家做校正：没有 STUN 效果却仍带 STUN 的固定 UUID 修正 → 立即移除。
	 * （同时清理已存在于老存档的孤儿残留。）
	 */
	public static void registerStunOrphanCleanup() {
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			if (server.getTicks() % 10 != 0) return;
			for (ServerPlayerEntity player : server.getPlayerManager().getPlayerList()) {
				// 水矛出现监测 + 硬上限：背包最多 1 把水矛。
				if (FormUtils.isAxolotlSP(player)) {
					PlayerInventory inv = player.getInventory();
					int wsCnt = 0;
					for (int i = 0; i < inv.size(); i++) {
						if (inv.getStack(i).isOf(SscAddon.WATER_SPEAR)) {
							wsCnt++;
							if (wsCnt > 1) {
								inv.setStack(i, ItemStack.EMPTY);
								wsCnt--;
							}
						}
					}
					// 鼠标拿起/拖拽中的水矛（光标携带）也算「仍在玩家手中」，不计为消失；
					// 否则左键拾取水矛时光标持有、背包扫描为 0 → 误判「水矛消失」→ 错误触发合成CD。
					// currentScreenHandler 在无打开容器时是 playerScreenHandler（玩家自身背包），始终非 null。
					// 必须在 put 取 wsPrev 之前累加，保证 wsCnt 与 wsPrev 都基于「背包+光标」完整口径。
					ScreenHandler handler = player.currentScreenHandler;
					if (handler != null && handler.getCursorStack().isOf(SscAddon.WATER_SPEAR)) {
						wsCnt += handler.getCursorStack().getCount();
					}
					Integer wsPrev = SscAddon.WS_LAST_SPEAR_COUNT.put(player.getUuid(), wsCnt);

					// 水矛从「有」变「无」(扛出/消耗) → 重启 Apoli 合成冷却，使「合成CD」从水矛消失那刻起算
					if (wsPrev != null && wsPrev > 0 && wsCnt == 0) {
						player.getItemCooldownManager().set(Items.ARROW, SscAddon.WATER_SPEAR_CRAFT_CD_TICKS);
						PowerUtils.resetCooldown(player, WaterSpearCraftPower.ID);
					}
				}
				// 不依赖变羊恢复快照；即使仍有 STUN，也先独立清除已结束的变羊修正。
				SheepFormRestoreHandler
						.clearOrphanedAttackModifier(player);
				if (player.hasStatusEffect(SscAddon.STUN)) continue;
				EntityAttributeInstance atk =
						player.getAttributeInstance(EntityAttributes.GENERIC_ATTACK_DAMAGE);
				if (atk != null && atk.getModifier(StunEffect.ATTACK_MODIFIER_UUID) != null) {
					atk.removeModifier(StunEffect.ATTACK_MODIFIER_UUID);
				}
				EntityAttributeInstance spd =
						player.getAttributeInstance(EntityAttributes.GENERIC_MOVEMENT_SPEED);
				if (spd != null && spd.getModifier(StunEffect.SPEED_MODIFIER_UUID) != null) {
					spd.removeModifier(StunEffect.SPEED_MODIFIER_UUID);
				}
			}
		});
	}

	public static void registerServerLifecycleHandlers() {
		// 服务器启动时清除所有技能静态状态（在世界加载之前触发）
		ServerLifecycleEvents.SERVER_STARTING.register(server -> {
			LOGGER.info("SERVER_STARTING event fired, clearing all ability static state");
			SnowFoxSpMeleeAbility.clearAll();
			SnowFoxSpTeleportAttack.clearAll();
			SnowFoxSpFrostStorm.resetForServerStart();				FrostArmorManager.clearAll();			AnubisWolfSpDeathDomain.clearAll();
			AnubisWolfSpSummonWolves.clearAll(server);
			AllaySPTotem.clearAll();
			GoldenSandstormErosionBrand.clearAll();
			GoldenSandstormWitherSand.clearAll(server);
			GoldenSandstormRegen.clearAll();
			BatDesmodusBloodThirst.clearAll();
			UndeadNeutralState.clearAll();
			MancianimaPassive.clearAll();
			SscAddonActions.clearAll();
			FluorescentLaserManager.clearAll();   // 海晶荧光坠增强激光：清残留待机法阵实体
			FluorescentTidalManager.clearAll(); // 荧光幼灵潮汐波动：清 session + 法球实体
			JumpKillManager.clearAll(); // 跳蛛跳杀：清蓄力/跳跃状态
			VenomSkillManager.clearAll(); // 跳蛛毒液：清冲刺状态
			NightmareSpookManager.clearAll(server); // 惊吓：清幽灵苦力怕/复制品状态
			LOGGER.info("SERVER_STARTING ability state cleared");
		});
		// 服务器关闭前还原所有死亡领域方块（在世界存档之前触发）
		ServerLifecycleEvents.SERVER_STOPPING.register(server -> {
			LOGGER.info("SERVER_STOPPING event fired, calling forceRestoreAll");
			AnubisWolfSpDeathDomain.forceRestoreAll();
			LOGGER.info("SERVER_STOPPING forceRestoreAll completed");
		});
		// 数据包重新加载成功后清除所有技能静态状态
		ServerLifecycleEvents.END_DATA_PACK_RELOAD.register((server, resourceManager, success) -> {
			if (!success) {
				LOGGER.info("END_DATA_PACK_RELOAD: reload failed, skipping ability state clear");
				return;
			}
			LOGGER.info("END_DATA_PACK_RELOAD: reload successful, clearing all ability static state");
            for (var player : server.getPlayerManager().getPlayerList()) {
                ControlledAbilityInterruption.cancelTransient(player);
                JumpKillManager.resetPlayer(player);
            }
			SnowFoxSpMeleeAbility.clearAll();
			SnowFoxSpTeleportAttack.clearAll();
			SnowFoxSpFrostStorm.clearAll();
			// reload 可能遇到玩家正在释放领域，必须先强制还原方块再清状态，避免世界里残留灵魂沙
			AnubisWolfSpDeathDomain.forceRestoreAll(true);
			AnubisWolfSpSummonWolves.clearAll(server);
			AllaySPTotem.clearAll();
			GoldenSandstormErosionBrand.resetAfterReload(server);
			GoldenSandstormWitherSand.clearAll(server);
            GoldenSandstormRegen.pruneSources(server.getOverworld().getTime());
			BatDesmodusBloodThirst.clearAll();
			UndeadNeutralState.clearAll();
			MancianimaPassive.clearAll();
			SscAddonActions.clearAll();
            FluorescentLaserManager.clearAll();
            FluorescentTidalManager.clearAll();
            JumpKillManager.clearAll();
			NightmareSpookManager.clearAll(server); // 惊吓：清幽灵苦力怕/复制品状态
			LOGGER.info("END_DATA_PACK_RELOAD ability state cleared");

			// balance 数据包数值（阶段 4）：提交已在 Loader 回调完成，此处广播在线玩家
			// BalanceIntegration commits and broadcasts in its own successful-reload callback.
		});
	}
}
