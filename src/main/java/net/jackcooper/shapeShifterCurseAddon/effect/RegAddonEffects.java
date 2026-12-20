package net.jackcooper.shapeShifterCurseAddon.effect;

import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.attribute.EntityAttributeModifier;
import net.jackcooper.shapeShifterCurseAddon.SscAddon;
import net.jackcooper.shapeShifterCurseAddon.anomaly.AnomalyEffects;
import net.jackcooper.shapeShifterCurseAddon.item.MoonDustReliefItem;
import net.jackcooper.shapeShifterCurseAddon.item.PotionTestTubes;
import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.entity.effect.StatusEffectCategory;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.potion.Potion;
import net.minecraft.potion.Potions;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.util.Identifier;

/**
 * SSCA 附属状态效果注册（jackcooper 署名）。主类 onInitialize 调用 {@link #init()} 触发注册。
 */public final class RegAddonEffects {

	private RegAddonEffects() {}

	public static final StatusEffect CURSE_CIRCLE = Registry.register(Registries.STATUS_EFFECT,
			new Identifier("ssc_addon", "curse_circle"), new StatusEffect(StatusEffectCategory.HARMFUL, 0xAA46E0) {});

    public static final StatusEffect MOON_CURTAIN = Registry.register(Registries.STATUS_EFFECT,
            new Identifier("ssc_addon", "moon_curtain"), new StatusEffect(StatusEffectCategory.HARMFUL, 0xbfc4ce) {}
                    .addAttributeModifier(EntityAttributes.GENERIC_MOVEMENT_SPEED,
                            "17e45695-b980-407c-81a3-8a50e502bb61", -.60, EntityAttributeModifier.Operation.MULTIPLY_TOTAL));

    public static final StatusEffect GRUDGE = Registry.register(Registries.STATUS_EFFECT,
            new Identifier("ssc_addon","grudge_vine"),new StatusEffect(StatusEffectCategory.HARMFUL,0x65ae46) {});

    public static final StatusEffect BLOOD_SPLASH = Registry.register(Registries.STATUS_EFFECT,
            new Identifier("ssc_addon", "blood_splash"), new StatusEffect(StatusEffectCategory.HARMFUL, 0x8C0925) {});

    public static final StatusEffect SAND_BOUND = Registry.register(Registries.STATUS_EFFECT,
            new Identifier("ssc_addon", "sand_bound"), new StatusEffect(StatusEffectCategory.HARMFUL, 0xD89D39) {}
                    .addAttributeModifier(EntityAttributes.GENERIC_MOVEMENT_SPEED,
                            "e5b85b5e-c0ad-4974-b609-81b2f172cda3", -1, EntityAttributeModifier.Operation.MULTIPLY_TOTAL));

	public static final StatusEffect BOUGH_BINDING_ROOTS = Registry.register(Registries.STATUS_EFFECT,
			new Identifier("ssc_addon", "bough_binding_roots"), new BoughBindingRootsEffect());

	/** 蛛网缠身：月织蛛减速蛛网踩踏施加的减速 debuff（防牛奶、任何形态不免疫）。 */
	public static final StatusEffect SPIDER_WEB_BOUND = Registry.register(
			Registries.STATUS_EFFECT,
			new Identifier("ssc_addon", "spider_web_bound"),
			new SpiderWebBoundEffect());

	/** 通用能量（瞬时）：喷溅 / 滞留型通用能量药水的原版投掷药水载体效果（饮用型不走效果）。 */
	public static final StatusEffect UNIVERSAL_ENERGY = Registry.register(
			Registries.STATUS_EFFECT,
			new Identifier("ssc_addon", "universal_energy"),
			new UniversalEnergyEffect());

	/** 通用能量 Potion：挂在原版喷溅 / 滞留投掷药水弹射物上的容器配方（仅作 AOE 载体，不可酿造）。 */
	public static final Potion UNIVERSAL_ENERGY_POTION = Registry.register(
			Registries.POTION,
			new Identifier("ssc_addon", "universal_energy"),
			new Potion(new StatusEffectInstance(UNIVERSAL_ENERGY)));

	public static void registerStatusEffects() {
		registerEffect("fox_fire_burn", SscAddon.FOX_FIRE_BURN);
		registerEffect("playing_dead", SscAddon.PLAYING_DEAD);
		registerEffect("blue_fire_ring", SscAddon.BLUE_FIRE_RING);
		registerEffect("true_invisibility", SscAddon.TRUE_INVISIBILITY);
		registerEffect("pre_invisibility", SscAddon.PRE_INVISIBILITY);
		registerEffect("stun", SscAddon.STUN);
		registerEffect("frozen", SscAddon.FROZEN);
		registerEffect("frozen_recovery", SscAddon.FROZEN_RECOVERY);
		registerEffect("rooted", SscAddon.ROOTED);
		registerEffect("guaranteed_crit", SscAddon.GUARANTEED_CRIT);
		registerEffect("frost_freeze", SscAddon.FROST_FREEZE);
		registerEffect("frost_fall", SscAddon.FROST_FALL);
		registerEffect("purified", SscAddon.PURIFIED);
		registerEffect("bat_regen", SscAddon.BAT_REGEN);
		registerEffect("bat_poison", SscAddon.BAT_POISON);
		registerEffect("bat_absorption", SscAddon.BAT_ABSORPTION);
		registerEffect("frost_armor", SscAddon.FROST_ARMOR);
		registerEffect("mist_form", SscAddon.MIST_FORM);
		registerEffect("mist_charging", SscAddon.MIST_CHARGING);
		registerEffect("sand_blind", SscAddon.SAND_BLIND);
		registerEffect("deafen", SscAddon.DEAFEN);
		registerEffect("erosion_brand_marker_1", SscAddon.EROSION_BRAND_MARKER_1);
		registerEffect("erosion_brand_marker_2", SscAddon.EROSION_BRAND_MARKER_2);
		registerEffect("erosion_brand_marker_3", SscAddon.EROSION_BRAND_MARKER_3);
		registerEffect("tidal_slow", SscAddon.TIDAL_SLOW);
		registerEffect("curse_mark", SscAddon.CURSE_MARK);
		registerEffect("frost_shatter", SscAddon.FROST_SHATTER);
		registerEffect("sheep_form", SscAddon.SHEEP_FORM);
		registerEffect("moon_dust_relief", MoonDustReliefItem.RELIEF);
		registerEffect("moon_dust_tube_relief", PotionTestTubes.RELIEF);
		Registry.register(Registries.POTION, new Identifier("ssc_addon", "moon_dust_tube"), PotionTestTubes.MOON_DUST);
		Registry.register(Registries.STATUS_EFFECT, new Identifier("ssc_addon", "disorder"), CollapseStatusEffects.DISORDER);
		Registry.register(Registries.STATUS_EFFECT, new Identifier("ssc_addon", "disintegration"), CollapseStatusEffects.DISINTEGRATION);
		Registry.register(Registries.STATUS_EFFECT, new Identifier("ssc_addon", "breakdown"), CollapseStatusEffects.BREAKDOWN);
		AnomalyEffects.effects().forEach((id, effect) ->
				Registry.register(Registries.STATUS_EFFECT, new Identifier("ssc_addon", "anomaly_" + id), effect));
	}

	private static void registerEffect(String id, StatusEffect effect) {
		Registry.register(Registries.STATUS_EFFECT, new Identifier("ssc_addon", id), effect);
	}

	public static void init() {
		// 触发静态初始化即完成注册；引用 Potions 防止药水注册顺序问题（与原版 RegCustomPotions 同思路）
		Potions.WATER.getClass();
	}
}
