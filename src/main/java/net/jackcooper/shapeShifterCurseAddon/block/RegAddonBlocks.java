package net.jackcooper.shapeShifterCurseAddon.block;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.blockrenderlayer.v1.BlockRenderLayerMap;
import net.fabricmc.fabric.api.registry.FlammableBlockRegistry;
import net.minecraft.block.AbstractBlock;
import net.minecraft.block.Block;
import net.minecraft.block.MapColor;
import net.minecraft.block.piston.PistonBehavior;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.sound.BlockSoundGroup;
import net.minecraft.util.Identifier;
import net.jackcooper.shapeShifterCurseAddon.client.FigurineModels;
import net.jackcooper.shapeShifterCurseAddon.client.renderer.EnergyBottlerRenderer;
import net.jackcooper.shapeShifterCurseAddon.client.renderer.EnergyStorageTankRenderer;
import net.jackcooper.shapeShifterCurseAddon.client.renderer.OrcafisBaitRenderer;
import net.jackcooper.shapeShifterCurseAddon.client.renderer.OrcafisHeadRenderer;
import net.jackcooper.shapeShifterCurseAddon.client.renderer.PocketPortalRenderer;
import net.jackcooper.shapeShifterCurseAddon.client.renderer.PotionStorageBoxRenderer;
import net.jackcooper.shapeShifterCurseAddon.client.screen.EnergyBottlerScreen;
import net.jackcooper.shapeShifterCurseAddon.client.screen.InfusionAltarScreen;
import net.jackcooper.shapeShifterCurseAddon.client.screen.PotionStorageBoxScreen;
import net.jackcooper.shapeShifterCurseAddon.spell.pocket.PocketSpaceBlocks;
import net.minecraft.client.gui.screen.ingame.HandledScreens;
import net.minecraft.item.ItemStack;

/**
 * SSCA 附属方块注册（jackcooper 署名）。
 * 主类 onInitialize 调用 {@link #init()}；客户端 onInitializeClient 调用 {@link #clientInit()}。
 */
public final class RegAddonBlocks {

	private RegAddonBlocks() {}

	private static final String NAMESPACE = "ssc_addon";
    public static final FamiliarNestBlock FAMILIAR_NEST = new FamiliarNestBlock(AbstractBlock.Settings.create()
            .mapColor(MapColor.OAK_TAN).sounds(BlockSoundGroup.WOOD).strength(0.8F).nonOpaque()
            .pistonBehavior(PistonBehavior.BLOCK));

	// 蛛网膜：多面薄层蛛网，减速陷阱，可燃蔓延、遇水冲毁
	public static final Block WEB_MEMBRANE = new WebMembraneBlock(
			AbstractBlock.Settings.create()
					.mapColor(MapColor.WHITE_GRAY)
					.strength(0.2f)
					.sounds(BlockSoundGroup.WOOL)
					.noCollision()
					.nonOpaque()
					.burnable()
					.dropsNothing()
					.pistonBehavior(PistonBehavior.DESTROY));

	// 能量汲取器：单格空心舱，使魔系走进转化 mana 为能量注入网络（jackcooper）
	public static final Block ENERGY_EXTRACTOR = new EnergyExtractorBlock(
			AbstractBlock.Settings.create()
					.mapColor(MapColor.PURPLE)
					.strength(3.0f)
					.sounds(BlockSoundGroup.AMETHYST_BLOCK)
					.requiresTool()
					.nonOpaque());

	// 能量储罐：正方体被动存储节点，相邻可叠加总上限（jackcooper）
	public static final Block ENERGY_STORAGE_TANK = new EnergyStorageTankBlock(
			AbstractBlock.Settings.create()
					.mapColor(MapColor.ORANGE)
					.strength(3.0f)
					.sounds(BlockSoundGroup.COPPER)
					.requiresTool());

	// 能量装瓶器：类炼药台，从相邻网络抽能量 + 空瓶合成能量瓶（jackcooper）
	// nonOpaque：前部凹陷空腔开放，空腔内 BER 瓶子可见且有正确光照
	public static final Block ENERGY_BOTTLER = new EnergyBottlerBlock(
			AbstractBlock.Settings.create()
					.mapColor(MapColor.IRON_GRAY)
					.strength(2.5f)
					.sounds(BlockSoundGroup.METAL)
					.requiresTool()
					.nonOpaque());

	// 能量转变器：SSCA 能量 → Team Reborn Energy(E) 单向转换，右键激活，1:4 最高 128 E/t（jackcooper）
	// luminance：激活态微发光（1.20.1 无 getLuminance 覆写，须走 Settings.luminance(ToIntFunction)）
	public static final Block ENERGY_CONVERTER = new EnergyConverterBlock(
			AbstractBlock.Settings.create()
					.mapColor(MapColor.IRON_GRAY)
					.strength(3.0f)
					.sounds(BlockSoundGroup.COPPER)
					.requiresTool()
					.nonOpaque()
					.luminance(EnergyConverterBlock::luminanceOf));

	// 创造能量储罐：仅创造可拿，接入网络后周期补满所有储罐（jackcooper）
	public static final Block CREATIVE_ENERGY_TANK = new CreativeEnergyTankBlock(
			AbstractBlock.Settings.create()
					.mapColor(MapColor.ORANGE)
					.strength(3.0f)
					.sounds(BlockSoundGroup.COPPER)
					.requiresTool());

	// 药品存储箱：专存能量瓶，支持漏斗互通（jackcooper）
	public static final Block POTION_STORAGE_BOX = new PotionStorageBoxBlock(
			AbstractBlock.Settings.create()
					.mapColor(MapColor.SPRUCE_BROWN)
					.strength(2.0f)
					.sounds(BlockSoundGroup.WOOD));

	// 注魔台：给月尘魔法书充法力 + 升级 + 六芒星装备法阵（jackcooper）
	public static final Block INFUSION_ALTAR = new InfusionAltarBlock(
			AbstractBlock.Settings.create()
					.mapColor(MapColor.PURPLE)
					.strength(2.5f)
					.sounds(BlockSoundGroup.AMETHYST_BLOCK)
					.requiresTool()
					.nonOpaque());

	// 法术研究台：法阵抄写 + 法术学习双页签（jackcooper）
	public static final Block SPELL_RESEARCH_TABLE = new SpellResearchTableBlock(
			AbstractBlock.Settings.create()
					.mapColor(MapColor.BLUE)
					.strength(2.5f)
					.sounds(BlockSoundGroup.WOOD)
					.requiresTool()
					.nonOpaque());

    public static final SoulLanternLightBlock SOUL_LANTERN_LIGHT = new SoulLanternLightBlock();
	public static final Block ORCAFIS_BAIT = new OrcafisBaitBlock();
	public static final OrcafisBedBlock ORCAFIS_BED = new OrcafisBedBlock();
	public static final Block ORCAFIS_HEAD = new OrcafisHeadBlock("orcafis_head");
	public static final Block ORCAFIS_WALL_HEAD = new OrcafisHeadBlock.Wall("orcafis_head");
	public static final Block ORCAFIS_FATHER_HEAD = new OrcafisHeadBlock("orcafis_father_head");
	public static final Block ORCAFIS_FATHER_WALL_HEAD = new OrcafisHeadBlock.Wall("orcafis_father_head");
	public static final FormFigurineBlock FORM_FIGURINE = new FormFigurineBlock();

	public static void init() {
        Registry.register(Registries.BLOCK, new Identifier(NAMESPACE, "soul_lantern_light"), SOUL_LANTERN_LIGHT);
        register("familiar_nest", FAMILIAR_NEST);
		// 口袋空间功能方块（无 BlockItem：创造物品栏不可见、指令调不出、中键取不到）
		Registry.register(Registries.BLOCK, new Identifier(NAMESPACE, "pocket_space_floor"), PocketSpaceBlocks.FLOOR);
		Registry.register(Registries.BLOCK, new Identifier(NAMESPACE, "pocket_space_bedrock_wall"), PocketSpaceBlocks.BEDROCK_WALL);
		Registry.register(Registries.BLOCK, new Identifier(NAMESPACE, "pocket_space_portal"), PocketSpaceBlocks.PORTAL);
		register("web_membrane", WEB_MEMBRANE);
		// 燃烧快、蔓延强（蛛丝易燃；数值对齐草 / 树叶级别）
		FlammableBlockRegistry.getDefaultInstance().add(WEB_MEMBRANE, 60, 100);

		register("energy_extractor", ENERGY_EXTRACTOR);
		register("energy_storage_tank", ENERGY_STORAGE_TANK);
		register("energy_bottler", ENERGY_BOTTLER);
		register("energy_converter", ENERGY_CONVERTER);
		register("potion_storage_box", POTION_STORAGE_BOX);
		register("infusion_altar", INFUSION_ALTAR);
		register("spell_research_table", SPELL_RESEARCH_TABLE);
		// 创造储罐：带附魔光效的 BlockItem（无合成表无其它获取途径，仅创造物品栏可拿）
		{
			Identifier glintId = new Identifier(NAMESPACE, "creative_energy_tank");
			Registry.register(Registries.BLOCK, glintId, CREATIVE_ENERGY_TANK);
			Registry.register(Registries.ITEM, glintId, new BlockItem(CREATIVE_ENERGY_TANK, new Item.Settings()) {
				@Override
				public boolean hasGlint(ItemStack stack) {
					return true; // 附魔光效：创造物品标识
				}
			});
		}
		Registry.register(Registries.BLOCK, new Identifier(NAMESPACE, "orcafis_bait"), ORCAFIS_BAIT);
		Identifier bedId = new Identifier(NAMESPACE, "orcafis_bed");
		Registry.register(Registries.BLOCK, bedId, ORCAFIS_BED);
		Registry.register(Registries.ITEM, bedId, new BlockItem(ORCAFIS_BED, new Item.Settings().maxCount(1)));
		ORCAFIS_BED.registerSleepEvents();
		// 每种头的落地、挂墙摆法共用一个物品。普通个体和母龙沿用原 ID。
		Registry.register(Registries.BLOCK, new Identifier(NAMESPACE, "orcafis_head"), ORCAFIS_HEAD);
		Registry.register(Registries.BLOCK, new Identifier(NAMESPACE, "orcafis_wall_head"), ORCAFIS_WALL_HEAD);
		Registry.register(Registries.BLOCK, new Identifier(NAMESPACE, "orcafis_father_head"), ORCAFIS_FATHER_HEAD);
		Registry.register(Registries.BLOCK, new Identifier(NAMESPACE, "orcafis_father_wall_head"), ORCAFIS_FATHER_WALL_HEAD);
		Registry.register(Registries.BLOCK, new Identifier(NAMESPACE, "form_figurine"), FORM_FIGURINE);
		RegAddonBlockEntities.register();
		// 加入 SSCA 创造物品栏
		ItemGroupEvents.modifyEntriesEvent(
				RegistryKey.of(RegistryKeys.ITEM_GROUP, new Identifier("ssc_addon", "group")))
				.register(entries -> {
					entries.add(FAMILIAR_NEST);
					entries.add(ORCAFIS_BED);
					entries.add(ENERGY_EXTRACTOR);
					entries.add(ENERGY_STORAGE_TANK);
					entries.add(ENERGY_BOTTLER);				entries.add(ENERGY_CONVERTER);					entries.add(POTION_STORAGE_BOX);
					entries.add(INFUSION_ALTAR);
					entries.add(SPELL_RESEARCH_TABLE);
					entries.add(CREATIVE_ENERGY_TANK);
				});
	}

	@Environment(EnvType.CLIENT)
	public static void clientInit() {
		// 贴图含大量真半透明像素（约 40%），用 translucent 层才能正确渲染 alpha 渐变；cutout 会把半透明二值化导致大片「不显示」
		BlockRenderLayerMap.INSTANCE.putBlock(WEB_MEMBRANE, RenderLayer.getTranslucent());
		// 能量储罐无级液面 BER（玻璃内随网络能量比例升降的半透明液体盒）
		EnergyStorageTankRenderer.register();
		// 能量装瓶器动态瓶子 BER（类炼药台：按槽位动态显示空瓶/能量瓶）
		EnergyBottlerRenderer.register();
		// 储药柜动态药水瓶 BER（8 槽装填后在柜内对应位置显示 3D 能量瓶）
		PotionStorageBoxRenderer.register();
		// 口袋空间墙壁完全不可见，不注册墙面渲染器；传送台仍正常渲染。
		PocketPortalRenderer.register();
		OrcafisHeadRenderer.register();
		OrcafisBaitRenderer.register();
		FigurineModels.register(FORM_FIGURINE);
		// 能量系统容器界面注册（汲取器/储罐无 GUI，右键走动作栏）
		HandledScreens.register(
				RegAddonBlockEntities.ENERGY_BOTTLER_SH,
				EnergyBottlerScreen::new);
		HandledScreens.register(
				RegAddonBlockEntities.POTION_STORAGE_BOX_SH,
				PotionStorageBoxScreen::new);
		HandledScreens.register(
				RegAddonBlockEntities.INFUSION_ALTAR_SH,
				InfusionAltarScreen::new);
	}

	private static void register(String path, Block block) {
		Identifier id = new Identifier(NAMESPACE, path);
		Registry.register(Registries.BLOCK, id, block);
		Registry.register(Registries.ITEM, id, new BlockItem(block, new Item.Settings()));
	}
}
