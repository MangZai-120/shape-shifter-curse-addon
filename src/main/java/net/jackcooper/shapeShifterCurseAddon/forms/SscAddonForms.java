package net.jackcooper.shapeShifterCurseAddon.forms;

import net.jackcooper.shapeShifterCurseAddon.compat.FormPerks;
import net.minecraft.util.Identifier;
import net.onixary.shapeShifterCurseFabric.player_form.NormalForm;
import net.onixary.shapeShifterCurseFabric.player_form.NormalGroup;
import net.onixary.shapeShifterCurseFabric.player_form.PlayerFormBodyType;
import net.onixary.shapeShifterCurseFabric.player_form.RegPlayerForms;
import net.onixary.shapeShifterCurseFabric.player_form.forms.Form_AnubisWolf3;
import net.onixary.shapeShifterCurseFabric.player_form.forms.Form_Bat3;
import net.onixary.shapeShifterCurseFabric.player_form.forms.Form_Ocelot3;
import net.onixary.shapeShifterCurseFabric.player_form.forms.Form_Spider3;
import net.jackcooper.shapeShifterCurseAddon.util.FormIdentifiers;
import net.onixary.shapeShifterCurseFabric.perk.RegPerks;
import virtuoel.pehkui.api.ScaleData;
import virtuoel.pehkui.api.ScaleTypes;

import static net.onixary.shapeShifterCurseFabric.player_form.utils.FormUtils.NoInstinct;
import static net.onixary.shapeShifterCurseFabric.player_form.utils.FormUtils.NoCursedMoonEffect;
import static net.onixary.shapeShifterCurseFabric.player_form.utils.FormUtils.SpecialForm;
import static net.onixary.shapeShifterCurseFabric.player_form.utils.FormUtils.InhibitorImmune;
import static net.onixary.shapeShifterCurseFabric.player_form.utils.FormUtils.HasSlowFall;

/**
 * SSCA 全部玩家形态注册（从 SscAddon.registerForms 拆分而来）。
 * 主类 onInitialize 通过 SscAddonForms.register() 调用。
 */
public final class SscAddonForms {

	private SscAddonForms() {}

	public static void register() {
        FormPerks.register();
        var sikaDeer = RegPlayerForms.getPlayerForm(FormIdentifiers.SIKA_DEER);
        if (sikaDeer != null) DeerForms.register(sikaDeer);
        BoughForm.register();
        OrcafisBabyForm orcafis = new OrcafisBabyForm(FormIdentifiers.ORCAFIS_BABY);
        RegPlayerForms.registerPlayerForm(orcafis);
        RegPlayerForms.registerPlayerFormGroup(new NormalGroup(new Identifier("ssc_addon", "group_orcafis_baby"))
                .registerForm(1, 12, orcafis));

		Form_Axolotl3 axolotlForm = new Form_Axolotl3(FormIdentifiers.AXOLOTL_SP);
		axolotlForm.formFlag(NoInstinct, NoCursedMoonEffect, SpecialForm, InhibitorImmune);
		// 美西螈SP为人形不缩放(scale=1.0)，但仍需 RESET 兜底清除变身前残留的缩放值
		axolotlForm.applyScaleFunc(NormalForm.NORMAL_SCALE_FUNC_BUILDER.apply(FormBodyScales.AXOLOTL, 1.0f));
		// 与原版共用解锁记录，形态专属的效果替换由 AxolotlSpPerks 处理。
		axolotlForm.perkTree(RegPerks.T_Axolotl3PerkTree);
		RegPlayerForms.registerPlayerForm(axolotlForm);
		RegPlayerForms.registerPlayerFormGroup(new NormalGroup(new Identifier("ssc_addon", "group_axolotl_sp")).registerForm(1, 5, axolotlForm));

		// 进化美西螈（Upgrade Axolotl）- SSCA 进化加点路线起点形态，复用 SP 美西螈模型/动画，能力按进化树解锁
		Form_Axolotl3 upgradeAxolotlForm = new Form_Axolotl3(FormIdentifiers.UPGRADE_AXOLOTL);
		upgradeAxolotlForm.formFlag(NoInstinct, NoCursedMoonEffect, SpecialForm, InhibitorImmune);
		upgradeAxolotlForm.applyScaleFunc(NormalForm.NORMAL_SCALE_FUNC_BUILDER.apply(FormBodyScales.AXOLOTL, 1.0f));
		upgradeAxolotlForm.perkTree(RegPerks.T_Axolotl3PerkTree);
		RegPlayerForms.registerPlayerForm(upgradeAxolotlForm);
		RegPlayerForms.registerPlayerFormGroup(new NormalGroup(new Identifier("ssc_addon", "group_upgrade_axolotl")).registerForm(1, 5, upgradeAxolotlForm));

		// 荧光幼灵（Axolotl Fluorescent）- SP美西螈经进化石进化获得，复用美西螈模型/动画，体型缩小到 0.75
		Form_AxolotlFluorescent fluorescentForm = new Form_AxolotlFluorescent(FormIdentifiers.AXOLOTL_FLUORESCENT);
		fluorescentForm.formFlag(NoInstinct, NoCursedMoonEffect, SpecialForm, InhibitorImmune);
		// EYE_HEIGHT/HITBOX_HEIGHT 已继承 HEIGHT，额外系数保持 1，避免 0.75 被乘两次。
		fluorescentForm.applyScaleFunc(NormalForm.NORMAL_SCALE_FUNC_BUILDER.apply(FormBodyScales.AXOLOTL_FLUORESCENT, 1.0f));
		fluorescentForm.perkTree(RegPerks.T_Axolotl3PerkTree);
		RegPlayerForms.registerPlayerForm(fluorescentForm);
		RegPlayerForms.registerPlayerFormGroup(new NormalGroup(new Identifier("ssc_addon", "group_axolotl_fluorescent")).registerForm(1, 5, fluorescentForm));

		// 阿澪（Aling）- 特殊形态，基于荧光幼灵（技能完全一致），专属模型/贴图，颜色不可改。复用 Form_AxolotlFluorescent 类。
		Form_AxolotlFluorescent alingForm = new Form_AxolotlFluorescent(FormIdentifiers.AXOLOTL_ALING);
		alingForm.formFlag(NoInstinct, NoCursedMoonEffect, SpecialForm, InhibitorImmune);
		alingForm.perkTree(RegPerks.T_Axolotl3PerkTree);
		alingForm.applyScaleFunc(NormalForm.NORMAL_SCALE_FUNC_BUILDER.apply(FormBodyScales.AXOLOTL_FLUORESCENT, 1.0f));
		RegPlayerForms.registerPlayerForm(alingForm);
		RegPlayerForms.registerPlayerFormGroup(new NormalGroup(new Identifier("ssc_addon", "group_axolotl_aling")).registerForm(1, 5, alingForm));

		Form_FamiliarFox3 familiarFoxForm = new Form_FamiliarFox3(FormIdentifiers.FAMILIAR_FOX_SP);
		familiarFoxForm.formFlag(NoInstinct, NoCursedMoonEffect, SpecialForm, InhibitorImmune);
		// 四足形态变身后重置玩家缩放到本形态大小（原版体型上调后，使魔SP 同步放大到 0.6）
		familiarFoxForm.applyScaleFunc(NormalForm.NORMAL_SCALE_FUNC_BUILDER.apply(FormBodyScales.FAMILIAR_FOX_SP, 0.6f)).OverwriteEyeScale(0.6f);
		familiarFoxForm.perkTree(RegPerks.T_FamiliarFox3PerkTree);

		RegPlayerForms.registerPlayerForm(familiarFoxForm);
		RegPlayerForms.registerPlayerFormGroup(new NormalGroup(new Identifier("ssc_addon", "group_familiar_fox_sp")).registerForm(1, 5, familiarFoxForm));

		// 进化使魔（复用使魔模型/动画，能力按进化解锁——批次2 形态骨架）
		Form_FamiliarFox3 upgradeFamiliarFoxForm = new Form_FamiliarFox3(FormIdentifiers.UPGRADE_FAMILIAR_FOX);
		upgradeFamiliarFoxForm.formFlag(NoInstinct, NoCursedMoonEffect, SpecialForm, InhibitorImmune);
		// 进化使魔为四足形态，变身后重置玩家缩放到本形态大小（对齐原版 FAMILIAR_FOX_3 新体型 0.55）
		upgradeFamiliarFoxForm.applyScaleFunc(NormalForm.NORMAL_SCALE_FUNC_BUILDER.apply(FormBodyScales.FAMILIAR_FOX, 0.6f)).OverwriteEyeScale(0.6f);
		upgradeFamiliarFoxForm.perkTree(RegPerks.T_FamiliarFox3PerkTree);

		RegPlayerForms.registerPlayerForm(upgradeFamiliarFoxForm);
		RegPlayerForms.registerPlayerFormGroup(new NormalGroup(new Identifier("ssc_addon", "group_upgrade_familiar_fox")).registerForm(1, 5, upgradeFamiliarFoxForm));

		// 契灵（Mancianima）—— 复用使魔模型/动画，经月髓环/进化石进化获得。
		// 之前是纯数据驱动(ssc_form json)，但原版新版 DynamicForm 缺 originLayerID 字段会 NPE 致其注册失败消失，
		// 故改为与其它 SP 形态一致的代码注册（不再依赖数据驱动），模型由 FormID 查 ssc_form_model 自动得到契灵外观。
		Form_FamiliarFox3 mancianimaForm = new Form_FamiliarFox3(FormIdentifiers.FAMILIAR_FOX_MANCIANIMA);
		mancianimaForm.formFlag(NoInstinct, NoCursedMoonEffect, SpecialForm, InhibitorImmune);
		// 四足形态变身后重置玩家缩放到本形态大小（对齐原版 FAMILIAR_FOX_3 新体型 0.55）
		mancianimaForm.applyScaleFunc(NormalForm.NORMAL_SCALE_FUNC_BUILDER.apply(FormBodyScales.FAMILIAR_FOX, 0.6f)).OverwriteEyeScale(0.6f);
		mancianimaForm.perkTree(RegPerks.T_FamiliarFox3PerkTree);

		RegPlayerForms.registerPlayerForm(mancianimaForm);
		RegPlayerForms.registerPlayerFormGroup(new NormalGroup(new Identifier("ssc_addon", "group_familiar_fox_mancianima")).registerForm(1, 5, mancianimaForm));

		Form_FamiliarFoxRed familiarFoxRedForm = new Form_FamiliarFoxRed(FormIdentifiers.FAMILIAR_FOX_RED);
		familiarFoxRedForm.formFlag(NoInstinct, NoCursedMoonEffect, SpecialForm, InhibitorImmune);
		// 四足形态变身后重置玩家缩放到本形态大小（原本就比基准大，等倍率放大后到 0.65）
		familiarFoxRedForm.applyScaleFunc(NormalForm.NORMAL_SCALE_FUNC_BUILDER.apply(FormBodyScales.FAMILIAR_FOX_RED, 0.6f)).OverwriteEyeScale(0.6f);
		familiarFoxRedForm.perkTree(RegPerks.T_FamiliarFox3PerkTree);

		RegPlayerForms.registerPlayerForm(familiarFoxRedForm);
		RegPlayerForms.registerPlayerFormGroup(new NormalGroup(new Identifier("ssc_addon", "group_familiar_fox_red")).registerForm(1, 5, familiarFoxRedForm));

		Form_SnowFoxSP snowFoxForm = new Form_SnowFoxSP(FormIdentifiers.SNOW_FOX_SP);
		snowFoxForm.formFlag(NoInstinct, NoCursedMoonEffect, SpecialForm, InhibitorImmune);
		// 四足形态变身后重置玩家缩放到本形态大小（对齐原版 SNOW_FOX_3 新体型 0.55，eye_scale 保持 0.6 以支持潜行过半格）
		snowFoxForm.applyScaleFunc(NormalForm.NORMAL_SCALE_FUNC_BUILDER.apply(FormBodyScales.SNOW_FOX, 0.6f)).OverwriteEyeScale(0.6f);
		snowFoxForm.perkTree(RegPerks.T_SnowFox3PerkTree);

		RegPlayerForms.registerPlayerForm(snowFoxForm);
		RegPlayerForms.registerPlayerFormGroup(new NormalGroup(new Identifier("ssc_addon", "group_snow_fox_sp")).registerForm(1, 7, snowFoxForm));

		// 进化雪狐沿用雪狐体型，主动技能由路线节点解锁。
		Form_SnowFoxSP evolvedSnowFox = new Form_SnowFoxSP(FormIdentifiers.UPGRADE_SNOW_FOX);
		evolvedSnowFox.formFlag(NoInstinct, NoCursedMoonEffect, SpecialForm, InhibitorImmune);
		evolvedSnowFox.applyScaleFunc(NormalForm.NORMAL_SCALE_FUNC_BUILDER.apply(FormBodyScales.SNOW_FOX, 0.6f)).OverwriteEyeScale(0.6f);
		RegPlayerForms.registerPlayerForm(evolvedSnowFox);
		RegPlayerForms.registerPlayerFormGroup(new NormalGroup(new Identifier("ssc_addon", "group_snow_fox_upgrade")).registerForm(1, 7, evolvedSnowFox));

		// 寒棘狐为进化雪狐的月髓环分支。
		Form_SnowFoxSP frostspineForm = new Form_SnowFoxSP(FormIdentifiers.SNOW_FOX_FROSTSPINE);
		frostspineForm.formFlag(NoInstinct, NoCursedMoonEffect, SpecialForm, InhibitorImmune);
		// 缩放与雪狐SP一致（对齐原版 SNOW_FOX_3 体型 0.55，eye_scale 0.6 支持潜行过半格）
		frostspineForm.applyScaleFunc(NormalForm.NORMAL_SCALE_FUNC_BUILDER.apply(FormBodyScales.SNOW_FOX, 0.6f)).OverwriteEyeScale(0.6f);
		frostspineForm.perkTree(RegPerks.T_SnowFox3PerkTree);
		RegPlayerForms.registerPlayerForm(frostspineForm);
		RegPlayerForms.registerPlayerFormGroup(new NormalGroup(new Identifier("ssc_addon", "group_snow_fox_frostspine")).registerForm(1, 7, frostspineForm));

		Form_Allay allayForm = new Form_Allay(FormIdentifiers.ALLAY_SP);
		allayForm.formFlag(NoInstinct, NoCursedMoonEffect, SpecialForm, InhibitorImmune);
		// 悦灵缩放对齐原版 ALLAY_SP 上调后的新体型（scale=0.55, eye_scale=1.0 保持正常视角高度）
		allayForm.applyScaleFunc(NormalForm.NORMAL_SCALE_FUNC_BUILDER.apply(FormBodyScales.ALLAY, 1.0f));
		RegPlayerForms.registerPlayerForm(allayForm);
		RegPlayerForms.registerPlayerFormGroup(new NormalGroup(new Identifier("ssc_addon", "group_allay_sp")).registerForm(1, 8, allayForm));

		// 与附属的 Form_Allay 同名。梦灵直接使用 SSC 的动作资源和控制器。
		var dream = new net.onixary.shapeShifterCurseFabric.player_form.forms.Form_Allay(FormIdentifiers.DREAM_SPIRIT);
		dream.formFlag(NoInstinct, NoCursedMoonEffect, SpecialForm, InhibitorImmune);
		dream.applyScaleFunc(NormalForm.NORMAL_SCALE_FUNC_BUILDER.apply(FormBodyScales.ALLAY, 1.0f));
		RegPlayerForms.registerPlayerForm(dream);
		RegPlayerForms.registerPlayerFormGroup(new NormalGroup(new Identifier("ssc_addon", "group_allay_dream_spirit")).registerForm(1, 8, dream));

		Form_FeralCatSP wildCatForm = new Form_FeralCatSP(FormIdentifiers.WILD_CAT_SP);
		wildCatForm.formFlag(NoInstinct, NoCursedMoonEffect, SpecialForm, InhibitorImmune);
		wildCatForm.canSneakRush = true;
		// 四足形态变身后重置玩家缩放到本形态大小（值与原版野猫 form_feral_cat_sp_scale 一致）
		wildCatForm.applyScaleFunc(NormalForm.NORMAL_SCALE_FUNC_BUILDER.apply(FormBodyScales.WILD_CAT, 0.6f)).OverwriteEyeScale(0.6f);

		RegPlayerForms.registerPlayerForm(wildCatForm);
		RegPlayerForms.registerPlayerFormGroup(new NormalGroup(new Identifier("ssc_addon", "group_wild_cat_sp")).registerForm(1, 5, wildCatForm));

		// 食梦魔（Nightmare）- 野猫线月髓环进化形态（原版野猫 feral_cat_sp 经月髓环进化），复用月光魅影野猫模型/贴图
		// 被动与月光魅影对齐（不含真隐身/震慑冲刺两个主动）；核心被动「入梦」：累计 10 伤害 → 敌方入梦 20s，
		// 期间入梦敌对其施加的 debuff 全无效（含 STUN），食梦魔看入梦敌有粉红描边
		Form_FeralCatSP nightmareForm = new Form_FeralCatSP(FormIdentifiers.WILD_CAT_NIGHTMARE);
		nightmareForm.formFlag(NoInstinct, NoCursedMoonEffect, SpecialForm, InhibitorImmune);
		nightmareForm.canSneakRush = true;
		// 缩放与月光魅影一致（原版野猫 form_feral_cat_sp_scale 同值）
		nightmareForm.applyScaleFunc(NormalForm.NORMAL_SCALE_FUNC_BUILDER.apply(FormBodyScales.WILD_CAT, 0.6f)).OverwriteEyeScale(0.6f);
		RegPlayerForms.registerPlayerForm(nightmareForm);
		RegPlayerForms.registerPlayerFormGroup(new NormalGroup(new Identifier("ssc_addon", "group_wild_cat_nightmare")).registerForm(1, 5, nightmareForm));

		// 风灵（月髓环豹猫）——完全复用原版豹猫 Form_Ocelot3 的模型与动画，四足兽形，可疾跑；核心为「疾风连爪」左键连击技能
		Form_Ocelot3 ocelotSpForm = new Form_Ocelot3(FormIdentifiers.OCELOT_SP);
		ocelotSpForm.formFlag(NoInstinct, NoCursedMoonEffect, SpecialForm, InhibitorImmune);
		// 标记为 FERAL 四足兽体——原版 AdjustItemHoldFeatureRendererMixin/MouthItemFeature 依此把副手物品渲染到背上而非手臂
		ocelotSpForm.bodyType(PlayerFormBodyType.FERAL);
		// 缩放与原版豹猫 ocelot_3 一致（RegPlayerForms 里 OCELOT_3 用 0.75f/0.6f）
		ocelotSpForm.applyScaleFunc(NormalForm.NORMAL_SCALE_FUNC_BUILDER.apply(FormBodyScales.OCELOT, 0.6f)).OverwriteEyeScale(0.6f);
		ocelotSpForm.perkTree(RegPerks.T_Ocelot3PerkTree);
		RegPlayerForms.registerPlayerForm(ocelotSpForm);
		RegPlayerForms.registerPlayerFormGroup(new NormalGroup(new Identifier("ssc_addon", "group_ocelot_wind_spirit")).registerForm(1, 5, ocelotSpForm));

		// 朔望（进化石豹猫）
		Form_Ocelot3 ocelotNovaForm = new Form_Ocelot3(FormIdentifiers.OCELOT_NOVA);
		ocelotNovaForm.formFlag(NoInstinct, NoCursedMoonEffect, SpecialForm, InhibitorImmune);
		// 标记为 FERAL 四足兽体——与风灵同理，触发原版副手→背渲染
		ocelotNovaForm.bodyType(PlayerFormBodyType.FERAL);
		// 缩放与原版豹猫 ocelot_3 一致（与风灵相同 0.75f/0.6f）
		ocelotNovaForm.applyScaleFunc(NormalForm.NORMAL_SCALE_FUNC_BUILDER.apply(FormBodyScales.OCELOT, 0.6f)).OverwriteEyeScale(0.6f);
		ocelotNovaForm.perkTree(RegPerks.T_Ocelot3PerkTree);
		RegPlayerForms.registerPlayerForm(ocelotNovaForm);
		RegPlayerForms.registerPlayerFormGroup(new NormalGroup(new Identifier("ssc_addon", "group_ocelot_nova")).registerForm(1, 5, ocelotNovaForm));

		// 进化豹猫先按路线加点，进入风灵或朔望后才加载共享的豹猫 Perk。
		Form_Ocelot3 evolvedOcelot = new Form_Ocelot3(FormIdentifiers.UPGRADE_OCELOT);
		evolvedOcelot.formFlag(NoInstinct, NoCursedMoonEffect, SpecialForm, InhibitorImmune);
		evolvedOcelot.bodyType(PlayerFormBodyType.FERAL);
		evolvedOcelot.applyScaleFunc(NormalForm.NORMAL_SCALE_FUNC_BUILDER.apply(FormBodyScales.OCELOT, 0.6f)).OverwriteEyeScale(0.6f);
		RegPlayerForms.registerPlayerForm(evolvedOcelot);
		RegPlayerForms.registerPlayerFormGroup(new NormalGroup(new Identifier("ssc_addon", "group_ocelot_upgrade")).registerForm(1, 5, evolvedOcelot));

		// Fallen Allay SP
		Form_FallenAllaySP fallenAllayForm = new Form_FallenAllaySP(FormIdentifiers.FALLEN_ALLAY_SP);
		fallenAllayForm.formFlag(NoInstinct, NoCursedMoonEffect, SpecialForm, InhibitorImmune);
		// 堕落悦灵复用悦灵模型，缩放对齐原版 ALLAY_SP 上调后的新体型(scale=0.55, eye_scale=1.0 保持正常视角高度)
		fallenAllayForm.applyScaleFunc(NormalForm.NORMAL_SCALE_FUNC_BUILDER.apply(FormBodyScales.ALLAY, 1.0f));
		RegPlayerForms.registerPlayerForm(fallenAllayForm);
		RegPlayerForms.registerPlayerFormGroup(new NormalGroup(new Identifier("ssc_addon", "group_fallen_allay_sp")).registerForm(1, 8, fallenAllayForm));

		// Anubis Wolf SP
		Form_AnubisWolfSP anubisWolfForm = new Form_AnubisWolfSP(FormIdentifiers.ANUBIS_WOLF_SP);
		anubisWolfForm.formFlag(NoInstinct, NoCursedMoonEffect, SpecialForm, InhibitorImmune);
		anubisWolfForm.canSneakRush = true;
		// 四足形态变身后重置玩家缩放到本形态大小（值与 origin power form_anubis_wolf_3_scale 一致）
		anubisWolfForm.applyScaleFunc(NormalForm.NORMAL_SCALE_FUNC_BUILDER.apply(FormBodyScales.ANUBIS_WOLF, 0.6f)).OverwriteEyeScale(0.6f);
		anubisWolfForm.perkTree(RegPerks.T_AnubisWolf3PerkTree);

		RegPlayerForms.registerPlayerForm(anubisWolfForm);
		RegPlayerForms.registerPlayerFormGroup(new NormalGroup(new Identifier("ssc_addon", "group_anubis_wolf_sp")).registerForm(1, 12, anubisWolfForm));

		// Golden Sandstorm SP (金沙岚)
		Form_AnubisWolfSP goldenSandstormForm = new Form_AnubisWolfSP(FormIdentifiers.GOLDEN_SANDSTORM_SP);
		goldenSandstormForm.formFlag(NoInstinct, NoCursedMoonEffect, SpecialForm, InhibitorImmune);
		goldenSandstormForm.canSneakRush = true;
		// 金沙岚复用阿努比斯之狼四足模型，缩放与原版 ANUBIS_WOLF_3 一致(scale=0.8, eye_scale=0.6)
		goldenSandstormForm.applyScaleFunc(NormalForm.NORMAL_SCALE_FUNC_BUILDER.apply(FormBodyScales.ANUBIS_WOLF, 0.6f)).OverwriteEyeScale(0.6f);
		goldenSandstormForm.perkTree(RegPerks.T_AnubisWolf3PerkTree);
		RegPlayerForms.registerPlayerForm(goldenSandstormForm);
		RegPlayerForms.registerPlayerFormGroup(new NormalGroup(new Identifier("ssc_addon", "group_golden_sandstorm_sp")).registerForm(1, 12, goldenSandstormForm));

		// 起点的技能由进化树控制，进入终阶后才加载共享的蝙蝠 Perk 树。
		Form_Bat3 evolvedBat = new Form_Bat3(FormIdentifiers.UPGRADE_BAT);
		evolvedBat.formFlag(NoInstinct, NoCursedMoonEffect, SpecialForm, InhibitorImmune, HasSlowFall);
		evolvedBat.applyScaleFunc(NormalForm.NORMAL_SCALE_FUNC_BUILDER.apply(FormBodyScales.BAT, 0.7f)).OverwriteEyeScale(0.7f);
		RegPlayerForms.registerPlayerForm(evolvedBat);
		RegPlayerForms.registerPlayerFormGroup(new NormalGroup(new Identifier("ssc_addon", "group_bat_upgrade")).registerForm(1, 12, evolvedBat));

		// 吸血蝙蝠（Desmodus）SP形态 - 复用蝙蝠模型/动画，经月髓环在诅咒之月夜进化获得
		Form_BatDesmodus batDesmodusForm = new Form_BatDesmodus(FormIdentifiers.BAT_DESMODUS);
		batDesmodusForm.formFlag(NoInstinct, NoCursedMoonEffect, SpecialForm, InhibitorImmune, HasSlowFall);
		// 蝙蝠缩放需与原版 bat_3 一致（宽度/高度0.6、眼睛/碰撞箱0.7），否则保持上个形态大小不缩放
		batDesmodusForm.applyScaleFunc(NormalForm.NORMAL_SCALE_FUNC_BUILDER.apply(FormBodyScales.BAT, 0.7f)).OverwriteEyeScale(0.7f);
		batDesmodusForm.perkTree(RegPerks.T_Bat3PerkTree);
		RegPlayerForms.registerPlayerForm(batDesmodusForm);
		RegPlayerForms.registerPlayerFormGroup(new NormalGroup(new Identifier("ssc_addon", "group_bat_desmodus")).registerForm(1, 12, batDesmodusForm));

		// 月织蛛（Moon Weaver）SP形态 - 复用原版蜘蛛三阶段模型/动画，经月髓环在诅咒之月夜进化获得
		// 被动与特性完全与原版 spider_3 平齐（爬墙、吐丝、搭桥、毒素免疫、夜视等）
		Form_SpiderSP moonWeaver = new Form_SpiderSP(FormIdentifiers.SPIDER_MOON_WEAVER);
		moonWeaver.formFlag(NoInstinct, NoCursedMoonEffect, SpecialForm, InhibitorImmune);
		// 蜘蛛缩放：原版 spider_3（0.9）的 90% → 0.81；眼睛/碰撞箱保持 1.0（NORMAL 体型第一人称不变）
		moonWeaver.applyScaleFunc(NormalForm.NORMAL_SCALE_FUNC_BUILDER.apply(FormBodyScales.SPIDER_MOON_WEAVER, 1.0f));
		moonWeaver.perkTree(RegPerks.T_Spider3PerkTree);
		RegPlayerForms.registerPlayerForm(moonWeaver);
		RegPlayerForms.registerPlayerFormGroup(new NormalGroup(new Identifier("ssc_addon", "group_spider_moon_weaver")).registerForm(1, 12, moonWeaver));

		// 跳蛛（Salticidae）SP形态 - 复用原版蜘蛛三阶段模型/动画，经进化石从 spider_3 进化获得
		// 与月髓环→月织蛛并行（同源不同道具，不冲突）；被动与特性完全与原版 spider_3 平齐
		Form_SpiderSP salticidae = new Form_SpiderSP(FormIdentifiers.SPIDER_SALTICIDAE);
		salticidae.formFlag(NoInstinct, NoCursedMoonEffect, SpecialForm, InhibitorImmune);
		// 跳蛛体格：正常（玩家 1.0）的 60% → 0.6（现实中跳蛛体型小巧）；眼睛/碰撞箱保持 1.0
		salticidae.applyScaleFunc(NormalForm.NORMAL_SCALE_FUNC_BUILDER.apply(FormBodyScales.SPIDER_SALTICIDAE, 1.0f));
		salticidae.perkTree(RegPerks.T_Spider3PerkTree);
		RegPlayerForms.registerPlayerForm(salticidae);
		RegPlayerForms.registerPlayerFormGroup(new NormalGroup(new Identifier("ssc_addon", "group_spider_salticidae")).registerForm(1, 12, salticidae));

		// 寄生果蝠 - 原版三阶段蝙蝠使用进化石进化获得，复用蝙蝠模型/动画
		Form_BatParasiticFruit batParasiticFruitForm = new Form_BatParasiticFruit(FormIdentifiers.BAT_PARASITIC_FRUIT);
		batParasiticFruitForm.formFlag(NoInstinct, NoCursedMoonEffect, SpecialForm, InhibitorImmune, HasSlowFall);
		// 蝙蝠缩放需与原版 bat_3 一致（宽度/高度0.6、眼睛/碰撞箱0.7），否则保持上个形态大小不缩放
		batParasiticFruitForm.applyScaleFunc(NormalForm.NORMAL_SCALE_FUNC_BUILDER.apply(FormBodyScales.BAT, 0.7f)).OverwriteEyeScale(0.7f);
		batParasiticFruitForm.perkTree(RegPerks.T_Bat3PerkTree);
		RegPlayerForms.registerPlayerForm(batParasiticFruitForm);
		RegPlayerForms.registerPlayerFormGroup(new NormalGroup(new Identifier("ssc_addon", "group_bat_parasitic_fruit")).registerForm(1, 12, batParasiticFruitForm));

		registerEvolutionForm(new Form_AnubisWolf3(FormIdentifiers.UPGRADE_ANUBIS_WOLF),
				PlayerFormBodyType.FERAL, FormBodyScales.ANUBIS_WOLF, 12);
		registerEvolutionForm(new Form_Spider3(FormIdentifiers.UPGRADE_SPIDER),
				PlayerFormBodyType.NORMAL, FormBodyScales.SPIDER, 12);

		// 羊形态（羊了个羊法术专属，2026-09-29 用户定稿）——空壳 NormalForm：不挂任何 power（变羊后
		// 技能/被动/魔法天然全失效，取代原 isActive 压制方案）；渲染由 SheepFormRenderMixin 画用户提供的
		// 成年羊 geo 双层模型（本体+羊毛）；仅法术触发（BeepSheepFormManager 切换），
		// 不进 origin_layers/选择菜单/进化链。
		// 体型（2026-09-29 用户指令「这俩 scale 全改成 1」）：WIDTH/HEIGHT 参与实体渲染矩阵，
		// 之前 1.5/0.7222 的非对称值把模型 Y 压扁、XZ 放大（「太扁」真因）——全改 1 让模型按 geo
		// 原比例显示。眼高保留 0.7623（1.62×0.7623≈1.235=成年羊眼高，用户定稿）；
		// 碰撞箱高保留 0.7222（1.8×0.7222≈1.3=成年羊高，不影响渲染）。
		NormalForm sheepSpellForm = new NormalForm(FormIdentifiers.SHEEP_FORM);
		sheepSpellForm.formFlag(NoInstinct, NoCursedMoonEffect, SpecialForm, InhibitorImmune);
		sheepSpellForm.applyScaleFunc(player -> {
			// 宽/高：1（不干预渲染比例，模型大小由 SheepFormClientHooks 的 geo 缩放表达）
			ScaleData width = ScaleTypes.WIDTH.getScaleData(player);
			width.setScale(1.0F);
			width.setPersistence(true);
			ScaleData height = ScaleTypes.HEIGHT.getScaleData(player);
			height.setScale(1.0F);
			height.setPersistence(true);
			// 眼高：玩家基准 1.62 → 羊 1.235（×0.7623；服务端视线判定/第一人称相机都走这里）
			ScaleData eye = ScaleTypes.EYE_HEIGHT.getScaleData(player);
			eye.setScale(1.235F / 1.62F);
			eye.setPersistence(true);
			// 碰撞箱高：目标 1.3（基准 1.8；只影响碰撞箱不影响渲染矩阵）
			ScaleData hitbox = ScaleTypes.HITBOX_HEIGHT.getScaleData(player);
			hitbox.setScale(1.3F / 1.8F);
			hitbox.setPersistence(true);
		});
		RegPlayerForms.registerPlayerForm(sheepSpellForm);
		// 不注册 NormalGroup：无组形态不进随机初始形态池（InitialFormUtils 只从配置 id 池抽，本就不受影响；
		// 不建组可确保不出现在任何组 UI/随机池）
	}

	// 起点的主动技能由进化节点授予，终阶才加载各自的 Perk 树。
	private static void registerEvolutionForm(NormalForm form, PlayerFormBodyType body, float scale, int weight) {
		form.formFlag(NoInstinct, NoCursedMoonEffect, SpecialForm, InhibitorImmune);
		form.bodyType(body);
		float eyeScale = body == PlayerFormBodyType.FERAL ? 0.6f : 1.0f;
		form.applyScaleFunc(NormalForm.NORMAL_SCALE_FUNC_BUILDER.apply(scale, eyeScale)).OverwriteEyeScale(eyeScale);
		RegPlayerForms.registerPlayerForm(form);
		var group = new Identifier("ssc_addon", "group_" + form.getFormID().getPath());
		RegPlayerForms.registerPlayerFormGroup(new NormalGroup(group).registerForm(1, weight, form));
	}
}
