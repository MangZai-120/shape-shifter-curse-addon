package net.jackcooper.shapeShifterCurseAddon.client;

import net.jackcooper.shapeShifterCurseAddon.client.screen.OrcafisFamilyScreen;

import net.jackcooper.shapeShifterCurseAddon.client.renderer.BloodSplash;
import net.jackcooper.shapeShifterCurseAddon.client.renderer.OrcafisEggRenderer;
import net.jackcooper.shapeShifterCurseAddon.client.renderer.BatVisuals;
import net.jackcooper.shapeShifterCurseAddon.client.renderer.OcelotTrailRenderer;
import net.jackcooper.shapeShifterCurseAddon.client.renderer.StompVisuals;
import net.jackcooper.shapeShifterCurseAddon.client.renderer.DreamSpiritVisuals;
import net.jackcooper.shapeShifterCurseAddon.client.renderer.SandClient;
import net.jackcooper.shapeShifterCurseAddon.client.renderer.JudgeClient;
import net.jackcooper.shapeShifterCurseAddon.client.renderer.PrismClient;

import io.github.apace100.apoli.ApoliClient;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.particle.v1.ParticleFactoryRegistry;
import net.jackcooper.shapeShifterCurseAddon.particle.client.FamiliarSpiritMote;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.jackcooper.shapeShifterCurseAddon.SscAddon;
import net.jackcooper.shapeShifterCurseAddon.balance.BalanceIntegration;
import net.jackcooper.shapeShifterCurseAddon.balance.SscBalanceSchema;
import net.jackcooper.shapeShifterCurseAddon.block.RegAddonBlockEntities;
import net.jackcooper.shapeShifterCurseAddon.block.RegAddonBlocks;
import net.jackcooper.shapeShifterCurseAddon.client.colorpicker.ColorPreviewTextures;
import net.jackcooper.shapeShifterCurseAddon.client.evolution.EvolutionArtwork;
import net.jackcooper.shapeShifterCurseAddon.client.evolution.EvolutionBookHook;
import net.jackcooper.shapeShifterCurseAddon.client.screen.FormSkillsScreen;
import net.jackcooper.shapeShifterCurseAddon.client.evolution.SscaStartBookHook;
import net.jackcooper.shapeShifterCurseAddon.client.hud.SkillCooldownBarRenderer;
import net.jackcooper.shapeShifterCurseAddon.client.hud.SnowMantleBar;
import net.jackcooper.shapeShifterCurseAddon.client.mana.MancianimaResistanceBar;
import net.jackcooper.shapeShifterCurseAddon.client.mana.SimpleResourceBarRenderer;
import net.jackcooper.shapeShifterCurseAddon.client.mana.SnowFoxSPManaBar;
import net.jackcooper.shapeShifterCurseAddon.client.particle.FirstPersonParticles;
import net.jackcooper.shapeShifterCurseAddon.client.renderer.AddonEntityRenderers;
import net.jackcooper.shapeShifterCurseAddon.client.renderer.AllaySkinColor;
import net.jackcooper.shapeShifterCurseAddon.client.renderer.AnomalyBadgeRenderer;
import net.jackcooper.shapeShifterCurseAddon.client.renderer.CurseMarkIconRenderer;
import net.jackcooper.shapeShifterCurseAddon.client.renderer.DomainRenderer;
import net.jackcooper.shapeShifterCurseAddon.client.renderer.ExplosionRenderer;
import net.jackcooper.shapeShifterCurseAddon.client.renderer.FrozenShellRenderer;
import net.jackcooper.shapeShifterCurseAddon.client.renderer.TidalTetherBeamRenderer;
import net.jackcooper.shapeShifterCurseAddon.client.screen.BarPositionEditorScreen;
import net.jackcooper.shapeShifterCurseAddon.client.screen.PotionBagScreen;
import net.jackcooper.shapeShifterCurseAddon.client.screen.SpellResearchTableScreen;
import net.jackcooper.shapeShifterCurseAddon.client.screen.SpellbookScreen;
import net.jackcooper.shapeShifterCurseAddon.client.sound.OrcafisWallSound;
import net.jackcooper.shapeShifterCurseAddon.client.sound.SoulLanternAmbience;
import net.jackcooper.shapeShifterCurseAddon.client.tutorial.FormTutorialClient;
import net.jackcooper.shapeShifterCurseAddon.compat.DualAccessoryEquipment;
import net.jackcooper.shapeShifterCurseAddon.compat.OptionalAccessoryBridges;
import net.jackcooper.shapeShifterCurseAddon.particle.client.InwardIceParticle;
import net.jackcooper.shapeShifterCurseAddon.spell.DomainManager;
import net.minecraft.client.gui.screen.ingame.HandledScreens;
import net.jackcooper.shapeShifterCurseAddon.util.FormIdentifiers;
import net.onixary.shapeShifterCurseFabric.player_form.RegPlayerForms;
import net.onixary.shapeShifterCurseFabric.render.tech.SpiderTPEHR;
import net.onixary.shapeShifterCurseFabric.render.tech.ThirdPersonExtraHandItemRender;
import net.onixary.shapeShifterCurseFabric.render.tech.ThirdPersonExtraHandItemRender.TPEHRData;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class SscAddonClient implements ClientModInitializer {
	public static final String CATEGORY = "key.categories.ssc_addon";
	private static final Logger LOGGER = LoggerFactory.getLogger(SscAddonClient.class);

	@Override
	public void onInitializeClient() {
		DeerGuardWalk.register();
		BoughClient.register();
		OrcafisWallSound.register();
		OrcafisBabyAnimation.register();
		OrcafisBabyEffects.register();
		OrcafisFamilyScreen.register();
		WorldRenderEvents.AFTER_ENTITIES.register(OrcafisBabyDebugRenderer::render);
		SoulLanternAmbience.register();
		AbilityVisualLifecycle.onDisconnect((handler, client) -> DualAccessoryEquipment.clearCache());
		ClientLifecycleEvents.CLIENT_STARTED.register(client -> {
			OptionalAccessoryBridges.register();
			SscPerkClientData.register();
			ThirdPersonExtraHandItemRender.register(RegPlayerForms.getPlayerForm(FormIdentifiers.UPGRADE_SPIDER),
					new TPEHRData(player -> true, new SpiderTPEHR()));
		});

		ColorPreviewTextures.register();
		AllaySkinColor.init();
		EvolutionArtwork.init();
		NetworkCompatibilityClient.init();
		SscForceSneakClient.register();
		MoistureWaterRecoveryClient.register();
		AbyssalExtinguishClient.register();
		FormationResearchClient.register();
		SustainedVisualClient.init();
		ParametricVisualClient.init();
		FrozenShellRenderer.init();
		FrozenAnimationState.init();
		AnomalyClient.init();
		WrathMarkClient.init();
		BanishmentClient.register();
		DeathDomainOutlineClient.register();
		DeerPerkClient.register();
		WorldRenderEvents.AFTER_ENTITIES.register(AnomalyBadgeRenderer::render);
		FirstPersonParticles.init();
		CountdownClient.init();
		SkillCooldownClient.init();
		BalanceIntegration.initClient(SscBalanceSchema.create());
		RegAddonBlocks.clientInit();
		FigurineBoxModels.register();
		FigurineRevealFocus.register();

		DomainManager.clientBoundaryCheck = DomainRenderer::blocksCrossBoundaryClient;

		ParticleFactoryRegistry.getInstance().register(SscAddon.INWARD_ICE_PARTICLE, InwardIceParticle.Factory::new);
		FamiliarSpiritMote.register();

		registerPowerKeys();

		AddonClientPackets.registerDisconnectCleanup();
		AddonClientPackets.registerJukebox();
		ClientInteractionPrediction.register();
		AddonClientPackets.registerTidalTether();
		WorldRenderEvents.AFTER_ENTITIES.register(TidalTetherBeamRenderer::render);
		WorldRenderEvents.AFTER_ENTITIES.register(CurseMarkIconRenderer::render);

		AddonClientPackets.registerSpiderSwing();

		try {
			MancianimaCrosshairTracker.register();
		} catch (Throwable t) {
			LOGGER.error("[SSC_ADDON] CrosshairTracker register failed", t);
		}
		AddonClientPackets.registerEvolutionResult();
		PlayerAppearanceSync.register();

		AddonClientPackets.registerMarks();
		AddonClientPackets.registerAbilityStates();
		FrostSpikeChargeClientState.register();
		AbilityVisualLifecycle.register();

		AddonClientPackets.registerScreenAndDebugPackets();
		FamiliarClient.register();
		FamiliarSoulSound.register();

		AddonItemRendering.registerTooltips();
		AddonEntityRenderers.register();
		SeedEnergyHudRenderer.register();
		NineLivesHudRenderer.register();
		AddonItemRendering.registerModelsAndColors();

		HudRenderCallback.EVENT.register(BloodSplash::draw);
		HudRenderCallback.EVENT.register(OrcafisEggRenderer::hud);
		HudRenderCallback.EVENT.register(new SnowFoxSPManaBar());
		HudRenderCallback.EVENT.register(FrostThornBar::render);
		HudRenderCallback.EVENT.register(SnowMantleBar::render);
		HudRenderCallback.EVENT.register(SimpleResourceBarRenderer.fixed(
				"form_allay_sp_mana_resource", "allay_sp_mana_bar"));
		HudRenderCallback.EVENT.register(SimpleResourceBarRenderer.fixed(
				"form_anubis_wolf_sp_soul_energy", "anubis_wolf_sp_soul_bar"));
		HudRenderCallback.EVENT.register(new SkillCooldownBarRenderer());
		HudRenderCallback.EVENT.register(new MancianimaResistanceBar());
		HudRenderCallback.EVENT.register(SimpleResourceBarRenderer.fixed(
				"form_bat_desmodus_blood_resource", "bat_desmodus_blood_bar"));

		MancianimaTeleportClient.register();
		MancianimaPrimaryClient.register();
		MancianimaSunsetClient.register();

		HandledScreens.register(SscAddon.POTION_BAG_SCREEN_HANDLER, PotionBagScreen::new);
		HandledScreens.register(SscAddon.SPELLBOOK_SCREEN_HANDLER, SpellbookScreen::new);
		HandledScreens.register(RegAddonBlockEntities.SPELL_RESEARCH_TABLE_SH, SpellResearchTableScreen::new);

		PlayDeadEndClient.register();

		ClientTickEvents.END_CLIENT_TICK.register(SheepFormCameraController::tick);

		VortexChargeClient.register();
		SpellcastKeybindings.register();
		SpellcastClient.register();
		SpellbookStatusClient.init();
		ClientTickCache.register();
		CastingVisualState.register();
		DomainRenderer.register();
		ExplosionRenderer.register();
		DeathFinaleClient.register();
		FinalityClient.register();
		SpiderMoonWeaverWebClient.register();
		ParasiticFruitClient.register();
		FrostSpikeClient.register();
		JumpKillClient.register();
		VenomSkillClient.register();
		SpiderMoonWeaverDoubleJumpClient.register();
		SpiderMoonWeaverSwingClient.register();
		WorldRenderEvents.AFTER_ENTITIES.register(SpiderMoonWeaverSwingRenderer::render);
		JumpKillSilkClient.register();
		WorldRenderEvents.AFTER_ENTITIES.register(JumpKillSilkClient::render);
		SpiderMoonWeaverAnimDebugHud.register();
		AxolotlSprintKeyClient.register();
		WebHighlightClient.register();
		DreamVeilRenderer.register();
		NightmareFearClient.register();
		ClientTickEvents.END_CLIENT_TICK.register(NightmareFearClient::tick);
		UpgradeAxolotlSkillClient.register();
		SnowFoxEvolutionClient.register();
		WindSpiritClawClient.register();
		WindDashClient.register();
        SlotMemoryInput.register();
        TideClient.register();
        PrismClient.register();
        JudgeClient.register();
        SandClient.register();
        BatVisuals.register();
        OcelotTrailRenderer.register();
        StompImpactParticle.register();
        StompVisuals.register();
        DreamSpiritVisuals.register();
        FruitGardenClient.register();
        MoonSilkClient.register();
        WindFieldClient.register();
        NovaRescueClient.register();
		FluorescentKeyClient.register();
		ClientAxolotlEntities.register();

		EvolutionBookHook.register();
		FormSkillsScreen.register();
        FamiliarMemoryInput.register();
        SnowMemoryInput.register();
        SnowBladeParticles.register();
		FormTutorialClient.register();
		SscaStartBookHook.register();
		BarPositionEditorScreen.registerEntry();
	}

	private static void registerPowerKeys() {
		try {
			SscAddonKeybindings.register();
			// 使用 SSC 的键位对象，让同一个 G 键同时供 SSC 与附属的能力查询。
			ApoliClient.registerPowerKeybinding("key.ssc_addon.sp_primary", SscAddonKeybindings.getPrimaryKey());
			ApoliClient.registerPowerKeybinding("key.ssc_addon.sp_secondary", SscAddonKeybindings.getSecondaryKey());
		} catch (Throwable t) {
			LOGGER.error("[SSC_ADDON] CRITICAL: Failed to register client keybindings - SP skills will not work on this client!", t);
		}
	}
}
