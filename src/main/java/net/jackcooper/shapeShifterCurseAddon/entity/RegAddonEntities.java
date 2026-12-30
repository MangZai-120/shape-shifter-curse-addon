package net.jackcooper.shapeShifterCurseAddon.entity;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricEntityTypeBuilder;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.Entity;
import net.jackcooper.shapeShifterCurseAddon.spell.spells.FrostWallSpell;
import net.jackcooper.shapeShifterCurseAddon.item.WaterSpearEntity;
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

	public static final EntityType<FrostBallEntity> FROST_BALL_ENTITY =
			registerEntity("frost_ball", SpawnGroup.MISC, FrostBallEntity::new, 0.25f, 0.25f, 64, 10);
	public static final EntityType<SpellFrostSpikeEntity> SPELL_FROST_SPIKE_ENTITY =
			registerEntity("spell_frost_spike", SpawnGroup.MISC, SpellFrostSpikeEntity::new, 0.25f, 0.25f, 64, 10);
	public static final EntityType<SpellFireBoltEntity> SPELL_FIRE_BOLT_ENTITY =
			registerEntity("spell_fire_bolt", SpawnGroup.MISC, SpellFireBoltEntity::new, 0.25f, 0.25f, 64, 10);
	public static final EntityType<SpellMeteorEntity> SPELL_METEOR_ENTITY =
			registerEntity("spell_meteor", SpawnGroup.MISC, SpellMeteorEntity::new, 0.5f, 0.5f, 64, 10);
	public static final EntityType<SpellMoonlightArrowEntity> SPELL_MOONLIGHT_ARROW_ENTITY =
			registerEntity("spell_moonlight_arrow", SpawnGroup.MISC, SpellMoonlightArrowEntity::new, 0.25f, 0.25f, 64, 10);
	public static final EntityType<SpellCurseMarkEntity> SPELL_CURSE_MARK_ENTITY =
			registerEntity("spell_curse_mark", SpawnGroup.MISC, SpellCurseMarkEntity::new, 0.25f, 0.25f, 64, 10);
	public static final EntityType<BeepSheepEntity> BEEP_SHEEP_ENTITY =
			registerEntity("beep_sheep", SpawnGroup.MISC, BeepSheepEntity::new, 0.25f, 0.25f, 64, 10);
	public static final EntityType<LunarSpiritEntity> LUNAR_SPIRIT_ENTITY =
			registerEntity("lunar_spirit", SpawnGroup.MISC, LunarSpiritEntity::new, 0.4f, 0.6f, 64, 1);
	public static final EntityType<LunarSpiritBoltEntity> LUNAR_SPIRIT_BOLT_ENTITY =
			registerEntity("lunar_spirit_bolt", SpawnGroup.MISC, LunarSpiritBoltEntity::new, 0.2f, 0.2f, 64, 10);
	public static final EntityType<ThrownWaterSpearEntity> THROWN_WATER_SPEAR_ENTITY =
			registerEntity("thrown_water_spear", SpawnGroup.MISC, ThrownWaterSpearEntity::new, 0.4f, 0.4f, 64, 10);
	public static final EntityType<FrostThornEntity> FROST_THORN_ENTITY =
			registerEntity("frost_thorn", SpawnGroup.MISC, FrostThornEntity::new, 0.3f, 0.3f, 128, 1);
	public static final EntityType<FrostArrayEntity> FROST_ARRAY_ENTITY =
			registerEntity("frost_array", SpawnGroup.MISC, FrostArrayEntity::new, 0.3f, 0.3f, 64, 1);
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
    public static final EntityType<DreamOrbEntity> DREAM_ORB = Registry.register(
            Registries.ENTITY_TYPE, new Identifier("ssc_addon", "dream_orb"),
            FabricEntityTypeBuilder.<DreamOrbEntity>create(SpawnGroup.MISC, DreamOrbEntity::new)
                    .dimensions(EntityDimensions.fixed(.7f, .7f)).trackedUpdateRate(1).trackRangeChunks(4)
                    .disableSaving().disableSummon().build());
    public static final EntityType<InfectionSporeBombEntity> INFECTION_SPORE_BOMB_ENTITY =
			registerEntity("infection_spore_bomb", SpawnGroup.MISC, InfectionSporeBombEntity::new, 0.25f, 0.25f, 64, 10);
	public static final EntityType<ParasiticSeedProjectile> PARASITIC_SEED_ENTITY =
			registerEntity("parasitic_seed", SpawnGroup.MISC, ParasiticSeedProjectile::new, 0.25f, 0.25f, 64, 10);
	public static final EntityType<FrostStormEntity> FROST_STORM_ENTITY =
			registerEntity("frost_storm", SpawnGroup.MISC, FrostStormEntity::new, 1.0f, 2.0f, 64, 10);
	public static final EntityType<TidalOrbEntity> TIDAL_ORB_ENTITY =
			registerEntity("tidal_orb", SpawnGroup.MISC, TidalOrbEntity::new, 0.5f, 0.5f, 64, 1);
	public static final EntityType<LaserBeamEntity> LASER_BEAM_ENTITY =
			registerEntity("laser_beam", SpawnGroup.MISC, LaserBeamEntity::new, 0.5f, 0.5f, 96, 1);
	public static final EntityType<WaterSpearEntity> WATER_SPEAR_ENTITY =
			registerEntity("water_spear", SpawnGroup.MISC, WaterSpearEntity::new, 0.5f, 0.5f, 4, 20);
    public static final EntityType<MistDeerEntity> MIST_DEER =
            registerEntity("mist_deer", SpawnGroup.MISC, MistDeerEntity::new, 0.6f, 1.7f, 64, 2);
	public static final EntityType<GhostCatEntity> GHOST_CAT_ENTITY =
			registerEntity("ghost_cat", SpawnGroup.MISC, GhostCatEntity::new, 0.6f, 0.8f, 6, 2);
	public static final EntityType<AllayFriendMarkerEntity> FRIEND_MARKER_ENTITY_TYPE =
			registerEntity("friend_marker", SpawnGroup.MISC, AllayFriendMarkerEntity::new, 0.25f, 0.25f, 4, 10);
	public static final EntityType<AllayClearMarkerEntity> CLEAR_MARKER_ENTITY_TYPE =
			registerEntity("clear_friend_marker", SpawnGroup.MISC, AllayClearMarkerEntity::new, 0.25f, 0.25f, 4, 10);
    public static final EntityType<FamiliarSoulEntity> FAMILIAR_SOUL_ENTITY =
            registerEntity("familiar_spirit", SpawnGroup.MISC, FamiliarSoulEntity::new, 0.55f, 0.55f, 64, 1);
	public static final EntityType<WitchFamiliarEntity> WITCH_FAMILIAR_ENTITY =
			registerEntity("witch_familiar", SpawnGroup.MONSTER, WitchFamiliarEntity::new, 0.5f, 0.7f, 64, 3);
	public static final EntityType<TamedFamiliarEntity> TAMED_FAMILIAR_ENTITY =
			registerEntity("tamed_familiar", SpawnGroup.CREATURE, TamedFamiliarEntity::new, 0.5f, 0.7f, 64, 3);
	public static final EntityType<AxolotlShifterEntity> AXOLOTL_SHIFTER_ENTITY =
			registerEntity("axolotl_shifter", SpawnGroup.AXOLOTLS, AxolotlShifterEntity::new, 0.6f, 1.8f, 64, 3);

	public static void init() {
		OrcafisSounds.init();
		Registry.register(Registries.ENTITY_TYPE, new Identifier("ssc_addon", "spell_returning_moon"), SpellBolts.RETURNING_MOON);
		Registry.register(Registries.ENTITY_TYPE, new Identifier("ssc_addon", "spell_light_eater"), SpellBolts.LIGHT_EATER);
		Registry.register(Registries.ENTITY_TYPE, new Identifier("ssc_addon", "frost_wall_pillar"), FrostWallSpell.PILLAR);
		Registry.register(Registries.ENTITY_TYPE, StoneGolemEntity.ID, StoneGolemEntity.TYPE);
		registerAttributes();
		ServerLifecycleEvents.SERVER_STARTING.register(server -> OrcafisCollisionRig.prepare());
	}

	public static void registerAttributes() {
		FabricDefaultAttributeRegistry.register(ORCAFIS, OrcafisEntity.attributes());
		FabricDefaultAttributeRegistry.register(WITCH_FAMILIAR_ENTITY, WitchFamiliarEntity.createWitchFamiliarAttributes());
		FabricDefaultAttributeRegistry.register(TAMED_FAMILIAR_ENTITY, WitchFamiliarEntity.createWitchFamiliarAttributes());
		FabricDefaultAttributeRegistry.register(AXOLOTL_SHIFTER_ENTITY, AxolotlShifterEntity.createAxolotlShifterAttributes());
        FabricDefaultAttributeRegistry.register(MIST_DEER, MistDeerEntity.createMobAttributes());
		FabricDefaultAttributeRegistry.register(GHOST_CAT_ENTITY, GhostCatEntity.createGhostCatAttributes());
		FabricDefaultAttributeRegistry.register(SOUL_LANTERN_ENTITY, SoulLanternEntity.attributes());
		FabricDefaultAttributeRegistry.register(FRUIT_TURRET, FruitTurret.attributes());
		FabricDefaultAttributeRegistry.register(BRAIN_FRUIT_ENTITY, BrainFruitEntity.attributes());
		FabricDefaultAttributeRegistry.register(LUNAR_SPIRIT_ENTITY, LunarSpiritEntity.createLunarSpiritAttributes());
		FabricDefaultAttributeRegistry.register(StoneGolemEntity.TYPE, MobEntity.createMobAttributes()
				.add(EntityAttributes.GENERIC_MAX_HEALTH, 30)
				.add(EntityAttributes.GENERIC_ATTACK_DAMAGE, 4)
				.add(EntityAttributes.GENERIC_KNOCKBACK_RESISTANCE, 0.8)
				.add(EntityAttributes.GENERIC_MOVEMENT_SPEED, 0.3)
				.add(EntityAttributes.GENERIC_FOLLOW_RANGE, 24));
	}

	private static <T extends Entity> EntityType<T> registerEntity(String id, SpawnGroup group,
			EntityType.EntityFactory<T> factory, float width, float height, int trackRange, int updateRate) {
		return Registry.register(Registries.ENTITY_TYPE, new Identifier("ssc_addon", id),
				FabricEntityTypeBuilder.<T>create(group, factory)
						.dimensions(EntityDimensions.fixed(width, height))
						.trackRangeBlocks(trackRange).trackedUpdateRate(updateRate)
						.build());
	}
}
