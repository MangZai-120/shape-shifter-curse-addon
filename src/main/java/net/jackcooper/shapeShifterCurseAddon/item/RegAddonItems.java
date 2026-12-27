package net.jackcooper.shapeShifterCurseAddon.item;

import net.jackcooper.shapeShifterCurseAddon.EvolutionStoneItem;
import net.jackcooper.shapeShifterCurseAddon.SpUpgradeItem;
import net.jackcooper.shapeShifterCurseAddon.block.Figurine;
import net.jackcooper.shapeShifterCurseAddon.block.RegAddonBlocks;
import net.jackcooper.shapeShifterCurseAddon.entity.AllayClearMarkerEntity;
import net.jackcooper.shapeShifterCurseAddon.entity.AllayFriendMarkerEntity;
import net.jackcooper.shapeShifterCurseAddon.entity.RegAddonEntities;
import net.jackcooper.shapeShifterCurseAddon.item.FormAccessoryItem.Line;
import net.jackcooper.shapeShifterCurseAddon.sound.RegAddonSounds;
import net.minecraft.item.ArmorItem;
import net.minecraft.item.BlockItem;
import net.minecraft.item.FoodComponent;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.item.MusicDiscItem;
import net.minecraft.item.SpawnEggItem;
import net.minecraft.item.ToolMaterials;
import net.minecraft.item.VerticallyAttachableBlockItem;
import net.minecraft.text.Text;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;
import net.minecraft.util.Rarity;
import net.minecraft.util.math.Direction;

import java.util.List;

public final class RegAddonItems {
    public static final BoughTailWeaponItem METEOR_HAMMER = new BoughTailWeaponItem("meteor_hammer",
            BoughTailWeaponItem.Head.HAMMER, 13, ToolMaterials.IRON.getDurability(), ToolMaterials.IRON.getEnchantability(), Items.IRON_INGOT);
    public static final List<BoughTailBladeItem> TAIL_BLADES = List.of(
            new BoughTailBladeItem("copper", 4, 191, 14, Items.COPPER_INGOT),
            new BoughTailBladeItem("golden", 3, ToolMaterials.GOLD, Items.GOLD_INGOT),
            new BoughTailBladeItem("iron", 5, ToolMaterials.IRON, Items.IRON_INGOT),
            new BoughTailBladeItem("diamond", 6, ToolMaterials.DIAMOND, Items.DIAMOND),
            new BoughTailBladeItem("netherite", 7, ToolMaterials.NETHERITE, Items.NETHERITE_INGOT));

	private RegAddonItems() {}

	public static final Item FORM_MEMORY_SHARD = new Item(new Item.Settings());
	public static final Item FIGURINE_BLIND_BOX = new FigurineBlindBoxItem(new Item.Settings());
	public static final BlockItem FORM_FIGURINE = new BlockItem(RegAddonBlocks.FORM_FIGURINE, new Item.Settings()) {
		@Override public Text getName(ItemStack stack) {
			Identifier form = Figurine.fromStack(stack).formId();
			Text name = Text.translatable(form.toTranslationKey("codex.form", "name"));
			String source = form.getNamespace().equals("ssc_addon") ? "SSCA" : "SSC";
			return Text.translatable("block.ssc_addon.form_figurine.named", name, source);
		}
	};
	public static final Item EVOLUTION_MEMORY_STONE = new FormMemoryItem(new Item.Settings());
	public static final Item MOONMARROW_MEMORY_RING = new FormMemoryItem(new Item.Settings());

	public static final Item ORCAFIS_BAIT = new OrcafisBaitItem(new Item.Settings().maxCount(16));
	public static final Item ORCAFIS_EGG = new OrcafisEggItem(new Item.Settings().maxCount(1));
	public static final Item ORCAFIS_HEART = new Item(new Item.Settings());
	public static final Item ORCAFIS_SPINE = new Item(new Item.Settings());
	public static final Item ORCAFIS_MEAT = new Item(new Item.Settings().food(
			new FoodComponent.Builder().hunger(6).saturationModifier(0.25F).meat().build()));
	public static final Item COOKED_ORCAFIS_MEAT = new Item(new Item.Settings().food(
			new FoodComponent.Builder().hunger(12).saturationModifier(0.5F).meat().build()));
	public static final Item ORCAFIS_SCALE = new Item(new Item.Settings());
	static final OrcafisScaleUpgradeTemplateItem ORCAFIS_SCALE_UPGRADE_TEMPLATE = new OrcafisScaleUpgradeTemplateItem();
	public static final Item ORCAFIS_HEAD = new VerticallyAttachableBlockItem(
			RegAddonBlocks.ORCAFIS_HEAD, RegAddonBlocks.ORCAFIS_WALL_HEAD, new Item.Settings(), Direction.DOWN);
	public static final Item ORCAFIS_FATHER_HEAD = new VerticallyAttachableBlockItem(
			RegAddonBlocks.ORCAFIS_FATHER_HEAD, RegAddonBlocks.ORCAFIS_FATHER_WALL_HEAD, new Item.Settings(), Direction.DOWN);
	public static final Item ORCAFIS_SCALE_HELMET = new OrcafisScaleArmorItem(ArmorItem.Type.HELMET);
	public static final Item ORCAFIS_SCALE_CHESTPLATE = new OrcafisScaleArmorItem(ArmorItem.Type.CHESTPLATE);
	public static final Item ORCAFIS_SCALE_LEGGINGS = new OrcafisScaleArmorItem(ArmorItem.Type.LEGGINGS);
	public static final Item ORCAFIS_SCALE_BOOTS = new OrcafisScaleArmorItem(ArmorItem.Type.BOOTS);

    public static final Item FAMILIAR_SOUL = new Item(new Item.Settings().maxCount(1));
    public static final Item BRAIN_FRUIT = new BrainFruitItem(new Item.Settings().maxCount(1));
    public static final Item SOUL_COMPASS = new SoulCompassItem(new Item.Settings().maxCount(1));
    public static final Item FAMILIAR_SOUL_BOTTLE = new FamiliarSoulBottleItem(new Item.Settings().maxCount(1));
    public static final Item FAMILIAR_MEATBALL = new Item(new Item.Settings().maxCount(1));
    // 女巫使魔怪物蛋（主色橙黄 #F0A81E，次色青蓝 #31C8CC）
    public static final Item WITCH_FAMILIAR_SPAWN_EGG = new SpawnEggItem(
            RegAddonEntities.WITCH_FAMILIAR_ENTITY, 0xF0A81E, 0x31C8CC, new Item.Settings());
    // 美西螈幻形者怪物蛋（仿原版美西螈蛋：主色原版粉 #FBC1E3，次色淡蓝 #A6DCF0）
    public static final Item AXOLOTL_SHIFTER_SPAWN_EGG = new SpawnEggItem(
            RegAddonEntities.AXOLOTL_SHIFTER_ENTITY, 0xFBC1E3, 0xA6DCF0, new Item.Settings());
    public static final Item ORCAFIS_SPAWN_EGG = new SpawnEggItem(
            RegAddonEntities.ORCAFIS, 0x383C4A, 0xA8C4C3, new Item.Settings());

	public static final Item POTION_BAG = new PotionBagItem(new Item.Settings().maxCount(1));
	// 月尘魔法书（自建 Trinkets 饰品槽 moonlit/spellbook；潜行右键开配置界面）
	public static final Item MOON_DUST_SPELLBOOK = new MoonDustSpellbookItem(new Item.Settings().maxCount(1));
	// 魔法卷轴（通用物品，NBT 绑定具体魔法与稀有度）
	public static final Item MAGIC_SCROLL = new MagicScrollItem(new Item.Settings().maxCount(16));
	// 月光箭渲染专用物品（3D 光灵箭模型，仅投射物渲染用；不进创造栏不可获取）
	public static final Item MOONLIGHT_ARROW_RENDER = new Item(new Item.Settings());
	// 增强法阵（NBT 绑定系别+等级；右键记录魔法进玩家数据，jackcooper）
	public static final Item FORMATION = new FormationItem(new Item.Settings().maxCount(16));
	public static final Item FORMATION_MANUSCRIPT = new Item(new Item.Settings().maxCount(1));
	public static final Item SPELL_FORMATION = new SpellFormationItem(new Item.Settings().maxCount(1));
	public static final Item ANALYZED_SPELL_DIAGRAM = new AnalyzedSpellDiagramItem(new Item.Settings().maxCount(1));
	// 空白法阵纸（研究台抄写耗材）
	public static final Item BLANK_FORMATION_PAPER = new BlankFormationPaperItem(new Item.Settings().maxCount(16));
	// 法阵油墨三型：普通基底 / 冰系 / 火系（抄写对应系法阵耗材）
	public static final Item FORMATION_INK_NORMAL = new FormationInkItem(
			new Item.Settings().maxCount(16), FormationInkItem.Type.NORMAL);
	public static final Item FORMATION_INK_ICE = new FormationInkItem(
			new Item.Settings().maxCount(16), FormationInkItem.Type.ICE);
	public static final Item FORMATION_INK_FIRE = new FormationInkItem(
			new Item.Settings().maxCount(16), FormationInkItem.Type.FIRE);
	// 2026-09 新五系油墨：月辉/诅咒/召唤/虚无/空间（抄写对应系法阵耗材）
	public static final Item FORMATION_INK_LUNAR = new FormationInkItem(
			new Item.Settings().maxCount(16), FormationInkItem.Type.LUNAR);
	public static final Item FORMATION_INK_CURSE = new FormationInkItem(
			new Item.Settings().maxCount(16), FormationInkItem.Type.CURSE);
	public static final Item FORMATION_INK_SUMMON = new FormationInkItem(
			new Item.Settings().maxCount(16), FormationInkItem.Type.SUMMON);
	public static final Item FORMATION_INK_VOID = new FormationInkItem(
			new Item.Settings().maxCount(16), FormationInkItem.Type.VOID);
	public static final Item FORMATION_INK_SPACE = new FormationInkItem(
			new Item.Settings().maxCount(16), FormationInkItem.Type.SPACE);
	public static final Item SP_UPGRADE_THING = new SpUpgradeItem(new Item.Settings().maxCount(1));
	public static final Item INSTINCT_ANCHOR = new InstinctAnchorItem(new Item.Settings().maxCount(16).rarity(Rarity.UNCOMMON), true);
	public static final Item INSTINCT_RELEASE = new InstinctAnchorItem(new Item.Settings().maxCount(16).rarity(Rarity.UNCOMMON), false);
	public static final Item PORTABLE_MOISTURIZER = new PortableMoisturizerItem(new Item.Settings().maxCount(1));
	public static final Item SNOWBALL_LAUNCHER = new SnowballLauncherItem(new Item.Settings().maxCount(1));
	public static final Item PORTABLE_FRIDGE = new PortableFridgeItem(new Item.Settings().maxCount(1));
	public static final Item BLUE_FIRE_AMULET = new FormAccessoryItem(new Item.Settings().maxCount(1).fireproof(),
			new Line(".tooltip_1", Formatting.LIGHT_PURPLE),
			new Line(".tooltip_2", Formatting.GRAY),
			new Line(".tooltip_cost", Formatting.YELLOW));
	public static final Item INVISIBILITY_CLOAK = new FormAccessoryItem(new Item.Settings().maxCount(1).fireproof(),
			new Line(".tooltip", Formatting.GRAY),
			new Line(".special", Formatting.LIGHT_PURPLE));
	public static final Item LIFESAVING_CAT_TAIL = new LifesavingCatTailItem(new Item.Settings().maxCount(1).fireproof());
	public static final Item PHANTOM_BELL = new PhantomBellItem(new Item.Settings().maxCount(1).fireproof());
	public static final Item FROST_AMULET = new FormAccessoryItem(new Item.Settings().maxCount(1).fireproof(),
			new Line(".tooltip.2", Formatting.BLUE),
			new Line(".tooltip.exclusive", Formatting.AQUA));
	// 吸血蝙蝠 / 果蝠 专属饰品（半好半坏）
	public static final Item BLOOD_GARNET = new FormAccessoryItem(Formatting.DARK_RED, Formatting.RED, Formatting.LIGHT_PURPLE);
	public static final Item BLOODLUST_RING = new FormAccessoryItem(Formatting.DARK_RED, Formatting.RED, Formatting.LIGHT_PURPLE);
	public static final Item HUMUS_RING = new FormAccessoryItem(Formatting.DARK_PURPLE, Formatting.GREEN, Formatting.GOLD);
	public static final Item TWIN_POD = new FormAccessoryItem(Formatting.DARK_GREEN, Formatting.YELLOW, Formatting.GOLD);
	// 60 durability like wooden sword, auto-consumed over 60 seconds
	public static final Item WATER_SPEAR = new WaterSpearItem(new Item.Settings().maxCount(1).maxDamage(60));
	// 冰刺冰锥的渲染载体物品（不进创造栏，仅供 FrostThornEntityRenderer 渲染 3D 模型）
	public static final Item FROST_THORN = new Item(new Item.Settings().maxCount(1));
	// Evolution Stone
	public static final Item EVOLUTION_STONE = new EvolutionStoneItem(new Item.Settings().maxCount(1).fireproof());
	// 灵能宝珠：进化形态专用转职道具（右键长按开界面选形态转职，扣 3 点、倒退 3 个里程碑）
	public static final Item PSIONIC_ORB = new PsionicOrbItem(new Item.Settings().maxCount(16).fireproof());
	public static final Item CORAL_BALL = new Item(new Item.Settings().maxCount(64));
	public static final Item ACTIVE_CORAL_NECKLACE = new FormAccessoryItem(new Item.Settings().maxCount(1),
			new Line(".desc", Formatting.BLUE),
			new Line(".tooltip_decay", Formatting.GRAY),
			new Line(".tooltip.exclusive", Formatting.LIGHT_PURPLE));
	// 荧光幼灵专属：海晶荧光坠（装备后强化潮汐球与法阵激光）
	public static final Item SEA_CRYSTAL_PENDANT = FormAccessoryItem.withoutBaseTooltip(new Item.Settings().maxCount(1),
			new Line(".desc", Formatting.BLUE),
			new Line(".tooltip.exclusive", Formatting.LIGHT_PURPLE));
	// 风灵专属项链：加快疾风连爪耐力回复；朔望专属项链：强化九命复活
	public static final Item WIND_SPIRIT_STAMINA_NECKLACE = new FormAccessoryItem(new Item.Settings().maxCount(1),
			new Line(".desc", Formatting.AQUA),
			new Line(".tooltip.exclusive", Formatting.LIGHT_PURPLE));
	public static final Item NOVA_REVIVE_NECKLACE = new FormAccessoryItem(new Item.Settings().maxCount(1),
			new Line(".desc", Formatting.LIGHT_PURPLE),
			new Line(".tooltip.exclusive", Formatting.LIGHT_PURPLE));
	// 食梦魔专属：梦魇戒指（恐惧时长+35%，取消首次伤害翻倍）
	public static final Item NIGHTMARE_RING = new NightmareRingItem(new Item.Settings().maxCount(1).fireproof());
	// 寒棘项圈（寒棘狐专属：命中回锥 + 伤害减半 + 凝聚变慢）
	public static final Item FROST_SPINE_COLLAR = new FrostSpineCollarItem(new Item.Settings().maxCount(1).fireproof());
	// 毒液腺体（跳蛛专属头部饰品：中毒 +1 级但时长 70%）
	public static final Item VENOM_GLAND = new VenomGlandItem(new Item.Settings().maxCount(1).fireproof());
	public static final Item MISTBOUND_BELL = new FormAccessoryItem(Formatting.AQUA);
	public static final Item FROSTTRAIL_RING = new FormAccessoryItem(Formatting.AQUA);
	public static final Item FIRST_RAIN_AMBER = new FormAccessoryItem(Formatting.GOLD);
	public static final Item ROOTGUARD_RING = new FormAccessoryItem(Formatting.GREEN);
	public static final Item TIDEBREATH_PENDANT = new FormAccessoryItem(Formatting.AQUA);
	public static final Item WAVECHASER_RING = new FormAccessoryItem(Formatting.AQUA);
	public static final Item ANUBIS_CRYSTAL = new FormAccessoryItem(new Item.Settings().maxCount(1).fireproof(),
			new Line(".tooltip_1", Formatting.LIGHT_PURPLE),
			new Line(".tooltip_2", Formatting.GRAY),
			new Line(".tooltip_3", Formatting.GRAY),
			new Line(".tooltip_4", Formatting.RED));
	public static final Item ANKH_STONE = new AnkhStoneItem(new Item.Settings().maxCount(1).fireproof());
	// 契灵专属：绑定脚环（feet/aglet 槽，与守御脚环互斥）
	public static final Item BINDING_ANKLET = new BindingAnkletItem(new Item.Settings().maxCount(1).fireproof());
	// SP Golden Sandstorm items
	public static final Item EROSION_SAND_PRISM = new ErosionSandPrismItem(new Item.Settings().maxCount(1).fireproof());
	public static final Item WITHERED_SAND_RING = new WitheredSandRingItem(new Item.Settings().maxCount(1).fireproof());
	// SP Allay items
	public static final Item ALLAY_HEAL_WAND = new AllayHealWandItem(new Item.Settings().maxCount(1));
	public static final Item ALLAY_JUKEBOX = new AllayJukeboxItem(new Item.Settings().maxCount(1));
	public static final Item FRIEND_MARKER = new AllayMarkerItem(new Item.Settings().maxCount(64), AllayFriendMarkerEntity::new);
	public static final Item CLEAR_FRIEND_MARKER = new AllayMarkerItem(new Item.Settings().maxCount(64), AllayClearMarkerEntity::new);
	// 无限压缩能量药水（饮用/喷溅/滞留三型；使用后空瓶自充能，效果同压缩能量药水 feed_potion）
	public static final Item INFINITE_ENERGY_POTION = new InfiniteEnergyPotionItem(
			new Item.Settings().maxCount(1), InfiniteEnergyPotionItem.Type.DRINK);
	public static final Item INFINITE_ENERGY_POTION_SPLASH = new InfiniteEnergyPotionItem(
			new Item.Settings().maxCount(1), InfiniteEnergyPotionItem.Type.SPLASH);
	public static final Item INFINITE_ENERGY_POTION_LINGERING = new InfiniteEnergyPotionItem(
			new Item.Settings().maxCount(1), InfiniteEnergyPotionItem.Type.LINGERING);
	// 通用能量药水（能量装瓶器产出：饮用回 25 能量/魔力，判定同压缩能量药水；喷溅/滞留由酿造台转换）
	// 堆叠：默认不可叠(maxCount 1)；持有 modify_potion_stack 类 power 的形态可叠 N（由 WitherPotionStackMixin 抬升）
	public static final Item UNIVERSAL_ENERGY_POTION = new UniversalEnergyPotionItem(
			new Item.Settings().maxCount(1), UniversalEnergyPotionItem.Type.DRINK);
	public static final Item UNIVERSAL_ENERGY_POTION_SPLASH = new UniversalEnergyPotionItem(
			new Item.Settings().maxCount(1), UniversalEnergyPotionItem.Type.SPLASH);
	public static final Item UNIVERSAL_ENERGY_POTION_LINGERING = new UniversalEnergyPotionItem(
			new Item.Settings().maxCount(1), UniversalEnergyPotionItem.Type.LINGERING);
	// 凋零药水（饮用/喷溅/滞留三型，任何人可用，凋零II 20秒；瓶身附魔光效）
	// 堆叠：默认不可叠(maxCount 1)；使魔系叠8 / SP阿努比斯叠3（由 WitherPotionStackMixin 按形态抬高）
	public static final Item WITHER_POTION = new WitherPotionItem(
			new Item.Settings().maxCount(1), WitherPotionItem.Type.DRINK);
	public static final Item WITHER_POTION_SPLASH = new WitherPotionItem(
			new Item.Settings().maxCount(1), WitherPotionItem.Type.SPLASH);
	public static final Item WITHER_POTION_LINGERING = new WitherPotionItem(
			new Item.Settings().maxCount(1), WitherPotionItem.Type.LINGERING);
	public static final Item MUSIC_DISC_SHAPE_SHIFTERS_DREAM = new MusicDiscItem(
			15, RegAddonSounds.SHAPE_SHIFTERS_DREAM_EVENT, new Item.Settings().maxCount(1).rarity(Rarity.RARE), 145);

	public static void register() {
		Registry.register(Registries.ITEM, new Identifier("ssc_addon", "test_tube"), PotionTestTubes.EMPTY);
		Registry.register(Registries.ITEM, new Identifier("ssc_addon", "test_tube_potion"), PotionTestTubes.FILLED);
		Registry.register(Registries.ITEM, new Identifier("ssc_addon", "moon_dust_vial"), MoonDustReliefItem.VIAL);
		Registry.register(Registries.ITEM, new Identifier("ssc_addon", "moon_dust_bottle"), MoonDustReliefItem.BOTTLE);
		Registry.register(Registries.ITEM, new Identifier("ssc_addon", "moon_dust_splash"), MoonDustReliefItem.SPLASH);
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
		for (var blade : TAIL_BLADES) registerItem(blade.path, blade);
        registerItem(METEOR_HAMMER.path, METEOR_HAMMER);
		registerItem("frost_thorn", FROST_THORN);
		registerItem("potion_bag", POTION_BAG);
		Registry.register(Registries.ITEM, new Identifier("ssc_addon", "form_figurine"), FORM_FIGURINE);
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
		registerItem("evolution_stone", EVOLUTION_STONE);
		registerItem("form_memory_shard", FORM_MEMORY_SHARD);
		registerItem("figurine_blind_box", FIGURINE_BLIND_BOX);
		registerItem("evolution_memory_stone", EVOLUTION_MEMORY_STONE);
		registerItem("moonmarrow_memory_ring", MOONMARROW_MEMORY_RING);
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
		registerItem("mistbound_bell", MISTBOUND_BELL);
		registerItem("frosttrail_ring", FROSTTRAIL_RING);
		registerItem("first_rain_amber", FIRST_RAIN_AMBER);
		registerItem("rootguard_ring", ROOTGUARD_RING);
		registerItem("tidebreath_pendant", TIDEBREATH_PENDANT);
		registerItem("wavechaser_ring", WAVECHASER_RING);
		registerItem("allay_heal_wand", ALLAY_HEAL_WAND);
		registerItem("allay_jukebox", ALLAY_JUKEBOX);
		registerItem("friend_marker", FRIEND_MARKER);
		registerItem("clear_friend_marker", CLEAR_FRIEND_MARKER);
        registerItem("familiar_soul", FAMILIAR_SOUL);
        registerItem("brain_fruit", BRAIN_FRUIT);
        registerItem("soul_compass", SOUL_COMPASS);
        registerItem("familiar_soul_bottle", FAMILIAR_SOUL_BOTTLE);
        registerItem("familiar_meatball", FAMILIAR_MEATBALL);
		registerItem("witch_familiar_spawn_egg", WITCH_FAMILIAR_SPAWN_EGG);
		registerItem("axolotl_shifter_spawn_egg", AXOLOTL_SHIFTER_SPAWN_EGG);
		registerItem("orcafis_spawn_egg", ORCAFIS_SPAWN_EGG);
		registerItem("orcafis_bait", ORCAFIS_BAIT);
		registerItem("orcafis_heart", ORCAFIS_HEART);
		registerItem("orcafis_egg", ORCAFIS_EGG);
		registerItem("orcafis_spine", ORCAFIS_SPINE);
		registerItem("orcafis_meat", ORCAFIS_MEAT);
		registerItem("cooked_orcafis_meat", COOKED_ORCAFIS_MEAT);
		registerItem("orcafis_scale", ORCAFIS_SCALE);
		registerItem("orcafis_scale_upgrade_smithing_template", ORCAFIS_SCALE_UPGRADE_TEMPLATE);
		ORCAFIS_SCALE_UPGRADE_TEMPLATE.registerBuriedTreasureLoot();
		registerItem("orcafis_head", ORCAFIS_HEAD);
		registerItem("orcafis_father_head", ORCAFIS_FATHER_HEAD);
		registerItem("orcafis_scale_helmet", ORCAFIS_SCALE_HELMET);
		registerItem("orcafis_scale_chestplate", ORCAFIS_SCALE_CHESTPLATE);
		registerItem("orcafis_scale_leggings", ORCAFIS_SCALE_LEGGINGS);
		registerItem("orcafis_scale_boots", ORCAFIS_SCALE_BOOTS);
		AddonItemGroups.registerOrcafisSpawnEgg();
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

	private static void registerItem(String id, Item item) {
		Registry.register(Registries.ITEM, new Identifier("ssc_addon", id), item);
	}
}
