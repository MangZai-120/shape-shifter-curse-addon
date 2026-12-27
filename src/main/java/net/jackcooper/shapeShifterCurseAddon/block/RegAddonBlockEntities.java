package net.jackcooper.shapeShifterCurseAddon.block;

import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.minecraft.block.entity.BlockEntityType;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.resource.featuretoggle.FeatureSet;
import net.minecraft.screen.ScreenHandlerType;
import net.minecraft.util.Identifier;
import net.jackcooper.shapeShifterCurseAddon.screen.EnergyBottlerScreenHandler;
import net.jackcooper.shapeShifterCurseAddon.screen.PotionStorageBoxScreenHandler;
import net.jackcooper.shapeShifterCurseAddon.screen.InfusionAltarScreenHandler;
import net.jackcooper.shapeShifterCurseAddon.screen.SpellResearchTableScreenHandler;
import net.jackcooper.shapeShifterCurseAddon.spell.pocket.PocketSpaceBlocks;
import net.minecraft.util.math.Direction;
import team.reborn.energy.api.EnergyStorage;

/**
 * SSCA 附属方块实体 + 容器类型注册（jackcooper）。
 * 由 {@link RegAddonBlocks#init()} 在方块注册之后调用 {@link #register()}。
 * <p>能量系统四方块：汲取器（无 GUI，右键动作栏显示能量）、储罐（无 GUI）、装瓶器（3 进 3 出 GUI）、
 * 药品存储箱（8 槽 GUI）。
 */
public final class RegAddonBlockEntities {

	private RegAddonBlockEntities() {}

	private static final String NAMESPACE = "ssc_addon";

	public static BlockEntityType<EnergyExtractorBlockEntity> ENERGY_EXTRACTOR_BE;
	public static BlockEntityType<EnergyStorageTankBlockEntity> ENERGY_STORAGE_TANK_BE;
	public static BlockEntityType<EnergyBottlerBlockEntity> ENERGY_BOTTLER_BE;
	public static BlockEntityType<PotionStorageBoxBlockEntity> POTION_STORAGE_BOX_BE;
	public static BlockEntityType<EnergyConverterBlockEntity> ENERGY_CONVERTER_BE;
	public static BlockEntityType<CreativeEnergyTankBlockEntity> CREATIVE_ENERGY_TANK_BE;

	public static ScreenHandlerType<EnergyBottlerScreenHandler> ENERGY_BOTTLER_SH;
	public static ScreenHandlerType<PotionStorageBoxScreenHandler> POTION_STORAGE_BOX_SH;
	public static BlockEntityType<InfusionAltarBlockEntity> INFUSION_ALTAR_BE;
	public static ScreenHandlerType<InfusionAltarScreenHandler> INFUSION_ALTAR_SH;
	public static BlockEntityType<SpellResearchTableBlockEntity> SPELL_RESEARCH_TABLE_BE;
	public static ScreenHandlerType<SpellResearchTableScreenHandler> SPELL_RESEARCH_TABLE_SH;

    public static BlockEntityType<FamiliarNestBlockEntity> FAMILIAR_NEST;
	public static BlockEntityType<OrcafisHeadBlockEntity> ORCAFIS_HEAD;
	public static BlockEntityType<OrcafisBaitBlockEntity> ORCAFIS_BAIT;

	public static void register() {
        PocketSpaceBlocks.VoidWallBlockEntity.TYPE = Registry.register(Registries.BLOCK_ENTITY_TYPE,
                new Identifier(NAMESPACE, "pocket_space_bedrock_wall"),
                FabricBlockEntityTypeBuilder.create(PocketSpaceBlocks.VoidWallBlockEntity::new, PocketSpaceBlocks.BEDROCK_WALL).build());
        PocketSpaceBlocks.PortalBlockEntity.TYPE = Registry.register(Registries.BLOCK_ENTITY_TYPE,
                new Identifier(NAMESPACE, "pocket_space_portal"),
                FabricBlockEntityTypeBuilder.create(PocketSpaceBlocks.PortalBlockEntity::new, PocketSpaceBlocks.PORTAL).build());
        FAMILIAR_NEST = Registry.register(Registries.BLOCK_ENTITY_TYPE, new Identifier(NAMESPACE, "familiar_nest"),
                FabricBlockEntityTypeBuilder.create(FamiliarNestBlockEntity::new, RegAddonBlocks.FAMILIAR_NEST).build());
		ENERGY_EXTRACTOR_BE = Registry.register(
				Registries.BLOCK_ENTITY_TYPE,
				new Identifier(NAMESPACE, "energy_extractor"),
				FabricBlockEntityTypeBuilder.create(EnergyExtractorBlockEntity::new, RegAddonBlocks.ENERGY_EXTRACTOR).build());
		ENERGY_STORAGE_TANK_BE = Registry.register(
				Registries.BLOCK_ENTITY_TYPE,
				new Identifier(NAMESPACE, "energy_storage_tank"),
				FabricBlockEntityTypeBuilder.create(EnergyStorageTankBlockEntity::new, RegAddonBlocks.ENERGY_STORAGE_TANK).build());
		ENERGY_BOTTLER_BE = Registry.register(
				Registries.BLOCK_ENTITY_TYPE,
				new Identifier(NAMESPACE, "energy_bottler"),
				FabricBlockEntityTypeBuilder.create(EnergyBottlerBlockEntity::new, RegAddonBlocks.ENERGY_BOTTLER).build());
		POTION_STORAGE_BOX_BE = Registry.register(
				Registries.BLOCK_ENTITY_TYPE,
				new Identifier(NAMESPACE, "potion_storage_box"),
				FabricBlockEntityTypeBuilder.create(PotionStorageBoxBlockEntity::new, RegAddonBlocks.POTION_STORAGE_BOX).build());
		ENERGY_CONVERTER_BE = Registry.register(
				Registries.BLOCK_ENTITY_TYPE,
				new Identifier(NAMESPACE, "energy_converter"),
				FabricBlockEntityTypeBuilder.create(EnergyConverterBlockEntity::new, RegAddonBlocks.ENERGY_CONVERTER).build());
		// 注册 TB Energy 对外储能：TR 等模组的电缆/机器可经 EnergyStorage.SIDED 拉取电（官方推荐时机：BE 类型创建后）
		EnergyStorage.SIDED.registerForBlockEntity(
				(EnergyConverterBlockEntity be, Direction dir) -> be.getExposedStorage(),
				ENERGY_CONVERTER_BE);
		CREATIVE_ENERGY_TANK_BE = Registry.register(
				Registries.BLOCK_ENTITY_TYPE,
				new Identifier(NAMESPACE, "creative_energy_tank"),
				FabricBlockEntityTypeBuilder.create(CreativeEnergyTankBlockEntity::new, RegAddonBlocks.CREATIVE_ENERGY_TANK).build());

		ENERGY_BOTTLER_SH = new ScreenHandlerType<>(EnergyBottlerScreenHandler::new, FeatureSet.empty());
		POTION_STORAGE_BOX_SH = new ScreenHandlerType<>(PotionStorageBoxScreenHandler::new, FeatureSet.empty());

		INFUSION_ALTAR_BE = Registry.register(
				Registries.BLOCK_ENTITY_TYPE,
				new Identifier(NAMESPACE, "infusion_altar"),
				FabricBlockEntityTypeBuilder.create(InfusionAltarBlockEntity::new, RegAddonBlocks.INFUSION_ALTAR).build());
		INFUSION_ALTAR_SH = new ScreenHandlerType<>(InfusionAltarScreenHandler::new, FeatureSet.empty());

		SPELL_RESEARCH_TABLE_BE = Registry.register(
				Registries.BLOCK_ENTITY_TYPE,
				new Identifier(NAMESPACE, "spell_research_table"),
				FabricBlockEntityTypeBuilder.create(SpellResearchTableBlockEntity::new, RegAddonBlocks.SPELL_RESEARCH_TABLE).build());
		SPELL_RESEARCH_TABLE_SH = new ScreenHandlerType<>(SpellResearchTableScreenHandler::new, FeatureSet.empty());

		ORCAFIS_BAIT = Registry.register(Registries.BLOCK_ENTITY_TYPE, new Identifier(NAMESPACE, "orcafis_bait"),
				FabricBlockEntityTypeBuilder.create(OrcafisBaitBlockEntity::new, RegAddonBlocks.ORCAFIS_BAIT).build());
		ORCAFIS_HEAD = Registry.register(Registries.BLOCK_ENTITY_TYPE, new Identifier(NAMESPACE, "orcafis_head"),
				FabricBlockEntityTypeBuilder.create(OrcafisHeadBlockEntity::new,
						RegAddonBlocks.ORCAFIS_HEAD, RegAddonBlocks.ORCAFIS_WALL_HEAD,
						RegAddonBlocks.ORCAFIS_FATHER_HEAD, RegAddonBlocks.ORCAFIS_FATHER_WALL_HEAD).build());
	}
}
