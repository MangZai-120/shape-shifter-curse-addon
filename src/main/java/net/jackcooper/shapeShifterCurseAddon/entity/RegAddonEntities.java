package net.jackcooper.shapeShifterCurseAddon.entity;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricEntityTypeBuilder;
import net.minecraft.entity.EntityDimensions;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.SpawnGroup;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.tag.TagKey;
import net.minecraft.util.Identifier;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;

/**
 * SSCA 附属实体注册（jackcooper 署名）。主类 onInitialize 调用 {@link #init()} 触发类加载完成注册。
 */
public final class RegAddonEntities {

	private RegAddonEntities() {}

	public static final TagKey<EntityType<?>> PULL_IMMUNE =
			TagKey.of(RegistryKeys.ENTITY_TYPE, new Identifier("ssc_addon", "pull_immune"));

	public static final EntityType<OrcafisEntity> ORCAFIS = Registry.register(
			Registries.ENTITY_TYPE, new Identifier("ssc_addon", "orcafis"),
			FabricEntityTypeBuilder.<OrcafisEntity>create(SpawnGroup.CREATURE, OrcafisEntity::new)
					.dimensions(EntityDimensions.fixed(2.4f, 5.8f)).trackRangeChunks(12).build());

	public static final EntityType<OrcafisRockEntity> ORCAFIS_ROCK = Registry.register(
			Registries.ENTITY_TYPE, new Identifier("ssc_addon", "orcafis_rock"),
			FabricEntityTypeBuilder.<OrcafisRockEntity>create(SpawnGroup.MISC, OrcafisRockEntity::new)
					.dimensions(EntityDimensions.fixed(1.6f,1.2f)).trackedUpdateRate(1).trackRangeChunks(8).build());

	public static final EntityType<SnowFoxShellEntity> SNOW_FOX_SHELL = Registry.register(
			Registries.ENTITY_TYPE, new Identifier("ssc_addon", "snow_fox_shell"),
			FabricEntityTypeBuilder.<SnowFoxShellEntity>create(SpawnGroup.MISC, SnowFoxShellEntity::new)
					.dimensions(EntityDimensions.fixed(.1f,.1f)).trackRangeChunks(12).trackedUpdateRate(1)
					.disableSaving().disableSummon().build());

	public static final EntityType<OrcafisPartEntity> ORCAFIS_PART = Registry.register(
			Registries.ENTITY_TYPE, new Identifier("ssc_addon", "orcafis_part"),
			FabricEntityTypeBuilder.<OrcafisPartEntity>create(SpawnGroup.MISC, OrcafisPartEntity::new)
					.dimensions(EntityDimensions.fixed(.1f,.1f)).trackRangeChunks(12).trackedUpdateRate(1)
					.disableSaving().disableSummon().build());

	/** 月织蛛「搭路模式」蛛丝弹：命中方块走附属移植版搭路（网膜让位），其余行为同原版 WebBullet。 */
	public static final EntityType<BridgeWebBullet> BRIDGE_WEB_BULLET = Registry.register(
			Registries.ENTITY_TYPE,
			new Identifier("ssc_addon", "bridge_web_bullet"),
			FabricEntityTypeBuilder.<BridgeWebBullet>create(SpawnGroup.MISC, BridgeWebBullet::new)
					.dimensions(EntityDimensions.fixed(0.5f, 0.5f))
					.trackRangeChunks(10)
					.trackedUpdateRate(1)
					.build());

	/** 月织蛛「攻击模式」蓄力蛛丝弹：命中方块 / 实体后按蓄力档在半径内贴面铺减速蛛网（web_membrane）。 */
	public static final EntityType<WebMembraneBullet> WEB_MEMBRANE_BULLET = Registry.register(
			Registries.ENTITY_TYPE,
			new Identifier("ssc_addon", "web_membrane_bullet"),
			FabricEntityTypeBuilder.<WebMembraneBullet>create(SpawnGroup.MISC, WebMembraneBullet::new)
					.dimensions(EntityDimensions.fixed(0.5f, 0.5f))
					.trackRangeChunks(10)
					.trackedUpdateRate(1)
					.build());

	/** 月织蛛「蛛丝荡漾」次技能飞弹：抛物线飞行，命中方块→摆荡 / 命中生物→tether 拖拽 / miss→落地消失。 */
	public static final EntityType<SpiderSwingBullet> SPIDER_SWING_BULLET = Registry.register(
			Registries.ENTITY_TYPE,
			new Identifier("ssc_addon", "spider_swing_bullet"),
			FabricEntityTypeBuilder.<SpiderSwingBullet>create(SpawnGroup.MISC, SpiderSwingBullet::new)
					.dimensions(EntityDimensions.fixed(0.4f, 0.4f))
					.trackRangeChunks(10)
					.trackedUpdateRate(1)
					.build());

	public static void init() {
		OrcafisSounds.init();
		FabricDefaultAttributeRegistry.register(ORCAFIS, OrcafisEntity.attributes());
		ServerLifecycleEvents.SERVER_STARTING.register(server -> OrcafisCollisionRig.prepare());
	}
}
