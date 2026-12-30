package net.jackcooper.shapeShifterCurseAddon.client.hud;

import net.jackcooper.shapeShifterCurseAddon.ability.DeerSkills;
import net.jackcooper.shapeShifterCurseAddon.ability.silk.MoonSilk;
import net.jackcooper.shapeShifterCurseAddon.ability.fruit.FruitGarden;
import net.jackcooper.shapeShifterCurseAddon.ability.fruit.FruitSelection;
import net.jackcooper.shapeShifterCurseAddon.client.renderer.JudgeClient;
import net.jackcooper.shapeShifterCurseAddon.ability.BatSkills;
import net.jackcooper.shapeShifterCurseAddon.ability.OcelotTrailPower;
import net.jackcooper.shapeShifterCurseAddon.ability.EvolutionSkill;
import net.jackcooper.shapeShifterCurseAddon.power.BatHuntPower;
import net.jackcooper.shapeShifterCurseAddon.evolution.BoughTree;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import io.github.apace100.apoli.component.PowerHolderComponent;
import io.github.apace100.apoli.power.PowerTypeRegistry;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.Identifier;
import net.jackcooper.shapeShifterCurseAddon.ability.TideSkills;
import net.jackcooper.shapeShifterCurseAddon.ability.BoughStance;
import net.jackcooper.shapeShifterCurseAddon.client.SkillCooldownClient;
import net.jackcooper.shapeShifterCurseAddon.cooldown.SkillCastManager;
import net.jackcooper.shapeShifterCurseAddon.ability.FamiliarMemorySkills;
import net.jackcooper.shapeShifterCurseAddon.forms.BoughForm;
import net.jackcooper.shapeShifterCurseAddon.ability.MancianimaMemorySkills;
import net.jackcooper.shapeShifterCurseAddon.ability.MancianimaPrimary;
import net.jackcooper.shapeShifterCurseAddon.ability.MancianimaTeleport;
import net.jackcooper.shapeShifterCurseAddon.ability.snowfox.SnowMemorySkills;
import net.jackcooper.shapeShifterCurseAddon.ability.snowfox.SnowMeleeSkills;
import net.jackcooper.shapeShifterCurseAddon.ability.snowfox.SnowRangedSkills;
import net.jackcooper.shapeShifterCurseAddon.evolution.AxolotlTree;
import net.jackcooper.shapeShifterCurseAddon.evolution.EvolutionTalents;
import net.jackcooper.shapeShifterCurseAddon.state.RegSpiderMoonWeaverStateComponent;
import net.jackcooper.shapeShifterCurseAddon.state.SpiderMoonWeaverStateComponent;
import net.jackcooper.shapeShifterCurseAddon.util.FormIdentifiers;
import net.jackcooper.shapeShifterCurseAddon.util.FormIdMigration;
import net.jackcooper.shapeShifterCurseAddon.util.PowerUtils;
import net.onixary.shapeShifterCurseFabric.perk.RegPerks;
import net.onixary.shapeShifterCurseFabric.player_form.utils.PlayerFormComponent;
import net.onixary.shapeShifterCurseFabric.player_form.utils.RegPlayerFormComponent;

import java.util.EnumMap;
import java.util.HashMap;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import io.github.apace100.apoli.power.PowerType;
import java.util.function.Function;
import java.util.function.Predicate;
import net.jackcooper.shapeShifterCurseAddon.SscAddon;
import net.jackcooper.shapeShifterCurseAddon.ability.FluorescentLaserManager;
import net.jackcooper.shapeShifterCurseAddon.ability.SpiderMoonWeaverWebManager;
import net.jackcooper.shapeShifterCurseAddon.ability.VortexChargeManager;
import net.jackcooper.shapeShifterCurseAddon.ability.WaterSpearLeapManager;
import net.jackcooper.shapeShifterCurseAddon.balance.BalanceIntegration;
import net.jackcooper.shapeShifterCurseAddon.client.ClientTickCache;
import net.jackcooper.shapeShifterCurseAddon.cooldown.SkillCooldownHolder;
import net.jackcooper.shapeShifterCurseAddon.state.RegParasiticFruitStateComponent;
import net.jackcooper.shapeShifterCurseAddon.skill.FormSkillLoadout;
import net.jackcooper.shapeShifterCurseAddon.skill.FormSkills;
import java.util.Objects;
import net.minecraft.client.MinecraftClient;
import net.onixary.shapeShifterCurseFabric.mana.ManaUtils;
import net.onixary.shapeShifterCurseFabric.mana.RegManaComponent;

@Environment(EnvType.CLIENT)
public final class SkillHudCatalog {
    private static final List<SkillHudLayout.Entry<Skill>> BOUGH_STANCE_BONUSES = List.of(
            new SkillHudLayout.Entry<>(skill("bough_pounce", BoughStance.POUNCE_COOLDOWN, null, 0, BoughTree.POUNCE, false), SkillHudLayout.Slot.LOWER),
            new SkillHudLayout.Entry<>(skill("bough_rising_stride", BoughStance.RISE_COOLDOWN, null, 0, BoughTree.RISE, false), SkillHudLayout.Slot.UPPER));

    private static final Identifier AXOLOTL_WATER_DASH_CD = new Identifier("ssc_addon", "form_upgrade_axolotl_dash_hud_water");
    private static final Identifier AXOLOTL_LAND_DASH_CD = new Identifier("ssc_addon", "form_upgrade_axolotl_dash_hud_land");

    public record Skill(Identifier icon, Identifier cooldown, Identifier internalCooldown,
                        int internalTicks, String talent, boolean primary,
                        Predicate<PlayerEntity> condition,
                        Function<PlayerEntity, Identifier> iconOverride) {

        /** Resolve on demand: this catalog is initialized before joining a server. */
        public int internalTicks() {
            if (internalCooldown != null) {
                if (internalCooldown.getPath().equals("form_axolotl_fluorescent_shot_cd"))
                    return balanceInt("abilities.fluorescent_laser", "shot_ticks", internalTicks);
                if (internalCooldown.getPath().equals("form_mancianima_link_cd"))
                    return clientExtra(cooldown, "link", internalTicks);
            }
            return internalTicks;
        }

        /** 水陆冲刺共用一个图标，渲染时读取当前环境真正使用的冷却资源。 */
        public Identifier resolveCooldown(PlayerEntity player) {
            return AXOLOTL_WATER_DASH_CD.equals(cooldown) && !player.isTouchingWater()
                    ? AXOLOTL_LAND_DASH_CD : cooldown;
        }

        /** 服务端冷却同步的技能 ID，与当前显示的冷却资源保持一致。 */
        public String authorityId(PlayerEntity player) {
            Identifier id = resolveCooldown(player);
            return id == null ? "" : id.toString();
        }

        public int cooldownTotalTicks() {
            if (cooldown == null) return 0;
            return switch (cooldown.getPath()) {
                default -> 0; // 0 = 未登记，渲染器回退 trackedMax 观测法
            };
        }

        /** 渲染时解析实际图标（支持野猫双态等动态切换；无 override 返回静态 icon）。 */
        public Identifier resolveIcon(PlayerEntity player) {
            return iconOverride == null ? icon : iconOverride.apply(player);
        }

    }

    /** 客户端读 balance 快照（同包 HUD 渲染器复用；快照未初始化回退默认值）。 */
    static int balanceInt(String scope, String parameter, int fallback) {
        var snapshot = BalanceIntegration.clientSnapshot();
        return snapshot == null ? fallback : (int) snapshot.getInt(scope, parameter);
    }

    /** 客户端读技能 power 的 extra_cooldowns（power 数据随数据包同步到客户端）。 */
    private static int clientExtra(Identifier id, String key, int fallback) {
        var player = MinecraftClient.getInstance().player;
        if (player == null || id == null || !PowerTypeRegistry.contains(id)) return fallback;
        // 用 PowerType<?> 局部变量接住 raw 返回值，避免 unchecked 泛型警告（同 SkillCooldownBarRenderer 模式）
        PowerType<?> type = PowerTypeRegistry.get(id);
        var power = PowerHolderComponent.KEY.get(player).getPower(type);
        return power instanceof SkillCooldownHolder holder
                ? holder.cooldownSpec().extra(key) : fallback;
    }

    /** 门槛：SSC 主包 mana 系（CCA AutoSyncedComponent，客户端直读同步值）。 */
    private static boolean hasMana(PlayerEntity p, double need) {
        var m = RegManaComponent.MANA.get(p);
        return m != null && m.getMana() >= need;
    }

    /** 门槛：Apoli 资源（霜寒值/悦灵能量等，走每 tick 客户端缓存）。 */
    private static boolean hasResource(PlayerEntity p, Identifier id, int need) {
        return PowerUtils.getClientResourceValue(p, id) >= need;
    }

    /** 野猫SP震慑冲刺门槛：真实隐身中才可用（状态效果服务端同步，客机即时可见）。 */
    private static boolean wildCatInvisible(PlayerEntity p) {
        return p.hasStatusEffect(SscAddon.TRUE_INVISIBILITY);
    }

    private static final Identifier ICON_INVISIBILITY =
            new Identifier("ssc_addon", "textures/gui/skill_icons/invisibility.png");
    private static final Identifier ICON_WEAKNESS =
            new Identifier("ssc_addon", "textures/gui/skill_icons/weakness_spot.png");
    private static final Identifier ICON_WEB_BRIDGE =
            new Identifier("ssc_addon", "textures/gui/skill_icons/moon_web_mode_bridge.png");
    private static final Identifier ICON_WEB_ATTACK =
            new Identifier("ssc_addon", "textures/gui/skill_icons/moon_web_mode_attack.png");

    private static boolean moonWeaverAttackMode(PlayerEntity player) {
        return RegSpiderMoonWeaverStateComponent.SPIDER_MOON_WEAVER_STATE.get(player).getMode()
                == SpiderMoonWeaverStateComponent.MODE_ATTACK;
    }

    private static final Map<FruitSelection, Identifier> FRUIT_ICONS = new EnumMap<>(FruitSelection.class);
    static {
        for (FruitSelection selection : FruitSelection.values()) {
            FRUIT_ICONS.put(selection, new Identifier("ssc_addon", "textures/gui/skill_icons/fruit_" + selection.key() + ".png"));
        }
    }

    private static Identifier fruitIcon(PlayerEntity player) {
        var state = RegParasiticFruitStateComponent.STATE.getNullable(player);
        return FRUIT_ICONS.get(state == null ? FruitSelection.AUTO : state.selection());
    }

    private static final Map<String, List<Skill>> FORMS = new HashMap<>();
    /** Require the purchase record and granted power, restricted to the matching form. */
    record PerkSkill(Skill skill, Identifier tree, Identifier perk, List<Identifier> forms) {
        boolean isLearned(Identifier form, PlayerFormComponent component, PowerHolderComponent holder) {
            var purchases = component.formPerkMap.get(tree);
            return forms.contains(form) && purchases != null && purchases.contains(perk)
                    && PowerTypeRegistry.contains(skill.cooldown())
                    && holder.hasPower(PowerTypeRegistry.get(skill.cooldown()));
        }

        Skill forForm(Identifier form) {
            if ((FormIdentifiers.AXOLOTL_FLUORESCENT.equals(form) || FormIdentifiers.AXOLOTL_ALING.equals(form))
                    && powerId("perk_axolotl_sp_tidal_pull_charge").equals(skill.cooldown())) {
                return withIcon("perk_tidal_pull_fluorescent");
            }
            return skill;
        }

        private Skill withIcon(String name) {
            return new Skill(new Identifier("ssc_addon", "textures/gui/skill_icons/" + name + ".png"),
                    skill.cooldown(), skill.internalCooldown(), skill.internalTicks(), skill.talent(),
                    skill.primary(), skill.condition(), skill.iconOverride());
        }
    }
    private static PerkSkill perk(String icon, String cooldown, Identifier tree, Identifier perk, Identifier... forms) {
        return new PerkSkill(skill(icon, cooldown, false), tree, perk, List.of(forms));
    }
    private static final List<PerkSkill> PERK_SKILLS = List.of(
            perk("perk_tidal_pull", "perk_axolotl_sp_tidal_pull_charge", RegPerks.T_Axolotl3PerkTree, RegPerks.P_AxolotlTidalPull,
                    FormIdentifiers.AXOLOTL_SP, FormIdentifiers.AXOLOTL_FLUORESCENT, FormIdentifiers.AXOLOTL_ALING),
            new PerkSkill(skill("perk_tidal_pull", "perk_upgrade_axolotl_tidal_pull_charge", null, 0,
                    AxolotlTree.NODE_VORTEX_GUIDE, false), RegPerks.T_Axolotl3PerkTree, RegPerks.P_AxolotlTidalPull,
                    List.of(FormIdentifiers.UPGRADE_AXOLOTL)),
            perk("perk_frost_dive_frost_spirit", "perk_snow_fox_sp_frost_dive", RegPerks.T_SnowFox3PerkTree, RegPerks.P_SnowFoxFrostDive,
                    FormIdentifiers.SNOW_FOX_SP, FormIdentifiers.SNOW_FOX_FROSTSPINE),
            perk("perk_soul_recall_netherjudge", "perk_anubis_wolf_sp_soul_recall", RegPerks.T_AnubisWolf3PerkTree, RegPerks.P_AnubisWolfSoulRecall,
                    FormIdentifiers.ANUBIS_WOLF_SP),
            perk("perk_brand_recall_golden_sandstorm", "perk_golden_sandstorm_recall", RegPerks.T_AnubisWolf3PerkTree, RegPerks.P_AnubisWolfSoulRecall,
                    FormIdentifiers.GOLDEN_SANDSTORM_SP),
            perk("perk_metabolic_overload_wind_spirit", "perk_wind_spirit_metabolic_overload", RegPerks.T_Ocelot3PerkTree, RegPerks.P_OcelotMetabolicOverload,
                    FormIdentifiers.OCELOT_SP),
            perk("perk_metabolic_overload_ocelot_nova", "perk_ocelot_nova_metabolic_overload", RegPerks.T_Ocelot3PerkTree, RegPerks.P_OcelotMetabolicOverload,
                    FormIdentifiers.OCELOT_NOVA),
            perk("perk_wingbeat_bat_desmodus", "perk_bat_desmodus_wingbeat", RegPerks.T_Bat3PerkTree, RegPerks.P_BatWingbeat,
                    FormIdentifiers.BAT_DESMODUS),
            perk("perk_wingbeat_bat_parasitic_fruit", "perk_bat_parasitic_fruit_wingbeat", RegPerks.T_Bat3PerkTree, RegPerks.P_BatWingbeat,
                    FormIdentifiers.BAT_PARASITIC_FRUIT));
        // SP雪狐四主动技能门槛：霜寒值（近战冲刺15 / 瞬移20 / 冰球15 / 冰风暴30）
        private static final Predicate<PlayerEntity> SNOW_15 =
                p -> hasResource(p, FormIdentifiers.SNOW_FOX_RESOURCE, balanceInt("abilities.snow_fox_sp_melee", "mana_cost", 15));
        // 瞬移攻击门槛（2026-09-27 定夺）：取成功价 30——HUD 显示保守值，防「显示够蓝但成功扣 30 失败」误导
        private static final Predicate<PlayerEntity> SNOW_20 =
                p -> hasResource(p, FormIdentifiers.SNOW_FOX_RESOURCE, balanceInt("abilities.snow_fox_sp_teleport", "mana_cost_success", 30));
        private static final Predicate<PlayerEntity> SNOW_30 =
                p -> hasResource(p, FormIdentifiers.SNOW_FOX_RESOURCE, balanceInt("abilities.snow_fox_sp_frost_storm", "mana_cost", 30));
        private static final List<Skill> SNOW_MELEE = List.of(
            skill("snow_teleport", "form_snow_fox_sp_melee_secondary", true, SNOW_20),
            skill("snow_dash", "form_snow_fox_sp_melee_primary", false, SNOW_15),
            skill("snow_mode_melee", "form_snow_fox_sp_toggle", "form_snow_fox_sp_gain_cooldown", 300, null, false));
        private static final List<Skill> SNOW_RANGED = List.of(
            skill("snow_storm", "form_snow_fox_sp_ranged_secondary", true, SNOW_30),
            skill("snow_ball", "form_snow_fox_sp_ranged_primary", false, p -> hasResource(p, FormIdentifiers.SNOW_FOX_RESOURCE, 15)),
            skill("snow_mode_ranged", "form_snow_fox_sp_toggle", "form_snow_fox_sp_gain_cooldown", 300, null, false));

    static {
        FORMS.put("familiar_fox_sp", List.of(
                skill("blue_fire_ring", "form_familiar_fox_sp_blue_fire_ring_key_activation",
                        null, 0, null, true, p -> hasMana(p, 99.0)), // 门槛值与 form_familiar_fox_sp_blue_fire_ring.json 同步维护
                skill("fox_fire_breath", "form_familiar_fox_sp_fox_fire_breath", false, p -> hasMana(p, 15.0)))); // 门槛值与 form_familiar_fox_sp_fox_fire_breath.json 同步维护
        FORMS.put("familiar_fox_red", List.of(
                skill("red_fire_ring", "form_familiar_fox_red_blue_fire_ring_key_activation",
                        null, 0, null, true, p -> hasMana(p, 99.0)), // 门槛值与 form_familiar_fox_red_blue_fire_ring.json 同步维护
                skill("red_fire_breath", "form_familiar_fox_red_fox_fire_breath", false, p -> hasMana(p, 20.0)))); // 门槛值与 form_familiar_fox_red_fox_fire_breath.json 同步维护
        FORMS.put("familiar_fox_sp_amulet", List.of(
                skill("blue_fire_ring", "form_familiar_fox_sp_blue_fire_ring_amulet_key_activation",
                        null, 0, null, true, p -> hasMana(p, 99.0)), // 门槛值与 form_familiar_fox_sp_blue_fire_ring_amulet.json 同步维护
                FORMS.get("familiar_fox_sp").get(1)));
        FORMS.put("familiar_fox_red_amulet", List.of(
                skill("red_fire_ring", "form_familiar_fox_red_blue_fire_ring_amulet_key_activation",
                        null, 0, null, true, p -> hasMana(p, 119.0)), // 门槛值与 form_familiar_fox_red_blue_fire_ring_amulet.json 同步维护
                FORMS.get("familiar_fox_red").get(1)));
        // 契灵：烙印最低 5 mana；魂跃 5 mana；魂跃辅助栏 = 联动攻击 CD 进度
        FORMS.put("familiar_fox_mancianima", List.of(
                skill("contract_mark", "form_familiar_fox_mancianima_contract_mark", true, p -> hasMana(p, balanceInt("abilities.mancianima_primary", "fizzle_mana_cost", MancianimaPrimary.FIZZLE_MANA_COST))),
                skill("soul_teleport", "form_familiar_fox_mancianima_soul_teleport",
                        "form_mancianima_link_cd", MancianimaTeleport.RED_LINK_CD_TICKS, null, false,
                        p -> hasMana(p, balanceInt("abilities.mancianima_teleport", "mana_cost", MancianimaTeleport.MANA_COST)))));
        // 月织蛛：第三槽只显示服务端同步的织网模式，不挂冷却或魔力门槛。
        FORMS.put("spider_moon_weaver", List.of(
                skill("moon_web", "form_spider_moon_weaver_web", true,
                        p -> hasMana(p, SpiderMoonWeaverWebManager.startManaForHud())),
                skill("web_swing", "form_spider_moon_weaver_swing", false, p -> hasMana(p, 1.0)),
                new Skill(ICON_WEB_BRIDGE, null, null, 0, null, false, null,
                        p -> moonWeaverAttackMode(p) ? ICON_WEB_ATTACK : ICON_WEB_BRIDGE)));

        FORMS.put("axolotl_fluorescent", List.of(
                skill("fluorescent_laser", "form_axolotl_fluorescent_laser", "form_axolotl_fluorescent_shot_cd", FluorescentLaserManager.shotTicksForHud(), null, true),
                skill("tidal_wave", "form_axolotl_fluorescent_tidal", false)));
        FORMS.put("axolotl_aling", FORMS.get("axolotl_fluorescent"));
        FORMS.put("anubis_wolf_sp", List.of(
                skill("death_domain", "form_anubis_wolf_sp_death_domain", true),
                skill("summon_wolves", "form_anubis_wolf_sp_summon_wolves", false)));
        // 纯能力标识（wither_brewing 凋零酿造）同上移出技能栏（无 CD 无交互，进化树可见）。
        pair("bat_desmodus", "blood_mist", "form_bat_desmodus_mist_form", "sonic_wave", "form_bat_desmodus_sonic_wave");
        FORMS.put("bat_parasitic_fruit", List.of(
                skill("parasitic_seed", "form_bat_parasitic_fruit_parasitic_seed", true),
                skill("spore_bomb", "form_bat_parasitic_fruit_spore_bomb", false),
                new Skill(FRUIT_ICONS.get(FruitSelection.AUTO), null, null, 0, null, false, null, SkillHudCatalog::fruitIcon)));
        pair("golden_sandstorm_sp", "wither_sand", "form_golden_sandstorm_sp_wither_sand", "brand_detonation", "form_golden_sandstorm_sp_erosion_brand");
        pair("ocelot_nova", "nova_explosion", "form_ocelot_nova_charge", "spirit_leap", "form_ocelot_nova_leap");
        pair("ocelot_wind_spirit", "wind_dash", "form_ocelot_wind_spirit_wind_dash", "wind_claws", "form_ocelot_wind_spirit_claw_buff");
        FORMS.put("sika_deer_mistveil", List.of(
                skill("mist_leap", "mist_leap", true),
                skill("mist_return", "mist_return", false, p -> hasResource(p, DeerSkills.ECHO, 1)),
                skill("mist_herd", "mist_herd", false, p -> hasMana(p, DeerSkills.HERD_COST))));
        FORMS.put("sika_deer_crownwood", List.of(
                skill("crown_roots", "crown_roots", true, p -> hasMana(p, DeerSkills.ROOT_COST)),
                skill("crown_guard", null, false, p -> hasMana(p, 25.1)),
                skill("crown_grove", "crown_grove", false, p -> hasMana(p, DeerSkills.GROVE_COST))));
        pair("spider_salticidae", "jump_kill", "form_spider_salticidae_jump_kill", "venom_strike", "form_spider_salticidae_venom");
        pair("wild_cat_nightmare", "nightmare_fear", "form_wild_cat_nightmare_fear", "nightmare_spook", "form_wild_cat_nightmare_spook");
        // 野猫SP：主技能双态图标——隐身中再按主键=破隐+弱点识破，切 weakness_spot；
        // 副技能震慑冲刺必须隐身中才可用（与隐身共用 CD）；墨囊致盲非主/副槽不遮
        FORMS.put("wild_cat_sp", List.of(
                new Skill(new Identifier("ssc_addon", "textures/gui/skill_icons/invisibility.png"),
                        powerId("true_invisibility"), null, 0, null, true, null,
                        p -> wildCatInvisible(p) ? ICON_WEAKNESS : ICON_INVISIBILITY),
                skill("intimidating_dash", "true_invisibility", false, SkillHudCatalog::wildCatInvisible),
                skill("ink_blind", "wild_cat_sp_ink_blind", false)));
        FORMS.put("allay_sp", List.of(
                skill("purify", "form_allay_sp_purify_key_activation", true),
                // 群体治疗：需能量 100（服务端 mana_resource >= 100）
                skill("group_heal", "form_allay_sp_group_heal_key_activation", false,
                        p -> hasResource(p, FormIdentifiers.ALLAY_MANA_RESOURCE, 100)))); // 门槛值与 form_allay_sp_group_heal.json 同步维护
        pair(FormIdentifiers.DREAM_SPIRIT.getPath(), FormSkillLoadout.DREAM_CHASE, FormSkillLoadout.DREAM_CHASE,
                FormSkillLoadout.DREAM_WAKE, FormSkillLoadout.DREAM_WAKE);
        FORMS.put("fallen_allay_sp", List.of(
                skill("summon_vex", "form_fallen_allay_sp_active_vex_key_activation", true),
                skill("shadow_scream", "form_fallen_allay_sp_active_scream_key_activation", false)));
        FORMS.put("snow_fox_frostspine", List.of(
                skill("frost_spikes", "form_snow_fox_frostspine_frost_spike", true),
                // 凝棘：需要身上有环绕冰锥 ≥1（扫本地 FrostThornEntity，DataTracker 同步）
                skill("frost_forge", null, false, SkillHudCatalog::hasHoverThorn)));
        FORMS.put("axolotl_sp", List.of(
                // 涡流冲击：湿润度（air）≥每发消耗（balance 可调，服务端同源）
                skill("vortex_impact", "form_axolotl_sp_vortex_charge", true, p -> p.getAir() >= VortexChargeManager.airPerHitForHud(p)),
                skill("play_dead", "form_axolotl_sp_play_dead_activate", false),
                skill("water_burst", "form_axolotl_sp_water_ball", false)));
        FORMS.put("anubis_wolf_upgrade", List.of(
                talent(EvolutionSkill.BRAND, true), talent(EvolutionSkill.REAP, false)));
        FORMS.put("orcafis_baby", List.of(
                skill("orca_rush", "orca_rush", true),
                skill("orca_jet", "orca_jet", null, 0, "orca_jet", false),
                skill("orca_spin", "orca_spin", null, 0, "orca_spin", true)));
        FORMS.put("sika_deer_upgrade", List.of(
                skill("sika_deer_scan", null, "shape-shifter-curse:form_sika_deer_3_depth_scan_timer",
                        60, "sika_deer_scan", true),
                skill("sika_deer_guard", null, null, 0, "sika_deer_guard", false,
                        p -> ManaUtils.getPlayerMana(p) > 25 && !p.isUsingItem())));
        FORMS.put("spider_upgrade", List.of(
                skill("spider_shot", "shape-shifter-curse:form_spider_3_web_projectile", null, 0, "spider_shot", true,
                        p -> hasMana(p, 6)),
                skill("spider_bridge", "shape-shifter-curse:form_spider_3_web_bridge", null, 0, "spider_bridge", false,
                        p -> hasMana(p, 6))));
        FORMS.put("ocelot_upgrade", List.of(
                skill("ocelot_crosswind", OcelotTrailPower.CROSSWIND, null, 0, OcelotTrailPower.CROSSWIND, true),
                skill("ocelot_return", OcelotTrailPower.RETURN_ID, null, 0, OcelotTrailPower.RETURN, false, player -> {
                    var cast = SkillCooldownClient.get(OcelotTrailPower.RETURN_ID);
                    return player.isOnGround() || cast != null && cast.phase() == SkillCastManager.PHASE_ACTIVE;
                })));
        FORMS.put("bat_upgrade", List.of(
                skill("bat_swoop", BatHuntPower.SWOOP, null, 0, BatHuntPower.SWOOP, true, p -> ClientTickCache.canLaunchBat()),
                skill("bat_echo", BatHuntPower.ECHO, null, 0, BatHuntPower.ECHO, false)));
        FORMS.put("snow_fox_upgrade", List.of(
                skill("frost_spikes", "snow_fox_super_dive", null, 0, "super_dive", true),
                skill("snow_ball", "snow_fox_rolling_charge", null, 0, "rolling_charge", false)));
        FORMS.put("upgrade_axolotl", List.of(
                // 投掷水矛：湿润度（air）≥空气消耗（balance 可调，服务端同源）
                skill("water_spear", "form_upgrade_axolotl_water_spear", null, 0, AxolotlTree.NODE_WATER_SPEAR, true,
                        p -> p.getAir() >= WaterSpearLeapManager.airCostForHud(p)),
                skill("vortex_guide", "form_upgrade_axolotl_vortex_guide", null, 0, AxolotlTree.NODE_VORTEX_GUIDE, false),
                skill("water_dash_upgrade_axolotl", "form_upgrade_axolotl_dash_hud_water", null, 0, AxolotlTree.NODE_WATER_SPURT, false)));
        FORMS.put("upgrade_familiar_fox", List.of(
                // 火花/火环：has_mana 11；火箭：has_mana 2.5（副手持箭的 stick_fireball）
                skill("fire_spark", "form_upgrade_familiar_fox_spark", null, 0, "spark", true,
                        p -> hasMana(p, 11.0)), // 门槛值与 form_upgrade_familiar_fox_spark.json 同步维护
                skill("fire_ring", "form_upgrade_familiar_fox_fire_ring", null, 0, "fire_ring", true,
                        p -> hasMana(p, 11.0)), // 门槛值与 form_upgrade_familiar_fox_fire_ring.json 同步维护
                skill("fire_rocket", "shape-shifter-curse:form_familiar_fox_fire_arrow_cooldown", null, 0, "rocket", false,
                        p -> hasMana(p, 2.5)))); // 门槛值与 form_upgrade_familiar_fox_stick_fireball.json 同步维护
        // 纯能力标识（alchemy 炼药、amethyst_craft 紫水晶工艺）已按用户定稿移出技能栏：
        // 它们无 CD 无交互，仅静态展示；进化树 GUI 仍可看到对应节点。
    }

    private SkillHudCatalog() {}

    private static Skill talent(EvolutionSkill talent, boolean primary) {
        return skill(talent.node, talent.node, null, 0, talent.node, primary);
    }

    private static Identifier powerId(String path) {
        return path == null ? null : new Identifier(path.contains(":") ? path : "ssc_addon:" + path);
    }

    private static Skill skill(String icon, String cooldown, boolean primary) {
        return skill(icon, cooldown, null, 0, null, primary);
    }

    private static Skill skill(String icon, String cooldown, boolean primary,
                                Predicate<PlayerEntity> condition) {
        return skill(icon, cooldown, null, 0, null, primary, condition);
    }

    private static Skill skill(String icon, String cooldown, String internal, int ticks, String talent, boolean primary) {
        return skill(icon, cooldown, internal, ticks, talent, primary, null);
    }

    private static Skill skill(String icon, String cooldown, String internal, int ticks, String talent, boolean primary,
                               Predicate<PlayerEntity> condition) {
        return new Skill(new Identifier("ssc_addon", "textures/gui/skill_icons/" + icon + ".png"),
                powerId(cooldown), powerId(internal), ticks, talent, primary, condition, null);
    }

    private static void pair(String form, String primaryIcon, String primaryId, String secondaryIcon, String secondaryId) {
        FORMS.put(form, List.of(skill(primaryIcon, primaryId, true), skill(secondaryIcon, secondaryId, false)));
    }

    /** 寒棘狐凝棘门槛：每 tick 缓存的环绕冰锥存在性（DataTracker 同步，与服务端判定同源）。 */
    private static boolean hasHoverThorn(PlayerEntity player) {
        return ClientTickCache.hasHoverThorn();
    }

    public static List<Skill> forForm(Identifier form, PlayerEntity player) {
        if (form == null || !"ssc_addon".equals(form.getNamespace())) return List.of();
        form = FormIdMigration.canonical(form);
        String resourcePath = FormIdMigration.legacy(form).getPath();
                // 护符佩戴判定走每 tick 缓存（原每帧全饰品扫描 + Curios 反射链，只为选一张静态技能表）
                if ((FormIdentifiers.FAMILIAR_FOX_SP.equals(form) || FormIdentifiers.FAMILIAR_FOX_RED.equals(form))
                                && ClientTickCache.isWearing(
                                                SscAddon.BLUE_FIRE_AMULET)) {
                        return FORMS.getOrDefault(resourcePath + "_amulet", List.of());
                }
        if (FormIdentifiers.SNOW_FOX_SP.equals(form)) {
            return snowSkills(FormSkillLoadout.snowRanged(player));
        }
        return FORMS.getOrDefault(resourcePath, List.of());
    }

    public static List<Skill> snowSkills(boolean ranged) {
        return ranged ? SNOW_RANGED : SNOW_MELEE;
    }

    public static final Skill SOUL_LANTERN = skill("soul_lantern", "soul_lantern", false,
            player -> hasMana(player, FamiliarMemorySkills.LANTERN_COST));
    public static final Skill GUARDIAN_FOXFIRE = skill("guardian_foxfire", "guardian_foxfire", false,
            player -> hasMana(player, FamiliarMemorySkills.FOXFIRE_COST));
    private static final Skill MANCIANIMA_SWAP = skill(FormSkillLoadout.SWAP, FormSkillLoadout.SWAP, false,
            player -> hasMana(player, balanceInt("abilities.mancianima_swap", "mana_cost", MancianimaMemorySkills.SWAP_MANA_COST)));
    private static final Skill MANCIANIMA_SUNSET = skill(FormSkillLoadout.SUNSET, FormSkillLoadout.SUNSET, false,
            player -> hasMana(player, balanceInt("abilities.mancianima_sunset", "mana_cost", MancianimaMemorySkills.SUNSET_MANA_COST)));
    private static final Skill LEND_LIFE = skill(FormSkillLoadout.LEND_LIFE, FormSkillLoadout.LEND_LIFE, false,
            p -> hasResource(p, FormIdentifiers.OCELOT_NOVA_NINE_LIVES, 1));
    private static final Skill SHARED_LIFE = skill(FormSkillLoadout.SHARED_LIFE, FormSkillLoadout.SHARED_LIFE, false,
            p -> hasResource(p, FormIdentifiers.OCELOT_NOVA_NINE_LIVES, 1));
    private static final Skill STOMP_LEAP = skill(FormSkillLoadout.STOMP_LEAP, FormSkillLoadout.STOMP_LEAP, false);
    static final Skill FANG_VOLLEY = skill(FormSkillLoadout.FANG_VOLLEY, FormSkillLoadout.FANG_VOLLEY, false);
    static final Skill MOON_SNARE = skill(FormSkillLoadout.MOON_SNARE, FormSkillLoadout.MOON_SNARE, false,
            p -> hasMana(p, MoonSilk.SNARE.cost));
    static final Skill MOON_CURTAIN = skill(FormSkillLoadout.MOON_CURTAIN, FormSkillLoadout.MOON_CURTAIN, false,
            p -> hasMana(p, MoonSilk.CURTAIN.cost));
    private static final Skill FRUIT_TURRET = skill(FormSkillLoadout.FRUIT_TURRET, FormSkillLoadout.FRUIT_TURRET, false, FruitGarden::canPay);
    private static final Skill GRUDGE_VINE = skill(FormSkillLoadout.GRUDGE_VINE, FormSkillLoadout.GRUDGE_VINE, false, FruitGarden::canPay);
    private static final Skill BAT_DIVE = skill(FormSkillLoadout.BAT_DIVE, FormSkillLoadout.BAT_DIVE, false);
    private static final Skill BLOOD_ORB = skill(FormSkillLoadout.BLOOD_ORB, FormSkillLoadout.BLOOD_ORB, false,
            BatSkills::canPay);
    private static final Skill QUICKSAND = skill(FormSkillLoadout.QUICKSAND, FormSkillLoadout.QUICKSAND, false);
    private static final Skill SAND_STRIDE = skill(FormSkillLoadout.SAND_STRIDE, FormSkillLoadout.SAND_STRIDE, false);
    private static final Skill SOUL_FALL = skill(FormSkillLoadout.SOUL_FALL, FormSkillLoadout.SOUL_FALL, false);
    private static final Skill NETHER_SEVER = skill(FormSkillLoadout.NETHER_SEVER, FormSkillLoadout.NETHER_SEVER, false,
            JudgeClient::hasSeverTarget);
    private static final Skill PRISM = skill(FormSkillLoadout.PRISM, FormSkillLoadout.PRISM, false);
    private static final Skill RICOCHET = skill(FormSkillLoadout.RICOCHET, FormSkillLoadout.RICOCHET, false);
    private static final Skill TIDE_GUARD = skill(FormSkillLoadout.TIDE_GUARD, FormSkillLoadout.TIDE_GUARD, false,
            player -> TideSkills.canPay(player, true));
    private static final Skill EBB = skill(FormSkillLoadout.EBB, FormSkillLoadout.EBB, false,
            player -> TideSkills.canPay(player, false));
    private static final Skill TORNADO = skill(FormSkillLoadout.TORNADO, FormSkillLoadout.TORNADO, false);
    private static final Skill WIND_WALL = skill(FormSkillLoadout.WIND_WALL, FormSkillLoadout.WIND_WALL, false);
    private static final Skill HUNT_MARK = skill(FormSkillLoadout.HUNT_MARK, FormSkillLoadout.HUNT_MARK, false);
    static final Skill SUSPENDED_THORN = skill(FormSkillLoadout.SUSPENDED_THORN, FormSkillLoadout.SUSPENDED_THORN, false,
            player -> {
                var cast = SkillCooldownClient.get("ssc_addon:" + FormSkillLoadout.SUSPENDED_THORN);
                return cast != null && cast.phase() == SkillCastManager.PHASE_ACTIVE || ClientTickCache.hasHoverThorn();
            });
    private static final Skill SNOW_MANTLE = snowMemory(FormSkillLoadout.SNOW_MANTLE, SnowMeleeSkills.MANTLE_COST);
    private static final Skill SNOW_BREATH = snowMemory(FormSkillLoadout.SNOW_BREATH, SnowMeleeSkills.BREATH_COST);
    private static final Skill SNOW_RECALL = snowMemory(FormSkillLoadout.SNOW_RECALL, SnowRangedSkills.RECALL_COST);
    static final Skill SNOW_SIPHON = snowMemory(FormSkillLoadout.SNOW_SIPHON, 0);

    private static Skill snowMemory(String id, int cost) {
        return skill(id, id, false, player -> cost == 0 || hasResource(player, FormIdentifiers.SNOW_FOX_RESOURCE, cost));
    }

    static boolean snowFollowUp(PlayerEntity player, Skill skill) {
        return (skill == SNOW_MANTLE || skill == SNOW_BREATH || skill == SNOW_RECALL || skill == SNOW_SIPHON)
                && SnowMemorySkills.active(player, skill.cooldown().getPath());
    }

    public static Skill memorySkill(String id) {
        return switch (id) {
            case FormSkillLoadout.LANTERN -> SOUL_LANTERN;
            case FormSkillLoadout.GUARDIAN -> GUARDIAN_FOXFIRE;
            case FormSkillLoadout.SWAP -> MANCIANIMA_SWAP;
            case FormSkillLoadout.SUNSET -> MANCIANIMA_SUNSET;
            case FormSkillLoadout.SNOW_MANTLE -> SNOW_MANTLE;
            case FormSkillLoadout.SNOW_BREATH -> SNOW_BREATH;
            case FormSkillLoadout.SNOW_RECALL -> SNOW_RECALL;
            case FormSkillLoadout.SNOW_SIPHON -> SNOW_SIPHON;
            case FormSkillLoadout.LEND_LIFE -> LEND_LIFE;
            case FormSkillLoadout.SHARED_LIFE -> SHARED_LIFE;
            case FormSkillLoadout.STOMP_LEAP -> STOMP_LEAP;
            case FormSkillLoadout.FANG_VOLLEY -> FANG_VOLLEY;
            case FormSkillLoadout.MOON_SNARE -> MOON_SNARE;
            case FormSkillLoadout.MOON_CURTAIN -> MOON_CURTAIN;
            case FormSkillLoadout.FRUIT_TURRET -> FRUIT_TURRET;
            case FormSkillLoadout.GRUDGE_VINE -> GRUDGE_VINE;
            case FormSkillLoadout.BAT_DIVE -> BAT_DIVE;
            case FormSkillLoadout.BLOOD_ORB -> BLOOD_ORB;
            case FormSkillLoadout.QUICKSAND -> QUICKSAND;
            case FormSkillLoadout.SAND_STRIDE -> SAND_STRIDE;
            case FormSkillLoadout.SOUL_FALL -> SOUL_FALL;
            case FormSkillLoadout.NETHER_SEVER -> NETHER_SEVER;
            case FormSkillLoadout.PRISM -> PRISM;
            case FormSkillLoadout.RICOCHET -> RICOCHET;
            case FormSkillLoadout.TIDE_GUARD -> TIDE_GUARD;
            case FormSkillLoadout.EBB -> EBB;
            case FormSkillLoadout.TORNADO -> TORNADO;
            case FormSkillLoadout.WIND_WALL -> WIND_WALL;
            case FormSkillLoadout.HUNT_MARK -> HUNT_MARK;
            case FormSkillLoadout.SUSPENDED_THORN -> SUSPENDED_THORN;
            default -> throw new IllegalArgumentException("Unknown memory skill " + id);
        };
    }

    public static Skill selectedSkill(String id, FormSkillLoadout.Pair basic, Skill first, Skill second) {
        if (basic.primary().equals(id)) return first;
        if (basic.secondary().equals(id)) return second;
        return memorySkill(id);
    }

    public static boolean isAvailable(Skill skill, PlayerEntity player) {
        if (skill.talent() == null) return true;
        if ("spark".equals(skill.talent()) && EvolutionTalents.isActive(player, "fire_ring")) return false;
        return EvolutionTalents.isActive(player, skill.talent());
    }

        // forHud 按 (formId, tick) 缓存：结果只在形态/解锁/护符变化时变，每 tick 重算一次、帧间直读。
        private record CachedHud(FormSkillLoadout.Pair equipped, List<SkillHudLayout.Entry<Skill>> entries) {}
        private static final Map<Identifier, CachedHud> HUD_CACHE = new HashMap<>();
        private static long hudCacheTick = Long.MIN_VALUE;
        private static PlayerEntity hudCachePlayer;

        public static void clearHudCache() {
                hudCachePlayer = null;
                hudCacheTick = Long.MIN_VALUE;
                HUD_CACHE.clear();
        }

        public static List<Skill> forHud(Identifier form, PlayerEntity player) {
                return entriesForHud(form, player).stream().map(SkillHudLayout.Entry::skill).toList();
        }

        public static List<SkillHudLayout.Entry<Skill>> entriesForHud(Identifier form, PlayerEntity player) {
                if (form == null || player == null) return List.of();
                if (player != hudCachePlayer || player.getWorld().getTime() != hudCacheTick) {
                        hudCachePlayer = player;
                        hudCacheTick = player.getWorld().getTime();
                        HUD_CACHE.clear();
                }
                boolean ranged = FormSkillLoadout.snowFox(form) && FormSkillLoadout.snowRanged(player);
                FormSkillLoadout.Pair equipped = FormSkills.LOADOUT.get(player).equipped(form, ranged);
                var cached = HUD_CACHE.get(form);
                if (cached != null && Objects.equals(cached.equipped(), equipped)) return cached.entries();
                if (BoughForm.ID.equals(form)) {
                        var entries = BOUGH_STANCE_BONUSES.stream().filter(entry -> isAvailable(entry.skill(), player)).toList();
                        HUD_CACHE.put(form, new CachedHud(equipped, entries));
                        return entries;
                }
                List<Skill> unlocked = forForm(form, player).stream().filter(skill -> isAvailable(skill, player)).toList();
                var holder = PowerHolderComponent.KEY.get(player);
                var component = RegPlayerFormComponent.PLAYER_FORM.get(player);
                Identifier canonicalForm = FormIdMigration.canonical(form);
                var learned = PERK_SKILLS.stream().filter(perk -> perk.isLearned(canonicalForm, component, holder))
                        .map(perk -> perk.forForm(canonicalForm)).filter(skill -> isAvailable(skill, player)).toList();
                if ((FormIdentifiers.BAT_PARASITIC_FRUIT.equals(canonicalForm)
                        || FormIdentifiers.SPIDER_MOON_WEAVER.equals(canonicalForm)) && unlocked.size()>2
                        && FormSkillLoadout.slotOf(player,canonicalForm,0)<0) unlocked=unlocked.subList(0,2);
                if (FormIdentifiers.UPGRADE_AXOLOTL.equals(canonicalForm)) {
                        // Movement keys do not occupy the spear/healing pair. Keep the unlocked
                        // underwater dash in the lower small slot, ahead of purchased Perks.
                        var extras = new ArrayList<Skill>();
                        unlocked.stream().filter(SkillHudCatalog::upgradeAxolotlMovement).forEach(extras::add);
                        extras.addAll(learned);
                        unlocked = unlocked.stream().filter(skill -> !upgradeAxolotlMovement(skill)).toList();
                        learned = List.copyOf(extras);
                }
                var value = SkillHudLayout.select(unlocked, Skill::primary, ignored -> true, learned);
                FormSkillLoadout.Pair basic = FormSkillLoadout.initial(form, ranged);
                if (equipped != null && !equipped.equals(basic) && value.size() >= 2
                        && value.get(0).slot() == SkillHudLayout.Slot.PRIMARY && value.get(1).slot() == SkillHudLayout.Slot.SECONDARY) {
                        var placed = new ArrayList<>(value);
                        placed.set(0, new SkillHudLayout.Entry<>(selectedSkill(equipped.primary(), basic, value.get(0).skill(), value.get(1).skill()), SkillHudLayout.Slot.PRIMARY));
                        placed.set(1, new SkillHudLayout.Entry<>(selectedSkill(equipped.secondary(), basic, value.get(0).skill(), value.get(1).skill()), SkillHudLayout.Slot.SECONDARY));
                        value = List.copyOf(placed);
                }
                HUD_CACHE.put(form, new CachedHud(equipped, value));
                return value;
        }

        private static boolean upgradeAxolotlMovement(Skill skill) {
                return AXOLOTL_WATER_DASH_CD.equals(skill.cooldown());
        }
}
