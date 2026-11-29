package net.jackcooper.shapeShifterCurseAddon;

import me.shedaniel.autoconfig.AutoConfig;
import me.shedaniel.autoconfig.serializer.GsonConfigSerializer;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroup;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricEntityTypeBuilder;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityDimensions;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.SpawnGroup;
import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.item.Item;
import net.minecraft.item.ItemGroup;
import net.minecraft.recipe.RecipeSerializer;
import net.minecraft.recipe.SpecialRecipeSerializer;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.resource.featuretoggle.FeatureSet;
import net.minecraft.screen.ScreenHandlerType;
import net.minecraft.sound.SoundEvent;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.jackcooper.shapeShifterCurseAddon.action.SscAddonActions;
import net.jackcooper.shapeShifterCurseAddon.command.SscAddonCommands;
import net.jackcooper.shapeShifterCurseAddon.condition.SscAddonConditions;
import net.jackcooper.shapeShifterCurseAddon.config.SSCAddonClientConfig;
import net.jackcooper.shapeShifterCurseAddon.config.SSCAddonServerConfig;
import net.jackcooper.shapeShifterCurseAddon.effect.*;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.item.SpawnEggItem;
import net.minecraft.item.ItemGroups;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.jackcooper.shapeShifterCurseAddon.entity.RegAddonEntities;
import net.jackcooper.shapeShifterCurseAddon.entity.AllayClearMarkerEntity;
import net.jackcooper.shapeShifterCurseAddon.entity.AllayFriendMarkerEntity;
import net.jackcooper.shapeShifterCurseAddon.entity.FrostBallEntity;
import net.jackcooper.shapeShifterCurseAddon.entity.FrostStormEntity;
import net.jackcooper.shapeShifterCurseAddon.entity.InfectionSporeBombEntity;
import net.jackcooper.shapeShifterCurseAddon.entity.WitchFamiliarEntity;
import net.jackcooper.shapeShifterCurseAddon.forms.*;
import net.jackcooper.shapeShifterCurseAddon.item.*;
import net.jackcooper.shapeShifterCurseAddon.network.SscAddonNetworking;
import net.jackcooper.shapeShifterCurseAddon.power.SscAddonPowers;
import net.jackcooper.shapeShifterCurseAddon.recipe.BlizzardTankRechargeRecipe;
import net.jackcooper.shapeShifterCurseAddon.recipe.RefillMoisturizerRecipe;
import net.jackcooper.shapeShifterCurseAddon.recipe.UpgradeMoisturizerRecipe;
import net.jackcooper.shapeShifterCurseAddon.recipe.ReloadSnowballLauncherRecipe;
import net.jackcooper.shapeShifterCurseAddon.recipe.InfiniteEnergyPotionRecipe;
import net.jackcooper.shapeShifterCurseAddon.recipe.SpUpgradeRecipe;
import net.jackcooper.shapeShifterCurseAddon.screen.PotionBagScreenHandler;
import net.jackcooper.shapeShifterCurseAddon.ability.AllaySPTotem;
import net.jackcooper.shapeShifterCurseAddon.ability.AllaySPPortableBeacon;
import net.jackcooper.shapeShifterCurseAddon.event.SheepFormGuard;
import net.jackcooper.shapeShifterCurseAddon.ability.AnubisWolfSpSoulEnergy;
import net.jackcooper.shapeShifterCurseAddon.ability.GoldenSandstormRegen;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.advancement.criterion.Criteria;
import net.minecraft.item.ItemStack;
import net.minecraft.item.MusicDiscItem;
import net.minecraft.resource.ResourceType;
import net.minecraft.util.Rarity;
import net.fabricmc.fabric.api.resource.ResourceManagerHelper;
import net.jackcooper.shapeShifterCurseAddon.criteria.OnTransformAddonForm;
import net.jackcooper.shapeShifterCurseAddon.entity.ThrownWaterSpearEntity;
import net.jackcooper.shapeShifterCurseAddon.entity.FoxFireballEntity;
import net.jackcooper.shapeShifterCurseAddon.entity.ParasiticSeedProjectile;
import net.jackcooper.shapeShifterCurseAddon.entity.TidalOrbEntity;
import net.jackcooper.shapeShifterCurseAddon.entity.LaserBeamEntity;
import net.jackcooper.shapeShifterCurseAddon.evolution.EvolutionRegistry;
import net.jackcooper.shapeShifterCurseAddon.loot.StoryBookLoot;
import net.jackcooper.shapeShifterCurseAddon.story.MoonScarStoryManager;
import net.jackcooper.shapeShifterCurseAddon.story.TideSpiritStoryManager;
import net.jackcooper.shapeShifterCurseAddon.ability.InfectionSporeManager;
import net.jackcooper.shapeShifterCurseAddon.ability.MancianimaMarkManager;
import net.jackcooper.shapeShifterCurseAddon.ability.NineLivesManager;
import net.jackcooper.shapeShifterCurseAddon.ability.NovaSkillManager;
import net.jackcooper.shapeShifterCurseAddon.ability.ParasiticAbsorptionManager;
import net.jackcooper.shapeShifterCurseAddon.ability.ParasiticCombatTracker;
import net.jackcooper.shapeShifterCurseAddon.ability.ParasiticSeedEnergyRegen;
import net.jackcooper.shapeShifterCurseAddon.ability.ParasiticSeedFieldManager;
import net.jackcooper.shapeShifterCurseAddon.ability.SeedEnergyEatingHandler;
import net.jackcooper.shapeShifterCurseAddon.ability.WindSpiritLandingSurgeManager;
import net.jackcooper.shapeShifterCurseAddon.event.AddonFormAdvancementHandler;
import net.jackcooper.shapeShifterCurseAddon.event.SscAddonServerEvents;
import net.jackcooper.shapeShifterCurseAddon.event.SscAddonInteractionEvents;
import net.jackcooper.shapeShifterCurseAddon.event.SscAddonPlayerEvents;
import net.jackcooper.shapeShifterCurseAddon.event.WitchFamiliarSpawnHandler;
import net.jackcooper.shapeShifterCurseAddon.event.CursedMoonSpMessageHandler;
import net.jackcooper.shapeShifterCurseAddon.event.FluorescentDodgeHandler;
import net.jackcooper.shapeShifterCurseAddon.event.StorySleepTimeGuardHandler;
import net.jackcooper.shapeShifterCurseAddon.event.VillagerTradeGuardHandler;
import net.jackcooper.shapeShifterCurseAddon.event.AxolotlShifterSpawnHandler;
import net.jackcooper.shapeShifterCurseAddon.entity.AxolotlShifterEntity;

public class SscAddon implements ModInitializer {

	// 存储玩家客户端语言设置，用于发送正确语言的消息
	public static final ConcurrentHashMap<UUID, String> PLAYER_LANGUAGES = new ConcurrentHashMap<>();

	public static final StatusEffect FOX_FIRE_BURN = new FoxFireBurnEffect();
	public static final StatusEffect BLUE_FIRE_RING = new BlueFireRingEffect();
	public static final StatusEffect PLAYING_DEAD = new PlayingDeadEffect();
	public static final StatusEffect TRUE_INVISIBILITY = new TrueInvisibilityEffect();
	public static final StatusEffect PRE_INVISIBILITY = new PreInvisibilityEffect();
	public static final StatusEffect STUN = new StunEffect();
	public static final StatusEffect FROZEN = new net.jackcooper.shapeShifterCurseAddon.effect.FrozenEffect();
	public static final StatusEffect FROZEN_RECOVERY = new net.jackcooper.shapeShifterCurseAddon.effect.FrozenRecoveryEffect();
	// 诅咒标记（诅咒系法术：标记期间受伤 +20%，mixin 内结算；月辉系可净化）
	public static final StatusEffect CURSE_MARK = new net.jackcooper.shapeShifterCurseAddon.effect.CurseMarkEffect();
	// 变羊（召唤系法术「羊了个羊」：实体被变成羊，暂时失去攻击/破坏/放置能力，jackcooper）
	public static final StatusEffect SHEEP_FORM = new net.jackcooper.shapeShifterCurseAddon.effect.SheepFormEffect();
	// 霜碎（寒霜系法术·冰霜新星附加：护甲 -50%，与缓速同步；jackcooper）
	public static final StatusEffect FROST_SHATTER = new net.jackcooper.shapeShifterCurseAddon.effect.FrostShatterEffect();
	public static final StatusEffect ROOTED = new RootedEffect();
	public static final StatusEffect GUARANTEED_CRIT = new GuaranteedCritEffect();
	public static final StatusEffect FROST_FREEZE = new FrostFreezeEffect();
	public static final StatusEffect FROST_FALL = new FrostFallEffect();
	public static final StatusEffect PURIFIED = new PurifiedEffect();
	public static final StatusEffect BAT_REGEN = new BatRegenEffect();
	public static final StatusEffect BAT_POISON = new BatPoisonEffect();
	public static final StatusEffect BAT_ABSORPTION = new BatAbsorptionEffect();
	public static final StatusEffect FROST_ARMOR = new net.jackcooper.shapeShifterCurseAddon.effect.FrostArmorEffect();
	// 幽雾化形 - 雾化状态标记效果
	public static final StatusEffect MIST_FORM = new MistFormEffect();
	// 幽雾化形 - 凝聚爆破蓄力标记效果（客户端据此减速 50%）
	public static final StatusEffect MIST_CHARGING = new MistChargingEffect();
	public static final StatusEffect SAND_BLIND = new SandBlindEffect();
	// 失聪：客机 SoundManagerDeafenMixin 据此静音受影响玩家自身的所有声音
	public static final StatusEffect DEAFEN = new DeafenEffect();
	// 潮汐波动吸附减速（荧光幼灵）- 15% 移速降低
	public static final StatusEffect TIDAL_SLOW = new TidalSlowEffect();
	/** 侵蚀烙印标记效果 - 1层(黄色) */
	public static final StatusEffect EROSION_BRAND_MARKER_1 = new ErosionBrandMarkerEffect(0xFFD700);
	/** 侵蚀烙印标记效果 - 2层(橙色) */
	public static final StatusEffect EROSION_BRAND_MARKER_2 = new ErosionBrandMarkerEffect(0xFF8C00);
	/** 侵蚀烙印标记效果 - 3层(红色) */
	public static final StatusEffect EROSION_BRAND_MARKER_3 = new ErosionBrandMarkerEffect(0xDC143C);
	public static final Item POTION_BAG = new PotionBagItem(new Item.Settings().maxCount(1));
	// 月尘魔法书（自建 Trinkets 饰品槽 moonlit/spellbook；潜行右键开配置界面）
	public static final Item MOON_DUST_SPELLBOOK = new MoonDustSpellbookItem(new Item.Settings().maxCount(1));
	// 魔法卷轴（通用物品，NBT 绑定具体魔法与稀有度）
	public static final Item MAGIC_SCROLL = new MagicScrollItem(new Item.Settings().maxCount(16));
	// 月光箭渲染专用物品（3D 光灵箭模型，仅投射物渲染用；不进创造栏不可获取）
	public static final Item MOONLIGHT_ARROW_RENDER = new Item(new Item.Settings());
	// 增强法阵（NBT 绑定系别+等级；右键记录魔法进玩家数据，jackcooper）
	public static final Item FORMATION = new net.jackcooper.shapeShifterCurseAddon.item.FormationItem(new Item.Settings().maxCount(16));
	public static final Item FORMATION_MANUSCRIPT = new Item(new Item.Settings().maxCount(1));
	public static final Item SPELL_FORMATION = new net.jackcooper.shapeShifterCurseAddon.item.SpellFormationItem(new Item.Settings().maxCount(1));
	public static final Item ANALYZED_SPELL_DIAGRAM = new net.jackcooper.shapeShifterCurseAddon.item.AnalyzedSpellDiagramItem(new Item.Settings().maxCount(1));
	// 空白法阵纸（研究台抄写耗材）
	public static final Item BLANK_FORMATION_PAPER = new net.jackcooper.shapeShifterCurseAddon.item.BlankFormationPaperItem(new Item.Settings().maxCount(16));
	// 法阵油墨三型：普通基底 / 冰系 / 火系（抄写对应系法阵耗材）
	public static final Item FORMATION_INK_NORMAL = new net.jackcooper.shapeShifterCurseAddon.item.FormationInkItem(
			new Item.Settings().maxCount(16), net.jackcooper.shapeShifterCurseAddon.item.FormationInkItem.Type.NORMAL);
	public static final Item FORMATION_INK_ICE = new net.jackcooper.shapeShifterCurseAddon.item.FormationInkItem(
			new Item.Settings().maxCount(16), net.jackcooper.shapeShifterCurseAddon.item.FormationInkItem.Type.ICE);
	public static final Item FORMATION_INK_FIRE = new net.jackcooper.shapeShifterCurseAddon.item.FormationInkItem(
			new Item.Settings().maxCount(16), net.jackcooper.shapeShifterCurseAddon.item.FormationInkItem.Type.FIRE);
	// 2026-09 新五系油墨：月辉/诅咒/召唤/虚无/空间（抄写对应系法阵耗材）
	public static final Item FORMATION_INK_LUNAR = new net.jackcooper.shapeShifterCurseAddon.item.FormationInkItem(
			new Item.Settings().maxCount(16), net.jackcooper.shapeShifterCurseAddon.item.FormationInkItem.Type.LUNAR);
	public static final Item FORMATION_INK_CURSE = new net.jackcooper.shapeShifterCurseAddon.item.FormationInkItem(
			new Item.Settings().maxCount(16), net.jackcooper.shapeShifterCurseAddon.item.FormationInkItem.Type.CURSE);
	public static final Item FORMATION_INK_SUMMON = new net.jackcooper.shapeShifterCurseAddon.item.FormationInkItem(
			new Item.Settings().maxCount(16), net.jackcooper.shapeShifterCurseAddon.item.FormationInkItem.Type.SUMMON);
	public static final Item FORMATION_INK_VOID = new net.jackcooper.shapeShifterCurseAddon.item.FormationInkItem(
			new Item.Settings().maxCount(16), net.jackcooper.shapeShifterCurseAddon.item.FormationInkItem.Type.VOID);
	public static final Item FORMATION_INK_SPACE = new net.jackcooper.shapeShifterCurseAddon.item.FormationInkItem(
			new Item.Settings().maxCount(16), net.jackcooper.shapeShifterCurseAddon.item.FormationInkItem.Type.SPACE);
	public static final EntityType<FrostBallEntity> FROST_BALL_ENTITY =
			registerEntity("frost_ball", SpawnGroup.MISC, FrostBallEntity::new, 0.25f, 0.25f, 64, 10);
	// 月尘魔法·冰锥投射物（独立于雪狐 SP 冰球，供魔法书「冰锥」魔法使用，jackcooper）
	public static final EntityType<net.jackcooper.shapeShifterCurseAddon.entity.SpellFrostSpikeEntity> SPELL_FROST_SPIKE_ENTITY =
			registerEntity("spell_frost_spike", SpawnGroup.MISC, net.jackcooper.shapeShifterCurseAddon.entity.SpellFrostSpikeEntity::new, 0.25f, 0.25f, 64, 10);
	// 月尘魔法·火球投射物（火系单体直线，命中点燃，jackcooper）
	public static final EntityType<net.jackcooper.shapeShifterCurseAddon.entity.SpellFireBoltEntity> SPELL_FIRE_BOLT_ENTITY =
			registerEntity("spell_fire_bolt", SpawnGroup.MISC, net.jackcooper.shapeShifterCurseAddon.entity.SpellFireBoltEntity::new, 0.25f, 0.25f, 64, 10);
	// 月尘魔法·陨火实体（落点预警圈 + 天降火球 AOE，jackcooper）
	public static final EntityType<net.jackcooper.shapeShifterCurseAddon.entity.SpellMeteorEntity> SPELL_METEOR_ENTITY =
			registerEntity("spell_meteor", SpawnGroup.MISC, net.jackcooper.shapeShifterCurseAddon.entity.SpellMeteorEntity::new, 0.5f, 0.5f, 64, 10);
	// 月尘魔法·月光箭投射物（月辉系单体直线，对亡灵 +50%，jackcooper）
	public static final EntityType<net.jackcooper.shapeShifterCurseAddon.entity.SpellMoonlightArrowEntity> SPELL_MOONLIGHT_ARROW_ENTITY =
			registerEntity("spell_moonlight_arrow", SpawnGroup.MISC, net.jackcooper.shapeShifterCurseAddon.entity.SpellMoonlightArrowEntity::new, 0.25f, 0.25f, 64, 10);
	// 月尘魔法·诅咒标记投射物（诅咒系单体，命中挂受伤加深，jackcooper）
	public static final EntityType<net.jackcooper.shapeShifterCurseAddon.entity.SpellCurseMarkEntity> SPELL_CURSE_MARK_ENTITY =
			registerEntity("spell_curse_mark", SpawnGroup.MISC, net.jackcooper.shapeShifterCurseAddon.entity.SpellCurseMarkEntity::new, 0.25f, 0.25f, 64, 10);
	// 月尘魔法·咩弹投射物（召唤系「羊了个羊」：鸡蛋式抛物线，命中活体将其变羊，jackcooper）
	public static final EntityType<net.jackcooper.shapeShifterCurseAddon.entity.BeepSheepEntity> BEEP_SHEEP_ENTITY =
			registerEntity("beep_sheep", SpawnGroup.MISC, net.jackcooper.shapeShifterCurseAddon.entity.BeepSheepEntity::new, 0.25f, 0.25f, 64, 10);
	// 月灵（召唤系法术的协战飞行生物，有限寿命，jackcooper）。同步频率 1t：LivingEntity 客户端不自算位移，投射物模板的 10t 会一顿一顿
	public static final EntityType<net.jackcooper.shapeShifterCurseAddon.entity.LunarSpiritEntity> LUNAR_SPIRIT_ENTITY =
			registerEntity("lunar_spirit", SpawnGroup.MISC, net.jackcooper.shapeShifterCurseAddon.entity.LunarSpiritEntity::new, 0.4f, 0.6f, 64, 1);
	// 月灵光弹（远程曲线光弹：偏 ±45° 射出 + 逐 tick 转向，不穿墙，jackcooper）
	public static final EntityType<net.jackcooper.shapeShifterCurseAddon.entity.LunarSpiritBoltEntity> LUNAR_SPIRIT_BOLT_ENTITY =
			registerEntity("lunar_spirit_bolt", SpawnGroup.MISC, net.jackcooper.shapeShifterCurseAddon.entity.LunarSpiritBoltEntity::new, 0.2f, 0.2f, 64, 10);
	// 进化美西螈「投掷水矛」直线水矛投射物（无重力匀速）
	public static final EntityType<ThrownWaterSpearEntity> THROWN_WATER_SPEAR_ENTITY =
			registerEntity("thrown_water_spear", SpawnGroup.MISC, ThrownWaterSpearEntity::new, 0.4f, 0.4f, 64, 10);	// 寒棘狐「冰刺」冰锥投射物（环绕态 HOVER + 飞行态 FLY 双态；最远飞 128 格，trackRange 同步 128 防提前消失）
	public static final EntityType<net.jackcooper.shapeShifterCurseAddon.entity.FrostThornEntity> FROST_THORN_ENTITY =
			registerEntity("frost_thorn", SpawnGroup.MISC, net.jackcooper.shapeShifterCurseAddon.entity.FrostThornEntity::new, 0.3f, 0.3f, 128, 1);
	// 寒棘狐「凝棘」蓄力法阵实体（纯视觉，跟随施法者眼部，trackRange 64）
	public static final EntityType<net.jackcooper.shapeShifterCurseAddon.entity.FrostArrayEntity> FROST_ARRAY_ENTITY =
			registerEntity("frost_array", SpawnGroup.MISC, net.jackcooper.shapeShifterCurseAddon.entity.FrostArrayEntity::new, 0.3f, 0.3f, 64, 1);
	// 寒棘狐蓄力「汇聚冰晶」粒子：匀速直线飞向中心、抵达即消失（自定义粒子保证精确几何）
	public static final net.minecraft.particle.DefaultParticleType INWARD_ICE_PARTICLE =
			Registry.register(Registries.PARTICLE_TYPE, new Identifier("ssc_addon", "inward_ice"),
					net.fabricmc.fabric.api.particle.v1.FabricParticleTypes.simple(true));
	// red 狐火火球投射物
	public static final EntityType<FoxFireballEntity> FOX_FIREBALL_ENTITY =
			registerEntity("fox_fireball", SpawnGroup.MISC, FoxFireballEntity::new, 0.25f, 0.25f, 64, 2);
	// 寄生果蝠「感染孢子炸弹」投掷物
	public static final EntityType<InfectionSporeBombEntity> INFECTION_SPORE_BOMB_ENTITY =
			registerEntity("infection_spore_bomb", SpawnGroup.MISC, InfectionSporeBombEntity::new, 0.25f, 0.25f, 64, 10);
	// 寄生果蝠主技能「灵果寄生」投掷物
	public static final EntityType<ParasiticSeedProjectile> PARASITIC_SEED_ENTITY =
			registerEntity("parasitic_seed", SpawnGroup.MISC, ParasiticSeedProjectile::new, 0.25f, 0.25f, 64, 10);
	public static final ScreenHandlerType<PotionBagScreenHandler> POTION_BAG_SCREEN_HANDLER = new ScreenHandlerType<>(PotionBagScreenHandler::new, FeatureSet.empty());
	// 月尘魔法书配置界面（ExtendedScreenHandler：把卷轴槽数与等级/法力快照传给客户端）
	public static final ScreenHandlerType<net.jackcooper.shapeShifterCurseAddon.screen.SpellbookScreenHandler> SPELLBOOK_SCREEN_HANDLER =
			new net.fabricmc.fabric.api.screenhandler.v1.ExtendedScreenHandlerType<>((syncId, inv, buf) -> new net.jackcooper.shapeShifterCurseAddon.screen.SpellbookScreenHandler(syncId, inv, buf));
	public static final EntityType<FrostStormEntity> FROST_STORM_ENTITY =
			registerEntity("frost_storm", SpawnGroup.MISC, FrostStormEntity::new, 1.0f, 2.0f, 64, 10);
	// 荧光幼灵 - 潮汐波动粒子球实体
	public static final EntityType<TidalOrbEntity> TIDAL_ORB_ENTITY =
			registerEntity("tidal_orb", SpawnGroup.MISC, TidalOrbEntity::new, 0.5f, 0.5f, 64, 1);
	// 荧光幼灵 - 法阵激光实体
	public static final EntityType<LaserBeamEntity> LASER_BEAM_ENTITY =
			registerEntity("laser_beam", SpawnGroup.MISC, LaserBeamEntity::new, 0.5f, 0.5f, 96, 1);
	public static final Item SP_UPGRADE_THING = new SpUpgradeItem(new Item.Settings().maxCount(1));
	public static final Item INSTINCT_ANCHOR = new InstinctAnchorItem(new Item.Settings().maxCount(16).rarity(Rarity.UNCOMMON), true);
	public static final Item INSTINCT_RELEASE = new InstinctAnchorItem(new Item.Settings().maxCount(16).rarity(Rarity.UNCOMMON), false);
	public static final Item PORTABLE_MOISTURIZER = new PortableMoisturizerItem(new Item.Settings().maxCount(1));
	public static final EntityType<WaterSpearEntity> WATER_SPEAR_ENTITY =
			registerEntity("water_spear", SpawnGroup.MISC, WaterSpearEntity::new, 0.5f, 0.5f, 4, 20);
	// 食梦魔「惊吓」幽灵野猫（野猫形态 geo 模型；NoAI/隐身，仅目标客户端显形，jackcooper）
	public static final EntityType<net.jackcooper.shapeShifterCurseAddon.entity.GhostCatEntity> GHOST_CAT_ENTITY =
			registerEntity("ghost_cat", SpawnGroup.MISC, net.jackcooper.shapeShifterCurseAddon.entity.GhostCatEntity::new, 0.6f, 0.8f, 6, 2);
	public static final Item SNOWBALL_LAUNCHER = new SnowballLauncherItem(new Item.Settings().maxCount(1));
	public static final Item PORTABLE_FRIDGE = new PortableFridgeItem(new Item.Settings().maxCount(1));
	public static final Item BLUE_FIRE_AMULET = new BlueFireAmuletItem(new Item.Settings().maxCount(1).fireproof());
	public static final Item INVISIBILITY_CLOAK = new InvisibilityCloakItem(new Item.Settings().maxCount(1).fireproof());
	public static final Item LIFESAVING_CAT_TAIL = new LifesavingCatTailItem(new Item.Settings().maxCount(1).fireproof());
	public static final Item PHANTOM_BELL = new PhantomBellItem(new Item.Settings().maxCount(1).fireproof());
	public static final Item FROST_AMULET = new FrostAmuletItem(new Item.Settings().maxCount(1).fireproof());
	// 吸血蝙蝠 / 果蝠 专属饰品（半好半坏）
	public static final Item BLOOD_GARNET = new BloodGarnetItem(new Item.Settings().maxCount(1).fireproof());
	public static final Item BLOODLUST_RING = new BloodlustRingItem(new Item.Settings().maxCount(1).fireproof());
	public static final Item HUMUS_RING = new HumusRingItem(new Item.Settings().maxCount(1).fireproof());
	public static final Item TWIN_POD = new TwinPodItem(new Item.Settings().maxCount(1).fireproof());
	public static final RecipeSerializer<RefillMoisturizerRecipe> REFILL_MOISTURIZER_SERIALIZER = new SpecialRecipeSerializer<>(RefillMoisturizerRecipe::new);
	public static final RecipeSerializer<UpgradeMoisturizerRecipe> UPGRADE_MOISTURIZER_SERIALIZER = new SpecialRecipeSerializer<>(UpgradeMoisturizerRecipe::new);
	public static final RecipeSerializer<UpgradeMoisturizerRecipe> MOISTURIZER_TO_2 = new SpecialRecipeSerializer<>((id, category) -> new UpgradeMoisturizerRecipe(id, category, 1));
	public static final RecipeSerializer<UpgradeMoisturizerRecipe> MOISTURIZER_TO_3 = new SpecialRecipeSerializer<>((id, category) -> new UpgradeMoisturizerRecipe(id, category, 2));
	public static final RecipeSerializer<ReloadSnowballLauncherRecipe> RELOAD_SNOWBALL_LAUNCHER_SERIALIZER = new SpecialRecipeSerializer<>(ReloadSnowballLauncherRecipe::new);
	public static final RecipeSerializer<BlizzardTankRechargeRecipe> BLIZZARD_TANK_RECHARGE_SERIALIZER = new SpecialRecipeSerializer<>(BlizzardTankRechargeRecipe::new);
	public static final RecipeSerializer<SpUpgradeRecipe> SP_UPGRADE_SERIALIZER = new SpecialRecipeSerializer<>(SpUpgradeRecipe::new);
	// 60 durability like wooden sword, auto-consumed over 60 seconds
	public static final Item WATER_SPEAR = new WaterSpearItem(new Item.Settings().maxCount(1).maxDamage(60));
	// 冰刺冰锥的渲染载体物品（不进创造栏，仅供 FrostThornEntityRenderer 渲染 3D 模型）
	public static final Item FROST_THORN = new Item(new Item.Settings().maxCount(1));
	public static final int WATER_SPEAR_CRAFT_CD_TICKS = 70; // 3.5 秒（与 Apoli 合成能力 cooldown 对齐；水矛消失后起算）
	// 每玩家上次水矛数（服务端权威：检测水矛从「有」变「无」以重启合成 CD）
	public static final Map<UUID, Integer> WS_LAST_SPEAR_COUNT = new ConcurrentHashMap<>();
	// Evolution Stone
	public static final Item EVOLUTION_STONE = new EvolutionStoneItem(new Item.Settings().maxCount(1).fireproof());
	// 灵能宝珠：进化形态专用转职道具（右键长按开界面选形态转职，扣 3 点、倒退 3 个里程碑）
	public static final Item PSIONIC_ORB = new net.jackcooper.shapeShifterCurseAddon.item.PsionicOrbItem(new Item.Settings().maxCount(16).fireproof());
	public static final Item CORAL_BALL = new Item(new Item.Settings().maxCount(64));
	public static final Item ACTIVE_CORAL_NECKLACE = new ActiveCoralNecklaceItem(new Item.Settings().maxCount(1));
	// 荧光幼灵专属：海晶荧光坠（装备后强化潮汐球与法阵激光）
	public static final Item SEA_CRYSTAL_PENDANT = new net.jackcooper.shapeShifterCurseAddon.item.SeaCrystalPendantItem(new Item.Settings().maxCount(1));
	// 风灵专属项链：加快疾风连爪耐力回复；朔望专属项链：强化九命复活
	public static final Item WIND_SPIRIT_STAMINA_NECKLACE = new WindSpiritStaminaNecklaceItem(new Item.Settings().maxCount(1));
	public static final Item NOVA_REVIVE_NECKLACE = new NovaReviveNecklaceItem(new Item.Settings().maxCount(1));
	// 食梦魔专属：梦魇戒指（恐惧时长+35%，取消首次伤害翻倍）
	public static final Item NIGHTMARE_RING = new net.jackcooper.shapeShifterCurseAddon.item.NightmareRingItem(new Item.Settings().maxCount(1).fireproof());
	// 寒棘项圈（寒棘狐专属：命中回锥 + 伤害减半 + 凝聚变慢）
	public static final Item FROST_SPINE_COLLAR = new net.jackcooper.shapeShifterCurseAddon.item.FrostSpineCollarItem(new Item.Settings().maxCount(1).fireproof());
	// 毒液腺体（跳蛛专属头部饰品：中毒 +1 级但时长 70%）
	public static final Item VENOM_GLAND = new net.jackcooper.shapeShifterCurseAddon.item.VenomGlandItem(new Item.Settings().maxCount(1).fireproof());
	public static final Item ANUBIS_CRYSTAL = new AnubisCrystalItem(new Item.Settings().maxCount(1).fireproof());
	public static final Item ANKH_STONE = new AnkhStoneItem(new Item.Settings().maxCount(1).fireproof());
	// 契灵专属：绑定脚环（feet/aglet 槽，与守御脚环互斥）
	public static final Item BINDING_ANKLET = new BindingAnkletItem(new Item.Settings().maxCount(1).fireproof());
	// SP Golden Sandstorm items
	public static final Item EROSION_SAND_PRISM = new ErosionSandPrismItem(new Item.Settings().maxCount(1).fireproof());
	public static final Item WITHERED_SAND_RING = new WitheredSandRingItem(new Item.Settings().maxCount(1).fireproof());
	// SP Allay items
	public static final Item ALLAY_HEAL_WAND = new AllayHealWandItem(new Item.Settings().maxCount(1));
	public static final Item ALLAY_JUKEBOX = new AllayJukeboxItem(new Item.Settings().maxCount(1));
	public static final Item FRIEND_MARKER = new AllayFriendMarkerItem(new Item.Settings().maxCount(64));
	public static final Item CLEAR_FRIEND_MARKER = new AllayClearMarkerItem(new Item.Settings().maxCount(64));
	// Entities
	public static final EntityType<AllayFriendMarkerEntity> FRIEND_MARKER_ENTITY_TYPE =
			registerEntity("friend_marker", SpawnGroup.MISC, AllayFriendMarkerEntity::new, 0.25f, 0.25f, 4, 10);
	public static final EntityType<AllayClearMarkerEntity> CLEAR_MARKER_ENTITY_TYPE =
			registerEntity("clear_friend_marker", SpawnGroup.MISC, AllayClearMarkerEntity::new, 0.25f, 0.25f, 4, 10);
	// 女巫使魔实体
	public static final EntityType<WitchFamiliarEntity> WITCH_FAMILIAR_ENTITY =
			registerEntity("witch_familiar", SpawnGroup.MONSTER, WitchFamiliarEntity::new, 0.5f, 0.7f, 64, 3);
	// 女巫使魔怪物蛋（主色橙黄 #F0A81E，次色青蓝 #31C8CC）
	public static final Item WITCH_FAMILIAR_SPAWN_EGG = new SpawnEggItem(WITCH_FAMILIAR_ENTITY, 0xF0A81E, 0x31C8CC, new Item.Settings());
	// 美西螈幻形者实体（中立水陆两栖，复刻原版美西螈技能，jackcooper）
	public static final EntityType<AxolotlShifterEntity> AXOLOTL_SHIFTER_ENTITY =
			registerEntity("axolotl_shifter", SpawnGroup.AXOLOTLS, AxolotlShifterEntity::new, 0.6f, 1.8f, 64, 3);
	// 美西螈幻形者怪物蛋（仿原版美西螈蛋：主色原版粉 #FBC1E3，次色淡蓝 #A6DCF0）
	public static final Item AXOLOTL_SHIFTER_SPAWN_EGG = new SpawnEggItem(AXOLOTL_SHIFTER_ENTITY, 0xFBC1E3, 0xA6DCF0, new Item.Settings());
	public static final Item ORCAFIS_SPAWN_EGG = new SpawnEggItem(RegAddonEntities.ORCAFIS, 0x383C4A, 0xA8C4C3, new Item.Settings());
	// 无限压缩能量药水（饮用/喷溅/滞留三型；使用后空瓶自充能，效果同压缩能量药水 feed_potion）
	public static final Item INFINITE_ENERGY_POTION = new InfiniteEnergyPotionItem(
			new Item.Settings().maxCount(1), InfiniteEnergyPotionItem.Type.DRINK);
	public static final Item INFINITE_ENERGY_POTION_SPLASH = new InfiniteEnergyPotionItem(
			new Item.Settings().maxCount(1), InfiniteEnergyPotionItem.Type.SPLASH);
	public static final Item INFINITE_ENERGY_POTION_LINGERING = new InfiniteEnergyPotionItem(
			new Item.Settings().maxCount(1), InfiniteEnergyPotionItem.Type.LINGERING);
	// 通用能量药水（能量装瓶器产出：饮用回 25 能量/魔力，判定同压缩能量药水；喷溅/滞留由酿造台转换）
	// 堆叠：默认不可叠(maxCount 1)；持有 modify_potion_stack 类 power 的形态可叠 N（由 WitherPotionStackMixin 抬升）
	public static final Item UNIVERSAL_ENERGY_POTION = new net.jackcooper.shapeShifterCurseAddon.item.UniversalEnergyPotionItem(
			new Item.Settings().maxCount(1), net.jackcooper.shapeShifterCurseAddon.item.UniversalEnergyPotionItem.Type.DRINK);
	public static final Item UNIVERSAL_ENERGY_POTION_SPLASH = new net.jackcooper.shapeShifterCurseAddon.item.UniversalEnergyPotionItem(
			new Item.Settings().maxCount(1), net.jackcooper.shapeShifterCurseAddon.item.UniversalEnergyPotionItem.Type.SPLASH);
	public static final Item UNIVERSAL_ENERGY_POTION_LINGERING = new net.jackcooper.shapeShifterCurseAddon.item.UniversalEnergyPotionItem(
			new Item.Settings().maxCount(1), net.jackcooper.shapeShifterCurseAddon.item.UniversalEnergyPotionItem.Type.LINGERING);
	/** 通用能量 Potion（喷溅/滞留投掷载体，见 RegAddonEffects）——供 PotionUtil.setPotion 引用。 */
	public static final net.minecraft.potion.Potion UNIVERSAL_ENERGY_POTION_TYPE =
			net.jackcooper.shapeShifterCurseAddon.effect.RegAddonEffects.UNIVERSAL_ENERGY_POTION;
	// 凋零药水（饮用/喷溅/滞留三型，任何人可用，凋零II 20秒；瓶身附魔光效）
	// 堆叠：默认不可叠(maxCount 1)；使魔系叠8 / SP阿努比斯叠3（由 WitherPotionStackMixin 按形态抬高）
	public static final Item WITHER_POTION = new WitherPotionItem(
			new Item.Settings().maxCount(1), WitherPotionItem.Type.DRINK);
	public static final Item WITHER_POTION_SPLASH = new WitherPotionItem(
			new Item.Settings().maxCount(1), WitherPotionItem.Type.SPLASH);
	public static final Item WITHER_POTION_LINGERING = new WitherPotionItem(
			new Item.Settings().maxCount(1), WitherPotionItem.Type.LINGERING);
	public static final RecipeSerializer<InfiniteEnergyPotionRecipe> INFINITE_ENERGY_POTION_SERIALIZER = new SpecialRecipeSerializer<>(InfiniteEnergyPotionRecipe::new);
	// 毒液腺体合成（8蜘蛛眼夹剧毒药水，特殊配方按药水 NBT 匹配三级剧毒）
	public static final RecipeSerializer<net.jackcooper.shapeShifterCurseAddon.recipe.VenomGlandRecipe> VENOM_GLAND_SERIALIZER = new SpecialRecipeSerializer<>(net.jackcooper.shapeShifterCurseAddon.recipe.VenomGlandRecipe::new);
	// 幻形之梦 音乐唱片（Shape Shifter's Dream）：流式音效 + vanilla 唱片物品，145 秒
	public static final Identifier SHAPE_SHIFTERS_DREAM_ID = new Identifier("ssc_addon", "shape_shifters_dream");
	public static final SoundEvent SHAPE_SHIFTERS_DREAM_EVENT = SoundEvent.of(SHAPE_SHIFTERS_DREAM_ID);
	public static final Item MUSIC_DISC_SHAPE_SHIFTERS_DREAM = new MusicDiscItem(
			15, SHAPE_SHIFTERS_DREAM_EVENT, new Item.Settings().maxCount(1).rarity(Rarity.RARE), 145);
	public static final ItemGroup SSC_ADDON_GROUP = Registry.register(Registries.ITEM_GROUP,
			new Identifier("ssc_addon", "group"),
			FabricItemGroup.builder()
					.displayName(Text.translatable("itemGroup.ssc_addon.group"))
					.icon(() -> new ItemStack(SP_UPGRADE_THING))
					.entries((displayContext, entries) -> {
						entries.add(SP_UPGRADE_THING);
						entries.add(INSTINCT_ANCHOR);
						entries.add(INSTINCT_RELEASE);
						entries.add(MOON_DUST_SPELLBOOK);
					// 魔法卷轴/增强法阵已迁往专属页 SSC_SPELL_GROUP（法术页，图标空白法阵纸）
					entries.add(FORMATION_INK_NORMAL);
					entries.add(FORMATION_INK_ICE);
					entries.add(FORMATION_INK_FIRE);
					entries.add(FORMATION_INK_LUNAR);
					entries.add(FORMATION_INK_CURSE);
					entries.add(FORMATION_INK_SUMMON);
					entries.add(FORMATION_INK_VOID);
					entries.add(FORMATION_INK_SPACE);
					entries.add(BLANK_FORMATION_PAPER);						entries.add(EVOLUTION_STONE);
						entries.add(PSIONIC_ORB);
						entries.add(LIFESAVING_CAT_TAIL);
						entries.add(PHANTOM_BELL);
						entries.add(FROST_AMULET);
						entries.add(BLUE_FIRE_AMULET);
						entries.add(INVISIBILITY_CLOAK);
						entries.add(PORTABLE_MOISTURIZER);
						entries.add(PORTABLE_FRIDGE);
						entries.add(SNOWBALL_LAUNCHER);
						entries.add(WATER_SPEAR);
						entries.add(CORAL_BALL);
						entries.add(ACTIVE_CORAL_NECKLACE);
						entries.add(SEA_CRYSTAL_PENDANT);
						entries.add(WIND_SPIRIT_STAMINA_NECKLACE);
						entries.add(NOVA_REVIVE_NECKLACE);
						entries.add(ANUBIS_CRYSTAL);
						entries.add(ANKH_STONE);
						entries.add(BINDING_ANKLET);
						entries.add(EROSION_SAND_PRISM);
					entries.add(WITHERED_SAND_RING);					entries.add(NIGHTMARE_RING);					entries.add(FROST_SPINE_COLLAR);					entries.add(VENOM_GLAND);					entries.add(BLOOD_GARNET);
						entries.add(BLOODLUST_RING);
						entries.add(HUMUS_RING);
						entries.add(TWIN_POD);
						entries.add(ALLAY_HEAL_WAND);
						entries.add(ALLAY_JUKEBOX);
						entries.add(MUSIC_DISC_SHAPE_SHIFTERS_DREAM);
						entries.add(FRIEND_MARKER);
						entries.add(CLEAR_FRIEND_MARKER);
						entries.add(WITCH_FAMILIAR_SPAWN_EGG);
					entries.add(AXOLOTL_SHIFTER_SPAWN_EGG);
						entries.add(ORCAFIS_SPAWN_EGG);
						entries.add(INFINITE_ENERGY_POTION);
						entries.add(INFINITE_ENERGY_POTION_SPLASH);
					entries.add(INFINITE_ENERGY_POTION_LINGERING);					entries.add(UNIVERSAL_ENERGY_POTION);
					entries.add(UNIVERSAL_ENERGY_POTION_SPLASH);
					entries.add(UNIVERSAL_ENERGY_POTION_LINGERING);						// 凋零药水（饮用/喷溅/滞留）
						entries.add(WITHER_POTION);
						entries.add(WITHER_POTION_SPLASH);
						entries.add(WITHER_POTION_LINGERING);
						// 蛛网膜（多面薄层蛛网方块）
						entries.add(net.jackcooper.shapeShifterCurseAddon.block.RegAddonBlocks.WEB_MEMBRANE);
					})
					.build());
	// 法术专属创造页（jackcooper）：所有魔法卷轴（各法术 1-5 级全套）+ 增强法阵（火/冰×5 级全套），
	// 图标用空白法阵纸；材料（墨/纸/书）留在主物品栏，主物品栏不再重复卷轴/法阵。
	public static final ItemGroup SSC_SPELL_GROUP = Registry.register(Registries.ITEM_GROUP,
			new Identifier("ssc_addon", "spells"),
			FabricItemGroup.builder()
					.displayName(Text.translatable("itemGroup.ssc_addon.spells"))
					.icon(() -> new ItemStack(BLANK_FORMATION_PAPER))
					.entries((displayContext, entries) -> {
						// 每个已注册魔法生成全套等级卷轴（1-5 级对应白/绿/蓝/紫/橙品质）
						entries.add(net.jackcooper.shapeShifterCurseAddon.item.PotionTestTubes.EMPTY);
						var moonTube = net.jackcooper.shapeShifterCurseAddon.item.PotionTestTubes.divide(new ItemStack(net.jackcooper.shapeShifterCurseAddon.item.MoonDustReliefItem.BOTTLE));
						moonTube.setCount(1);
						entries.add(moonTube);
						entries.add(net.jackcooper.shapeShifterCurseAddon.item.MoonDustReliefItem.BOTTLE);
						entries.add(net.jackcooper.shapeShifterCurseAddon.item.MoonDustReliefItem.SPLASH);
						for (net.jackcooper.shapeShifterCurseAddon.spell.Spell spell :
								net.jackcooper.shapeShifterCurseAddon.spell.SpellRegistry.all()) {
							for (int lv = 1; lv <= spell.getMaxLevel(); lv++) {
								entries.add(net.jackcooper.shapeShifterCurseAddon.spell.ScrollData.create(spell.getId().getPath(), lv));
							}
						}
						// 增强法阵全套（各系×5 级；通用系含三变体 regen/mana/exp）
						for (net.jackcooper.shapeShifterCurseAddon.spell.FormationElement element : net.jackcooper.shapeShifterCurseAddon.spell.FormationElement.values()) {
							for (String variant : element == net.jackcooper.shapeShifterCurseAddon.spell.FormationElement.UNIVERSAL
									? new String[]{net.jackcooper.shapeShifterCurseAddon.spell.FormationData.VARIANT_REGEN,
											net.jackcooper.shapeShifterCurseAddon.spell.FormationData.VARIANT_MANA,
										net.jackcooper.shapeShifterCurseAddon.spell.FormationData.VARIANT_EXP,
										net.jackcooper.shapeShifterCurseAddon.spell.FormationData.VARIANT_RECOVERY}
									: new String[]{null}) {
								for (int lv = 1; lv <= net.jackcooper.shapeShifterCurseAddon.spell.FormationData.MAX_FORMATION_LEVEL; lv++) {
									entries.add(net.jackcooper.shapeShifterCurseAddon.spell.FormationData.create(element, lv, variant));
								}
								}
							}
					})
					.build());
	// SP Allay sound events
	public static final Identifier ALLAY_HEAL_MUSIC_ID = new Identifier("ssc_addon", "allay_heal_music");
	public static final Identifier ALLAY_SPEED_MUSIC_ID = new Identifier("ssc_addon", "allay_speed_music");
	public static final SoundEvent ALLAY_HEAL_MUSIC_EVENT = SoundEvent.of(ALLAY_HEAL_MUSIC_ID);
	public static final SoundEvent ALLAY_SPEED_MUSIC_EVENT = SoundEvent.of(ALLAY_SPEED_MUSIC_ID);
	// 爆裂魔法主题音（21 秒，T-8s 起播、3 秒渐入、8 秒处爆炸音；唯一音源）
	public static final Identifier EXPLOSION_THEME_ID = new Identifier("ssc_addon", "explosion_theme");
	public static final SoundEvent EXPLOSION_THEME_EVENT = SoundEvent.of(EXPLOSION_THEME_ID);
	public static final SoundEvent FALSE_WITCHCRAFT_REFRESH_EVENT = SoundEvent.of(new Identifier("ssc_addon", "false_witchcraft_refresh"));

	// 附属形态切换成就触发器（统一一个 Criterion，不同 advancement JSON 用 form_id 条件区分）
	public static final OnTransformAddonForm ON_TRANSFORM_ADDON_FORM =
			Criteria.register(new OnTransformAddonForm());

	@Override
	public void onInitialize() {
		net.jackcooper.shapeShifterCurseAddon.ability.BoughStance.register();
		net.jackcooper.shapeShifterCurseAddon.ability.snowfox.SnowFoxMotion.register();
		net.jackcooper.shapeShifterCurseAddon.compat.DualAccessoryEquipment.init();
		net.jackcooper.shapeShifterCurseAddon.network.NetworkCompatibility.init();
		registerConfig();
		registerStatusEffects();
		registerItems();
		net.jackcooper.shapeShifterCurseAddon.util.InstinctAnchors.init();
		// 月尘魔法系统：注册所有内置魔法
		net.jackcooper.shapeShifterCurseAddon.spell.SpellRegistry.init();
		// 通用增强法阵：形态能量 → 书法术值转化 tick（jackcooper）
		net.jackcooper.shapeShifterCurseAddon.spell.UniversalFormationManager.init();
		// 形态施法流派：分担支付 / 命中返还 / 持续回复（jackcooper，2026-09-17）
		net.jackcooper.shapeShifterCurseAddon.spell.FormCastingStyle.init();
		// 附属方块注册（蛛网膜等，jackcooper）
		net.jackcooper.shapeShifterCurseAddon.block.RegAddonBlocks.init();
			// 附属实体注册（月织蛛蓄力蛛丝弹，jackcooper）
		net.jackcooper.shapeShifterCurseAddon.entity.RegAddonEntities.init();
		// 附属状态效果注册（蜘网缠身，jackcooper）
		net.jackcooper.shapeShifterCurseAddon.effect.RegAddonEffects.init();		// 附属附魔注册（法术抗性，jackcooper）
		net.jackcooper.shapeShifterCurseAddon.enchantment.RegAddonEnchantments.init();		registerRecipeSerializers();
		registerSoundEvents();
		registerEntityAttributes();
		registerApoliSystems();
		SscAddonForms.register();
		net.jackcooper.shapeShifterCurseAddon.compat.OriginPowerCompatibility.register();
		registerCommands();
		SscAddonServerEvents.registerTickHandlers();
		WitchFamiliarSpawnHandler.register();
		AxolotlShifterSpawnHandler.register();
		SscAddonPlayerEvents.register();
		// 统一资源条框架（SSCA-ResourceKit）：regen/衰减/分段效果统一 tick 调度（jackcooper）
		net.jackcooper.shapeShifterCurseAddon.resource.ResourceBarsTicker.register();
		// 登录血量恢复：修复 max_health 形态（SP 美西螈等）重进存档血量被裸 20 上限钳掉
		net.jackcooper.shapeShifterCurseAddon.event.LoginHealthRestoreHandler.register();
		// 登录资源条恢复：修复形态能量重进游戏被 init power 重置回初始值
		net.jackcooper.shapeShifterCurseAddon.event.LoginResourceRestoreHandler.register();
		SscAddonServerEvents.registerStunOrphanCleanup();
		// 风灵被动：落地风涌（事件监听）；风压领域由 mixin（WindSpiritProjectilePressureMixin）驱动
		WindSpiritLandingSurgeManager.register();
		SscAddonServerEvents.registerServerLifecycleHandlers();
		SscAddonInteractionEvents.register();
		AnubisWolfSpSoulEnergy.registerEvents();
		GoldenSandstormRegen.init();
		MancianimaMarkManager.register();
		// SP便魔/红堕落「击杀赋能」被动（状态机+ 递减计时）
		net.jackcooper.shapeShifterCurseAddon.ability.KillEmpowerManager.register();
		MoonScarStoryManager.register();
		TideSpiritStoryManager.register();
		// 原版官方事件监听（由 mixin 迁移而来）：诅咒之月 SP 形态提示 + 附属形态变身成就
		CursedMoonSpMessageHandler.register();
		AddonFormAdvancementHandler.register();
		net.jackcooper.shapeShifterCurseAddon.power.BloodThirstResourcePower.registerReloadPreservation();
		// balance 数据包数值同步（阶段 3）：服务端权威容器 + 网络接收器（重载/登录广播在 ServerEvents 挂）
		net.jackcooper.shapeShifterCurseAddon.balance.BalanceIntegration.initServer(
				net.jackcooper.shapeShifterCurseAddon.balance.SscBalanceSchema.create());
		net.jackcooper.shapeShifterCurseAddon.balance.BalanceIntegration.registerServerReceivers();
		VillagerTradeGuardHandler.register();
		FluorescentDodgeHandler.register();
		// SSCA 纯否决型伤害分支（跳蛛跳杀腾空免疫 / 朔望复活无敌与闪避；由 SscAddonLivingEntityMixin 迁出）
		net.jackcooper.shapeShifterCurseAddon.event.SscaDamageVetoHandler.register();
		net.jackcooper.shapeShifterCurseAddon.spell.CalamityPact.register();
        net.jackcooper.shapeShifterCurseAddon.spell.spells.LockedTargetSpell.registerAimCheck();
		StorySleepTimeGuardHandler.register();
		// SSCA 进化路线数据驱动加载器（datapack reload，扫描 data/<ns>/ssca_evolution/routes/*.json）
		ResourceManagerHelper.get(ResourceType.SERVER_DATA)
				.registerReloadListener(EvolutionRegistry.INSTANCE);
		// SSCA 法术数值配置加载器（datapack reload，扫描 data/ssc_addon/spells/*.json，
		// 仿铁魔法「行为类 + JSON 数值」分离；缺文件回退 Java fallback 数值）
		ResourceManagerHelper.get(ResourceType.SERVER_DATA)
				.registerReloadListener(net.jackcooper.shapeShifterCurseAddon.spell.SpellRegistry.INSTANCE);
        net.jackcooper.shapeShifterCurseAddon.cooldown.SkillCooldownSync.init();
	}



	private void registerConfig() {
		AutoConfig.register(SSCAddonClientConfig.class, GsonConfigSerializer::new);
		AutoConfig.register(SSCAddonServerConfig.class, GsonConfigSerializer::new);
	}

	private void registerStatusEffects() {
		registerEffect("fox_fire_burn", FOX_FIRE_BURN);
		registerEffect("playing_dead", PLAYING_DEAD);
		registerEffect("blue_fire_ring", BLUE_FIRE_RING);
		registerEffect("true_invisibility", TRUE_INVISIBILITY);
		registerEffect("pre_invisibility", PRE_INVISIBILITY);
		registerEffect("stun", STUN);
		registerEffect("frozen", FROZEN);
		registerEffect("frozen_recovery", FROZEN_RECOVERY);
		registerEffect("rooted", ROOTED);
		registerEffect("guaranteed_crit", GUARANTEED_CRIT);
		registerEffect("frost_freeze", FROST_FREEZE);
		registerEffect("frost_fall", FROST_FALL);
		registerEffect("purified", PURIFIED);
		registerEffect("bat_regen", BAT_REGEN);
		registerEffect("bat_poison", BAT_POISON);
		registerEffect("bat_absorption", BAT_ABSORPTION);
		registerEffect("frost_armor", FROST_ARMOR);
		registerEffect("mist_form", MIST_FORM);
		registerEffect("mist_charging", MIST_CHARGING);
		registerEffect("sand_blind", SAND_BLIND);
		registerEffect("deafen", DEAFEN);
		registerEffect("erosion_brand_marker_1", EROSION_BRAND_MARKER_1);
		registerEffect("erosion_brand_marker_2", EROSION_BRAND_MARKER_2);
		registerEffect("erosion_brand_marker_3", EROSION_BRAND_MARKER_3);
		registerEffect("tidal_slow", TIDAL_SLOW);
		registerEffect("curse_mark", CURSE_MARK);
		registerEffect("frost_shatter", FROST_SHATTER);
		registerEffect("sheep_form", SHEEP_FORM);
	}

	private void registerItems() {
		registerItem("sp_upgrade_thing", SP_UPGRADE_THING);
		registerItem("instinct_anchor", INSTINCT_ANCHOR);
		registerItem("instinct_release", INSTINCT_RELEASE);
		registerItem("portable_moisturizer", PORTABLE_MOISTURIZER);
		registerItem("snowball_launcher", SNOWBALL_LAUNCHER);
		registerItem("portable_fridge", PORTABLE_FRIDGE);
		registerItem("blue_fire_amulet", BLUE_FIRE_AMULET);
		registerItem("frost_amulet", FROST_AMULET);
		registerItem("blood_garnet", BLOOD_GARNET);
		registerItem("bloodlust_ring", BLOODLUST_RING);
		registerItem("humus_ring", HUMUS_RING);
		registerItem("twin_pod", TWIN_POD);
		registerItem("invisibility_cloak", INVISIBILITY_CLOAK);
		registerItem("lifesaving_cat_tail", LIFESAVING_CAT_TAIL);
		registerItem("phantom_bell", PHANTOM_BELL);
		registerItem("water_spear", WATER_SPEAR);
		registerItem("frost_thorn", FROST_THORN);
		registerItem("potion_bag", POTION_BAG);
		Registry.register(Registries.SCREEN_HANDLER, new Identifier("ssc_addon", "potion_bag"), POTION_BAG_SCREEN_HANDLER);
		registerItem("moon_dust_spellbook", MOON_DUST_SPELLBOOK);
		registerItem("magic_scroll", MAGIC_SCROLL);
		registerItem("moonlight_arrow_render", MOONLIGHT_ARROW_RENDER);
		registerItem("formation", FORMATION);
		registerItem("formation_manuscript", FORMATION_MANUSCRIPT);
		registerItem("spell_formation", SPELL_FORMATION);
		registerItem("analyzed_spell_diagram", ANALYZED_SPELL_DIAGRAM);
		registerItem("blank_formation_paper", BLANK_FORMATION_PAPER);
		registerItem("formation_ink_normal", FORMATION_INK_NORMAL);
		registerItem("formation_ink_ice", FORMATION_INK_ICE);
		registerItem("formation_ink_fire", FORMATION_INK_FIRE);
		registerItem("formation_ink_lunar", FORMATION_INK_LUNAR);
		registerItem("formation_ink_curse", FORMATION_INK_CURSE);
		registerItem("formation_ink_summon", FORMATION_INK_SUMMON);
		registerItem("formation_ink_void", FORMATION_INK_VOID);
		registerItem("formation_ink_space", FORMATION_INK_SPACE);
		Registry.register(Registries.SCREEN_HANDLER, new Identifier("ssc_addon", "spellbook"), SPELLBOOK_SCREEN_HANDLER);
		registerItem("evolution_stone", EVOLUTION_STONE);
		registerItem("psionic_orb", PSIONIC_ORB);
		registerItem("coral_ball", CORAL_BALL);
		registerItem("active_coral_necklace", ACTIVE_CORAL_NECKLACE);
		registerItem("sea_crystal_pendant", SEA_CRYSTAL_PENDANT);
		registerItem("wind_spirit_stamina_necklace", WIND_SPIRIT_STAMINA_NECKLACE);
		registerItem("nova_revive_necklace", NOVA_REVIVE_NECKLACE);
		registerItem("anubis_crystal", ANUBIS_CRYSTAL);
		registerItem("ankh_stone", ANKH_STONE);
		registerItem("binding_anklet", BINDING_ANKLET);
		BindingAnkletItem.registerLootTable();
		registerItem("erosion_sand_prism", EROSION_SAND_PRISM);
		registerItem("withered_sand_ring", WITHERED_SAND_RING);
		registerItem("nightmare_ring", NIGHTMARE_RING);
		registerItem("frost_spine_collar", FROST_SPINE_COLLAR);
		registerItem("venom_gland", VENOM_GLAND);
		registerItem("allay_heal_wand", ALLAY_HEAL_WAND);
		registerItem("allay_jukebox", ALLAY_JUKEBOX);
		registerItem("friend_marker", FRIEND_MARKER);
		registerItem("clear_friend_marker", CLEAR_FRIEND_MARKER);
		registerItem("witch_familiar_spawn_egg", WITCH_FAMILIAR_SPAWN_EGG);
		registerItem("axolotl_shifter_spawn_egg", AXOLOTL_SHIFTER_SPAWN_EGG);
		registerItem("orcafis_spawn_egg", ORCAFIS_SPAWN_EGG);
		ItemGroupEvents.modifyEntriesEvent(ItemGroups.SPAWN_EGGS).register(entries -> entries.add(ORCAFIS_SPAWN_EGG));
		registerItem("infinite_energy_potion", INFINITE_ENERGY_POTION);
		registerItem("infinite_energy_potion_splash", INFINITE_ENERGY_POTION_SPLASH);
		registerItem("infinite_energy_potion_lingering", INFINITE_ENERGY_POTION_LINGERING);
		registerItem("universal_energy_potion", UNIVERSAL_ENERGY_POTION);
		registerItem("universal_energy_potion_splash", UNIVERSAL_ENERGY_POTION_SPLASH);
		registerItem("universal_energy_potion_lingering", UNIVERSAL_ENERGY_POTION_LINGERING);
		registerItem("wither_potion", WITHER_POTION);
		registerItem("wither_potion_splash", WITHER_POTION_SPLASH);
		registerItem("wither_potion_lingering", WITHER_POTION_LINGERING);
		registerItem("music_disc_shape_shifters_dream", MUSIC_DISC_SHAPE_SHIFTERS_DREAM);
		// 酿造（饮用+火药→喷溅；喷溅+龙息→滞留）完全由 BrewingRegistryInfiniteMixin 接管：
		// 直接拦截 hasRecipe/craft 驱动产出，槽位放行由 BrewingStandInfinitePotionMixin 处理。
		// 旧的 ITEM_RECIPES 注册需构造 PotionBrewing$Mix，在 Forge/Sinytra Connector 下构造签名不同会崩溃，已移除。
	}

	private void registerRecipeSerializers() {
		Registry.register(Registries.RECIPE_SERIALIZER, new Identifier("ssc_addon", "refill_moisturizer"), REFILL_MOISTURIZER_SERIALIZER);
		Registry.register(Registries.RECIPE_SERIALIZER, new Identifier("ssc_addon", "upgrade_moisturizer"), UPGRADE_MOISTURIZER_SERIALIZER);
		Registry.register(Registries.RECIPE_SERIALIZER, new Identifier("ssc_addon", "upgrade_moisturizer_to_2"), MOISTURIZER_TO_2);
		Registry.register(Registries.RECIPE_SERIALIZER, new Identifier("ssc_addon", "upgrade_moisturizer_to_3"), MOISTURIZER_TO_3);
		Registry.register(Registries.RECIPE_SERIALIZER, new Identifier("ssc_addon", "reload_snowball_launcher"), RELOAD_SNOWBALL_LAUNCHER_SERIALIZER);
		Registry.register(Registries.RECIPE_SERIALIZER, new Identifier("ssc_addon", "blizzard_tank_recharge"), BLIZZARD_TANK_RECHARGE_SERIALIZER);
		Registry.register(Registries.RECIPE_SERIALIZER, new Identifier("ssc_addon", "sp_upgrade_crafting"), SP_UPGRADE_SERIALIZER);
		Registry.register(Registries.RECIPE_SERIALIZER, new Identifier("ssc_addon", "infinite_energy_potion_crafting"), INFINITE_ENERGY_POTION_SERIALIZER);
		Registry.register(Registries.RECIPE_SERIALIZER, new Identifier("ssc_addon", "venom_gland_crafting"), VENOM_GLAND_SERIALIZER);
	}

	// 拆分的私有方法

	private void registerSoundEvents() {
		Registry.register(Registries.SOUND_EVENT, ALLAY_HEAL_MUSIC_ID, ALLAY_HEAL_MUSIC_EVENT);
		Registry.register(Registries.SOUND_EVENT, ALLAY_SPEED_MUSIC_ID, ALLAY_SPEED_MUSIC_EVENT);
		Registry.register(Registries.SOUND_EVENT, SHAPE_SHIFTERS_DREAM_ID, SHAPE_SHIFTERS_DREAM_EVENT);
		Registry.register(Registries.SOUND_EVENT, EXPLOSION_THEME_ID, EXPLOSION_THEME_EVENT);
		Registry.register(Registries.SOUND_EVENT, FALSE_WITCHCRAFT_REFRESH_EVENT.getId(), FALSE_WITCHCRAFT_REFRESH_EVENT);
	}

	private void registerEntityAttributes() {
		FabricDefaultAttributeRegistry.register(WITCH_FAMILIAR_ENTITY, WitchFamiliarEntity.createWitchFamiliarAttributes());
		FabricDefaultAttributeRegistry.register(AXOLOTL_SHIFTER_ENTITY, AxolotlShifterEntity.createAxolotlShifterAttributes());
		FabricDefaultAttributeRegistry.register(GHOST_CAT_ENTITY, net.jackcooper.shapeShifterCurseAddon.entity.GhostCatEntity.createGhostCatAttributes());
		FabricDefaultAttributeRegistry.register(LUNAR_SPIRIT_ENTITY, net.jackcooper.shapeShifterCurseAddon.entity.LunarSpiritEntity.createLunarSpiritAttributes());
	}

	// 注册辅助方法（消除重复的 Registry.register 样板）
	private static <T extends Entity> EntityType<T> registerEntity(String id, SpawnGroup group,
			EntityType.EntityFactory<T> factory, float width, float height, int trackRange, int updateRate) {
		return Registry.register(Registries.ENTITY_TYPE, new Identifier("ssc_addon", id),
				FabricEntityTypeBuilder.<T>create(group, factory)
						.dimensions(EntityDimensions.fixed(width, height))
						.trackRangeBlocks(trackRange).trackedUpdateRate(updateRate)
						.build());
	}

	private static void registerItem(String id, Item item) {
		Registry.register(Registries.ITEM, new Identifier("ssc_addon", id), item);
	}

	private static void registerEffect(String id, StatusEffect effect) {
		Registry.register(Registries.STATUS_EFFECT, new Identifier("ssc_addon", id), effect);
	}

	private void registerApoliSystems() {
		SscAddonActions.register();
		SscAddonConditions.register();
		SscAddonPowers.register();
		SscAddonNetworking.registerServerReceivers();
		net.jackcooper.shapeShifterCurseAddon.tutorial.FormTutorialManager.register();
		net.jackcooper.shapeShifterCurseAddon.spell.research.FormationResearchNetworking.register();
		StoryBookLoot.init();
		AllaySPTotem.init();
		AllaySPPortableBeacon.init(); // SP 悦灵右键信标切换激活（UseItemCallback 注册，此前漏注册导致功能失效）
		SheepFormGuard.init(); // 变羊期间行为封锁（禁放置/禁破坏/禁攻击实体，羊了个羊配套服务端兜底）
		// 变羊换血兜底扫描（羊了个羊：效果被非正常路径清除时恢复原血量上限/移速，5t 节流）
		net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents.END_SERVER_TICK
				.register(net.jackcooper.shapeShifterCurseAddon.effect.SheepFormRestoreHandler::tickSweep);
		// 变羊形态恢复、重登矫正与在线羊形态跟踪。
		net.jackcooper.shapeShifterCurseAddon.ability.BeepSheepFormManager.init();
		InfectionSporeManager.init();
		ParasiticSeedFieldManager.init();
        net.jackcooper.shapeShifterCurseAddon.ability.fruit.ParasiticFruitAbility.init();
        net.jackcooper.shapeShifterCurseAddon.ability.fruit.ParasiticFruitLayers.init();
		ParasiticCombatTracker.init();
		ParasiticAbsorptionManager.init();
		ParasiticSeedEnergyRegen.init();
		NineLivesManager.init();
		NovaSkillManager.init();
		net.jackcooper.shapeShifterCurseAddon.network.SustainedVisuals.init();
		net.jackcooper.shapeShifterCurseAddon.network.CountdownSync.init();
		net.jackcooper.shapeShifterCurseAddon.ability.CorruptMistManager.init(); // 腐蚀之雾持续区域结算（诅咒系法术；归途传送结算 SpaceRecallManager 已无 tick，不需 init）
		net.jackcooper.shapeShifterCurseAddon.spell.pocket.PocketSpaceManager.init();
		net.jackcooper.shapeShifterCurseAddon.spell.SpellChannelManager.init();
		net.jackcooper.shapeShifterCurseAddon.anomaly.FrozenControl.init();
		net.jackcooper.shapeShifterCurseAddon.anomaly.AnomalyEffects.init();
		net.jackcooper.shapeShifterCurseAddon.spell.SharedSpellCooldowns.init();
		net.jackcooper.shapeShifterCurseAddon.network.SpellbookStatusSync.init();
		net.jackcooper.shapeShifterCurseAddon.spell.DomainManager.init();
		net.jackcooper.shapeShifterCurseAddon.spell.ExplosionManager.init(); // 爆裂魔法：锁点后 35 秒蓄力演出，完成时服务端爆炸
		net.jackcooper.shapeShifterCurseAddon.spell.DeathFinaleManager.init();
		net.jackcooper.shapeShifterCurseAddon.ability.LunarSpiritTargetLink.init(); // 月灵目标联动（主人打谁月灵打谁，召唤系）
		net.jackcooper.shapeShifterCurseAddon.ability.CompanionResonanceManager.init(); // 伙伴共鸣伤害增益到期清理（召唤系）
		SeedEnergyEatingHandler.register();
		LifesavingCatTailItem.registerLootTable();
		AnkhStoneItem.registerLootTable();
		AnubisCrystalItem.registerLootTable();
		ErosionSandPrismItem.registerLootTable();
		WitheredSandRingItem.registerLootTable();
		net.jackcooper.shapeShifterCurseAddon.item.NightmareRingItem.registerLootTable();
		net.jackcooper.shapeShifterCurseAddon.item.FrostSpineCollarItem.registerLootTable();
		net.jackcooper.shapeShifterCurseAddon.item.VenomGlandItem.registerLootTable();
		BloodGarnetItem.registerLootTable();
		BloodlustRingItem.registerLootTable();
		HumusRingItem.registerLootTable();
		net.jackcooper.shapeShifterCurseAddon.item.SeaCrystalPendantItem.registerLootTable();
		net.jackcooper.shapeShifterCurseAddon.loot.EvolutionItemsLoot.register();
		net.jackcooper.shapeShifterCurseAddon.loot.MagicScrollLoot.register();
		net.jackcooper.shapeShifterCurseAddon.loot.FormationLoot.register();
	}

	private void registerCommands() {
		CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> SscAddonCommands.register(dispatcher));
	}
}
