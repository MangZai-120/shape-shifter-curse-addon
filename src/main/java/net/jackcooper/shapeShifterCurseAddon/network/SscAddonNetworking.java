package net.jackcooper.shapeShifterCurseAddon.network;

import com.google.common.collect.Lists;
import dev.onyxstudios.cca.api.v3.component.ComponentProvider;
import dev.onyxstudios.cca.api.v3.entity.TrackingStartCallback;
import io.netty.buffer.Unpooled;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.entity.event.v1.ServerEntityWorldChangeEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.networking.v1.EntityTrackingEvents;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.jackcooper.shapeShifterCurseAddon.SscAddon;
import net.jackcooper.shapeShifterCurseAddon.ability.AllaySPGroupHeal;
import net.jackcooper.shapeShifterCurseAddon.ability.AllaySPJukebox;
import net.jackcooper.shapeShifterCurseAddon.ability.AxolotlWaterSpurtHandler;
import net.jackcooper.shapeShifterCurseAddon.ability.BatSkills;
import net.jackcooper.shapeShifterCurseAddon.ability.ControlledAbilityInterruption;
import net.jackcooper.shapeShifterCurseAddon.ability.FangVolley;
import net.jackcooper.shapeShifterCurseAddon.ability.FluorescentLaserManager;
import net.jackcooper.shapeShifterCurseAddon.ability.FluorescentTidalManager;
import net.jackcooper.shapeShifterCurseAddon.ability.FrostSpikeManager;
import net.jackcooper.shapeShifterCurseAddon.ability.JumpKillManager;
import net.jackcooper.shapeShifterCurseAddon.ability.MancianimaMemorySkills;
import net.jackcooper.shapeShifterCurseAddon.ability.MancianimaPrimary;
import net.jackcooper.shapeShifterCurseAddon.ability.MancianimaTeleport;
import net.jackcooper.shapeShifterCurseAddon.ability.NightmareDreamManager;
import net.jackcooper.shapeShifterCurseAddon.ability.NightmareSpookManager;
import net.jackcooper.shapeShifterCurseAddon.ability.NovaRescue;
import net.jackcooper.shapeShifterCurseAddon.ability.NovaSkillManager;
import net.jackcooper.shapeShifterCurseAddon.ability.PrismSkills;
import net.jackcooper.shapeShifterCurseAddon.ability.SandSkills;
import net.jackcooper.shapeShifterCurseAddon.ability.SoulFall;
import net.jackcooper.shapeShifterCurseAddon.ability.SpiderMoonWeaverDoubleJumpManager;
import net.jackcooper.shapeShifterCurseAddon.ability.SpiderMoonWeaverSwingManager;
import net.jackcooper.shapeShifterCurseAddon.ability.SpiderMoonWeaverWebManager;
import net.jackcooper.shapeShifterCurseAddon.ability.StompLeap;
import net.jackcooper.shapeShifterCurseAddon.ability.TideSkills;
import net.jackcooper.shapeShifterCurseAddon.ability.VenomSkillManager;
import net.jackcooper.shapeShifterCurseAddon.ability.VortexChargeManager;
import net.jackcooper.shapeShifterCurseAddon.ability.VortexGuideManager;
import net.jackcooper.shapeShifterCurseAddon.ability.WaterSpearLeapManager;
import net.jackcooper.shapeShifterCurseAddon.ability.WindDashManager;
import net.jackcooper.shapeShifterCurseAddon.ability.WindFields;
import net.jackcooper.shapeShifterCurseAddon.ability.WindSpiritClawManager;
import net.jackcooper.shapeShifterCurseAddon.ability.fruit.FruitGarden;
import net.jackcooper.shapeShifterCurseAddon.ability.silk.MoonSilk;
import net.jackcooper.shapeShifterCurseAddon.ability.silk.MoonSilkManager;
import net.jackcooper.shapeShifterCurseAddon.ability.snowfox.SnowFoxMotion;
import net.jackcooper.shapeShifterCurseAddon.ability.snowfox.SnowMemorySkills;
import net.jackcooper.shapeShifterCurseAddon.action.SscAddonActions;
import net.jackcooper.shapeShifterCurseAddon.balance.BalanceIntegration;
import net.jackcooper.shapeShifterCurseAddon.block.InfusionAltarBlockEntity;
import net.jackcooper.shapeShifterCurseAddon.compat.ConnectorCompat;
import net.jackcooper.shapeShifterCurseAddon.cooldown.SkillCooldowns;
import net.jackcooper.shapeShifterCurseAddon.event.PlayerSessionCleanup;
import net.jackcooper.shapeShifterCurseAddon.evolution.EvolutionManager;
import net.jackcooper.shapeShifterCurseAddon.evolution.EvolutionRegistry;
import net.jackcooper.shapeShifterCurseAddon.evolution.RegEvolutionComponent;
import net.jackcooper.shapeShifterCurseAddon.palette.EyeWhites;
import net.jackcooper.shapeShifterCurseAddon.screen.InfusionAltarScreenHandler;
import net.jackcooper.shapeShifterCurseAddon.skill.FormSkillLoadout;
import net.jackcooper.shapeShifterCurseAddon.spell.ResearchTableManager;
import net.jackcooper.shapeShifterCurseAddon.spell.ScrollWorkshopManager;
import net.jackcooper.shapeShifterCurseAddon.spell.SpellCastManager;
import net.jackcooper.shapeShifterCurseAddon.spell.SpellChannelManager;
import net.jackcooper.shapeShifterCurseAddon.spell.SpellRegistry;
import net.jackcooper.shapeShifterCurseAddon.state.EyeWhiteComponent;
import net.jackcooper.shapeShifterCurseAddon.state.RegSpiderMoonWeaverStateComponent;
import net.jackcooper.shapeShifterCurseAddon.util.AbilityUseGuard;
import net.jackcooper.shapeShifterCurseAddon.util.FormIdentifiers;
import net.jackcooper.shapeShifterCurseAddon.util.WhitelistUtils;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityPose;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.network.packet.s2c.play.EntityStatusEffectS2CPacket;
import net.minecraft.registry.Registries;
import net.minecraft.server.network.ServerPlayNetworkHandler;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Vec3d;
import net.onixary.shapeShifterCurseFabric.integration.origins.registry.ModComponents;
import net.onixary.shapeShifterCurseFabric.player_form.skin.RegPlayerSkinComponent;
import net.onixary.shapeShifterCurseFabric.player_form.utils.PlayerFormComponent;
import net.onixary.shapeShifterCurseFabric.player_form.utils.RegPlayerFormComponent;

public class SscAddonNetworking {
	/** 契灵 - 次要技能：瞬移。payload: byte mode (0=RAYCAST, 1=PLATFORM) */
	public static final Identifier PACKET_MANCIANIMA_TELEPORT = new Identifier("ssc_addon", "mancianima_teleport");
	/** 契灵 - 主要技能：三段标记。无 payload，服务端根据当前状态分支。 */
	public static final Identifier PACKET_MANCIANIMA_PRIMARY = new Identifier("ssc_addon", "mancianima_primary");
	public static final Identifier PACKET_MANCIANIMA_MEMORY = new Identifier("ssc_addon", "mancianima_memory");
	public static final Identifier PACKET_MANCIANIMA_AIM = new Identifier("ssc_addon", "mancianima_aim");
	/** 风灵「疾风连爪」：C2S 上报左键按住(boolean)；S2C 同步爪击阶段(int)+准星条进度(float)。 */
	public static final Identifier PACKET_CLAW_HOLD = new Identifier("ssc_addon", "claw_hold");
	public static final Identifier PACKET_CLAW_STATE = new Identifier("ssc_addon", "claw_state");
	/** 风灵副技能：C2S 按 sp_secondary 触发 +50% 增伤 buff。无 payload。 */
	public static final Identifier PACKET_CLAW_BUFF = new Identifier("ssc_addon", "claw_buff");
	/** 风灵「风之冲刺」：C2S 按主技能键（无 payload，服务端按阶段分支）；S2C 同步阶段(int)+targetY(double)。 */
	public static final Identifier PACKET_WIND_DASH = new Identifier("ssc_addon", "wind_dash");
	public static final Identifier PACKET_DASH_STATE = new Identifier("ssc_addon", "dash_state");
	/** 朔望「灵跃闪身」：S2C 同步第 2 段窗口时长给施法者。payload: varint windowTicks（>0 开启倒数，0 关闭）。 */
	public static final Identifier PACKET_NOVA_LEAP_WINDOW = new Identifier("ssc_addon", "nova_leap_window");
	/** 堕落悦灵「召唤恼鬼」：S2C 同步召唤物存活窗口给施法者。payload: varint windowTicks（>0 开启倒数，0 关闭）。 */
	public static final Identifier PACKET_FALLEN_ALLAY_VEX_WINDOW = new Identifier("ssc_addon", "fallen_allay_vex_window");

	// ===== 白名单 GUI 网络包 =====
	/** S2C，完整名单用于打开或刷新管理界面。 */
	public static final Identifier PACKET_WHITELIST_GUI_SYNC = new Identifier("ssc_addon", "whitelist_gui_sync");
	/** S2C，清除弹命中后只更新已打开的白名单。 */
	public static final Identifier PACKET_WHITELIST_REMOVED = new Identifier("ssc_addon", "whitelist_entry_removed");
	/** C2S：玩家在 GUI 中请求把某 UUID 加入自己的白名单。payload: UUID */
	public static final Identifier PACKET_WHITELIST_GUI_ADD = new Identifier("ssc_addon", "whitelist_gui_add");
	/** C2S：玩家在 GUI 中请求把某 UUID 从自己的白名单移除。payload: UUID */
	public static final Identifier PACKET_WHITELIST_GUI_REMOVE = new Identifier("ssc_addon", "whitelist_gui_remove");
	/** C2S：玩家切换模式。payload: byte (0=默认, 1=自定义) */
	public static final Identifier PACKET_WHITELIST_GUI_MODE = new Identifier("ssc_addon", "whitelist_gui_mode");
	/** C2S：玩家从生物白名单中移除一个 UUID。payload: UUID */
	public static final Identifier PACKET_WHITELIST_GUI_MOB_REMOVE = new Identifier("ssc_addon", "whitelist_gui_mob_remove");

	/** C2S：美西螈装死期间按技能键请求提前结束装死。无 payload。 */
	public static final Identifier PACKET_PLAY_DEAD_END = new Identifier("ssc_addon", "play_dead_end");

	/** C2S：美西螈漩涡开始蓄力。无 payload。 */
	public static final Identifier PACKET_VORTEX_START = new Identifier("ssc_addon", "vortex_start");
	/** C2S：美西螈漩涡释放（提前释放）。无 payload。 */
	public static final Identifier PACKET_VORTEX_RELEASE = new Identifier("ssc_addon", "vortex_release");
	/** C2S：月尘魔法书 - 释放书内指定槽魔法。payload: varint slot。 */
	public static final Identifier PACKET_SPELL_CAST = new Identifier("ssc_addon", "spell_cast");
	/** C2S：月尘魔法书 - 更新当前选中槽（滚轮切换）。payload: varint slot。 */
	public static final Identifier PACKET_SPELL_SELECT = new Identifier("ssc_addon", "spell_select");
	/** C2S：月尘魔法书 - 设置卷轴施放档位（低阶选档，阶段 C §6.4）。payload: varint slot + varint castLevel(0=跟随卷轴等级)。 */
	public static final Identifier PACKET_SPELL_SET_CAST_LEVEL = new Identifier("ssc_addon", "spell_set_cast_level");
	/** C2S：月尘魔法书 - 法力不足三连击触发的临时降档施放（自动选付得起的最高档，本次 CD ×1.2）。payload: varint slot。 */
	public static final Identifier PACKET_SPELL_CAST_DOWNGRADED = new Identifier("ssc_addon", "spell_cast_downgraded");
	/** C2S：月织蛛主动能力（3）切换织网模式。无 payload。 */
	public static final Identifier PACKET_SPIDER_MOON_WEAVER_TOGGLE = new Identifier("ssc_addon", "spider_moon_weaver_toggle");
	/** C2S：月织蛛织网术 - 主键按下开始蓄力。无 payload。 */
	public static final Identifier PACKET_SPIDER_MOON_WEAVER_CHARGE_START = new Identifier("ssc_addon", "spider_moon_weaver_charge_start");
	/** C2S：月织蛛织网术 - 主键按下开始「平铺搭桥」蓄力（双击长按 / 潜行长按触发）。无 payload。 */
	public static final Identifier PACKET_SPIDER_MOON_WEAVER_CHARGE_START_FLAT = new Identifier("ssc_addon", "spider_moon_weaver_charge_start_flat");
	/** C2S：月织蛛织网术 - 主键松开释放。无 payload。 */
	public static final Identifier PACKET_SPIDER_MOON_WEAVER_CHARGE_RELEASE = new Identifier("ssc_addon", "spider_moon_weaver_charge_release");
	/** C2S：月织蛛二段跳 - 空中按跳跃键。无 payload。 */
	public static final Identifier PACKET_SPIDER_MOON_WEAVER_DOUBLE_JUMP = new Identifier("ssc_addon", "spider_moon_weaver_double_jump");
	/** C2S：月织蛛蛛丝荡漾 - 次键按下（发射/断丝切换）。无 payload。 */
	public static final Identifier PACKET_SPIDER_MOON_WEAVER_SWING_PRESS = new Identifier("ssc_addon", "spider_moon_weaver_swing_press");
	/** C2S：月织蛛蛛丝荡漾 - 摆荡中上报当前绳长 + 收放意图（服务端权威扣 mana）。payload: double ropeLen + varint reel(>0收/<0放/0无)。 */
	public static final Identifier PACKET_SPIDER_MOON_WEAVER_SWING_SYNC = new Identifier("ssc_addon", "spider_moon_weaver_swing_sync");	/** C2S：寒棘狐冰刺 - 长按开始蕠力（每 1.2s 凝聚一根冰锥）。无 payload。 */
	public static final Identifier PACKET_FROST_SPIKE_CHARGE_START = new Identifier("ssc_addon", "frost_spike_charge_start");
	/** C2S：寒棘狐冰刺 - 松开停止蕠力（保留已凝聚冰锥）。无 payload。 */
	public static final Identifier PACKET_FROST_SPIKE_CHARGE_RELEASE = new Identifier("ssc_addon", "frost_spike_charge_release");
	/** C2S：寒棘狐冰刺 - 点按发射一根冰锥。无 payload。 */
	public static final Identifier PACKET_FROST_SPIKE_FIRE = new Identifier("ssc_addon", "frost_spike_fire");
	public static final Identifier PACKET_HUNT_MARK = new Identifier("ssc_addon", "frost_hunt_mark");
	public static final Identifier PACKET_SUSPENDED_THORN = new Identifier("ssc_addon", "suspended_thorn");
	/** C2S：寒棘狐凝棘（次技能） - 长按开始蓄力（每 1s 消耗一个环绕冰锥强化）。无 payload。 */
	public static final Identifier PACKET_FROST_SPIKE_SECONDARY_START = new Identifier("ssc_addon", "frost_spike_secondary_start");
	/** C2S：寒棘狐凝棘（次技能） - 松开发射一根强化冰锥。无 payload。 */
	public static final Identifier PACKET_FROST_SPIKE_SECONDARY_RELEASE = new Identifier("ssc_addon", "frost_spike_secondary_release");
    public static final Identifier SALTICIDAE_INPUT = new Identifier("ssc_addon", "salticidae_input");
	/** C2S：跳蛛跳杀 - 主键按下开始蓄力（蓄越久索敌越远）。无 payload。 */
	public static final Identifier PACKET_JUMP_KILL_CHARGE_START = new Identifier("ssc_addon", "jump_kill_charge_start");
	/** C2S：跳蛛跳杀 - 主键松开向前跳扑锁定目标。无 payload。 */
	public static final Identifier PACKET_JUMP_KILL_CHARGE_RELEASE = new Identifier("ssc_addon", "jump_kill_charge_release");
	/** C2S：跳蛛毒液（次技能） - 次键按下（基础区域/丝线强化冲刺由服务端判定）。无 payload。 */
	public static final Identifier PACKET_VENOM_SKILL_PRESS = new Identifier("ssc_addon", "venom_skill_press");
	/** S2C：月织蛛蛛丝荡漾 - 状态同步给附近玩家（销点/绳长/状态/canExtend）。payload: UUID + boolean active + 3×double anchor + double ropeLen + varint state + boolean canExtend。 */
	public static final Identifier PACKET_SPIDER_MOON_WEAVER_SWING_STATE = new Identifier("ssc_addon", "spider_moon_weaver_swing_state");
	/** 安全丝状态，原始窗口后附加维度与绘制截止时间。 */
	public static final Identifier PACKET_JUMP_KILL_SILK_STATE = new Identifier("ssc_addon", "jump_kill_silk_state");

	/** C2S：进化美西蟠上报「真正疾跑键」按住状态（区分双击 W/游泳自动疾跑）。payload: boolean held。 */
	public static final Identifier PACKET_AXOLOTL_SPRINT_KEY = new Identifier("ssc_addon", "axolotl_sprint_key");
	/** S2C：踩网蓝色高亮——仅向施法者发送，令其客户端把受害者描蓝边。payload: varint entityId + varint duration。 */
	public static final Identifier PACKET_WEB_HIGHLIGHT = new Identifier("ssc_addon", "web_highlight");
	public static final Identifier PACKET_DEATH_DOMAIN_OUTLINES = new Identifier("ssc_addon", "death_domain_outlines");
	/** S2C：食梦魔「入梦」目标屏幕粉色晕影——仅向入梦目标本人发送。payload: varint durationTicks（<=0 = 该食梦魔的入梦关系结束）+ UUID nightmareUuid（入梦你的食梦魔）。 */
	public static final Identifier PACKET_DREAM_VEIL = new Identifier("ssc_addon", "dream_veil");
	/** S2C：食梦魔「恐惧」状态——仅向恐惧目标本人发送。payload: varint durationTicks（<=0 = 恐惧结束）。驱动粉雾淡入/心跳节奏/出梦表现。 */
	public static final Identifier PACKET_FEAR_STATE = new Identifier("ssc_addon", "fear_state");
	/** S2C：恐惧目标「1 秒看不见梦魔」窗口——仅向恐惧目标本人发送。payload: UUID nightmareUuid + varint hideTicks。 */
	public static final Identifier PACKET_FEAR_HIDE = new Identifier("ssc_addon", "fear_hide");
	/** S2C：恐惧目标「梦魇显形 1 秒」——梦魔攻击恐惧目标时，该梦魔在其眼里显形（清除隐匿窗口并 1s 内不再隐匿）。payload: UUID nightmareUuid + varint revealTicks。 */
	public static final Identifier PACKET_FEAR_REVEAL = new Identifier("ssc_addon", "fear_reveal");
	/** C2S：注魔台 - 点击「升级」按钮请求升级魔法书。无 payload，服务端重验条件后扣材料。 */
	public static final Identifier PACKET_INFUSION_ALTAR_UPGRADE = new Identifier("ssc_addon", "infusion_altar_upgrade");
	/** C2S：法术研究台 - 抄写法阵。payload: String elementId + varint level。服务端重验：已学习+纸+对应系墨×等级。 */
	public static final Identifier PACKET_FORMATION_SCRIBE = new Identifier("ssc_addon", "formation_scribe");
	/** C2S：法术研究台 - 学习法阵。payload: String elementId + varint level。服务端重验：已记录+月尘够。 */
	public static final Identifier PACKET_FORMATION_LEARN = new Identifier("ssc_addon", "formation_learn");
	/** C2S：卷轴工坊 - 定向制作卷轴（阶段 C）。payload: String spellPath + varint level。重验：图谱+纸+墨+尘。 */
	public static final Identifier PACKET_SCROLL_CRAFT = new Identifier("ssc_addon", "scroll_craft");
	/** C2S：卷轴工坊 - 升级主卷轴（阶段 C）。payload: String spellPath + varint targetLevel。重验：图谱+主卷轴+墨+触媒。 */
	public static final Identifier PACKET_SCROLL_UPGRADE = new Identifier("ssc_addon", "scroll_upgrade");
	/** C2S：卷轴工坊 - 修复卷轴（阶段 C）。无 payload。重验：产出槽卷轴未满+墨×1+尘×2。 */
	public static final Identifier PACKET_SCROLL_REPAIR = new Identifier("ssc_addon", "scroll_repair");
	/** C2S：卷轴工坊 - 拆解卷轴（阶段 C）。无 payload。重验：产出槽有卷轴。 */
	public static final Identifier PACKET_SCROLL_IMPRINT = new Identifier("ssc_addon", "scroll_imprint");
	public static final Identifier PACKET_SCROLL_SALVAGE = new Identifier("ssc_addon", "scroll_salvage");

	/** C2S：进化美西螈主技能「投掷水矛」按键。无 payload。 */
	public static final Identifier PACKET_UPGRADE_AXOLOTL_SPEAR = new Identifier("ssc_addon", "upgrade_axolotl_spear");

	/** S2C：动画调试记录开关切换（由 /ssc_addon debug anim 指令触发，服务端转发给执行者客户端）。无 payload。 */
	public static final Identifier PACKET_ANIM_DEBUG_TOGGLE = new Identifier("ssc_addon", "anim_debug_toggle");
	public static final Identifier PACKET_UPGRADE_AXOLOTL_VORTEX = new Identifier("ssc_addon", "upgrade_axolotl_vortex");
	/** S2C：进化美西螈「投掷水矛」蓄力期手持水矛渲染状态（对追踪者+自身广播）。payload: UUID + boolean charging */
	public static final Identifier PACKET_SPEAR_CHARGE_STATE = new Identifier("ssc_addon", "spear_charge_state");

	// ===== 荧光幼灵技能网络包 =====/** C2S：荧光幼灵主要技能（法阵激光）按键。无 payload。 */
	public static final Identifier PACKET_FLUO_LASER = new Identifier("ssc_addon", "fluo_laser_key");
	/** C2S：荧光幼灵次要技能（潮汐波动）按键。无 payload。 */
	public static final Identifier PACKET_FLUO_TIDAL = new Identifier("ssc_addon", "fluo_tidal_key");
	/** S2C：荧光幼灵「潮汐束缚」把被拴目标的 entityId 同步给客机，用于渲染守卫者激光。payload: varint orbId + varint count + count*varint entityId */
	public static final Identifier PACKET_TIDAL_TETHER = new Identifier("ssc_addon", "tidal_tether");

	// ===== 寒棘狐技能网络包 =====/** S2C：寒棘狐主技能蓄力状态（事件级，蓄力开始/结束各 1 包）：客户端本地自算下个冰锥位的汇聚流，替代原每 4t 粒子波。payload: UUID player + boolean charging */
	public static final Identifier PACKET_FROST_SPIKE_CHARGE_STATE = new Identifier("ssc_addon", "frost_spike_charge_state");

	// ===== SSCA 进化加点系统网络包（框架） =====/** C2S：玩家选择进化路线。payload: String routeId */
	public static final Identifier PACKET_EVO_SELECT_ROUTE = new Identifier("ssc_addon", "evo_select_route");
	/** C2S：玩家选择 SP 分支。payload: String branchId */
	public static final Identifier PACKET_EVO_SELECT_BRANCH = new Identifier("ssc_addon", "evo_select_branch");
	/** C2S：玩家请求解锁一个天赋节点。payload: String nodeId */
	public static final Identifier PACKET_EVO_UNLOCK = new Identifier("ssc_addon", "evo_unlock");
	/** Route-bound purchase and correlated authoritative response (request id, status). */
	public static final Identifier PACKET_EVO_PURCHASE = new Identifier("ssc_addon", "evo_purchase");
    public static final Identifier PACKET_EVO_INVEST = new Identifier("ssc_addon", "evo_invest");
	public static final Identifier PACKET_EVO_RESULT = new Identifier("ssc_addon", "evo_result");
	/** C2S：一次性提交多个待确认节点（按点击顺序），服务端限频一次后顺序逐个解锁。payload: int count + count*String */
	public static final Identifier PACKET_EVO_UNLOCK_BATCH = new Identifier("ssc_addon", "evo_unlock_batch");
	/** C2S：开局选形态界面选定一个 SSCA 进化形态、直接走 SSCA 路线进化。payload: String formId */
	public static final Identifier PACKET_SSCA_START_ROUTE = new Identifier("ssc_addon", "ssca_start_route");
	/** C2S：客机加入后请求服务端把所有在场玩家的形态+皮肤同步过来（修复客机看其它玩家默认白模型）。无 payload */
	public static final Identifier PACKET_REQUEST_ALL_FORM_SYNC = new Identifier("ssc_addon", "request_all_form_sync");
	/** C2S: join repair for this observer; other peers receive only this player's appearance. */
	public static final Identifier PACKET_REQUEST_FORM_SYNC_V2 = new Identifier("ssc_addon", "request_form_sync_v2");
	public static final Identifier PACKET_REQUEST_SELF_FORM_SYNC = new Identifier("ssc_addon", "request_self_form_sync");
	/** S2C：服务端广播所有在场玩家的形态 ID。payload: int count + count*(UUID + String formId) */
	public static final Identifier PACKET_BROADCAST_FORMS = new Identifier("ssc_addon", "broadcast_forms");
	/** S2C：把所有 SSCA 进化路线定义（JSON）同步给客户端，供进化树 UI 渲染。payload: int count + count*(routeId + rawJson) */
	public static final Identifier PACKET_EVO_ROUTES_SYNC = new Identifier("ssc_addon", "evo_routes_sync");
	/** S2C：把服务端的法术数值配置（JSON）同步给客机（多人环境客户端无 datapack 数据，tooltip/HUD 数值需一致）。
	 *  payload: int count + count*(spellPath + rawJson) */
	public static final Identifier PACKET_SPELL_CONFIG_SYNC = new Identifier("ssc_addon", "spell_config_sync");
	/** S2C：灵能宝珠长按成功后，让客户端打开「转职选择形态」界面。无 payload。 */
	public static final Identifier PACKET_OPEN_JOB_CHANGE = new Identifier("ssc_addon", "open_job_change");
	/** C2S：玩家在转职界面选定目标进化形态并确认。payload: String formId */
	public static final Identifier PACKET_JOB_CHANGE_CONFIRM = new Identifier("ssc_addon", "job_change_confirm");
	/** C2S：玩家打开进化加点界面（触发旧存档迁移检测）。无 payload。 */
	public static final Identifier PACKET_EVO_OPEN = new Identifier("ssc_addon", "evo_open");

	/** C2S 限频：每玩家每个事件类型记录上一次服务端接收时间，防外挂客户端 spam。 */
	private static final Map<UUID, Long> LAST_WHITELIST_PACKET_TICK = new ConcurrentHashMap<>();
	/** 同一玩家两次白名单操作的最小间隔，单位：millis。 */
	private static final long WHITELIST_PACKET_MIN_INTERVAL_MS = 100L;
	private static final FormRepairBudget FORM_REPAIR_BUDGET = new FormRepairBudget();
	private static final Set<ServerPlayNetworkHandler> SELF_FORM_SYNCED = new HashSet<>();
	private static final EvolutionRequestBudget EVOLUTION_BUDGET = new EvolutionRequestBudget();

	/**
	 * 检查玩家是否在限频阈值内 spam。返回 true 表示该包应被丢弃。
	 * 使用 ConcurrentHashMap 保证多玩家环境下线程安全。
	 */
	private static boolean isRateLimited(ServerPlayerEntity player) {
		long now = System.currentTimeMillis();
		Long last = LAST_WHITELIST_PACKET_TICK.put(player.getUuid(), now);
		return last != null && (now - last) < WHITELIST_PACKET_MIN_INTERVAL_MS;
	}

	/**
	 * 技能键打断网关（2026-09-22 需求）：玩家正在施法读条时按下 SP 技能键 →
	 * 立即按自身打断位取消当前施法（领域等读条法术被打断），随后技能正常生效。
	 * 仅包技能触发类包；施法系统自身的 cast/select/release 包不走此处（防自咬尾巴）。
	 */
	private static void runSkillAction(ServerPlayerEntity player, Runnable action) {
        if (AbilityUseGuard.blocked(player)) return;
        if (!BalanceIntegration.isPlayerReady(player)) return;
        runSkillCleanup(player, action);
    }

    private static void runSkillCleanup(ServerPlayerEntity player, Runnable action) {
		if (AbilityUseGuard.blocked(player)) {
			ControlledAbilityInterruption.interrupt(player);
			return;
		}
		if(!SpellChannelManager.onSkillAction(player))return;
		action.run();
	}

	/** 玩家退服时调用：清理限频时间戳，防止僵尸 UUID 长期积累。 */
	public static void onPlayerDisconnect(UUID uuid) {
		LAST_WHITELIST_PACKET_TICK.remove(uuid);
	}

	/** 客户端：发送无 payload 的空包（统一收拢各按键检测器的 send 样板）。 */
	@Environment(EnvType.CLIENT)
	public static void sendEmpty(Identifier packet) {
		ClientPlayNetworking.send(packet,
				PacketByteBufs.empty());
	}

	/** 风灵「疾风连爪」：同步爪击阶段(phase)与准星条进度给客户端。 */
	public static void syncClawState(ServerPlayerEntity player, int phase, float crosshairProgress) {
		syncClawState(player, phase, crosshairProgress, 0);
	}

	public static void syncClawState(ServerPlayerEntity player, int phase, float crosshairProgress, float recoveryStep) {
		PacketByteBuf buf = PacketByteBufs.create();
		buf.writeInt(phase);
		buf.writeFloat(crosshairProgress);
		buf.writeFloat(recoveryStep);
		buf.writeLong(player.getWorld().getTime());
		buf.writeIdentifier(player.getWorld().getRegistryKey().getValue());
		buf.writeVarInt(player.getId());
		ServerPlayNetworking.send(player, PACKET_CLAW_STATE, buf);
	}

	/** 风灵「风之冲刺」：同步阶段(phase)与目标悬浮 Y 给客户端（驱动落点预览）。 */
	public static void syncDashState(ServerPlayerEntity player, int phase, double targetY) {
		syncDashState(player, phase, targetY, 16.0, 3.0);
	}

	public static void syncDashState(ServerPlayerEntity player, int phase, double targetY, double range, double radius) {
		syncDashState(player, phase, targetY, range, radius, 0);
	}

	public static void syncDashState(ServerPlayerEntity player, int phase, double targetY, double range, double radius, int hoverElapsed) {
		PacketByteBuf buf = PacketByteBufs.create();
		buf.writeInt(phase);
		buf.writeDouble(targetY);
		buf.writeDouble(range);
		buf.writeDouble(radius);
		buf.writeIdentifier(player.getWorld().getRegistryKey().getValue());
		buf.writeVarInt(player.getId());
		buf.writeVarInt(Math.max(0, hoverElapsed));
		ServerPlayNetworking.send(player, PACKET_DASH_STATE, buf);
	}

	/** 朔望「灵跃闪身」：同步第 2 段灵跃窗口给施法者（>0 = 窗口时长开启倒数，0 = 窗口关闭）。 */
	public static void syncNovaLeapWindow(ServerPlayerEntity player, int windowTicks) {
		syncNovaLeapWindow(player, windowTicks, windowTicks);
	}

	public static void syncNovaLeapWindow(ServerPlayerEntity player, int windowTicks, int totalTicks) {
		PacketByteBuf buf = PacketByteBufs.create();
		buf.writeVarInt(windowTicks);
		buf.writeIdentifier(player.getWorld().getRegistryKey().getValue());
		buf.writeVarInt(player.getId());
		buf.writeVarInt(Math.max(windowTicks, totalTicks));
		ServerPlayNetworking.send(player, PACKET_NOVA_LEAP_WINDOW, buf);
	}

	/** 堕落悦灵「召唤恼鬼」：同步召唤物存活窗口给施法者（>0 = 存活时长开启倒数，0 = 召唤物全灭/关闭）。 */
	public static void syncFallenAllayVexWindow(ServerPlayerEntity player, int windowTicks) {
		PacketByteBuf buf = PacketByteBufs.create();
		buf.writeVarInt(windowTicks);
		buf.writeIdentifier(player.getWorld().getRegistryKey().getValue());
		buf.writeVarInt(player.getId());
		ServerPlayNetworking.send(player, PACKET_FALLEN_ALLAY_VEX_WINDOW, buf);
	}

	/** 进化美西螈「投掷水矛」：向追踪该玩家的客户端 + 玩家自身广播蓄力手持水矛渲染状态。 */
	public static void syncSpearChargeState(ServerPlayerEntity player, boolean charging) {
		PacketByteBuf buf = PacketByteBufs.create();
		buf.writeUuid(player.getUuid());
		buf.writeBoolean(charging);
		buf.writeIdentifier(player.getWorld().getRegistryKey().getValue());
		for (ServerPlayerEntity viewer :
				PlayerLookup.tracking(player)) {
			ServerPlayNetworking.send(viewer, PACKET_SPEAR_CHARGE_STATE, PacketByteBufs.copy(buf));
		}
		ServerPlayNetworking.send(player, PACKET_SPEAR_CHARGE_STATE, buf);
	}

	/** 寒棘狐主技能蓄力状态广播（蓄力开始/结束各 1 包）：客户端本地自算下个冰锥位汇聚流。 */
	public static void syncFrostSpikeChargeState(ServerPlayerEntity player, boolean charging) {
		PacketByteBuf buf = PacketByteBufs.create();
		buf.writeUuid(player.getUuid());
		buf.writeBoolean(charging);
		buf.writeIdentifier(player.getWorld().getRegistryKey().getValue());
		for (ServerPlayerEntity viewer :
				PlayerLookup.tracking(player)) {
			ServerPlayNetworking.send(viewer, PACKET_FROST_SPIKE_CHARGE_STATE, PacketByteBufs.copy(buf));
		}
		ServerPlayNetworking.send(player, PACKET_FROST_SPIKE_CHARGE_STATE, buf);
	}

	private static void sendChargeState(ServerPlayerEntity observer, ServerPlayerEntity owner, Identifier channel, boolean charging) {
		if (!ServerPlayNetworking.canSend(observer, channel)) return;
		var buf = PacketByteBufs.create();
		buf.writeUuid(owner.getUuid());
		buf.writeBoolean(charging);
		buf.writeIdentifier(owner.getWorld().getRegistryKey().getValue());
		ServerPlayNetworking.send(observer, channel, buf);
	}

	public static void syncDeathDomainOutlines(ServerPlayerEntity owner, Set<UUID> before, Set<UUID> after) {
		if (owner.networkHandler == null || !ServerPlayNetworking.canSend(owner, PACKET_DEATH_DOMAIN_OUTLINES)) return;
		sendDeathDomainOutlines(owner, false, before.stream().filter(id -> !after.contains(id)).toList());
		sendDeathDomainOutlines(owner, true, after.stream().filter(id -> !before.contains(id)).toList());
	}

	private static void sendDeathDomainOutlines(ServerPlayerEntity owner, boolean add, List<UUID> targets) {
		for (List<UUID> batch : Lists.partition(targets, 256)) {
			PacketByteBuf buf = new PacketByteBuf(Unpooled.buffer());
			buf.writeIdentifier(owner.getWorld().getRegistryKey().getValue());
			buf.writeVarInt(owner.getId());
			buf.writeBoolean(add);
			buf.writeCollection(batch, PacketByteBuf::writeUuid);
			ServerPlayNetworking.send(owner, PACKET_DEATH_DOMAIN_OUTLINES, buf);
		}
	}

	/** S2C：向施法者发「高亮」（默认蓝色），令其客户端把 entityId 对应实体描边 duration tick。 */
	public static void sendWebHighlight(ServerPlayerEntity owner, int entityId, int durationTicks) {
		sendWebHighlight(owner, entityId, durationTicks, 0x3AA0FF);
	}

	/** S2C：向施法者发「高亮」并指定描边颜色（RGB），仅施法者可见。
	 * 食梦魔「入梦」过滤：接收者（施法者）被目标入梦 → 高光不发送（入梦者看不到食梦魔的描边）。 */
	public static void sendWebHighlight(ServerPlayerEntity owner, int entityId, int durationTicks, int color) {
		sendWebHighlight(owner, entityId, durationTicks, color, null);
	}

	public static void sendWebHighlight(ServerPlayerEntity owner, int entityId, int durationTicks, int color, UUID dreamTarget) {
		if (durationTicks > 0 && owner.getWorld() instanceof ServerWorld sw) {
			Entity e = sw.getEntityById(entityId);
			if (NightmareSpookManager.isIllusion(e)) return;
			if (e instanceof LivingEntity living
					&& NightmareDreamManager.isBlocked(owner, living)) {
				return;
			}
		}
		PacketByteBuf buf = PacketByteBufs.create();
		buf.writeVarInt(entityId);
		buf.writeVarInt(durationTicks);
		buf.writeInt(color);
		if (dreamTarget != null) buf.writeUuid(dreamTarget);
		ServerPlayNetworking.send(owner, PACKET_WEB_HIGHLIGHT, buf);
	}

	/** S2C：向入梦目标本人发「粉色晕影 + 入梦你的食梦魔 UUID」（duration<=0 = 该食梦魔的入梦关系结束，客户端移除关系），仅目标可见。 */
	public static void sendDreamVeil(ServerPlayerEntity target, int durationTicks, UUID nightmareUuid) {
		PacketByteBuf buf = PacketByteBufs.create();
		buf.writeVarInt(durationTicks);
		buf.writeUuid(nightmareUuid);
		ServerPlayNetworking.send(target, PACKET_DREAM_VEIL, buf);
	}

	/** S2C：向恐惧目标本人发「恐惧」状态（duration<=0 = 结束），仅目标可见。 */
	public static void sendFearState(ServerPlayerEntity target, int durationTicks) {
		PacketByteBuf buf = PacketByteBufs.create();
		buf.writeVarInt(durationTicks);
		ServerPlayNetworking.send(target, PACKET_FEAR_STATE, buf);
	}

	/** S2C：向恐惧目标本人发「1 秒看不见该梦魔」窗口，仅目标可见。 */
	public static void sendFearHide(ServerPlayerEntity target, UUID nightmareUuid, int hideTicks) {
		PacketByteBuf buf = PacketByteBufs.create();
		buf.writeUuid(nightmareUuid);
		buf.writeVarInt(hideTicks);
		ServerPlayNetworking.send(target, PACKET_FEAR_HIDE, buf);
	}

	/** S2C：向恐惧目标本人发「梦魇显形 N tick」（清除该梦魔的隐匿窗口 + 显形期内不触发新隐匿），仅目标可见。 */
	public static void sendFearReveal(ServerPlayerEntity target, UUID nightmareUuid, int revealTicks) {
		PacketByteBuf buf = PacketByteBufs.create();
		buf.writeUuid(nightmareUuid);
		buf.writeVarInt(revealTicks);
		ServerPlayNetworking.send(target, PACKET_FEAR_REVEAL, buf);
	}

	/** S2C：月织蛛蛛丝荡漾 - 向追踪该玩家的客户端 + 玩家自身广播摆荡状态（销点/绳长/状态/canExtend）。 */
	public static void syncSwingState(ServerPlayerEntity player, boolean active,
	                                  double ax, double ay, double az, double ropeLen, int state, boolean canExtend, int tetherEntityId) {
		PacketByteBuf buf = PacketByteBufs.create();
		buf.writeUuid(player.getUuid());
		buf.writeBoolean(active);
		buf.writeDouble(ax);
		buf.writeDouble(ay);
		buf.writeDouble(az);
		buf.writeDouble(ropeLen);
		buf.writeVarInt(state);
		buf.writeBoolean(canExtend);
		buf.writeInt(tetherEntityId);
		buf.writeIdentifier(player.getWorld().getRegistryKey().getValue());
		for (ServerPlayerEntity viewer :
				PlayerLookup.tracking(player)) {
			ServerPlayNetworking.send(viewer, PACKET_SPIDER_MOON_WEAVER_SWING_STATE,
					PacketByteBufs.copy(buf));
		}
		ServerPlayNetworking.send(player, PACKET_SPIDER_MOON_WEAVER_SWING_STATE, buf);
	}

	/** S2C：向执行者发「动画调试记录开关切换」，客户端收到后切换本地日志记录。 */
	public static void sendAnimDebugToggle(ServerPlayerEntity player) {
		ServerPlayNetworking.send(player, PACKET_ANIM_DEBUG_TOGGLE,
				PacketByteBufs.create());
	}

	/** The original window is also the HUD denominator. A recall in progress can outlast it. */
	public static void sendJumpKillSilk(ServerPlayerEntity player, ServerPlayerEntity viewer,
									   Vec3d anchor, int windowTicks, long deadline, long visibleUntil) {
		PacketByteBuf buf = PacketByteBufs.create();
		buf.writeUuid(player.getUuid());
		buf.writeBoolean(windowTicks > 0);
		buf.writeDouble(anchor.x);
		buf.writeDouble(anchor.y);
		buf.writeDouble(anchor.z);
		buf.writeVarInt(windowTicks);
		buf.writeLong(deadline - windowTicks);
		buf.writeIdentifier(player.getWorld().getRegistryKey().getValue());
		buf.writeLong(visibleUntil);
		if (viewer != null) {
			ServerPlayNetworking.send(viewer, PACKET_JUMP_KILL_SILK_STATE, buf);
			return;
		}
		for (ServerPlayerEntity tracking : PlayerLookup.tracking(player)) {
			ServerPlayNetworking.send(tracking, PACKET_JUMP_KILL_SILK_STATE, PacketByteBufs.copy(buf));
		}
		ServerPlayNetworking.send(player, PACKET_JUMP_KILL_SILK_STATE, buf);
	}

	public static void registerServerReceivers() {
		ServerPlayNetworking.registerGlobalReceiver(EyeWhiteComponent.ID, (server, player, handler, buf, sender) -> {
			if (buf.readableBytes() != 2 * Integer.BYTES) return;
			var colors = new EyeWhites(buf.readInt(), buf.readInt());
			ServerPacketExecutor.execute(server, player, handler, false, () -> EyeWhiteComponent.set(player, colors));
		});
		AbyssalExtinguish.registerServerReceiver();
		FigurineRevealPacket.registerServerReceiver();
        registerEvolutionRouteSync();
        PlayerSessionCleanup.register((handler, server) -> {
            FORM_REPAIR_BUDGET.remove(handler);
            SELF_FORM_SYNCED.remove(handler);
            LAST_WHITELIST_PACKET_TICK.remove(handler.player.getUuid());
        });
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
            FORM_REPAIR_BUDGET.clear();
            SELF_FORM_SYNCED.clear();
            LAST_WHITELIST_PACKET_TICK.clear();
        });
		// 施法打断网关（2026-09-22 需求）：玩家正在施法读条时按下任何 SP 技能键 → 立即按
		// 自身打断位取消当前施法（领域等读条法术会被打断），技能本身继续正常生效。
		// 各技能 receiver 的 server.execute 体统一经 runSkillAction 包装。
		ServerPlayNetworking.registerGlobalReceiver(PACKET_MANCIANIMA_TELEPORT, (server, player, handler, buf, responseSender) -> {
			if (buf.readableBytes() != 1) return;
			byte mode = buf.readByte();
			if (mode != 0 && mode != 1) return;
			ServerPacketExecutor.execute(server, player, handler, () -> runSkillAction(player, () -> MancianimaTeleport.execute(player, mode)));
		});

		ServerPlayNetworking.registerGlobalReceiver(PACKET_MANCIANIMA_PRIMARY, (server, player, handler, buf, responseSender) -> {
			if (buf.isReadable()) return;
			ServerPacketExecutor.execute(server, player, handler, () -> runSkillAction(player, () -> MancianimaPrimary.execute(player)));
		});

		ServerPlayNetworking.registerGlobalReceiver(PACKET_MANCIANIMA_AIM, (server, player, handler, buf, responseSender) -> {
			if (buf.readableBytes() != Integer.BYTES) return;
			int id = buf.readInt();
			ServerPacketExecutor.execute(server, player, handler, () -> {
				boolean eligible = player.getWorld().getEntityById(id) instanceof LivingEntity target
						&& MancianimaMemorySkills.canPreviewAttack(player, target);
				var reply = PacketByteBufs.create();
				reply.writeInt(id);
				reply.writeBoolean(eligible);
				ServerPlayNetworking.send(player, PACKET_MANCIANIMA_AIM, reply);
			});
		});
		ServerPlayNetworking.registerGlobalReceiver(PACKET_MANCIANIMA_MEMORY, (server, player, handler, buf, responseSender) -> {
			if (buf.readableBytes() != 1) return;
			int index = buf.readUnsignedByte();
			if (index != 2 && index != 3) return;
			ServerPacketExecutor.execute(server, player, handler, () -> runSkillAction(player, () -> MancianimaMemorySkills.cast(player, index)));
		});

		ServerPlayNetworking.registerGlobalReceiver(SnowMemorySkills.INPUT, (server, player, handler, buf, responseSender) -> {
			if (buf.readableBytes() != 1) return;
			int key = buf.readUnsignedByte();
			if (key == SnowMemorySkills.STOP_BREATH) {
				ServerPacketExecutor.execute(server, player, handler, () -> SnowMemorySkills.stopBreath(player));
			} else if (key == 2 || key == 3 || key == 6 || key == 7) {
				ServerPacketExecutor.execute(server, player, handler, () -> runSkillAction(player, () -> SnowMemorySkills.press(player, key)));
			}
		});

		// 白名单 GUI - 添加
		ServerPlayNetworking.registerGlobalReceiver(PACKET_WHITELIST_GUI_ADD, (server, player, handler, buf, responseSender) -> {
			UUID target = buf.readUuid();
			ServerPacketExecutor.execute(server, player, handler, () -> {
				if (isRateLimited(player)) return; // 防 spam
				if (target.equals(player.getUuid()) || WhitelistUtils.fixedParents(player).includes(target)) return;
				// 限制单玩家白名单总容量，防恶意客户端纯增加坚持性 tag 撑爆服务端存储
				String tag = AllaySPGroupHeal.WHITELIST_TAG_PREFIX + target.toString();
				long existing = player.getCommandTags().stream()
					.filter(t -> t.startsWith(AllaySPGroupHeal.WHITELIST_TAG_PREFIX)).count();
				if (!player.getCommandTags().contains(tag) && existing >= 256L) return; // 每人最多 256 个
				player.getCommandTags().add(tag);
				sendWhitelistSync(player);
			});
		});

		// 白名单 GUI - 移除
		ServerPlayNetworking.registerGlobalReceiver(PACKET_WHITELIST_GUI_REMOVE, (server, player, handler, buf, responseSender) -> {
			UUID target = buf.readUuid();
			ServerPacketExecutor.execute(server, player, handler, () -> {
				if (isRateLimited(player)) return;
				AllaySPGroupHeal.removeFromWhitelistByUuid(player, target);
				sendWhitelistSync(player);
			});
		});

		// 白名单 GUI - 切换默认/自定义模式
		ServerPlayNetworking.registerGlobalReceiver(PACKET_WHITELIST_GUI_MODE, (server, player, handler, buf, responseSender) -> {
			byte mode = buf.readByte();
			ServerPacketExecutor.execute(server, player, handler, () -> {
				if (isRateLimited(player)) return;
				WhitelistUtils.setCustomMode(player, mode == 1);
				sendWhitelistSync(player);
			});
		});

		// 白名单 GUI - 生物移除
		ServerPlayNetworking.registerGlobalReceiver(PACKET_WHITELIST_GUI_MOB_REMOVE, (server, player, handler, buf, responseSender) -> {
			UUID mobUuid = buf.readUuid();
			ServerPacketExecutor.execute(server, player, handler, () -> {
				if (isRateLimited(player)) return;
				WhitelistUtils.removeMobFromWhitelist(player, mobUuid);
				// 同时清掉友军标记双写时写入的 player 前缀 tag，避免残留导致 count 不一致
				AllaySPGroupHeal.removeFromWhitelistByUuid(player, mobUuid);
				sendWhitelistSync(player);
			});
		});

		// SSCA 美西螈装死 - 提前结束（装死期间按 sp_secondary）
		ServerPlayNetworking.registerGlobalReceiver(PACKET_PLAY_DEAD_END, (server, player, handler, buf, responseSender) -> {
			ServerPacketExecutor.execute(server, player, handler, () -> {
				if (!player.hasStatusEffect(SscAddon.PLAYING_DEAD)) return;
				player.removeStatusEffect(SscAddon.PLAYING_DEAD);
				player.removeStatusEffect(StatusEffects.BLINDNESS);
				player.removeStatusEffect(StatusEffects.SLOWNESS);
				player.setPose(EntityPose.STANDING);
				// 提前结束：CD 从此刻起按 power JSON extra_cooldowns.early_end 重新起算。
				// 防 0 覆写守卫（2026-09-29 问题2 真因）：羊形态期间（无美西螈 power）或任何
				// spec 查不到的时刻，extra() 会返回 0，force(0) 会把正在走的装死 CD 直接清空
				//——必须先确认身上真有该技能 power 才结算 early_end。
				String playDead = SscAddonActions.PLAY_DEAD_SKILL_ID;
				int earlyEnd = SkillCooldowns.extra(player, playDead, "early_end");
				if (earlyEnd > 0) {
					SkillCooldowns.force(player, playDead, earlyEnd);
				}
			});
		});


		// SSCA 美西螈漩涡蓄力 - 开始 / 释放
		ServerPlayNetworking.registerGlobalReceiver(PACKET_VORTEX_START, (server, player, handler, buf, responseSender) -> {
			ServerPacketExecutor.execute(server, player, handler, () -> runSkillAction(player, () -> VortexChargeManager.start(player)));
		});
		ServerPlayNetworking.registerGlobalReceiver(PACKET_VORTEX_RELEASE, (server, player, handler, buf, responseSender) -> {
			ServerPacketExecutor.execute(server, player, handler, () -> runSkillCleanup(player, () -> VortexChargeManager.release(player)));
		});

		// SSCA 月尘魔法书 - 施法 / 切换选中槽
		ServerPlayNetworking.registerGlobalReceiver(PACKET_SPELL_CAST, (server, player, handler, buf, responseSender) -> {
			int slot = buf.readVarInt();
			int token = buf.readVarInt();
			ServerPacketExecutor.execute(server, player, handler, () -> SpellCastManager.cast(player, slot, token));
		});
		ServerPlayNetworking.registerGlobalReceiver(PACKET_SPELL_SELECT, (server, player, handler, buf, responseSender) -> {
			int slot = buf.readVarInt();
			ServerPacketExecutor.execute(server, player, handler, () -> SpellCastManager.setSelected(player, slot));
		});
		// 月尘魔法书 - 设置卷轴施放档位（低阶选档，阶段 C §6.4）：服务端权威校验并写卷轴 NBT（经饰品同步）
		ServerPlayNetworking.registerGlobalReceiver(PACKET_SPELL_SET_CAST_LEVEL, (server, player, handler, buf, responseSender) -> {
			int slot = buf.readVarInt();
			int castLevel = buf.readVarInt();
			ServerPacketExecutor.execute(server, player, handler, () -> {
				if (isRateLimited(player)) return;
				SpellCastManager.setCastLevel(player, slot, castLevel);
			});
		});
		// 月尘魔法书 - 临时降档施放（法力不足三连击触发）：服务端自动选付得起的最高档，本次 CD ×1.2
		ServerPlayNetworking.registerGlobalReceiver(PACKET_SPELL_CAST_DOWNGRADED, (server, player, handler, buf, responseSender) -> {
			int slot = buf.readVarInt();
			int token = buf.readVarInt();
			ServerPacketExecutor.execute(server, player, handler, () -> {
				if (isRateLimited(player)) return;
				SpellCastManager.castDowngraded(player, slot, token);
			});
		});

		// SSCA 注魔台 - 点击「升级」按钮（服务端权威重验：书可升级 + 催化塑形核心 + 燃料纯晶）
		ServerPlayNetworking.registerGlobalReceiver(PACKET_INFUSION_ALTAR_UPGRADE, (server, player, handler, buf, responseSender) -> {
			ServerPacketExecutor.execute(server, player, handler, () -> {
				if (player.currentScreenHandler instanceof InfusionAltarScreenHandler sh
						&& !sh.isMaintenance() && sh.canUse(player) && sh.getInventory() instanceof InfusionAltarBlockEntity be) {
					be.tryUpgrade(player);
				}
			});
		});

		ServerPlayNetworking.registerGlobalReceiver(PACKET_FORMATION_SCRIBE, (server, player, handler, buf, responseSender) -> {
			String element=buf.readString(64),variant=buf.readString(64);int level=buf.readVarInt();
			ServerPacketExecutor.execute(server, player, handler, ()->{if(!isRateLimited(player))ResearchTableManager.scribe(player,element,variant,level);});
		});
		ServerPlayNetworking.registerGlobalReceiver(PACKET_FORMATION_LEARN, (server, player, handler, buf, responseSender) -> {
			String element=buf.readString(64),variant=buf.readString(64);int level=buf.readVarInt();
			ServerPacketExecutor.execute(server, player, handler, ()->{if(!isRateLimited(player))ResearchTableManager.learn(player,element,variant,level,0);});
		});
		// SSCA 卷轴工坊四包（阶段 C，服务端权威重验 ScrollWorkshopManager）
		ServerPlayNetworking.registerGlobalReceiver(PACKET_SCROLL_CRAFT, (server, player, handler, buf, responseSender) -> {
			String spellPath = buf.readString(64);
			int level = buf.readVarInt();
			ServerPacketExecutor.execute(server, player, handler, () -> {
				if (isRateLimited(player)) return;
				ScrollWorkshopManager.craft(player, spellPath, level);
			});
		});
		ServerPlayNetworking.registerGlobalReceiver(PACKET_SCROLL_UPGRADE, (server, player, handler, buf, responseSender) -> {
			String spellPath = buf.readString(64);
			int targetLevel = buf.readVarInt();
			ServerPacketExecutor.execute(server, player, handler, () -> {
				if (isRateLimited(player)) return;
				ScrollWorkshopManager.upgrade(player, spellPath, targetLevel);
			});
		});
		ServerPlayNetworking.registerGlobalReceiver(PACKET_SCROLL_REPAIR, (server, player, handler, buf, responseSender) -> {
			ServerPacketExecutor.execute(server, player, handler, () -> {
				if (isRateLimited(player)) return;
				ScrollWorkshopManager.repair(player);
			});
		});
		ServerPlayNetworking.registerGlobalReceiver(PACKET_SCROLL_IMPRINT,(server,player,handler,buf,sender)->ServerPacketExecutor.execute(server, player, handler, ()->{if(!isRateLimited(player))ScrollWorkshopManager.imprint(player);}));
        ServerPlayNetworking.registerGlobalReceiver(PACKET_SCROLL_SALVAGE, (server, player, handler, buf, responseSender) -> {
			ServerPacketExecutor.execute(server, player, handler, () -> {
				if (isRateLimited(player)) return;
				ScrollWorkshopManager.salvage(player);
			});
		});

		// SSCA 月织蛛「织网术」- 切换模式 / 开始蓄力 / 释放
		ServerPlayNetworking.registerGlobalReceiver(PACKET_SPIDER_MOON_WEAVER_TOGGLE, (server, player, handler, buf, responseSender) -> {
			ServerPacketExecutor.execute(server, player, handler, () -> runSkillAction(player, () -> SpiderMoonWeaverWebManager.toggleMode(player)));
		});
		ServerPlayNetworking.registerGlobalReceiver(PACKET_SPIDER_MOON_WEAVER_CHARGE_START, (server, player, handler, buf, responseSender) -> {
			ServerPacketExecutor.execute(server, player, handler, () -> runSkillAction(player, () -> SpiderMoonWeaverWebManager.start(player)));
		});
		ServerPlayNetworking.registerGlobalReceiver(PACKET_SPIDER_MOON_WEAVER_CHARGE_START_FLAT, (server, player, handler, buf, responseSender) -> {
			ServerPacketExecutor.execute(server, player, handler, () -> runSkillAction(player, () -> SpiderMoonWeaverWebManager.startFlat(player)));
		});
		ServerPlayNetworking.registerGlobalReceiver(PACKET_SPIDER_MOON_WEAVER_CHARGE_RELEASE, (server, player, handler, buf, responseSender) -> {
			ServerPacketExecutor.execute(server, player, handler, () -> runSkillCleanup(player, () -> SpiderMoonWeaverWebManager.release(player)));
		});
		// SSCA 月织蛛二段跳 - 空中按跳跃键触发（跳跃由客户端原版 jump() 完成，此处仅广播音效粒子）
		ServerPlayNetworking.registerGlobalReceiver(PACKET_SPIDER_MOON_WEAVER_DOUBLE_JUMP, (server, player, handler, buf, responseSender) -> {
			ServerPacketExecutor.execute(server, player, handler, () -> runSkillAction(player, () -> SpiderMoonWeaverDoubleJumpManager.onDoubleJump(player)));
		});
		// SSCA 月织蛛蛛丝荡漾 - 次键按下（发射 / 断丝切换）
		ServerPlayNetworking.registerGlobalReceiver(PACKET_SPIDER_MOON_WEAVER_SWING_PRESS, (server, player, handler, buf, responseSender) -> {
			ServerPacketExecutor.execute(server, player, handler, () -> runSkillAction(player, () -> SpiderMoonWeaverSwingManager.onSecondaryPress(player)));
		});		// SSCA 寒棘狐冰刺 - 蕠力开始 / 停止 / 发射
		ServerPlayNetworking.registerGlobalReceiver(PACKET_FROST_SPIKE_CHARGE_START, (server, player, handler, buf, responseSender) -> {
			ServerPacketExecutor.execute(server, player, handler, () -> runSkillAction(player, () -> FrostSpikeManager.startCharge(player)));
		});
		ServerPlayNetworking.registerGlobalReceiver(PACKET_FROST_SPIKE_CHARGE_RELEASE, (server, player, handler, buf, responseSender) -> {
			ServerPacketExecutor.execute(server, player, handler, false, () -> runSkillCleanup(player, () -> FrostSpikeManager.stopCharge(player)));
		});
		ServerPlayNetworking.registerGlobalReceiver(PACKET_HUNT_MARK, (server, player, handler, buf, responseSender) -> {
			if (buf.isReadable()) return;
			ServerPacketExecutor.execute(server, player, handler, () -> runSkillAction(player, () -> FrostSpikeManager.mark(player)));
		});
		ServerPlayNetworking.registerGlobalReceiver(PACKET_SUSPENDED_THORN, (server, player, handler, buf, responseSender) -> {
			if (buf.isReadable()) return;
			ServerPacketExecutor.execute(server, player, handler, () -> runSkillAction(player, () -> FrostSpikeManager.suspendOrFire(player)));
		});
		ServerPlayNetworking.registerGlobalReceiver(PACKET_FROST_SPIKE_FIRE, (server, player, handler, buf, responseSender) -> {
			ServerPacketExecutor.execute(server, player, handler, () -> runSkillAction(player, () -> FrostSpikeManager.fire(player)));
		});
		// SSCA 寒棘狐凝棘（次技能） - 蓄力开始 / 发射
		ServerPlayNetworking.registerGlobalReceiver(PACKET_FROST_SPIKE_SECONDARY_START, (server, player, handler, buf, responseSender) -> {
			ServerPacketExecutor.execute(server, player, handler, () -> runSkillAction(player, () -> FrostSpikeManager.startSecondaryCharge(player)));
		});
		ServerPlayNetworking.registerGlobalReceiver(PACKET_FROST_SPIKE_SECONDARY_RELEASE, (server, player, handler, buf, responseSender) -> {
			ServerPacketExecutor.execute(server, player, handler, () -> runSkillAction(player, () -> FrostSpikeManager.releaseSecondary(player)));
		});
		// SSCA 跳蛛跳杀 - 蓄力开始 / 松开跳杀
		ServerPlayNetworking.registerGlobalReceiver(PACKET_JUMP_KILL_CHARGE_START, (server, player, handler, buf, responseSender) -> {
            ServerPacketExecutor.execute(server, player, handler, () -> {
                if (FormSkillLoadout.slotOf(player, FormIdentifiers.SPIDER_SALTICIDAE, 0) < 0) return;
                // 安全丝能打断下砸，只放行这次回拉，保留强控和变形限制。
                if (StompLeap.locked(player)) {
                    if (JumpKillManager.hasActiveSilk(player) && !AbilityUseGuard.fullyControlled(player)
                            && !player.hasStatusEffect(SscAddon.SHEEP_FORM) && BalanceIntegration.isPlayerReady(player)
                            && SpellChannelManager.onSkillAction(player)) {
                        JumpKillManager.startCharge(player);
                    }
                    return;
                }
                runSkillAction(player, () -> JumpKillManager.startCharge(player));
            });
		});
		ServerPlayNetworking.registerGlobalReceiver(PACKET_JUMP_KILL_CHARGE_RELEASE, (server, player, handler, buf, responseSender) -> {
			ServerPacketExecutor.execute(server, player, handler, () -> runSkillCleanup(player, () -> JumpKillManager.release(player)));
		});
		// SSCA 跳蛛毒液（次技能） - 按下触发
		ServerPlayNetworking.registerGlobalReceiver(PACKET_VENOM_SKILL_PRESS, (server, player, handler, buf, responseSender) -> {
            ServerPacketExecutor.execute(server, player, handler, () -> {
                if (FormSkillLoadout.slotOf(player, FormIdentifiers.SPIDER_SALTICIDAE, 1) >= 0) {
                    runSkillAction(player, () -> VenomSkillManager.onPress(player));
                }
            });
		});
		// SSCA 月织蛛蛛丝荡漾 - 摆荡中上报绳长 + 收放意图（服务端权威扣 mana）
		ServerPlayNetworking.registerGlobalReceiver(PACKET_SPIDER_MOON_WEAVER_SWING_SYNC, (server, player, handler, buf, responseSender) -> {
			double ropeLen = buf.readDouble();
			int reel = buf.readVarInt();
			ServerPacketExecutor.execute(server, player, handler, () -> SpiderMoonWeaverSwingManager.onReelSync(player, ropeLen, reel));
		});

		// SSCA 进化美西蟠水流冲刺 - 真正疾跑键按住状态上报
		ServerPlayNetworking.registerGlobalReceiver(PACKET_AXOLOTL_SPRINT_KEY, (server, player, handler, buf, responseSender) -> {
			boolean held = buf.readBoolean();
			ServerPacketExecutor.execute(server, player, handler, held, () -> AxolotlWaterSpurtHandler.setClientSprintHeld(player, held));
		});

		// SSCA 进化美西螈技能：主「投掷水矛」 / 次「涡流引导」
        ServerPlayNetworking.registerGlobalReceiver(SnowFoxMotion.DIVE, (server, player, handler, buf, sender) ->
                ServerPacketExecutor.execute(server, player, handler, () -> runSkillAction(player, () -> SnowFoxMotion.STATE.get(player).start(player, false))));
        ServerPlayNetworking.registerGlobalReceiver(SnowFoxMotion.ROLL, (server, player, handler, buf, sender) ->
                ServerPacketExecutor.execute(server, player, handler, () -> runSkillAction(player, () -> SnowFoxMotion.STATE.get(player).start(player, true))));
        ServerPlayNetworking.registerGlobalReceiver(SnowFoxMotion.STEER, (server, player, handler, buf, sender) -> {
            double x = buf.readByte() / 90.0, z = buf.readByte() / 90.0;
            ServerPacketExecutor.execute(server, player, handler, () -> SnowFoxMotion.STATE.get(player).steer(x, z));
        });

		ServerPlayNetworking.registerGlobalReceiver(PACKET_UPGRADE_AXOLOTL_SPEAR, (server, player, handler, buf, responseSender) -> {
			ServerPacketExecutor.execute(server, player, handler, () -> runSkillAction(player, () -> WaterSpearLeapManager.onKeyPress(player)));
		});
		ServerPlayNetworking.registerGlobalReceiver(PACKET_UPGRADE_AXOLOTL_VORTEX, (server, player, handler, buf, responseSender) -> {
			ServerPacketExecutor.execute(server, player, handler, () -> runSkillAction(player, () -> VortexGuideManager.onKeyPress(player)));
		});

		// 风灵「疾风连爪」：客户端上报左键按住状态
		ServerPlayNetworking.registerGlobalReceiver(PACKET_CLAW_HOLD, (server, player, handler, buf, responseSender) -> {
			boolean hold = buf.readBoolean();
			ServerPacketExecutor.execute(server, player, handler, hold, () -> {
                if (!hold || BalanceIntegration.isPlayerReady(player)) {
                    if(hold&&!SpellChannelManager.onSkillAction(player))return;
                    WindSpiritClawManager.setHolding(player, hold);
                }
            });
		});

		// 风灵副技能：sp_secondary 触发 +50% 增伤 buff
		ServerPlayNetworking.registerGlobalReceiver(PACKET_CLAW_BUFF, (server, player, handler, buf, responseSender) -> {
			ServerPacketExecutor.execute(server, player, handler, () -> runSkillAction(player, () -> WindSpiritClawManager.activateSecondaryBuff(player)));
		});

        ServerPlayNetworking.registerGlobalReceiver(MoonSilk.INPUT, (server, player, handler, buf, reply) -> {
            if (buf.readableBytes() != 9) return;
            int id = buf.readUnsignedByte();
            float pitch = buf.readFloat(), yaw = buf.readFloat();
            if (id >= MoonSilk.Action.values().length || !Float.isFinite(pitch) || Math.abs(pitch) > 90
                    || !Float.isFinite(yaw)) return;
            var action = MoonSilk.Action.values()[id];
            ServerPacketExecutor.execute(server, player, handler, () -> {
                Vec3d look = Vec3d.fromPolar(pitch, yaw);
                if (action == MoonSilk.Action.CANCEL) MoonSilkManager.input(player, action, look);
                else runSkillAction(player, () -> MoonSilkManager.input(player, action, look));
            });
        });
        ServerPlayNetworking.registerGlobalReceiver(FruitGarden.INPUT, (server, player, handler, buf, reply) -> {
            if (buf.readableBytes()!=1) return;
            int action=buf.readUnsignedByte();
            if (action>FruitGarden.THROW) return;
            ServerPacketExecutor.execute(server,player,handler,() -> runSkillAction(player,() -> FruitGarden.press(player,action)));
        });
        ServerPlayNetworking.registerGlobalReceiver(SALTICIDAE_INPUT, (server, player, handler, buf, reply) -> {
            if (buf.readableBytes() == 2) {
                int side = buf.readByte(), forward = buf.readByte();
                if (Math.abs(side) <= 1 && Math.abs(forward) <= 1) {
                    ServerPacketExecutor.execute(server, player, handler, () -> StompLeap.steer(player, side, forward));
                }
                return;
            }
            if (buf.readableBytes() != 1) return;
            int index = buf.readUnsignedByte();
            if (index != 2 && index != 3) return;
            ServerPacketExecutor.execute(server, player, handler, () -> runSkillAction(player, () -> {
                if (index == 2) StompLeap.press(player);
                else FangVolley.start(player);
            }));
        });
        ServerPlayNetworking.registerGlobalReceiver(BatSkills.INPUT, (server, player, handler, buf, reply) -> {
            if (buf.readableBytes() != 1) return;
            int index = buf.readUnsignedByte();
            if (index != 2 && index != 3) return;
            ServerPacketExecutor.execute(server, player, handler, () -> {
                if (index == 2 && BatSkills.detach(player)) return;
                runSkillAction(player, () -> BatSkills.start(player, index));
            });
        });
        ServerPlayNetworking.registerGlobalReceiver(SandSkills.INPUT, (server, player, handler, buf, reply) -> {
            if (buf.readableBytes() != 1) return;
            int index = buf.readUnsignedByte();
            if (index != 2 && index != 3) return;
            ServerPacketExecutor.execute(server, player, handler, () -> {
                if (SandSkills.active(player, index)) SandSkills.end(player, index);
                else if (!SandSkills.travelling(player)) runSkillAction(player, () -> SandSkills.start(player, index));
            });
        });
        ServerPlayNetworking.registerGlobalReceiver(SandSkills.STEER, (server, player, handler, buf, reply) -> {
            if (buf.readableBytes() != 2) return;
            byte x = buf.readByte(), z = buf.readByte();
            ServerPacketExecutor.execute(server, player, handler, () -> SandSkills.steer(player, x, z));
        });
        ServerPlayNetworking.registerGlobalReceiver(SoulFall.INPUT, (server, player, handler, buf, reply) -> {
            if (buf.readableBytes() != 1) return;
            int action = buf.readUnsignedByte();
            if (action > SoulFall.SEVER) return;
            ServerPacketExecutor.execute(server, player, handler, () -> {
                if (action == SoulFall.CANCEL || action == SoulFall.RELEASE) SoulFall.press(player, action);
                else if (!SoulFall.silenced(player)) runSkillAction(player, () -> SoulFall.press(player, action));
            });
        });
        ServerPlayNetworking.registerGlobalReceiver(PrismSkills.INPUT, (server, player, handler, buf, reply) -> {
            if (buf.readableBytes() != 1) return;
            int index = buf.readUnsignedByte();
            if (index != 2 && index != 3) return;
            ServerPacketExecutor.execute(server, player, handler, () -> runSkillAction(player, () -> PrismSkills.press(player, index)));
        });
        ServerPlayNetworking.registerGlobalReceiver(TideSkills.INPUT, (server, player, handler, buf, reply) -> {
            if (buf.readableBytes() != 1) return;
            int index = buf.readUnsignedByte();
            if (index != 2 && index != 3) return;
            ServerPacketExecutor.execute(server, player, handler, () -> runSkillAction(player, () -> TideSkills.press(player, index)));
        });
        ServerPlayNetworking.registerGlobalReceiver(NovaRescue.INPUT, (server, player, handler, buf, reply) -> {
            if (buf.readableBytes() != 1) return;
            int index = buf.readUnsignedByte();
            if (index != 2 && index != 3) return;
            ServerPacketExecutor.execute(server, player, handler, () -> runSkillAction(player, () -> NovaRescue.press(player, index)));
        });
        ServerPlayNetworking.registerGlobalReceiver(WindFields.INPUT, (server, player, handler, buf, reply) -> {
            if (buf.readableBytes() != 1) return;
            int index = buf.readUnsignedByte();
            if (index != 2 && index != 3) return;
            ServerPacketExecutor.execute(server, player, handler, () -> runSkillAction(player, () -> WindFields.press(player, index)));
        });
		// 风灵「风之冲刺」：主技能键（服务端按当前阶段分支：起飞 / 悬浮中冲刺）
		ServerPlayNetworking.registerGlobalReceiver(PACKET_WIND_DASH, (server, player, handler, buf, responseSender) -> {
			ServerPacketExecutor.execute(server, player, handler, () -> runSkillAction(player, () -> WindDashManager.onKeyPress(player)));
		});

		// 荧光幼灵技能按键：主要（法阵激光）/ 次要（潮汐波动）
		ServerPlayNetworking.registerGlobalReceiver(PACKET_FLUO_LASER, (server, player, handler, buf, responseSender) -> {
			ServerPacketExecutor.execute(server, player, handler, () -> runSkillAction(player, () -> FluorescentLaserManager.onKeyPress(player)));
		});
		ServerPlayNetworking.registerGlobalReceiver(PACKET_FLUO_TIDAL, (server, player, handler, buf, responseSender) -> {
			ServerPacketExecutor.execute(server, player, handler, () -> runSkillAction(player, () -> FluorescentTidalManager.onKeyPress(player)));
		});

		// ===== SSCA 进化加点系统 =====
        ServerPlayNetworking.registerGlobalReceiver(PACKET_EVO_INVEST, (server, player, handler, buf, responseSender) -> {
            int request = buf.readVarInt();
            String route = buf.readString(256);
            int previous = buf.readVarInt();
            int amount = buf.readVarInt();
            ServerPacketExecutor.execute(server, player, handler, () -> {
                int status;
                if (!EVOLUTION_BUDGET.accept(handler, EvolutionRequestBudget.Action.INVEST, server.getTicks())) status = 1;
                else status = EvolutionManager.investExperience(player, route, previous, amount) ? 0 : 3;
                if (status == 3) EvolutionManager.sync(player);
                sendEvolutionResult(player, request, status);
            });
        });
		ServerPlayNetworking.registerGlobalReceiver(PACKET_EVO_PURCHASE, (server, player, handler, buf, responseSender) -> {
			int request = buf.readVarInt();
			String route = buf.readString(256);
			String node = buf.readString(256);
			int expectedCost = buf.readVarInt();
			ServerPacketExecutor.execute(server, player, handler, () -> handleEvolutionPurchase(player, handler, server.getTicks(), request, route, node, expectedCost));
		});
		ServerPlayNetworking.registerGlobalReceiver(PACKET_EVO_SELECT_ROUTE, (server, player, handler, buf, responseSender) -> {
			String routeId = buf.readString(256);
			ServerPacketExecutor.execute(server, player, handler, () -> {
				if (player.networkHandler != handler || player.isRemoved()
                        || !EVOLUTION_BUDGET.accept(handler, EvolutionRequestBudget.Action.SELECT, server.getTicks())) return;
				EvolutionManager.selectRoute(player, routeId);
			});
		});

		ServerPlayNetworking.registerGlobalReceiver(PACKET_EVO_SELECT_BRANCH, (server, player, handler, buf, responseSender) -> {
			String branchId = buf.readString(256);
			ServerPacketExecutor.execute(server, player, handler, () -> {
				if (player.networkHandler != handler || player.isRemoved()
                        || !EVOLUTION_BUDGET.accept(handler, EvolutionRequestBudget.Action.SELECT, server.getTicks())) return;
				EvolutionManager.selectBranch(player, branchId);
			});
		});

		ServerPlayNetworking.registerGlobalReceiver(PACKET_EVO_UNLOCK, (server, player, handler, buf, responseSender) -> {
			String nodeId = buf.readString(256);
			ServerPacketExecutor.execute(server, player, handler, () -> {
				if (player.networkHandler != handler || player.isRemoved()
                        || !EVOLUTION_BUDGET.accept(handler, EvolutionRequestBudget.Action.PURCHASE, server.getTicks())) return;
				EvolutionManager.tryUnlock(player, nodeId);
			});
		});

		ServerPlayNetworking.registerGlobalReceiver(PACKET_EVO_UNLOCK_BATCH, (server, player, handler, buf, responseSender) -> {
			int count = buf.readInt();
            if (count < 0 || count > 64) return;
			List<String> ids = new ArrayList<>(count);
			for (int i = 0; i < count; i++) ids.add(buf.readString(256));
			ServerPacketExecutor.execute(server, player, handler, () -> {
				if (player.networkHandler != handler || player.isRemoved()
                        || !EVOLUTION_BUDGET.accept(handler, EvolutionRequestBudget.Action.PURCHASE, server.getTicks())) return;
				EvolutionManager.tryUnlockBatch(player, ids);
			});
		});

		// 开局选形态界面：直接走 SSCA 进化路线进入选定形态
		ServerPlayNetworking.registerGlobalReceiver(PACKET_SSCA_START_ROUTE, (server, player, handler, buf, responseSender) -> {
			String formId = buf.readString(256);
			ServerPacketExecutor.execute(server, player, handler, () -> {
				if (player.networkHandler != handler || player.isRemoved()
                        || !EVOLUTION_BUDGET.accept(handler, EvolutionRequestBudget.Action.START, server.getTicks())) return;
				EvolutionManager.startSscaRoute(player, formId);
			});
		});

		// 灵能宝珠转职：玩家在转职界面选定目标进化形态并确认
		ServerPlayNetworking.registerGlobalReceiver(PACKET_JOB_CHANGE_CONFIRM, (server, player, handler, buf, responseSender) -> {
			String formId = buf.readString(256);
			ServerPacketExecutor.execute(server, player, handler, () -> {
				if (player.networkHandler != handler || player.isRemoved()
                        || !EVOLUTION_BUDGET.accept(handler, EvolutionRequestBudget.Action.START, server.getTicks())) return;
				EvolutionManager.startJobChange(player, formId);
			});
		});

		// 打开进化加点界面：检测旧存档并迁移到内置 exp 机制
		ServerPlayNetworking.registerGlobalReceiver(PACKET_EVO_OPEN, (server, player, handler, buf, responseSender) -> {
			ServerPacketExecutor.execute(server, player, handler, () -> {
				if (player.networkHandler != handler || player.isRemoved()
                        || !EVOLUTION_BUDGET.accept(handler, EvolutionRequestBudget.Action.OPEN, server.getTicks())) return;
				EvolutionManager.checkAndMigrate(player);
			});
		});

		ServerPlayNetworking.registerGlobalReceiver(PACKET_REQUEST_SELF_FORM_SYNC, (server, player, handler, buf, sender) -> {
			if (buf.isReadable()) return;
			ServerPacketExecutor.execute(server, player, handler, false, () -> {
				if (SELF_FORM_SYNCED.add(handler)) {
					ComponentProvider owner = (ComponentProvider) player;
					PlayerFormComponent.COMPONENT.syncWith(player, owner);
					ModComponents.ORIGIN.syncWith(player, owner);
				}
			});
		});
		// Both protocol generations share one per-connection budget. A repair sends all
		// forms to the requester and only that player's form to peers (linear payload).
		ServerPlayNetworking.registerGlobalReceiver(PACKET_REQUEST_ALL_FORM_SYNC, (server, player, handler, buf, responseSender) ->
				ServerPacketExecutor.execute(server, player, handler, () -> { if (player.networkHandler == handler && !player.isRemoved()
						&& FORM_REPAIR_BUDGET.accept(handler, server.getTicks())) repairForms(player); }));
		ServerPlayNetworking.registerGlobalReceiver(PACKET_REQUEST_FORM_SYNC_V2, (server, player, handler, buf, responseSender) ->
				ServerPacketExecutor.execute(server, player, handler, () -> { if (player.networkHandler == handler && !player.isRemoved()
						&& FORM_REPAIR_BUDGET.accept(handler, server.getTicks())) repairForms(player); }));
	}

	private static void repairForms(ServerPlayerEntity player) {
		// Restore the saved mode alongside the existing form repair on Connector. This
		// post-configuration request runs after the client has a player/world, so it
		// also provides an event-driven initial component sync after reconnecting.
		if (ConnectorCompat.isConnector()) {
			RegSpiderMoonWeaverStateComponent
					.SPIDER_MOON_WEAVER_STATE.sync(player);
		}
		var players = player.getServer().getPlayerManager().getPlayerList();
		PacketByteBuf full = formSnapshot(players);
		PacketByteBuf single = formSnapshot(List.of(player));
		try {
			for (ServerPlayerEntity recipient : players) {
				if (!ServerPlayNetworking.canSend(recipient, PACKET_BROADCAST_FORMS)) continue;
				PacketByteBuf source = recipient == player ? full : single;
				ServerPlayNetworking.send(recipient, PACKET_BROADCAST_FORMS,
						PacketByteBufs.copy(source));
			}
		} finally { full.release(); if (single != null) single.release(); }
		sendEvolutionRoutes(player, false);
		SpellRegistry.INSTANCE.sendTo(player, false);
	}

	private static PacketByteBuf formSnapshot(List<ServerPlayerEntity> players) {
		PacketByteBuf out = PacketByteBufs.create();
		out.writeInt(players.size());
		for (ServerPlayerEntity p : players) {
			out.writeUuid(p.getUuid());
			Identifier fid = RegPlayerFormComponent.PLAYER_FORM.get(p).nowFormID;
			out.writeString(fid == null ? "" : fid.toString());
			var skin = RegPlayerSkinComponent.SKIN_SETTINGS.get(p);
			out.writeBoolean(skin.shouldKeepOriginalSkin());out.writeBoolean(skin.isEnableFormColor());
			var c = skin.getFormColor();
			out.writeInt(c.getPrimaryColor());out.writeInt(c.getAccentColor1());out.writeInt(c.getAccentColor2());
			out.writeInt(c.getEyeColorA());out.writeInt(c.getEyeColorB());
			out.writeBoolean(c.getPrimaryGreyReverse());out.writeBoolean(c.getAccent1GreyReverse());out.writeBoolean(c.getAccent2GreyReverse());
			out.writeBoolean(skin.isEnableFormRandomSound());
		}
		return out;
	}

    /** 加入和成功重载数据包都发送最新路线，在线客机无需重连。 */
    public static void handleEvolutionPurchase(ServerPlayerEntity player,
            ServerPlayNetworkHandler handler, int tick,
            int request, String routeId, String nodeId, int expectedCost) {
        if (player.networkHandler != handler || player.isRemoved()) return;
        int status;
        var comp = RegEvolutionComponent.EVOLUTION.get(player);
        var route = EvolutionRegistry.INSTANCE.getRoute(routeId);
        var node = route == null ? null : route.getNode(nodeId);
        if (!EVOLUTION_BUDGET.accept(handler, EvolutionRequestBudget.Action.PURCHASE, tick)) status = 1;
        else if (route == null || comp.isOnSscaRoute() && !comp.getRoute().equals(routeId)) status = 2;
        else if (node != null && node.cost != expectedCost) status = 2;
        else if (!comp.isOnSscaRoute() && nodeId.equals(route.getBaseNodeId())) {
            EvolutionManager.selectRoute(player, routeId);
            status = comp.getRoute().equals(routeId) && comp.isUnlocked(nodeId) ? 0 : 3;
        } else status = EvolutionManager.tryUnlock(player, nodeId) ? 0 : 3;
        if (status > 1) RegEvolutionComponent.EVOLUTION.sync(player);
        sendEvolutionResult(player, request, status);
    }

    private static void sendEvolutionResult(ServerPlayerEntity player, int request, int status) {
        if (ServerPlayNetworking.canSend(player, PACKET_EVO_RESULT)) {
            PacketByteBuf result = PacketByteBufs.create();
            result.writeVarInt(request);
            result.writeByte(status);
            ServerPlayNetworking.send(player, PACKET_EVO_RESULT, result);
        }
    }

    public static void registerEvolutionRouteSync() {
        JsonSnapshotSync.register();
        // CCA notifies at the end of startTracking, after the spawn packet.
        TrackingStartCallback.EVENT.register((observer, entity) -> {
            // Vanilla tracking omits effects on mobs. Restore only our effects.
            if (entity instanceof LivingEntity living) {
                for (var effect : living.getStatusEffects()) {
                    var id = Registries.STATUS_EFFECT.getId(effect.getEffectType());
                    if (id != null && id.getNamespace().equals("ssc_addon")) {
                        observer.networkHandler.sendPacket(new EntityStatusEffectS2CPacket(living.getId(), effect));
                    }
                }
            }
            if (entity instanceof ServerPlayerEntity tracked) {
                JumpKillManager.syncSilkTo(tracked, observer);
                AllaySPJukebox.syncMusicTo(tracked, observer);
            }
        });
        ServerEntityWorldChangeEvents.AFTER_PLAYER_CHANGE_WORLD.register(
                (player, origin, destination) -> {
                    AllaySPJukebox.deactivate(player);
                    JumpKillManager.resetPlayer(player);
                    SpiderMoonWeaverSwingManager.onWorldChange(player);
                    FrostSpikeManager.clear(player);
                    // These abilities may survive a teleport. Rebuild only their client mirrors;
                    // leave their server-side lifetime and cooldown semantics unchanged.
                    NovaSkillManager.syncLeapWindow(player);
                    WindDashManager.syncState(player);
                });
        ServerLifecycleEvents.SYNC_DATA_PACK_CONTENTS.register(
                (player, joined) -> sendEvolutionRoutes(player, !joined));
        // A newly tracked entity may appear long after login. Send its current skin as well as form.
        EntityTrackingEvents.START_TRACKING.register((entity, observer) -> {
            if (entity instanceof ServerPlayerEntity tracked) {
                if (ServerPlayNetworking.canSend(observer, PACKET_BROADCAST_FORMS))
                    ServerPlayNetworking.send(observer, PACKET_BROADCAST_FORMS, formSnapshot(List.of(tracked)));
                sendChargeState(observer, tracked, PACKET_FROST_SPIKE_CHARGE_STATE,
                        FrostSpikeManager.isCharging(tracked));
                sendChargeState(observer, tracked, PACKET_SPEAR_CHARGE_STATE,
                        WaterSpearLeapManager.isCharging(tracked));
            }
        });
        EntityTrackingEvents.STOP_TRACKING.register((entity, observer) -> {
            if (entity instanceof ServerPlayerEntity tracked) {
                sendChargeState(observer, tracked, PACKET_FROST_SPIKE_CHARGE_STATE, false);
                sendChargeState(observer, tracked, PACKET_SPEAR_CHARGE_STATE, false);
            }
        });
    }

    public static void sendEvolutionRoutes(ServerPlayerEntity player) {
        sendEvolutionRoutes(player, false);
    }

    private static void sendEvolutionRoutes(ServerPlayerEntity player, boolean force) {
        JsonSnapshotSync.send(player, PACKET_EVO_ROUTES_SYNC,
                EvolutionRegistry.INSTANCE.getRawJson(), force);
    }

    /** 服务端：通知客户端打开灵能宝珠「转职选择形态」界面（无 payload）。 */
	public static void sendOpenJobChange(ServerPlayerEntity player) {
		ServerPlayNetworking.send(player, PACKET_OPEN_JOB_CHANGE, PacketByteBufs.empty());
	}

	public static void sendWhitelistRemoval(ServerPlayerEntity owner, UUID id) {
		if (!ServerPlayNetworking.canSend(owner, PACKET_WHITELIST_REMOVED)) return;
		PacketByteBuf data = PacketByteBufs.create();
		data.writeUuid(id);
		ServerPlayNetworking.send(owner, PACKET_WHITELIST_REMOVED, data);
	}

	/** 服务端：把指定玩家当前白名单推送到其客户端，用于打开/刷新白名单 GUI。 */
	public static void sendWhitelistSync(ServerPlayerEntity player) {
		List<UUID> uuids = AllaySPGroupHeal.getWhitelistUuids(player);
		List<UUID> mobs = WhitelistUtils.getWhitelistedMobUuids(player);
		var parents = WhitelistUtils.fixedParents(player);
		// 去重：生物 UUID 同时存于玩家前缀时（双写机制产生），不要出现在玩家 tab
		Set<UUID> mobSet = new HashSet<>(mobs);
		List<UUID> filteredPlayers = new ArrayList<>();
		for (UUID u : uuids) if (!mobSet.contains(u)) filteredPlayers.add(u);
		PacketByteBuf buf = new PacketByteBuf(Unpooled.buffer());
		buf.writeBoolean(WhitelistUtils.isCustomMode(player));
		buf.writeInt(filteredPlayers.size());
		for (UUID u : filteredPlayers) buf.writeUuid(u);
		// 生物列表：int n + n * (UUID + String typeId or "")
		buf.writeInt(mobs.size());
		for (UUID u : mobs) {
			buf.writeUuid(u);
			String typeId = parents.includes(u) ? "ssc_addon:orcafis" : WhitelistUtils.getMobTypeId(player, u);
			buf.writeString(typeId != null ? typeId : "");
		}
		// Optional trailer. Fixed parents precede manual entries, mother first.
		int fixed = (parents.mother() == null ? 0 : 1) | (parents.father() == null ? 0 : 2);
		if (fixed != 0) buf.writeByte(fixed);
		ServerPlayNetworking.send(player, PACKET_WHITELIST_GUI_SYNC, buf);
	}
}
