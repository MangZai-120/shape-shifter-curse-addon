package net.jackcooper.shapeShifterCurseAddon.client.renderer;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.jackcooper.shapeShifterCurseAddon.SscAddon;
import net.jackcooper.shapeShifterCurseAddon.client.FrostWallClient;
import net.jackcooper.shapeShifterCurseAddon.client.SheepFormClientHooks;
import net.jackcooper.shapeShifterCurseAddon.client.StoneGolemClient;
import net.jackcooper.shapeShifterCurseAddon.entity.BeepSheepEntity;
import net.jackcooper.shapeShifterCurseAddon.entity.RegAddonEntities;
import net.jackcooper.shapeShifterCurseAddon.entity.SpellBolts;
import net.jackcooper.shapeShifterCurseAddon.entity.SpellCurseMarkEntity;
import net.jackcooper.shapeShifterCurseAddon.entity.SpellFireBoltEntity;
import net.jackcooper.shapeShifterCurseAddon.entity.SpellMeteorEntity;
import net.jackcooper.shapeShifterCurseAddon.entity.StoneGolemEntity;
import net.jackcooper.shapeShifterCurseAddon.spell.spells.FrostWallSpell;
import net.minecraft.client.render.entity.EmptyEntityRenderer;
import net.minecraft.client.render.entity.FlyingItemEntityRenderer;

public final class AddonEntityRenderers {
	private AddonEntityRenderers() {}

	public static void register() {
        EntityRendererRegistry.register(SscAddon.FAMILIAR_SOUL_ENTITY, FamiliarSpiritRenderer::new);
        ClientPlayConnectionEvents.JOIN.register((handler, sender, client) -> {
            FamiliarSpiritRenderer.prepareAnimation(client);
            FruitTurretRenderer.prepareAnimations(client);
            BrainFruitRenderer.prepareAnimations(client);
        });
		EntityRendererRegistry.register(SscAddon.WATER_SPEAR_ENTITY, WaterSpearEntityRenderer::new);

		EntityRendererRegistry.register(SscAddon.FROST_BALL_ENTITY, FlyingItemEntityRenderer::new);
		EntityRendererRegistry.register(SscAddon.SPELL_FROST_SPIKE_ENTITY, SpellFrostSpikeRenderer::new);
		EntityRendererRegistry.register(SscAddon.SPELL_FIRE_BOLT_ENTITY, ctx -> new FlyingItemEntityRenderer<SpellFireBoltEntity>(ctx, 1F, true));
		EntityRendererRegistry.register(SscAddon.SPELL_METEOR_ENTITY, ctx -> new FlyingItemEntityRenderer<SpellMeteorEntity>(ctx, 2F, true));
		EntityRendererRegistry.register(SscAddon.THROWN_WATER_SPEAR_ENTITY, ThrownWaterSpearEntityRenderer::new);
		EntityRendererRegistry.register(SscAddon.FROST_THORN_ENTITY, FrostThornEntityRenderer::new);
		EntityRendererRegistry.register(SscAddon.FROST_ARRAY_ENTITY, FrostArrayRenderer::new);
		EntityRendererRegistry.register(SscAddon.FROST_STORM_ENTITY, EmptyEntityRenderer::new);
        EntityRendererRegistry.register(SscAddon.GUARDIAN_FOXFIRE_ENTITY, GuardianFoxfireRenderer::new);
        EntityRendererRegistry.register(SscAddon.SOUL_LANTERN_ENTITY, SoulLanternRenderer::new);
        EntityRendererRegistry.register(SscAddon.BRAIN_FRUIT_ENTITY, BrainFruitRenderer::new);
        BrainFruitRenderer.registerItemRenderer();
		EntityRendererRegistry.register(SscAddon.FOX_FIREBALL_ENTITY, ctx -> new FlyingItemEntityRenderer<>(ctx, 1F, true));
		EntityRendererRegistry.register(SscAddon.FRIEND_MARKER_ENTITY_TYPE, FlyingItemEntityRenderer::new);
		EntityRendererRegistry.register(SscAddon.CLEAR_MARKER_ENTITY_TYPE, FlyingItemEntityRenderer::new);
		EntityRendererRegistry.register(SscAddon.FRUIT_TURRET, FruitTurretRenderer::new);
        EntityRendererRegistry.register(SscAddon.FRUIT_SHOT, FruitShotRenderer::new);
        ThrownFangRenderer.registerModel();
        EntityRendererRegistry.register(SscAddon.THROWN_FANG, ThrownFangRenderer::new);
        EntityRendererRegistry.register(SscAddon.BLOOD_ORB, BloodOrbRenderer::new);
        EntityRendererRegistry.register(RegAddonEntities.DREAM_ORB, DreamOrbRenderer::new);
        EntityRendererRegistry.register(SscAddon.INFECTION_SPORE_BOMB_ENTITY, FlyingItemEntityRenderer::new);
		EntityRendererRegistry.register(SscAddon.PARASITIC_SEED_ENTITY, FlyingItemEntityRenderer::new);
		EntityRendererRegistry.register(SscAddon.WITCH_FAMILIAR_ENTITY, WitchFamiliarRenderer::new);
		EntityRendererRegistry.register(SscAddon.TAMED_FAMILIAR_ENTITY, WitchFamiliarRenderer::new);
		EntityRendererRegistry.register(SscAddon.AXOLOTL_SHIFTER_ENTITY, AxolotlShifterRenderer::new);
		EntityRendererRegistry.register(SscAddon.TIDAL_ORB_ENTITY, TidalOrbRenderer::new);
		EntityRendererRegistry.register(SscAddon.LASER_BEAM_ENTITY, FluorescentLaserRenderer::new);
		EntityRendererRegistry.register(RegAddonEntities.BRIDGE_WEB_BULLET, FlyingItemEntityRenderer::new);
		EntityRendererRegistry.register(RegAddonEntities.ORCAFIS, OrcafisRenderer::new);
		EntityRendererRegistry.register(RegAddonEntities.ORCAFIS_PART, EmptyEntityRenderer::new);
		EntityRendererRegistry.register(RegAddonEntities.SNOW_FOX_SHELL, EmptyEntityRenderer::new);
		EntityRendererRegistry.register(RegAddonEntities.ORCAFIS_ROCK, OrcafisRockRenderer::new);
		EntityRendererRegistry.register(RegAddonEntities.WEB_MEMBRANE_BULLET, FlyingItemEntityRenderer::new);
		EntityRendererRegistry.register(RegAddonEntities.SPIDER_SWING_BULLET, FlyingItemEntityRenderer::new);
        EntityRendererRegistry.register(RegAddonEntities.MIST_DEER, MistDeerRenderer::new);
		EntityRendererRegistry.register(SscAddon.GHOST_CAT_ENTITY, GhostCatRenderer::new);
		EntityRendererRegistry.register(SscAddon.SPELL_MOONLIGHT_ARROW_ENTITY, MoonlightArrowRenderer::new);
		EntityRendererRegistry.register(SscAddon.SPELL_CURSE_MARK_ENTITY, ctx -> new FlyingItemEntityRenderer<SpellCurseMarkEntity>(ctx, 0.75F, true));
		EntityRendererRegistry.register(SscAddon.LUNAR_SPIRIT_ENTITY, LunarSpiritRenderer::new);
		EntityRendererRegistry.register(SscAddon.LUNAR_SPIRIT_BOLT_ENTITY, LunarSpiritBoltRenderer::new);
		// 羊和羊毛模型依赖已烘焙的模型层，在渲染器工厂取得上下文后初始化。
		EntityRendererRegistry.register(SscAddon.BEEP_SHEEP_ENTITY, ctx -> {
			SheepFormClientHooks.init(ctx);
			return new FlyingItemEntityRenderer<BeepSheepEntity>(ctx, 0.75F, true);
		});
		EntityRendererRegistry.register(FrostWallSpell.PILLAR, FrostWallClient::createRenderer);
		EntityRendererRegistry.register(SpellBolts.RETURNING_MOON, SpellBoltRenderer::new);
		EntityRendererRegistry.register(SpellBolts.LIGHT_EATER, SpellBoltRenderer::new);
		EntityRendererRegistry.register(StoneGolemEntity.TYPE, StoneGolemClient::new);
	}
}
