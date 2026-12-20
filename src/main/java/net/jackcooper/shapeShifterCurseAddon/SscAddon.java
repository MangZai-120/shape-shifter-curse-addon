package net.jackcooper.shapeShifterCurseAddon;

import net.jackcooper.shapeShifterCurseAddon.ability.OrcafisBabySkills;
import net.jackcooper.shapeShifterCurseAddon.ability.silk.MoonSilkManager;
import net.jackcooper.shapeShifterCurseAddon.ability.fruit.FruitGarden;
import net.jackcooper.shapeShifterCurseAddon.entity.FruitTurret;
import net.jackcooper.shapeShifterCurseAddon.entity.FruitShot;
import net.jackcooper.shapeShifterCurseAddon.util.AbilityUseGuard;
import net.jackcooper.shapeShifterCurseAddon.entity.BloodOrbEntity;
import net.jackcooper.shapeShifterCurseAddon.ability.BatSkills;
import net.jackcooper.shapeShifterCurseAddon.ability.FangVolley;
import net.jackcooper.shapeShifterCurseAddon.ability.StompLeap;
import net.jackcooper.shapeShifterCurseAddon.entity.ThrownFangEntity;
import net.jackcooper.shapeShifterCurseAddon.ability.SandSkills;
import net.jackcooper.shapeShifterCurseAddon.ability.SoulFall;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import me.shedaniel.autoconfig.AutoConfig;
import me.shedaniel.autoconfig.serializer.GsonConfigSerializer;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricEntityTypeBuilder;
import net.fabricmc.fabric.api.particle.v1.FabricParticleTypes;
import net.fabricmc.fabric.api.resource.ResourceManagerHelper;
import net.fabricmc.fabric.api.screenhandler.v1.ExtendedScreenHandlerType;
import net.jackcooper.shapeShifterCurseAddon.ability.PrismSkills;
import net.jackcooper.shapeShifterCurseAddon.ability.TideSkills;
import net.jackcooper.shapeShifterCurseAddon.ability.WindFields;
import net.jackcooper.shapeShifterCurseAddon.ability.AllaySPPortableBeacon;
import net.jackcooper.shapeShifterCurseAddon.ability.AllaySPTotem;
import net.jackcooper.shapeShifterCurseAddon.ability.AnubisWolfSpSoulEnergy;
import net.jackcooper.shapeShifterCurseAddon.ability.BeepSheepFormManager;
import net.jackcooper.shapeShifterCurseAddon.ability.BoughStance;
import net.jackcooper.shapeShifterCurseAddon.ability.CompanionResonanceManager;
import net.jackcooper.shapeShifterCurseAddon.ability.CorruptMistManager;
import net.jackcooper.shapeShifterCurseAddon.ability.GoldenSandstormRegen;
import net.jackcooper.shapeShifterCurseAddon.ability.InfectionSporeManager;
import net.jackcooper.shapeShifterCurseAddon.ability.KillEmpowerManager;
import net.jackcooper.shapeShifterCurseAddon.ability.LunarSpiritTargetLink;
import net.jackcooper.shapeShifterCurseAddon.ability.MancianimaMarkManager;
import net.jackcooper.shapeShifterCurseAddon.ability.MancianimaSunset;
import net.jackcooper.shapeShifterCurseAddon.ability.NineLivesManager;
import net.jackcooper.shapeShifterCurseAddon.ability.NovaSkillManager;
import net.jackcooper.shapeShifterCurseAddon.ability.ParasiticAbsorptionManager;
import net.jackcooper.shapeShifterCurseAddon.ability.ParasiticCombatTracker;
import net.jackcooper.shapeShifterCurseAddon.ability.ParasiticSeedEnergyRegen;
import net.jackcooper.shapeShifterCurseAddon.ability.ParasiticSeedFieldManager;
import net.jackcooper.shapeShifterCurseAddon.ability.SeedEnergyEatingHandler;
import net.jackcooper.shapeShifterCurseAddon.ability.WindSpiritLandingSurgeManager;
import net.jackcooper.shapeShifterCurseAddon.ability.fruit.ParasiticFruitAbility;
import net.jackcooper.shapeShifterCurseAddon.ability.fruit.ParasiticFruitLayers;
import net.jackcooper.shapeShifterCurseAddon.ability.snowfox.SnowFoxMotion;
import net.jackcooper.shapeShifterCurseAddon.ability.snowfox.SnowMemorySkills;
import net.jackcooper.shapeShifterCurseAddon.action.SscAddonActions;
import net.jackcooper.shapeShifterCurseAddon.anomaly.AnomalyEffects;
import net.jackcooper.shapeShifterCurseAddon.anomaly.FrozenControl;
import net.jackcooper.shapeShifterCurseAddon.balance.BalanceIntegration;
import net.jackcooper.shapeShifterCurseAddon.balance.SscBalanceSchema;
import net.jackcooper.shapeShifterCurseAddon.block.RegAddonBlocks;
import net.jackcooper.shapeShifterCurseAddon.command.SscAddonCommands;
import net.jackcooper.shapeShifterCurseAddon.compat.DualAccessoryEquipment;
import net.jackcooper.shapeShifterCurseAddon.compat.OriginPowerCompatibility;
import net.jackcooper.shapeShifterCurseAddon.condition.SscAddonConditions;
import net.jackcooper.shapeShifterCurseAddon.config.SSCAddonClientConfig;
import net.jackcooper.shapeShifterCurseAddon.config.SSCAddonServerConfig;
import net.jackcooper.shapeShifterCurseAddon.cooldown.SkillCooldownSync;
import net.jackcooper.shapeShifterCurseAddon.criteria.OnTransformAddonForm;
import net.jackcooper.shapeShifterCurseAddon.effect.BatAbsorptionEffect;
import net.jackcooper.shapeShifterCurseAddon.effect.BatPoisonEffect;
import net.jackcooper.shapeShifterCurseAddon.effect.BatRegenEffect;
import net.jackcooper.shapeShifterCurseAddon.effect.BlueFireRingEffect;
import net.jackcooper.shapeShifterCurseAddon.effect.CurseMarkEffect;
import net.jackcooper.shapeShifterCurseAddon.effect.DeafenEffect;
import net.jackcooper.shapeShifterCurseAddon.effect.ErosionBrandMarkerEffect;
import net.jackcooper.shapeShifterCurseAddon.effect.FoxFireBurnEffect;
import net.jackcooper.shapeShifterCurseAddon.effect.FrostArmorEffect;
import net.jackcooper.shapeShifterCurseAddon.effect.FrostFallEffect;
import net.jackcooper.shapeShifterCurseAddon.effect.FrostFreezeEffect;
import net.jackcooper.shapeShifterCurseAddon.effect.FrostShatterEffect;
import net.jackcooper.shapeShifterCurseAddon.effect.FrozenEffect;
import net.jackcooper.shapeShifterCurseAddon.effect.FrozenRecoveryEffect;
import net.jackcooper.shapeShifterCurseAddon.effect.GuaranteedCritEffect;
import net.jackcooper.shapeShifterCurseAddon.effect.MistChargingEffect;
import net.jackcooper.shapeShifterCurseAddon.effect.MistFormEffect;
import net.jackcooper.shapeShifterCurseAddon.effect.PlayingDeadEffect;
import net.jackcooper.shapeShifterCurseAddon.effect.PreInvisibilityEffect;
import net.jackcooper.shapeShifterCurseAddon.effect.PurifiedEffect;
import net.jackcooper.shapeShifterCurseAddon.spell.banishment.Banishment;
import net.jackcooper.shapeShifterCurseAddon.effect.RegAddonEffects;
import net.jackcooper.shapeShifterCurseAddon.effect.RootedEffect;
import net.jackcooper.shapeShifterCurseAddon.effect.SandBlindEffect;
import net.jackcooper.shapeShifterCurseAddon.effect.SheepFormEffect;
import net.jackcooper.shapeShifterCurseAddon.effect.SheepFormRestoreHandler;
import net.jackcooper.shapeShifterCurseAddon.effect.StunEffect;
import net.jackcooper.shapeShifterCurseAddon.effect.TidalSlowEffect;
import net.jackcooper.shapeShifterCurseAddon.effect.TrueInvisibilityEffect;
import net.jackcooper.shapeShifterCurseAddon.enchantment.RegAddonEnchantments;
import net.jackcooper.shapeShifterCurseAddon.entity.AllayClearMarkerEntity;
import net.jackcooper.shapeShifterCurseAddon.entity.AllayFriendMarkerEntity;
import net.jackcooper.shapeShifterCurseAddon.entity.AxolotlShifterEntity;
import net.jackcooper.shapeShifterCurseAddon.entity.BeepSheepEntity;
import net.jackcooper.shapeShifterCurseAddon.entity.FoxFireballEntity;
import net.jackcooper.shapeShifterCurseAddon.entity.GuardianFoxfireEntity;
import net.jackcooper.shapeShifterCurseAddon.entity.SoulLanternEntity;
import net.jackcooper.shapeShifterCurseAddon.entity.BrainFruitEntity;
import net.jackcooper.shapeShifterCurseAddon.ability.bough.BrainFruitLife;
import net.jackcooper.shapeShifterCurseAddon.entity.FrostArrayEntity;
import net.jackcooper.shapeShifterCurseAddon.entity.FrostBallEntity;
import net.jackcooper.shapeShifterCurseAddon.entity.FrostStormEntity;
import net.jackcooper.shapeShifterCurseAddon.entity.FrostThornEntity;
import net.jackcooper.shapeShifterCurseAddon.entity.GhostCatEntity;
import net.jackcooper.shapeShifterCurseAddon.entity.InfectionSporeBombEntity;
import net.jackcooper.shapeShifterCurseAddon.entity.LaserBeamEntity;
import net.jackcooper.shapeShifterCurseAddon.entity.LunarSpiritBoltEntity;
import net.jackcooper.shapeShifterCurseAddon.entity.LunarSpiritEntity;
import net.jackcooper.shapeShifterCurseAddon.entity.ParasiticSeedProjectile;
import net.jackcooper.shapeShifterCurseAddon.entity.RegAddonEntities;
import net.jackcooper.shapeShifterCurseAddon.entity.SpellBolts;
import net.jackcooper.shapeShifterCurseAddon.entity.SpellCurseMarkEntity;
import net.jackcooper.shapeShifterCurseAddon.entity.SpellFireBoltEntity;
import net.jackcooper.shapeShifterCurseAddon.entity.SpellFrostSpikeEntity;
import net.jackcooper.shapeShifterCurseAddon.entity.SpellMeteorEntity;
import net.jackcooper.shapeShifterCurseAddon.entity.SpellMoonlightArrowEntity;
import net.jackcooper.shapeShifterCurseAddon.entity.ThrownWaterSpearEntity;
import net.jackcooper.shapeShifterCurseAddon.entity.TidalOrbEntity;
import net.jackcooper.shapeShifterCurseAddon.entity.WitchFamiliarEntity;
import net.jackcooper.shapeShifterCurseAddon.entity.TamedFamiliarEntity;
import net.jackcooper.shapeShifterCurseAddon.event.AddonFormAdvancementHandler;
import net.jackcooper.shapeShifterCurseAddon.event.AxolotlShifterSpawnHandler;
import net.jackcooper.shapeShifterCurseAddon.event.CursedMoonSpMessageHandler;
import net.jackcooper.shapeShifterCurseAddon.event.FluorescentDodgeHandler;
import net.jackcooper.shapeShifterCurseAddon.event.LoginHealthRestoreHandler;
import net.jackcooper.shapeShifterCurseAddon.event.LoginResourceRestoreHandler;
import net.jackcooper.shapeShifterCurseAddon.event.SheepFormGuard;
import net.jackcooper.shapeShifterCurseAddon.event.SscAddonInteractionEvents;
import net.jackcooper.shapeShifterCurseAddon.event.SscAddonPlayerEvents;
import net.jackcooper.shapeShifterCurseAddon.event.SscAddonServerEvents;
import net.jackcooper.shapeShifterCurseAddon.event.SscaDamageVetoHandler;
import net.jackcooper.shapeShifterCurseAddon.event.StorySleepTimeGuardHandler;
import net.jackcooper.shapeShifterCurseAddon.event.VillagerTradeGuardHandler;
import net.jackcooper.shapeShifterCurseAddon.event.WitchFamiliarSpawnHandler;
import net.jackcooper.shapeShifterCurseAddon.familiar.FamiliarNetworking;
import net.jackcooper.shapeShifterCurseAddon.familiar.FamiliarSouls;
import net.jackcooper.shapeShifterCurseAddon.entity.FamiliarSoulEntity;
import net.jackcooper.shapeShifterCurseAddon.evolution.EvolutionRegistry;
import net.jackcooper.shapeShifterCurseAddon.forms.SscAddonForms;
import net.jackcooper.shapeShifterCurseAddon.item.AddonItemGroups;
import net.jackcooper.shapeShifterCurseAddon.item.RegAddonItems;
import net.jackcooper.shapeShifterCurseAddon.item.AnkhStoneItem;
import net.jackcooper.shapeShifterCurseAddon.item.AnubisCrystalItem;
import net.jackcooper.shapeShifterCurseAddon.item.BloodGarnetItem;
import net.jackcooper.shapeShifterCurseAddon.item.BloodlustRingItem;
import net.jackcooper.shapeShifterCurseAddon.item.ErosionSandPrismItem;
import net.jackcooper.shapeShifterCurseAddon.item.FrostSpineCollarItem;
import net.jackcooper.shapeShifterCurseAddon.item.HumusRingItem;
import net.jackcooper.shapeShifterCurseAddon.item.LifesavingCatTailItem;
import net.jackcooper.shapeShifterCurseAddon.item.NightmareRingItem;
import net.jackcooper.shapeShifterCurseAddon.item.SeaCrystalPendantItem;
import net.jackcooper.shapeShifterCurseAddon.item.VenomGlandItem;
import net.jackcooper.shapeShifterCurseAddon.item.WaterSpearEntity;
import net.jackcooper.shapeShifterCurseAddon.item.WitheredSandRingItem;
import net.jackcooper.shapeShifterCurseAddon.loot.EvolutionItemsLoot;
import net.jackcooper.shapeShifterCurseAddon.skill.FormSkills;
import net.jackcooper.shapeShifterCurseAddon.loot.FormationLoot;
import net.jackcooper.shapeShifterCurseAddon.loot.MagicScrollLoot;
import net.jackcooper.shapeShifterCurseAddon.loot.StoryBookLoot;
import net.jackcooper.shapeShifterCurseAddon.network.CountdownSync;
import net.jackcooper.shapeShifterCurseAddon.network.NetworkCompatibility;
import net.jackcooper.shapeShifterCurseAddon.network.SpellbookStatusSync;
import net.jackcooper.shapeShifterCurseAddon.network.SscAddonNetworking;
import net.jackcooper.shapeShifterCurseAddon.network.SustainedVisuals;
import net.jackcooper.shapeShifterCurseAddon.power.BloodThirstResourcePower;
import net.jackcooper.shapeShifterCurseAddon.power.SscAddonPowers;
import net.jackcooper.shapeShifterCurseAddon.recipe.BlizzardTankRechargeRecipe;
import net.jackcooper.shapeShifterCurseAddon.recipe.InfiniteEnergyPotionRecipe;
import net.jackcooper.shapeShifterCurseAddon.recipe.RefillMoisturizerRecipe;
import net.jackcooper.shapeShifterCurseAddon.recipe.RegAddonRecipeSerializers;
import net.jackcooper.shapeShifterCurseAddon.recipe.ReloadSnowballLauncherRecipe;
import net.jackcooper.shapeShifterCurseAddon.recipe.SpUpgradeRecipe;
import net.jackcooper.shapeShifterCurseAddon.recipe.UpgradeMoisturizerRecipe;
import net.jackcooper.shapeShifterCurseAddon.recipe.VenomGlandRecipe;
import net.jackcooper.shapeShifterCurseAddon.sound.RegAddonSounds;
import net.jackcooper.shapeShifterCurseAddon.resource.ResourceBarsTicker;
import net.jackcooper.shapeShifterCurseAddon.screen.PotionBagScreenHandler;
import net.jackcooper.shapeShifterCurseAddon.screen.SpellbookScreenHandler;
import net.jackcooper.shapeShifterCurseAddon.spell.CalamityPact;
import net.jackcooper.shapeShifterCurseAddon.spell.DeathFinaleManager;
import net.jackcooper.shapeShifterCurseAddon.spell.Finality;
import net.jackcooper.shapeShifterCurseAddon.spell.DomainManager;
import net.jackcooper.shapeShifterCurseAddon.spell.ExplosionManager;
import net.jackcooper.shapeShifterCurseAddon.spell.FormCastingStyle;
import net.jackcooper.shapeShifterCurseAddon.spell.SharedSpellCooldowns;
import net.jackcooper.shapeShifterCurseAddon.spell.SpellChannelManager;
import net.jackcooper.shapeShifterCurseAddon.spell.SpellRegistry;
import net.jackcooper.shapeShifterCurseAddon.spell.spells.CurseCircleSpell;
import net.jackcooper.shapeShifterCurseAddon.spell.spells.FrostWallSpell;
import net.jackcooper.shapeShifterCurseAddon.spell.spells.SummonStoneGolemSpell;
import net.jackcooper.shapeShifterCurseAddon.spell.UniversalFormationManager;
import net.jackcooper.shapeShifterCurseAddon.spell.pocket.PocketSpaceManager;
import net.jackcooper.shapeShifterCurseAddon.spell.research.FormationResearchNetworking;
import net.jackcooper.shapeShifterCurseAddon.spell.spells.LockedTargetSpell;
import net.jackcooper.shapeShifterCurseAddon.story.MoonScarStoryManager;
import net.jackcooper.shapeShifterCurseAddon.story.TideSpiritStoryManager;
import net.jackcooper.shapeShifterCurseAddon.tutorial.FormTutorialManager;
import net.jackcooper.shapeShifterCurseAddon.util.InstinctAnchors;
import net.minecraft.advancement.criterion.Criteria;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityDimensions;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.SpawnGroup;
import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.item.Item;
import net.minecraft.item.ItemGroup;
import net.minecraft.item.SpawnEggItem;
import net.minecraft.particle.DefaultParticleType;
import net.minecraft.potion.Potion;
import net.minecraft.recipe.RecipeSerializer;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.resource.ResourceType;
import net.minecraft.resource.featuretoggle.FeatureSet;
import net.minecraft.screen.ScreenHandlerType;
import net.minecraft.sound.SoundEvent;
import net.minecraft.util.Identifier;

public class SscAddon implements ModInitializer {

	// 存储玩家客户端语言设置，用于发送正确语言的消息
	public static final ConcurrentHashMap<UUID, String> PLAYER_LANGUAGES = new ConcurrentHashMap<>();

	public static final StatusEffect FOX_FIRE_BURN = new FoxFireBurnEffect();
	public static final StatusEffect BLUE_FIRE_RING = new BlueFireRingEffect();
	public static final StatusEffect PLAYING_DEAD = new PlayingDeadEffect();
	public static final StatusEffect TRUE_INVISIBILITY = new TrueInvisibilityEffect();
	public static final StatusEffect PRE_INVISIBILITY = new PreInvisibilityEffect();
	public static final StatusEffect STUN = new StunEffect();
	public static final StatusEffect FROZEN = new FrozenEffect();
	public static final StatusEffect FROZEN_RECOVERY = new FrozenRecoveryEffect();
	// 诅咒标记（诅咒系法术：标记期间受伤 +20%，mixin 内结算；月辉系可净化）
	public static final StatusEffect CURSE_MARK = new CurseMarkEffect();
	// 变羊（召唤系法术「羊了个羊」：实体被变成羊，暂时失去攻击/破坏/放置能力，jackcooper）
	public static final StatusEffect SHEEP_FORM = new SheepFormEffect();
	// 霜碎（寒霜系法术·冰霜新星附加：护甲 -50%，与缓速同步；jackcooper）
	public static final StatusEffect FROST_SHATTER = new FrostShatterEffect();
	public static final StatusEffect ROOTED = new RootedEffect();
	public static final StatusEffect GUARANTEED_CRIT = new GuaranteedCritEffect();
	public static final StatusEffect FROST_FREEZE = new FrostFreezeEffect();
	public static final StatusEffect FROST_FALL = new FrostFallEffect();
	public static final StatusEffect PURIFIED = new PurifiedEffect();
	public static final StatusEffect BAT_REGEN = new BatRegenEffect();
	public static final StatusEffect BAT_POISON = new BatPoisonEffect();
	public static final StatusEffect BAT_ABSORPTION = new BatAbsorptionEffect();
	public static final StatusEffect FROST_ARMOR = new FrostArmorEffect();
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
	// 保留已有调用方使用的公开字段，物品定义和注册由 RegAddonItems 维护。
	public static final Item POTION_BAG = RegAddonItems.POTION_BAG;
	public static final Item MOON_DUST_SPELLBOOK = RegAddonItems.MOON_DUST_SPELLBOOK;
	public static final Item MAGIC_SCROLL = RegAddonItems.MAGIC_SCROLL;
	public static final Item MOONLIGHT_ARROW_RENDER = RegAddonItems.MOONLIGHT_ARROW_RENDER;
	public static final Item FORMATION = RegAddonItems.FORMATION;
	public static final Item FORMATION_MANUSCRIPT = RegAddonItems.FORMATION_MANUSCRIPT;
	public static final Item SPELL_FORMATION = RegAddonItems.SPELL_FORMATION;
	public static final Item ANALYZED_SPELL_DIAGRAM = RegAddonItems.ANALYZED_SPELL_DIAGRAM;
	public static final Item BLANK_FORMATION_PAPER = RegAddonItems.BLANK_FORMATION_PAPER;
	public static final Item FORMATION_INK_NORMAL = RegAddonItems.FORMATION_INK_NORMAL;
	public static final Item FORMATION_INK_ICE = RegAddonItems.FORMATION_INK_ICE;
	public static final Item FORMATION_INK_FIRE = RegAddonItems.FORMATION_INK_FIRE;
	public static final Item FORMATION_INK_LUNAR = RegAddonItems.FORMATION_INK_LUNAR;
	public static final Item FORMATION_INK_CURSE = RegAddonItems.FORMATION_INK_CURSE;
	public static final Item FORMATION_INK_SUMMON = RegAddonItems.FORMATION_INK_SUMMON;
	public static final Item FORMATION_INK_VOID = RegAddonItems.FORMATION_INK_VOID;
	public static final Item FORMATION_INK_SPACE = RegAddonItems.FORMATION_INK_SPACE;
	public static final Item SP_UPGRADE_THING = RegAddonItems.SP_UPGRADE_THING;
	public static final Item INSTINCT_ANCHOR = RegAddonItems.INSTINCT_ANCHOR;
	public static final Item INSTINCT_RELEASE = RegAddonItems.INSTINCT_RELEASE;
	public static final Item PORTABLE_MOISTURIZER = RegAddonItems.PORTABLE_MOISTURIZER;
	public static final Item SNOWBALL_LAUNCHER = RegAddonItems.SNOWBALL_LAUNCHER;
	public static final Item PORTABLE_FRIDGE = RegAddonItems.PORTABLE_FRIDGE;
	public static final Item BLUE_FIRE_AMULET = RegAddonItems.BLUE_FIRE_AMULET;
	public static final Item INVISIBILITY_CLOAK = RegAddonItems.INVISIBILITY_CLOAK;
	public static final Item LIFESAVING_CAT_TAIL = RegAddonItems.LIFESAVING_CAT_TAIL;
	public static final Item PHANTOM_BELL = RegAddonItems.PHANTOM_BELL;
	public static final Item FROST_AMULET = RegAddonItems.FROST_AMULET;
	public static final Item BLOOD_GARNET = RegAddonItems.BLOOD_GARNET;
	public static final Item BLOODLUST_RING = RegAddonItems.BLOODLUST_RING;
	public static final Item HUMUS_RING = RegAddonItems.HUMUS_RING;
	public static final Item TWIN_POD = RegAddonItems.TWIN_POD;
	public static final Item WATER_SPEAR = RegAddonItems.WATER_SPEAR;
	public static final Item FROST_THORN = RegAddonItems.FROST_THORN;
	public static final Item EVOLUTION_STONE = RegAddonItems.EVOLUTION_STONE;
	public static final Item PSIONIC_ORB = RegAddonItems.PSIONIC_ORB;
	public static final Item CORAL_BALL = RegAddonItems.CORAL_BALL;
	public static final Item ACTIVE_CORAL_NECKLACE = RegAddonItems.ACTIVE_CORAL_NECKLACE;
	public static final Item SEA_CRYSTAL_PENDANT = RegAddonItems.SEA_CRYSTAL_PENDANT;
	public static final Item WIND_SPIRIT_STAMINA_NECKLACE = RegAddonItems.WIND_SPIRIT_STAMINA_NECKLACE;
	public static final Item NOVA_REVIVE_NECKLACE = RegAddonItems.NOVA_REVIVE_NECKLACE;
	public static final Item NIGHTMARE_RING = RegAddonItems.NIGHTMARE_RING;
	public static final Item FROST_SPINE_COLLAR = RegAddonItems.FROST_SPINE_COLLAR;
	public static final Item VENOM_GLAND = RegAddonItems.VENOM_GLAND;
	public static final Item ANUBIS_CRYSTAL = RegAddonItems.ANUBIS_CRYSTAL;
	public static final Item ANKH_STONE = RegAddonItems.ANKH_STONE;
	public static final Item BINDING_ANKLET = RegAddonItems.BINDING_ANKLET;
	public static final Item EROSION_SAND_PRISM = RegAddonItems.EROSION_SAND_PRISM;
	public static final Item WITHERED_SAND_RING = RegAddonItems.WITHERED_SAND_RING;
	public static final Item ALLAY_HEAL_WAND = RegAddonItems.ALLAY_HEAL_WAND;
	public static final Item ALLAY_JUKEBOX = RegAddonItems.ALLAY_JUKEBOX;
	public static final Item FRIEND_MARKER = RegAddonItems.FRIEND_MARKER;
	public static final Item CLEAR_FRIEND_MARKER = RegAddonItems.CLEAR_FRIEND_MARKER;
	public static final Item INFINITE_ENERGY_POTION = RegAddonItems.INFINITE_ENERGY_POTION;
	public static final Item INFINITE_ENERGY_POTION_SPLASH = RegAddonItems.INFINITE_ENERGY_POTION_SPLASH;
	public static final Item INFINITE_ENERGY_POTION_LINGERING = RegAddonItems.INFINITE_ENERGY_POTION_LINGERING;
	public static final Item UNIVERSAL_ENERGY_POTION = RegAddonItems.UNIVERSAL_ENERGY_POTION;
	public static final Item UNIVERSAL_ENERGY_POTION_SPLASH = RegAddonItems.UNIVERSAL_ENERGY_POTION_SPLASH;
	public static final Item UNIVERSAL_ENERGY_POTION_LINGERING = RegAddonItems.UNIVERSAL_ENERGY_POTION_LINGERING;
	public static final Item WITHER_POTION = RegAddonItems.WITHER_POTION;
	public static final Item WITHER_POTION_SPLASH = RegAddonItems.WITHER_POTION_SPLASH;
	public static final Item WITHER_POTION_LINGERING = RegAddonItems.WITHER_POTION_LINGERING;
	public static final Item MUSIC_DISC_SHAPE_SHIFTERS_DREAM = RegAddonItems.MUSIC_DISC_SHAPE_SHIFTERS_DREAM;

	public static final EntityType<FrostBallEntity> FROST_BALL_ENTITY =
			registerEntity("frost_ball", SpawnGroup.MISC, FrostBallEntity::new, 0.25f, 0.25f, 64, 10);
	// 月尘魔法·冰锥投射物（独立于雪狐 SP 冰球，供魔法书「冰锥」魔法使用，jackcooper）
	public static final EntityType<SpellFrostSpikeEntity> SPELL_FROST_SPIKE_ENTITY =
			registerEntity("spell_frost_spike", SpawnGroup.MISC, SpellFrostSpikeEntity::new, 0.25f, 0.25f, 64, 10);
	// 月尘魔法·火球投射物（火系单体直线，命中点燃，jackcooper）
	public static final EntityType<SpellFireBoltEntity> SPELL_FIRE_BOLT_ENTITY =
			registerEntity("spell_fire_bolt", SpawnGroup.MISC, SpellFireBoltEntity::new, 0.25f, 0.25f, 64, 10);
	// 月尘魔法·陨火实体（落点预警圈 + 天降火球 AOE，jackcooper）
	public static final EntityType<SpellMeteorEntity> SPELL_METEOR_ENTITY =
			registerEntity("spell_meteor", SpawnGroup.MISC, SpellMeteorEntity::new, 0.5f, 0.5f, 64, 10);
	// 月尘魔法·月光箭投射物（月辉系单体直线，对亡灵 +50%，jackcooper）
	public static final EntityType<SpellMoonlightArrowEntity> SPELL_MOONLIGHT_ARROW_ENTITY =
			registerEntity("spell_moonlight_arrow", SpawnGroup.MISC, SpellMoonlightArrowEntity::new, 0.25f, 0.25f, 64, 10);
	// 月尘魔法·诅咒标记投射物（诅咒系单体，命中挂受伤加深，jackcooper）
	public static final EntityType<SpellCurseMarkEntity> SPELL_CURSE_MARK_ENTITY =
			registerEntity("spell_curse_mark", SpawnGroup.MISC, SpellCurseMarkEntity::new, 0.25f, 0.25f, 64, 10);
	// 月尘魔法·咩弹投射物（召唤系「羊了个羊」：鸡蛋式抛物线，命中活体将其变羊，jackcooper）
	public static final EntityType<BeepSheepEntity> BEEP_SHEEP_ENTITY =
			registerEntity("beep_sheep", SpawnGroup.MISC, BeepSheepEntity::new, 0.25f, 0.25f, 64, 10);
	// 月灵（召唤系法术的协战飞行生物，有限寿命，jackcooper）。同步频率 1t：LivingEntity 客户端不自算位移，投射物模板的 10t 会一顿一顿
	public static final EntityType<LunarSpiritEntity> LUNAR_SPIRIT_ENTITY =
			registerEntity("lunar_spirit", SpawnGroup.MISC, LunarSpiritEntity::new, 0.4f, 0.6f, 64, 1);
	// 月灵光弹（远程曲线光弹：偏 ±45° 射出 + 逐 tick 转向，不穿墙，jackcooper）
	public static final EntityType<LunarSpiritBoltEntity> LUNAR_SPIRIT_BOLT_ENTITY =
			registerEntity("lunar_spirit_bolt", SpawnGroup.MISC, LunarSpiritBoltEntity::new, 0.2f, 0.2f, 64, 10);
	// 进化美西螈「投掷水矛」直线水矛投射物（无重力匀速）
	public static final EntityType<ThrownWaterSpearEntity> THROWN_WATER_SPEAR_ENTITY =
			registerEntity("thrown_water_spear", SpawnGroup.MISC, ThrownWaterSpearEntity::new, 0.4f, 0.4f, 64, 10);	// 寒棘狐「冰刺」冰锥投射物（环绕态 HOVER + 飞行态 FLY 双态；最远飞 128 格，trackRange 同步 128 防提前消失）
	public static final EntityType<FrostThornEntity> FROST_THORN_ENTITY =
			registerEntity("frost_thorn", SpawnGroup.MISC, FrostThornEntity::new, 0.3f, 0.3f, 128, 1);
	// 寒棘狐「凝棘」蓄力法阵实体（纯视觉，跟随施法者眼部，trackRange 64）
	public static final EntityType<FrostArrayEntity> FROST_ARRAY_ENTITY =
			registerEntity("frost_array", SpawnGroup.MISC, FrostArrayEntity::new, 0.3f, 0.3f, 64, 1);
	// 寒棘狐蓄力「汇聚冰晶」粒子：匀速直线飞向中心、抵达即消失（自定义粒子保证精确几何）
	public static final DefaultParticleType INWARD_ICE_PARTICLE =
			Registry.register(Registries.PARTICLE_TYPE, new Identifier("ssc_addon", "inward_ice"),
					FabricParticleTypes.simple(true));
    public static final DefaultParticleType JUDGE_WOLF =
            Registry.register(Registries.PARTICLE_TYPE, new Identifier("ssc_addon", "judge_wolf"), FabricParticleTypes.simple());
    public static final DefaultParticleType NOVA_PAW =
            Registry.register(Registries.PARTICLE_TYPE, new Identifier("ssc_addon", "nova_paw"), FabricParticleTypes.simple());
    public static final DefaultParticleType STOMP_BOUNCE =
            Registry.register(Registries.PARTICLE_TYPE, new Identifier("ssc_addon", "stomp_bounce"), FabricParticleTypes.simple());
    public static final DefaultParticleType STOMP_STRIKE =
            Registry.register(Registries.PARTICLE_TYPE, new Identifier("ssc_addon", "stomp_strike"), FabricParticleTypes.simple());
    public static final DefaultParticleType STOMP_SLAM =
            Registry.register(Registries.PARTICLE_TYPE, new Identifier("ssc_addon", "stomp_slam"), FabricParticleTypes.simple());
    public static final DefaultParticleType DEW_PULSE =
            Registry.register(Registries.PARTICLE_TYPE, new Identifier("ssc_addon", "dew_pulse"), FabricParticleTypes.simple());
    public static final DefaultParticleType WIND_RIBBON =
            Registry.register(Registries.PARTICLE_TYPE, new Identifier("ssc_addon", "wind_ribbon"), FabricParticleTypes.simple());
    public static final DefaultParticleType FAMILIAR_SPIRIT_MOTE =
            Registry.register(Registries.PARTICLE_TYPE, new Identifier("ssc_addon", "familiar_spirit_mote"), FabricParticleTypes.simple());
	// red 狐火火球投射物
    public static final EntityType<GuardianFoxfireEntity> GUARDIAN_FOXFIRE_ENTITY =
            registerEntity("guardian_foxfire", SpawnGroup.MISC, GuardianFoxfireEntity::new, 0.22F, 0.22F, 64, 3);
    public static final EntityType<SoulLanternEntity> SOUL_LANTERN_ENTITY =
            registerEntity("soul_lantern", SpawnGroup.MISC, SoulLanternEntity::new, 0.66F, 1.0F, 48, 10);
    public static final EntityType<BrainFruitEntity> BRAIN_FRUIT_ENTITY =
            registerEntity("brain_fruit", SpawnGroup.MISC, BrainFruitEntity::new, 1.4F, 1.6F, 64, 3);
	public static final EntityType<FoxFireballEntity> FOX_FIREBALL_ENTITY =
			registerEntity("fox_fireball", SpawnGroup.MISC, FoxFireballEntity::new, 0.25f, 0.25f, 64, 2);
	public static final EntityType<FruitTurret> FRUIT_TURRET =
            registerEntity("fruit_turret", SpawnGroup.MISC, FruitTurret::new, .47f, .48f, 72, 2);
    public static final EntityType<FruitShot> FRUIT_SHOT =
            registerEntity("fruit_shot", SpawnGroup.MISC, FruitShot::new, .24f, .24f, 64, 1);

    public static final EntityType<ThrownFangEntity> THROWN_FANG =
            registerEntity("thrown_fang", SpawnGroup.MISC, ThrownFangEntity::new, .2f, .2f, 64, 1);
    public static final EntityType<BloodOrbEntity> BLOOD_ORB =
            registerEntity("blood_orb", SpawnGroup.MISC, BloodOrbEntity::new, 1.5f, 1.5f, 80, 2);

    // 寄生果蝠「感染孢子炸弹」投掷物
    public static final EntityType<InfectionSporeBombEntity> INFECTION_SPORE_BOMB_ENTITY =
			registerEntity("infection_spore_bomb", SpawnGroup.MISC, InfectionSporeBombEntity::new, 0.25f, 0.25f, 64, 10);
	// 寄生果蝠主技能「灵果寄生」投掷物
	public static final EntityType<ParasiticSeedProjectile> PARASITIC_SEED_ENTITY =
			registerEntity("parasitic_seed", SpawnGroup.MISC, ParasiticSeedProjectile::new, 0.25f, 0.25f, 64, 10);
	public static final ScreenHandlerType<PotionBagScreenHandler> POTION_BAG_SCREEN_HANDLER = new ScreenHandlerType<>(PotionBagScreenHandler::new, FeatureSet.empty());
	// 月尘魔法书配置界面（ExtendedScreenHandler：把卷轴槽数与等级/法力快照传给客户端）
	public static final ScreenHandlerType<SpellbookScreenHandler> SPELLBOOK_SCREEN_HANDLER =
			new ExtendedScreenHandlerType<>(SpellbookScreenHandler::new);
	public static final EntityType<FrostStormEntity> FROST_STORM_ENTITY =
			registerEntity("frost_storm", SpawnGroup.MISC, FrostStormEntity::new, 1.0f, 2.0f, 64, 10);
	// 荧光幼灵 - 潮汐波动粒子球实体
	public static final EntityType<TidalOrbEntity> TIDAL_ORB_ENTITY =
			registerEntity("tidal_orb", SpawnGroup.MISC, TidalOrbEntity::new, 0.5f, 0.5f, 64, 1);
	// 荧光幼灵 - 法阵激光实体
	public static final EntityType<LaserBeamEntity> LASER_BEAM_ENTITY =
			registerEntity("laser_beam", SpawnGroup.MISC, LaserBeamEntity::new, 0.5f, 0.5f, 96, 1);

	public static final EntityType<WaterSpearEntity> WATER_SPEAR_ENTITY =
			registerEntity("water_spear", SpawnGroup.MISC, WaterSpearEntity::new, 0.5f, 0.5f, 4, 20);
	// 食梦魔「惊吓」幽灵野猫（野猫形态 geo 模型；NoAI/隐身，仅目标客户端显形，jackcooper）
	public static final EntityType<GhostCatEntity> GHOST_CAT_ENTITY =
			registerEntity("ghost_cat", SpawnGroup.MISC, GhostCatEntity::new, 0.6f, 0.8f, 6, 2);

	public static final RecipeSerializer<RefillMoisturizerRecipe> REFILL_MOISTURIZER_SERIALIZER = RegAddonRecipeSerializers.REFILL_MOISTURIZER_SERIALIZER;
	public static final RecipeSerializer<UpgradeMoisturizerRecipe> UPGRADE_MOISTURIZER_SERIALIZER = RegAddonRecipeSerializers.UPGRADE_MOISTURIZER_SERIALIZER;
	public static final RecipeSerializer<UpgradeMoisturizerRecipe> MOISTURIZER_TO_2 = RegAddonRecipeSerializers.MOISTURIZER_TO_2;
	public static final RecipeSerializer<UpgradeMoisturizerRecipe> MOISTURIZER_TO_3 = RegAddonRecipeSerializers.MOISTURIZER_TO_3;
	public static final RecipeSerializer<ReloadSnowballLauncherRecipe> RELOAD_SNOWBALL_LAUNCHER_SERIALIZER = RegAddonRecipeSerializers.RELOAD_SNOWBALL_LAUNCHER_SERIALIZER;
	public static final RecipeSerializer<BlizzardTankRechargeRecipe> BLIZZARD_TANK_RECHARGE_SERIALIZER = RegAddonRecipeSerializers.BLIZZARD_TANK_RECHARGE_SERIALIZER;
	public static final RecipeSerializer<SpUpgradeRecipe> SP_UPGRADE_SERIALIZER = RegAddonRecipeSerializers.SP_UPGRADE_SERIALIZER;
	public static final RecipeSerializer<InfiniteEnergyPotionRecipe> INFINITE_ENERGY_POTION_SERIALIZER = RegAddonRecipeSerializers.INFINITE_ENERGY_POTION_SERIALIZER;
	public static final RecipeSerializer<VenomGlandRecipe> VENOM_GLAND_SERIALIZER = RegAddonRecipeSerializers.VENOM_GLAND_SERIALIZER;

	public static final int WATER_SPEAR_CRAFT_CD_TICKS = 70; // 3.5 秒（与 Apoli 合成能力 cooldown 对齐；水矛消失后起算）
	// 每玩家上次水矛数（服务端权威：检测水矛从「有」变「无」以重启合成 CD）
	public static final Map<UUID, Integer> WS_LAST_SPEAR_COUNT = new ConcurrentHashMap<>();

	// Entities
	public static final EntityType<AllayFriendMarkerEntity> FRIEND_MARKER_ENTITY_TYPE =
			registerEntity("friend_marker", SpawnGroup.MISC, AllayFriendMarkerEntity::new, 0.25f, 0.25f, 4, 10);
	public static final EntityType<AllayClearMarkerEntity> CLEAR_MARKER_ENTITY_TYPE =
			registerEntity("clear_friend_marker", SpawnGroup.MISC, AllayClearMarkerEntity::new, 0.25f, 0.25f, 4, 10);
	// 女巫使魔实体
    public static final EntityType<FamiliarSoulEntity> FAMILIAR_SOUL_ENTITY =
            registerEntity("familiar_spirit", SpawnGroup.MISC, FamiliarSoulEntity::new, 0.55f, 0.55f, 64, 1);

	public static final EntityType<WitchFamiliarEntity> WITCH_FAMILIAR_ENTITY =
			registerEntity("witch_familiar", SpawnGroup.MONSTER, WitchFamiliarEntity::new, 0.5f, 0.7f, 64, 3);
	public static final EntityType<TamedFamiliarEntity> TAMED_FAMILIAR_ENTITY =
			registerEntity("tamed_familiar", SpawnGroup.CREATURE, TamedFamiliarEntity::new, 0.5f, 0.7f, 64, 3);
	// 女巫使魔怪物蛋（主色橙黄 #F0A81E，次色青蓝 #31C8CC）
	public static final Item WITCH_FAMILIAR_SPAWN_EGG = new SpawnEggItem(WITCH_FAMILIAR_ENTITY, 0xF0A81E, 0x31C8CC, new Item.Settings());
	// 美西螈幻形者实体（中立水陆两栖，复刻原版美西螈技能，jackcooper）
	public static final EntityType<AxolotlShifterEntity> AXOLOTL_SHIFTER_ENTITY =
			registerEntity("axolotl_shifter", SpawnGroup.AXOLOTLS, AxolotlShifterEntity::new, 0.6f, 1.8f, 64, 3);
	// 美西螈幻形者怪物蛋（仿原版美西螈蛋：主色原版粉 #FBC1E3，次色淡蓝 #A6DCF0）
	public static final Item AXOLOTL_SHIFTER_SPAWN_EGG = new SpawnEggItem(AXOLOTL_SHIFTER_ENTITY, 0xFBC1E3, 0xA6DCF0, new Item.Settings());
	public static final Item ORCAFIS_SPAWN_EGG = new SpawnEggItem(RegAddonEntities.ORCAFIS, 0x383C4A, 0xA8C4C3, new Item.Settings());

	/** 通用能量 Potion（喷溅/滞留投掷载体，见 RegAddonEffects）——供 PotionUtil.setPotion 引用。 */
	public static final Potion UNIVERSAL_ENERGY_POTION_TYPE =
			RegAddonEffects.UNIVERSAL_ENERGY_POTION;

	public static final Identifier SHAPE_SHIFTERS_DREAM_ID = RegAddonSounds.SHAPE_SHIFTERS_DREAM_ID;
	public static final SoundEvent SHAPE_SHIFTERS_DREAM_EVENT = RegAddonSounds.SHAPE_SHIFTERS_DREAM_EVENT;
	public static final Identifier ALLAY_HEAL_MUSIC_ID = RegAddonSounds.ALLAY_HEAL_MUSIC_ID;
	public static final Identifier ALLAY_SPEED_MUSIC_ID = RegAddonSounds.ALLAY_SPEED_MUSIC_ID;
	public static final SoundEvent ALLAY_HEAL_MUSIC_EVENT = RegAddonSounds.ALLAY_HEAL_MUSIC_EVENT;
	public static final SoundEvent ALLAY_SPEED_MUSIC_EVENT = RegAddonSounds.ALLAY_SPEED_MUSIC_EVENT;
	public static final Identifier EXPLOSION_THEME_ID = RegAddonSounds.EXPLOSION_THEME_ID;
	public static final SoundEvent EXPLOSION_THEME_EVENT = RegAddonSounds.EXPLOSION_THEME_EVENT;
	public static final SoundEvent FALSE_WITCHCRAFT_REFRESH_EVENT = RegAddonSounds.FALSE_WITCHCRAFT_REFRESH_EVENT;

	public static final ItemGroup SSC_ADDON_GROUP = Registry.register(Registries.ITEM_GROUP,
			new Identifier("ssc_addon", "group"), AddonItemGroups.general());
	public static final ItemGroup SSC_SPELL_GROUP = Registry.register(Registries.ITEM_GROUP,
			new Identifier("ssc_addon", "spells"), AddonItemGroups.spells());

	// 附属形态切换成就触发器（统一一个 Criterion，不同 advancement JSON 用 form_id 条件区分）
	public static final OnTransformAddonForm ON_TRANSFORM_ADDON_FORM =
			Criteria.register(new OnTransformAddonForm());

	@Override
	public void onInitialize() {
		BoughStance.register();
		OrcafisBabySkills.register();
		BrainFruitLife.register();
		SnowFoxMotion.register();
		SnowMemorySkills.register();
		DualAccessoryEquipment.init();
		NetworkCompatibility.init();
		registerConfig();
		RegAddonEffects.registerStatusEffects();
		RegAddonItems.register();
		InstinctAnchors.init();
		// 月尘魔法系统：注册所有内置魔法
		SpellRegistry.init();
		// 通用增强法阵：形态能量 → 书法术值转化 tick（jackcooper）
		UniversalFormationManager.init();
		// 形态施法流派：分担支付 / 命中返还 / 持续回复（jackcooper，2026-09-17）
		FormCastingStyle.init();
		// 附属方块注册（蛛网膜等，jackcooper）
		RegAddonBlocks.init();
		// 附属实体注册（月织蛛蓄力蛛丝弹，jackcooper）
		RegAddonEntities.init();
		FrostWallSpell.register();
		SpellBolts.register();
		SummonStoneGolemSpell.register();
		// 附属状态效果注册（蜘网缠身，jackcooper）
		RegAddonEffects.init();
		// 附属附魔注册（法术抗性，jackcooper）
		RegAddonEnchantments.init();
		RegAddonRecipeSerializers.register();
		RegAddonSounds.register();
		registerEntityAttributes();
		registerApoliSystems();
		registerGameplayHandlers();
		registerLoot();
		SscAddonForms.register();
		OriginPowerCompatibility.register();
		registerCommands();
		SscAddonServerEvents.registerTickHandlers();
		WitchFamiliarSpawnHandler.register();
		TamedFamiliarEntity.registerInteractions();
		FamiliarNetworking.register();
        FamiliarSouls.register();
		AxolotlShifterSpawnHandler.register();
		SscAddonPlayerEvents.register();
		// 统一资源条框架（SSCA-ResourceKit）：regen/衰减/分段效果统一 tick 调度（jackcooper）
		ResourceBarsTicker.register();
		// 登录血量恢复：修复 max_health 形态（SP 美西螈等）重进存档血量被裸 20 上限钳掉
		LoginHealthRestoreHandler.register();
		// 登录资源条恢复：修复形态能量重进游戏被 init power 重置回初始值
		LoginResourceRestoreHandler.register();
		SscAddonServerEvents.registerStunOrphanCleanup();
		// 风灵被动：落地风涌（事件监听）；风压领域由 mixin（WindSpiritProjectilePressureMixin）驱动
		WindSpiritLandingSurgeManager.register();
        WindFields.register();
        TideSkills.register();
        PrismSkills.register();
        SoulFall.register();
        AbilityUseGuard.register();
        SandSkills.register();
        BatSkills.register();
        StompLeap.register();
        FangVolley.register();
        FruitGarden.register();
        MoonSilkManager.register();
		SscAddonServerEvents.registerServerLifecycleHandlers();
		SscAddonInteractionEvents.register();
		AnubisWolfSpSoulEnergy.registerEvents();
		GoldenSandstormRegen.init();
		MancianimaMarkManager.register();
		MancianimaSunset.register();
		// SP便魔/红堕落「击杀赋能」被动（状态机+ 递减计时）
		KillEmpowerManager.register();
		MoonScarStoryManager.register();
		TideSpiritStoryManager.register();
		// 原版官方事件监听（由 mixin 迁移而来）：诅咒之月 SP 形态提示 + 附属形态变身成就
		CursedMoonSpMessageHandler.register();
		AddonFormAdvancementHandler.register();
		BloodThirstResourcePower.registerReloadPreservation();
		// balance 数据包数值同步（阶段 3）：服务端权威容器 + 网络接收器（重载/登录广播在 ServerEvents 挂）
		BalanceIntegration.initServer(
				SscBalanceSchema.create());
		BalanceIntegration.registerServerReceivers();
		VillagerTradeGuardHandler.register();
		FluorescentDodgeHandler.register();
		// SSCA 纯否决型伤害分支（跳蛛跳杀腾空免疫 / 朔望复活无敌与闪避；由 SscAddonLivingEntityMixin 迁出）
		SscaDamageVetoHandler.register();
		CalamityPact.register();
		CurseCircleSpell.register();
		LockedTargetSpell.registerAimCheck();
		StorySleepTimeGuardHandler.register();
		// SSCA 进化路线数据驱动加载器（datapack reload，扫描 data/<ns>/ssca_evolution/routes/*.json）
		ResourceManagerHelper.get(ResourceType.SERVER_DATA)
				.registerReloadListener(EvolutionRegistry.INSTANCE);
		// SSCA 法术数值配置加载器（datapack reload，扫描 data/ssc_addon/ssca_spells/*.json，
		// 仿铁魔法「行为类 + JSON 数值」分离；缺文件回退 Java fallback 数值）
		ResourceManagerHelper.get(ResourceType.SERVER_DATA)
				.registerReloadListener(SpellRegistry.INSTANCE);
		SkillCooldownSync.init();
	}

	private void registerConfig() {
		AutoConfig.register(SSCAddonClientConfig.class, GsonConfigSerializer::new);
		AutoConfig.register(SSCAddonServerConfig.class, GsonConfigSerializer::new);
	}

	private void registerEntityAttributes() {
		FabricDefaultAttributeRegistry.register(WITCH_FAMILIAR_ENTITY, WitchFamiliarEntity.createWitchFamiliarAttributes());
		FabricDefaultAttributeRegistry.register(TAMED_FAMILIAR_ENTITY, WitchFamiliarEntity.createWitchFamiliarAttributes());
		FabricDefaultAttributeRegistry.register(AXOLOTL_SHIFTER_ENTITY, AxolotlShifterEntity.createAxolotlShifterAttributes());
		FabricDefaultAttributeRegistry.register(GHOST_CAT_ENTITY, GhostCatEntity.createGhostCatAttributes());
        FabricDefaultAttributeRegistry.register(SOUL_LANTERN_ENTITY, SoulLanternEntity.attributes());
        FabricDefaultAttributeRegistry.register(FRUIT_TURRET, FruitTurret.attributes());
        FabricDefaultAttributeRegistry.register(BRAIN_FRUIT_ENTITY, BrainFruitEntity.attributes());
		FabricDefaultAttributeRegistry.register(LUNAR_SPIRIT_ENTITY, LunarSpiritEntity.createLunarSpiritAttributes());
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

	private void registerApoliSystems() {
		SscAddonActions.register();
		SscAddonConditions.register();
		SscAddonPowers.register();
	}

	private void registerGameplayHandlers() {
		SscAddonNetworking.registerServerReceivers();
		FormTutorialManager.register();
		FormSkills.register();
		FormationResearchNetworking.register();
		StoryBookLoot.init();
		AllaySPTotem.init();
		AllaySPPortableBeacon.init(); // SP 悦灵右键信标切换激活（UseItemCallback 注册，此前漏注册导致功能失效）
		SheepFormGuard.init(); // 变羊期间行为封锁（禁放置/禁破坏/禁攻击实体，羊了个羊配套服务端兜底）
		// 变羊换血兜底扫描（羊了个羊：效果被非正常路径清除时恢复原血量上限/移速，5t 节流）
		ServerTickEvents.END_SERVER_TICK
				.register(SheepFormRestoreHandler::tickSweep);
		// 变羊形态恢复、重登矫正与在线羊形态跟踪。
		BeepSheepFormManager.init();
		InfectionSporeManager.init();
		ParasiticSeedFieldManager.init();
		ParasiticFruitAbility.init();
		ParasiticFruitLayers.init();
		ParasiticCombatTracker.init();
		ParasiticAbsorptionManager.init();
		ParasiticSeedEnergyRegen.init();
		NineLivesManager.init();
		NovaSkillManager.init();
		SustainedVisuals.init();
		CountdownSync.init();
		CorruptMistManager.init(); // 腐蚀之雾持续区域结算（诅咒系法术；归途传送结算 SpaceRecallManager 已无 tick，不需 init）
		PocketSpaceManager.init();
		SpellChannelManager.init();
		FrozenControl.init();
		AnomalyEffects.init();
		SharedSpellCooldowns.init();
		SpellbookStatusSync.init();
		DomainManager.init();
		Banishment.init();
		ExplosionManager.init(); // 爆裂魔法：锁点后 35 秒蓄力演出，完成时服务端爆炸
		DeathFinaleManager.init();
		Finality.init();
		LunarSpiritTargetLink.init(); // 月灵目标联动（主人打谁月灵打谁，召唤系）
		CompanionResonanceManager.init(); // 伙伴共鸣伤害增益到期清理（召唤系）
		SeedEnergyEatingHandler.register();
	}

	private void registerLoot() {
		LifesavingCatTailItem.registerLootTable();
		AnkhStoneItem.registerLootTable();
		AnubisCrystalItem.registerLootTable();
		ErosionSandPrismItem.registerLootTable();
		WitheredSandRingItem.registerLootTable();
		NightmareRingItem.registerLootTable();
		FrostSpineCollarItem.registerLootTable();
		VenomGlandItem.registerLootTable();
		BloodGarnetItem.registerLootTable();
		BloodlustRingItem.registerLootTable();
		HumusRingItem.registerLootTable();
		SeaCrystalPendantItem.registerLootTable();
		EvolutionItemsLoot.register();
		MagicScrollLoot.register();
		FormationLoot.register();
	}

	private void registerCommands() {
		CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> SscAddonCommands.register(dispatcher));
	}
}
