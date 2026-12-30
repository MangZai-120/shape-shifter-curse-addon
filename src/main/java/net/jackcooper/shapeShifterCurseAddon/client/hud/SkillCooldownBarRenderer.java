package net.jackcooper.shapeShifterCurseAddon.client.hud;

import net.jackcooper.shapeShifterCurseAddon.client.MoonSilkClient;
import net.jackcooper.shapeShifterCurseAddon.ability.silk.MoonSilk;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.player.PlayerEntity;
import io.github.apace100.apoli.component.PowerHolderComponent;
import io.github.apace100.apoli.power.CooldownPower;
import io.github.apace100.apoli.power.Power;
import io.github.apace100.apoli.power.PowerTypeRegistry;
import io.github.apace100.apoli.power.VariableIntPower;
import net.minecraft.util.Identifier;
import net.onixary.shapeShifterCurseFabric.player_form.IForm;
import net.onixary.shapeShifterCurseFabric.player_form.utils.RegPlayerFormComponent;
import net.jackcooper.shapeShifterCurseAddon.config.SSCAddonClientConfig;
import net.jackcooper.shapeShifterCurseAddon.config.SSCAddonConfig;
import net.jackcooper.shapeShifterCurseAddon.client.SkillCooldownClient;
import net.jackcooper.shapeShifterCurseAddon.entity.LaserBeamEntity;
import net.jackcooper.shapeShifterCurseAddon.client.SustainedVisualClient;
import net.jackcooper.shapeShifterCurseAddon.cooldown.SkillCooldownHolder;
import net.jackcooper.shapeShifterCurseAddon.ability.KillEmpowerCast;
import net.jackcooper.shapeShifterCurseAddon.ability.DreamSpirit;
import net.jackcooper.shapeShifterCurseAddon.skill.FormSkillLoadout;
import net.jackcooper.shapeShifterCurseAddon.skill.FormSkills;
import net.jackcooper.shapeShifterCurseAddon.ability.KillEmpowerManager;
import net.jackcooper.shapeShifterCurseAddon.ability.KillEmpowerState;
import net.jackcooper.shapeShifterCurseAddon.ability.MancianimaMarkClientState;
import net.jackcooper.shapeShifterCurseAddon.ability.MancianimaMarkManager;
import net.jackcooper.shapeShifterCurseAddon.util.FormIdentifiers;
import net.jackcooper.shapeShifterCurseAddon.util.PowerUtils;

import java.util.HashMap;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import io.github.apace100.apoli.power.PowerType;
import java.util.Objects;
import net.jackcooper.shapeShifterCurseAddon.client.hud.SkillHudLayout.Panel;
import net.jackcooper.shapeShifterCurseAddon.SscAddon;
import net.jackcooper.shapeShifterCurseAddon.ability.ErosionBrandClientState;
import net.jackcooper.shapeShifterCurseAddon.ability.VortexChargeManager;
import net.jackcooper.shapeShifterCurseAddon.action.SscAddonActions;
import net.jackcooper.shapeShifterCurseAddon.client.ClientTickCache;
import net.jackcooper.shapeShifterCurseAddon.client.DashClientState;
import net.jackcooper.shapeShifterCurseAddon.client.FallenAllayVexClientState;
import net.jackcooper.shapeShifterCurseAddon.client.renderer.DreamSpiritVisuals;
import net.jackcooper.shapeShifterCurseAddon.client.JumpKillSilkClient;
import net.jackcooper.shapeShifterCurseAddon.client.NovaLeapClientState;
import net.jackcooper.shapeShifterCurseAddon.state.RegParasiticFruitStateComponent;
import net.onixary.shapeShifterCurseFabric.util.UIPositionUtils;

@Environment(EnvType.CLIENT)
public class SkillCooldownBarRenderer implements HudRenderCallback {
	private static final Identifier PURIFY_CHARGE = new Identifier("ssc_addon", "form_allay_sp_purify_charge_timer");
	private static final Identifier HEAL_CHARGE = new Identifier("ssc_addon", "form_allay_sp_group_heal_charge_timer");
	private static final MinecraftClient mc = MinecraftClient.getInstance();

	private static final Identifier TEX_PANEL = new Identifier("ssc_addon", "textures/gui/skill_cd_panel.png");
	private static final Identifier TEX_PANEL_RIGHT = new Identifier("ssc_addon", "textures/gui/skill_cd_panel_right.png");
	private record PanelTextures(Identifier left, Identifier right) {}
	private static final Map<Panel, PanelTextures> PANELS = new EnumMap<>(Panel.class);
	static {
		for (Panel panel : Panel.values()) {
			PANELS.put(panel, new PanelTextures(panelTexture(panel.texture), panelTexture(panel.texture + "_right")));
		}
	}
	private static Identifier panelTexture(String name) { return new Identifier("ssc_addon", "textures/gui/" + name + ".png"); }
	private static final String SSCA_FORM_NAMESPACE = "ssc_addon";
	public static final int ICON_SIZE = 20;
	public static final int SLOT_WIDTH = 33;
	public static final int SLOT_HEIGHT = 34;
	public static final int SLOT_STEP = 34;
	public static final int PANEL_HEIGHT = 68;
	private static final int INTERNAL_HEIGHT = 24;
	// 只缓存技能栏固定标识的字符串，冷却数据仍逐帧读取最新同步快照。
	private final Map<Identifier, String> cooldownKeys = new HashMap<>();
	private final Map<Identifier, Integer> trackedMaxValues = new HashMap<>();
	/** 朔望蓄力锚：CHARGING 资源 0→1 跳变时刻（涨条分母用会话时长 balance）。 */
	private long novaChargeAnchor = Long.MIN_VALUE;
	/** 同一刻内复用辅助栏进度。 */
	private final Map<Identifier, Double> internalReadyCache = new HashMap<>();
	private long internalCacheTick = Long.MIN_VALUE;
	private Identifier lastFormId;
	private PlayerEntity lastPlayer;
	private Object lastWorld;

	@Override
	public void onHudRender(DrawContext context, float tickDelta) {
		SSCAddonClientConfig config = SSCAddonConfig.client();
		if (!config.showCdBar) return;
		config.migrateSkillHudLayout();
		PlayerEntity player = mc.player;
		if (player != lastPlayer || mc.world != lastWorld) {
			trackedMaxValues.clear();
			internalReadyCache.clear();
			lastFormId = null;
			lastPlayer = player;
			lastWorld = mc.world;
		}
		if (player == null || mc.world == null) return;
		IForm form = player.getComponent(RegPlayerFormComponent.PLAYER_FORM).nowForm;
		Identifier formId = form == null ? null : form.getFormID();
		if (!Objects.equals(formId, lastFormId)) {
			trackedMaxValues.clear();
			internalReadyCache.clear();
			lastFormId = formId;
			novaChargeAnchor = Long.MIN_VALUE; // 换形态重置朔望蓄力锚（防残留锚跨形态误算）
		}
		if (formId == null || !SSCA_FORM_NAMESPACE.equals(formId.getNamespace()) || mc.options.hudHidden) return;
		var skills = SkillHudCatalog.entriesForHud(formId, player);
		if (skills.isEmpty()) return;
		HudScaling.render(context, 2, () -> drawSkills(context, player, formId, config, skills));
	}

	private void drawSkills(DrawContext context, PlayerEntity player, Identifier formId,
	                        SSCAddonClientConfig config, List<SkillHudLayout.Entry<SkillHudCatalog.Skill>> skills) {
		Panel panel = SkillHudLayout.panelFor(skills);
		var anchor = UIPositionUtils
				.getCorrectPosition(config.cdBarPosType, 0, 0);
		int width = mc.getWindow().getScaledWidth();
		int height = mc.getWindow().getScaledHeight();
		Layout layout = panelLayout(anchor.getLeft() + config.cdBarPosOffsetX,
				anchor.getRight() + config.cdBarPosOffsetY,
				config.cdMirrorRight, width, height, panel);
		drawHudBackground(context, layout, config.cdMirrorRight, panel, skills);
		boolean frostspine = formId.equals(FormIdentifiers.SNOW_FOX_FROSTSPINE);
		// 悬棘的辅助条专用于悬停倒计时，计数固定在另一个槽位，不随放置和开火跳动。
		boolean countOnTop = frostspine && skills.get(0).skill() != SkillHudCatalog.SUSPENDED_THORN;
		for (int i = 0; i < skills.size(); i++) {
			var entry = skills.get(i);
			var skill = entry.skill();
			boolean topSlot = panel.mainSlots == 1 || entry.slot() == SkillHudLayout.Slot.PRIMARY;
			int x = topSlot ? layout.primaryX() : layout.secondaryX();
			int y = topSlot ? layout.primaryY() : layout.secondaryY();
			Cooldown cooldown = readCooldown(player, skill.resolveCooldown(player), skill.cooldownTotalTicks(), true);
			// 释放条件未满足 → 半透明黑色遮罩；遮罩期间跳过 CD 渐变阴影，只保留倒计时数字
			boolean conditionBlocked = skill.condition() != null && !skill.condition().test(player);
			if (entry.slot().extra()) {
				drawExtraSlot(context, skill.resolveIcon(player),
						layout.primaryX() + panel.extraX(entry.slot(), config.cdMirrorRight),
						layout.primaryY() + panel.extraY(entry.slot()), cooldown,
						config.showCdSeconds, conditionBlocked);
				continue;
			}
            MoonSilk silk = skill == SkillHudCatalog.MOON_SNARE ? MoonSilk.SNARE
                    : skill == SkillHudCatalog.MOON_CURTAIN ? MoonSilk.CURTAIN : null;
            if (silk != null) {
                drawSilk(context, player, skill, silk, cooldown, x, y, topSlot, config.cdMirrorRight, conditionBlocked);
                continue;
            }
			double internalReady = readInternalReady(player, skill);
            if (formId.equals(FormIdentifiers.BAT_PARASITIC_FRUIT) && skill.cooldown() != null
                    && "form_bat_parasitic_fruit_parasitic_seed".equals(skill.cooldown().getPath())) {
                var state = RegParasiticFruitStateComponent.STATE.getNullable(player);
                internalReady = state == null ? -1 : state.chargeFraction();
            }
			if (frostspine && topSlot == countOnTop) {
				int thorns = ClientTickCache.hoverThornCount();
				int max = SkillHudCatalog.balanceInt("abilities.frost_spike_manager", "max_thorns", 5);
				internalReady = thorns > 0 ? Math.min(1.0, thorns / (double) max) : -1;
			}
			boolean warnLaser = false;
			if (formId.equals(FormIdentifiers.AXOLOTL_FLUORESCENT) && skill.cooldown() != null
					&& "form_axolotl_fluorescent_laser".equals(skill.cooldown().getPath())) {
				LaserBeamEntity beam = LaserBeamEntity.getActiveForClient(mc.player);
				warnLaser = beam != null && beam.targetTooClose();
				if (beam != null || !ClientTickCache.isWearing(SscAddon.SEA_CRYSTAL_PENDANT)) internalReady = -1;
			}
			long now = mc.world.getTime();
			if (formId.equals(FormIdentifiers.FAMILIAR_FOX_MANCIANIMA) && skill.primary()
					&& MancianimaMarkClientState.hasMark()) {
				int gate = SkillHudCatalog.balanceInt("abilities.mancianima_mark", "stage_gate_ticks",
						MancianimaMarkManager.STAGE_GATE_TICKS);
				double locked = Math.max(0, MancianimaMarkClientState.getStageEndTick() - now) / (double) gate;
				internalReady = 1 - Math.min(1, locked);
			}

			double cooldownShade = cooldown.fraction();
			int cooldownSeconds = (int) Math.ceil(cooldown.remaining() / 20.0);
			boolean countdown = false;
			if (formId.equals(FormIdentifiers.OCELOT_SP) && skill.primary()) {
				// 风灵主技能辅助栏：飞行期间显示悬浮剩余——RISE 满格，HOVER 自满格倒数 hover_ticks（balance 可调）
				internalReady = DashClientState.hoverRemainingFraction(
						SkillHudCatalog.balanceInt("abilities.wind_dash", "hover_ticks", 60));
				countdown = internalReady >= 0;
			}
			if (formId.equals(FormIdentifiers.SPIDER_SALTICIDAE) && skill.primary()) {
				// 跳蛛主技能辅助栏：安全丝拉回窗口剩余倒数（丝用掉/断掉/超时即归零）
				double silkFrac = JumpKillSilkClient.recallWindowFraction();
				if (silkFrac >= 0) {
					internalReady = silkFrac;
					countdown = true;
				}
			}
			if (formId.equals(FormIdentifiers.OCELOT_NOVA) && skill.cooldown() != null
					&& "form_ocelot_nova_leap".equals(skill.cooldown().getPath())) {
				// 朔望次技能辅助栏：第 1 段灵跃后自满格倒数 leap_window（服务端推送），显示第 2 段过期时间
				internalReady = NovaLeapClientState.remainingFraction(mc.world.getTime());
				countdown = internalReady >= 0;
			}
			if (formId.equals(FormIdentifiers.OCELOT_NOVA) && skill.primary()) {
				// 朔望主技能（舍身爆炸）辅助栏：蓄力期间自小到大涨条（0→1 = 蓄力进度，蓄满/中断即消）
				double chargeFrac = novaChargeFraction(player);
				if (chargeFrac >= 0) {
					internalReady = chargeFrac;
					countdown = false; // 涨条（非倒数）
				}
			}
			if (formId.equals(FormIdentifiers.AXOLOTL_SP) && skill.primary()
					&& "form_axolotl_sp_vortex_charge".equals(skill.cooldown().getPath())) {
				// SP 美西螈主技能（涡流冲击）辅助栏：蓄力力度自小到大涨条（vortex_state=已蓄 tick / max_ticks）
				int vortexTicks = PowerUtils.getClientResourceValue(player,
						VortexChargeManager.VORTEX_STATE);
				if (vortexTicks > 0) {
					internalReady = Math.min(1.0, vortexTicks
						/ (double) Math.max(1, VortexChargeManager.maxTicksForHud()));
					countdown = false; // 涨条（蓄力力度）
				}
			}
			if (formId.equals(FormIdentifiers.AXOLOTL_SP) && !skill.primary()
					&& "form_axolotl_sp_play_dead_activate".equals(skill.cooldown().getPath())) {
				// SP 美西螈次技能（假死）辅助栏：装死效果剩余时长倒数（自满格到零，6 秒）
				var deadEffect = player.getStatusEffect(SscAddon.PLAYING_DEAD);
				if (deadEffect != null) {
					internalReady = Math.min(1.0, Math.max(1, deadEffect.getDuration())
						/ (double) SscAddonActions.PLAY_DEAD_DURATION_TICKS);
					countdown = true;
				}
			}
			if ((formId.equals(FormIdentifiers.AXOLOTL_FLUORESCENT) || formId.equals(FormIdentifiers.AXOLOTL_ALING))
					&& !skill.primary() && "form_axolotl_fluorescent_tidal".equals(skill.cooldown().getPath())) {
				// 荧光幼灵/阿澪次技能（潮汐波动）辅助栏：拴人（潮汐束缚）阶段剩余倒数（只显拴人阶段；每 tick 缓存）
				double tetherFrac = ClientTickCache.tidalTetherFraction();
				if (tetherFrac >= 0) {
					internalReady = tetherFrac;
					countdown = true;
				}
			}
			if (formId.equals(FormIdentifiers.FALLEN_ALLAY_SP) && skill.primary()) {
				// 堕落悦灵主技能（召唤恼鬼）辅助栏：召唤物存活倒数（自满格到零，提前全灭归零）
				double vexFrac = FallenAllayVexClientState
						.remainingFraction(mc.world.getTime());
				if (vexFrac >= 0) {
					internalReady = vexFrac;
					countdown = true;
				}
			}
			if (formId.equals(FormIdentifiers.GOLDEN_SANDSTORM_SP) && skill.cooldown() != null
                    && "form_golden_sandstorm_sp_erosion_brand".equals(skill.cooldown().getPath())) {
				// 金沙岚次技能（引爆标记）：场上没有任何可引爆烙印（黄/橙/红；绿色冷却不可引爆）→ 黑色遮罩
				if (!ErosionBrandClientState.hasAnyDetonatable()) {
					conditionBlocked = true;
				}
			}
			boolean empowerForm = formId.equals(FormIdentifiers.FAMILIAR_FOX_SP) || formId.equals(FormIdentifiers.FAMILIAR_FOX_RED);
			int charges = skill == SkillHudCatalog.GUARDIAN_FOXFIRE ? FormSkills.FLAMES.get(player).remaining() : 0;
			boolean snowActive = SkillHudCatalog.snowFollowUp(player, skill);
			var timing = SkillCooldownClient.barTime(skill.cooldown(), now);
			if (timing != null) {
				internalReady = skill == SkillHudCatalog.FANG_VOLLEY
						? Math.ceil(timing.fraction(now) * 4) / 5.0 : timing.fraction(now);
				countdown = !timing.charging(now);
			}
			if (formId.equals(FormIdentifiers.SNOW_FOX_SP) && skill.cooldown() != null
					&& "form_snow_fox_sp_ranged_secondary".equals(skill.cooldown().getPath())) {
				double storm = SustainedVisualClient.stormRemaining(now);
				if (storm >= 0) {
					internalReady = storm;
					countdown = true;
				}
			}
			if (formId.equals(FormIdentifiers.ALLAY_SP)) {
				int[] charge = PowerUtils.getClientResourceValueAndMax(player,
						skill.primary() ? PURIFY_CHARGE : HEAL_CHARGE);
				if (charge[0] > 0 && charge[1] > 0) internalReady = Math.min(1.0, (double) charge[0] / charge[1]);
			}
			if (snowActive) {
				// 后续操作不再支付起手费用。衔霜的首秒尚不可收回。
				conditionBlocked = skill == SkillHudCatalog.SNOW_SIPHON && timing != null && timing.charging(now);
				cooldownShade = 0;
				cooldownSeconds = 0;
			} else if (charges > 0) {
				// Firing an existing charge costs no mana, even while the previous volley is cooling down.
				conditionBlocked = false;
				cooldownShade = 0;
				cooldownSeconds = 0;
				internalReady = charges / 3.0;
			} else if (empowerForm) {
				int empowerState = PowerUtils.getClientResourceValue(player, FormIdentifiers.EMPOWER_STATE);
				boolean empowered = (empowerState & KillEmpowerManager.STATE_READY) != 0;
				boolean empowerRing = (empowerState & KillEmpowerManager.STATE_RING) != 0;
				boolean ringActive = skill.primary() && (KillEmpowerCast.isNormalRingActive(player)
						|| empowerRing);
				if (skill.primary()) {
					Cooldown activation = readCooldown(player, skill.internalCooldown(), 0, false);
					if (activation.remaining() > cooldown.remaining()) {
						cooldownShade = activation.fraction();
						cooldownSeconds = (int) Math.ceil(activation.remaining() / 20.0);
					}
				}
				if (ringActive || empowered) {
					conditionBlocked = false;
				}
				if (empowered) {
					countdown = true;
					int empowerTicks = PowerUtils.getClientResourceValue(player, FormIdentifiers.EMPOWER_TICKS);
					cooldownShade = 0;
					cooldownSeconds = 0;
					internalReady = KillEmpowerState.countdownFraction(empowerTicks, KillEmpowerManager.EMPOWER_TICKS);
				}
				if (skill.primary() && empowerRing) {
					countdown = true;
					int ringTicks = PowerUtils.getClientResourceValue(player, FormIdentifiers.EMPOWER_RING_TICKS);
					int ringMax = PowerUtils.getClientResourceValue(player, FormIdentifiers.EMPOWER_RING_DURATION);
					internalReady = KillEmpowerState.countdownFraction(ringTicks, ringMax);
				}
				if (ringActive) {
					cooldownShade = 1;
					cooldownSeconds = 0;
				}
			}
			if (skill == SkillHudCatalog.SOUL_LANTERN) {
				double lifetime = FormSkills.FLAMES.get(player).lampFraction(SkillCooldownClient.now());
				if (lifetime > 0) {
					internalReady = lifetime;
					countdown = true;
				}
			}
			drawSkillContents(context, skill.resolveIcon(player), x, y,
					conditionBlocked ? 0 : cooldownShade,
					cooldownSeconds,
					internalReady, topSlot, config.showCdSeconds,
					config.cdMirrorRight, conditionBlocked, countdown);
			if (FormIdentifiers.DREAM_SPIRIT.equals(formId) && skill.cooldown() != null
					&& FormSkillLoadout.DREAM_WAKE.equals(skill.cooldown().getPath())) {
				var bar = new ChargeBar(x, y, topSlot, config.cdMirrorRight, DreamSpirit.RECALL_LIMIT);
				for (int slot = 0; slot < DreamSpirit.RECALL_LIMIT; slot++) {
					int color = DreamSpiritVisuals.canRecall(player, slot) ? 0xffffd760 : 0xffbc93ff;
					double life = DreamSpiritVisuals.mothLifetime(player, slot);
					bar.drawSegment(context, slot, life > 0 ? 1 : 0, color, life, 0xff88eeff);
				}
			}
			if (warnLaser) {
				int left = mainIconX(x, config.cdMirrorRight);
				int top = mainIconY(y, topSlot);
				context.fill(left, top, left + ICON_SIZE, top + ICON_SIZE, 0x65FF7800);
				context.drawBorder(left, top, ICON_SIZE, ICON_SIZE, 0xFFFFA028);
			}
		}
	}

	/** 朔望蓄力进度（0→1）：CHARGING 资源为 1 时，锚 = 跳变时刻，分母读会话时长 balance；未蓄力 -1。 */
	private double novaChargeFraction(PlayerEntity player) {
		if (PowerUtils.getClientResourceValue(player, FormIdentifiers.OCELOT_NOVA_CHARGING) <= 0) {
			novaChargeAnchor = Long.MIN_VALUE;
			return -1;
		}
		long now = mc.world.getTime();
		if (novaChargeAnchor == Long.MIN_VALUE) novaChargeAnchor = now;
		int chargeTime = SkillHudCatalog.balanceInt("abilities.nova", "charge_time", 100);
		return Math.min(1.0, (now - novaChargeAnchor) / (double) Math.max(1, chargeTime));
	}

	private double readInternalReady(PlayerEntity player, SkillHudCatalog.Skill skill) {
		Identifier id = skill.internalCooldown();
		if (id == null || !PowerTypeRegistry.contains(id)) return -1;
		long tick = player.getWorld().getTime();
		if (tick != internalCacheTick) {
			internalCacheTick = tick;
			internalReadyCache.clear();
		}
		Double hit = internalReadyCache.get(id);
		if (hit != null) return hit;
		int ticks = skill.internalTicks();
		if (ticks <= 0) return -1;
		PowerType<?> type = PowerTypeRegistry.get(id);
		Power power = PowerHolderComponent.KEY.get(player).getPower(type);
		double value;
		if (!(power instanceof CooldownPower) && !(power instanceof VariableIntPower)) {
			value = -1;
		} else {
			value = 1.0 - readCooldown(player, id, 0, false).remaining() / (double) ticks;
		}
		internalReadyCache.put(id, value);
		return value;
	}

	public record Layout(int primaryX, int primaryY, int secondaryX, int secondaryY) {}

	public static Layout panelLayout(int x, int y, boolean mirrorRight, int width, int height) {
		return panelLayout(x, y, mirrorRight, width, height, 0);
	}

	public static Layout panelLayout(int x, int y, boolean mirrorRight, int width, int height, int extras) {
		return panelLayout(x, y, mirrorRight, width, height, SkillHudLayout.pair(extras));
	}

	public static Layout panelLayout(int x, int y, boolean mirrorRight, int width, int height, Panel panel) {
		var p = SkillHudLayout.place(x, y, mirrorRight, width, height, panel);
		return new Layout(p.x(), p.y(), p.x(), p.y() + SLOT_STEP);
	}

	public static int currentExtraSkillCount() {
		return currentPanel().extras;
	}

	public static Panel currentPanel() {
		if (mc.player == null || mc.world == null) return Panel.PAIR;
		IForm form = mc.player.getComponent(RegPlayerFormComponent.PLAYER_FORM).nowForm;
		if (form == null || !SSCA_FORM_NAMESPACE.equals(form.getFormID().getNamespace())) return Panel.PAIR;
		return SkillHudLayout.panelFor(SkillHudCatalog.entriesForHud(form.getFormID(), mc.player));
	}

    private void drawSilk(DrawContext context, PlayerEntity player, SkillHudCatalog.Skill skill, MoonSilk silk,
                          Cooldown first, int x, int y, boolean primary, boolean mirror, boolean noMana) {
        Cooldown second = readCooldown(player, silk.second, 0, true);
        boolean canTrigger = silk == MoonSilk.CURTAIN && MoonSilkClient.canToggle();
        boolean empty = first.remaining() > 0 && second.remaining() > 0;
        drawSkillContents(context, skill.resolveIcon(player), x, y, 0, 0, -1, primary, false, mirror,
                !canTrigger && (noMana || empty), false);
        var bar = new ChargeBar(x, y, primary, mirror, 2);
        for (int i = 0; i < 2; i++) {
            Cooldown charge = i == 0 ? first : second;
            boolean ready = charge.remaining() == 0;
            double ttl = MoonSilkClient.lifetime(silk, i);
            bar.drawSegment(context, i, ready ? 1 : 1 - charge.fraction(), ready ? 0xfff2f7ff : 0xff939cb6,
                    Math.abs(ttl), ttl < 0 ? 0xff67e9ff : 0xfff7c96d);
        }
    }

    /** Each charge fills from the bottom. Its outer edge counts down the remaining lifetime. */
    private record ChargeBar(int x, int y, boolean primary, boolean mirror, int slots) {
        void drawSegment(DrawContext context, int index, double charge, int color, double lifetime, int edgeColor) {
            int step = INTERNAL_HEIGHT / slots;
            int height = step - 1;
            int left = x + (mirror ? 29 : 2);
            int bottom = y + (primary ? 32 : 26) - index * step;
            int fill = (int) Math.floor(charge * height);
            context.fill(left, bottom - height, left + 2, bottom, 0xff252332);
            if (fill > 0) context.fill(left, bottom - fill, left + 2, bottom, color);
            if (lifetime > 0) {
                int edge = left + (mirror ? 2 : -1);
                context.fill(edge, bottom - (int) Math.ceil(height * lifetime), edge + 1, bottom, edgeColor);
            }
        }
    }

	private record Cooldown(int remaining, double fraction) {}

	private Cooldown readCooldown(PlayerEntity player, Identifier id, int authoritativeTotal, boolean skillSlot) {
		if (id == null) return new Cooldown(0, 0);
		PowerType<?> type = PowerTypeRegistry.contains(id) ? PowerTypeRegistry.get(id) : null;
		Power power = type == null ? null : PowerHolderComponent.KEY.get(player).getPower(type);
		if (skillSlot) {
			String key = cooldownKeys.computeIfAbsent(id, Identifier::toString);
			var state = SkillCooldownClient.get(key, power instanceof SkillCooldownHolder);
			if (state != null) {
				int remaining = state.remainingNow(SkillCooldownClient.now());
				return new Cooldown(remaining, Math.min(1.0, remaining / (double) Math.max(1, state.total())));
			}
		}
		if (power instanceof CooldownPower cooldown) {
			int remaining = Math.max(0, cooldown.getRemainingTicks());
			return new Cooldown(remaining, remaining / (double) Math.max(1, cooldown.cooldownDuration));
		}
		if (power instanceof ChargeCooldownHud charge) {
			int remaining = charge.ssca$remainingCooldown();
			return new Cooldown(remaining, remaining / (double) Math.max(1, Math.max(remaining, charge.ssca$totalCooldown())));
		}
		int remaining = power instanceof VariableIntPower resource ? Math.max(0, resource.getValue()) : 0;
		if (remaining == 0) {
			trackedMaxValues.remove(id);
			return new Cooldown(0, 0);
		}
		// 分母优先用服务端同步的配置总长（P1：CD 数据化字段）；未登记的技能回退观测最大值法。
		// 剩余值本身由资源预测通道（CountdownSync）保持 tick 级正确，不受分母来源影响。
		// 钳制：中途 reload 改短 CD 时旧 CD 剩余可能 > 新配置总长，取两者较大者保证分数 ≤1（与原观测法不变量一致）。
		int maximum = authoritativeTotal > 0
				? Math.max(authoritativeTotal, remaining)
				: trackedMaxValues.merge(id, remaining, Math::max);
		return new Cooldown(remaining, remaining / (double) maximum);
	}

	public static void drawPanel(DrawContext context, int x, int y, boolean mirrorRight) {
		drawPanel(context, x, y, mirrorRight, 0);
	}

	public static void drawPanel(DrawContext context, int x, int y, boolean mirrorRight, int extras) {
		drawPanel(context, x, y, mirrorRight, SkillHudLayout.pair(extras));
	}

	public static void drawPanel(DrawContext context, int x, int y, boolean mirrorRight, Panel panel) {
		var bounds = panel.bounds;
		var textures = PANELS.get(panel);
		Identifier texture = mirrorRight ? textures.right() : textures.left();
		context.drawTexture(texture, x + bounds.x(), y + bounds.y(), 0, 0,
				bounds.width(), bounds.height(), bounds.width(), bounds.height());
		int barX = x + (mirrorRight ? 29 : 2);
		if (panel.mainSlots >= 1) context.fill(barX, y + 8, barX + 2, y + 32, 0xFF8B8B8B);
		if (panel.mainSlots == 2) context.fill(barX, y + 36, barX + 2, y + 60, 0xFF8B8B8B);
	}

	// 各槽底色互不重叠。先与辅助条底色一起提交，再按原顺序绘制图标、遮罩和读秒。
	@SuppressWarnings("deprecation")
	private static void drawHudBackground(DrawContext context, Layout layout, boolean mirrorRight, Panel panel,
	                                      List<SkillHudLayout.Entry<SkillHudCatalog.Skill>> skills) {
		int x = layout.primaryX(), y = layout.primaryY();
		context.draw(() -> {
			drawPanel(context, x, y, mirrorRight, panel);
			if (panel.mainSlots > 0) fillIcon(context, mainIconX(x, mirrorRight), mainIconY(y, true), ICON_SIZE);
			if (panel.mainSlots == 2) fillIcon(context, mainIconX(layout.secondaryX(), mirrorRight),
					mainIconY(layout.secondaryY(), false), ICON_SIZE);
			for (int i = panel.mainSlots; i < skills.size(); i++) {
				var slot = skills.get(i).slot();
				fillIcon(context, x + panel.extraX(slot, mirrorRight) + 2, y + panel.extraY(slot) + 2,
						SkillHudLayout.EXTRA_ICON_SIZE);
			}
		});
	}

	private static int mainIconX(int x, boolean mirrorRight) { return x + (mirrorRight ? 3 : 10); }
	private static int mainIconY(int y, boolean primary) { return y + (primary ? 10 : 4); }

	private static void fillIcon(DrawContext context, int x, int y, int size) {
		context.fill(x, y, x + size, y + size, 0xFF8B8B8B);
	}

	private static void drawExtraSlot(DrawContext context, Identifier icon, int x, int y, Cooldown cooldown,
	                                  boolean showSeconds, boolean blocked) {
		int iconSize = SkillHudLayout.EXTRA_ICON_SIZE;
		int ix = x + 2, iy = y + 2;
		context.getMatrices().push();
		context.getMatrices().translate(ix, iy, 0);
		context.getMatrices().scale(iconSize / 32.0f, iconSize / 32.0f, 1);
		context.drawTexture(icon, 0, 0, 0, 0, 32, 32, 32, 32);
		context.getMatrices().pop();
		if (blocked) context.fill(ix, iy, ix + iconSize, iy + iconSize, 0x99000000);
		else {
			int shade = (int) Math.ceil(iconSize * Math.max(0, Math.min(1, cooldown.fraction())));
			if (shade > 0) context.fill(ix, iy, ix + iconSize, iy + shade, 0xB0000000);
		}
		int seconds = (int) Math.ceil(cooldown.remaining() / 20.0);
		if (showSeconds && seconds > 0) {
			String number = Integer.toString(seconds);
			int width = mc.textRenderer.getWidth(number);
			float scale = Math.min(1, (iconSize - 2.0f) / Math.max(1, width));
			context.getMatrices().push();
			context.getMatrices().translate(ix + (iconSize - width * scale) / 2,
					iy + (iconSize - mc.textRenderer.fontHeight * scale) / 2, 0);
			context.getMatrices().scale(scale, scale, 1);
			context.drawText(mc.textRenderer, number, 0, 0, 0xFFFFFFFF, true);
			context.getMatrices().pop();
		}
	}

	public static void drawSkillSlot(DrawContext context, Identifier icon, int x, int y,
	                                double cooldownFraction, int seconds, double internalReadyFraction,
	                                boolean primary, boolean showSeconds, boolean mirrorRight) {
		drawSkillSlot(context, icon, x, y, cooldownFraction, seconds, internalReadyFraction,
				primary, showSeconds, mirrorRight, false);
	}

	public static void drawSkillSlot(DrawContext context, Identifier icon, int x, int y,
	                                double cooldownFraction, int seconds, double internalReadyFraction,
	                                boolean primary, boolean showSeconds, boolean mirrorRight,
	                                boolean conditionBlocked) {
		fillIcon(context, mainIconX(x, mirrorRight), mainIconY(y, primary), ICON_SIZE);
		drawSkillContents(context, icon, x, y, cooldownFraction, seconds, internalReadyFraction,
				primary, showSeconds, mirrorRight, conditionBlocked, false);
	}

	private static void drawSkillContents(DrawContext context, Identifier icon, int x, int y,
	                                 double cooldownFraction, int seconds, double internalReadyFraction,
	                                 boolean primary, boolean showSeconds, boolean mirrorRight,
	                                 boolean conditionBlocked, boolean countdown) {
		int iconX = mainIconX(x, mirrorRight);
		int iconY = mainIconY(y, primary);
		context.getMatrices().push();
		context.getMatrices().translate(iconX, iconY, 0);
		context.getMatrices().scale(ICON_SIZE / 32.0f, ICON_SIZE / 32.0f, 1.0f);
		context.drawTexture(icon, 0, 0, 0, 0, 32, 32, 32, 32);
		context.getMatrices().pop();
		int shadeHeight = (int) Math.ceil(ICON_SIZE * Math.max(0, Math.min(1, cooldownFraction)));
		if (shadeHeight > 0) {
			context.fill(iconX, iconY, iconX + ICON_SIZE, iconY + shadeHeight, 0xB0000000);
		}
		// 释放条件未满足：整幅半透明黑色遮罩（替代 CD 渐变，倒计时数字照常叠加显示）
		if (conditionBlocked) {
			context.fill(iconX, iconY, iconX + ICON_SIZE, iconY + ICON_SIZE, 0x99000000);
		}
		if (internalReadyFraction >= 0) {
			int readyHeight = countdown ? KillEmpowerState.countdownHeight(internalReadyFraction, INTERNAL_HEIGHT)
					: (int) Math.floor(INTERNAL_HEIGHT * Math.max(0, Math.min(1, internalReadyFraction)));
			if (readyHeight > 0) {
				int barBottom = primary ? 32 : 26;
				int textureBottom = primary ? 32 : 60;
				int barOffset = mirrorRight ? 29 : 2;
				context.drawTexture(mirrorRight ? TEX_PANEL_RIGHT : TEX_PANEL,
						x + barOffset, y + barBottom - readyHeight, barOffset, textureBottom - readyHeight,
						2, readyHeight, SLOT_WIDTH, PANEL_HEIGHT);
			}
		}
		if (showSeconds && seconds > 0) {
			String number = Integer.toString(seconds);
			int textWidth = mc.textRenderer.getWidth(number);
			float scale = Math.min(1.0f, (ICON_SIZE - 2.0f) / Math.max(1, textWidth));
			context.getMatrices().push();
			context.getMatrices().translate(iconX + (ICON_SIZE - textWidth * scale) / 2,
					iconY + (ICON_SIZE - mc.textRenderer.fontHeight * scale) / 2, 0);
			context.getMatrices().scale(scale, scale, 1.0f);
			context.drawText(mc.textRenderer, number, 0, 0, 0xFFFFFFFF, true);
			context.getMatrices().pop();
		}
	}
}
