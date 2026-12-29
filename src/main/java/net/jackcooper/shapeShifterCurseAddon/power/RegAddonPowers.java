package net.jackcooper.shapeShifterCurseAddon.power;

import io.github.apace100.apoli.registry.ApoliRegistries;
import net.jackcooper.shapeShifterCurseAddon.ability.OcelotTrailPower;
import net.minecraft.registry.Registry;

public class RegAddonPowers {
	public static void register() {
		var seedEnergy = SeedEnergyResourcePower.createFactory();
		Registry.register(ApoliRegistries.POWER_FACTORY, seedEnergy.getSerializerId(), seedEnergy);
		SeedEnergyResourcePower.registerEvents();
		var batHunt = BatHuntPower.createFactory();
		Registry.register(ApoliRegistries.POWER_FACTORY, batHunt.getSerializerId(), batHunt);
		var ocelotTrail = OcelotTrailPower.createFactory();
		Registry.register(ApoliRegistries.POWER_FACTORY, ocelotTrail.getSerializerId(), ocelotTrail);
		OcelotTrailPower.registerTracking();
		var takeRoot = BoughTakeRootPower.createFactory();
		Registry.register(ApoliRegistries.POWER_FACTORY, takeRoot.getSerializerId(), takeRoot);
		var waterSpearCraft = WaterSpearCraftPower.createFactory();
		Registry.register(ApoliRegistries.POWER_FACTORY, waterSpearCraft.getSerializerId(), waterSpearCraft);
		var bloodThirst = BloodThirstResourcePower.createFactory();
		Registry.register(ApoliRegistries.POWER_FACTORY, bloodThirst.getSerializerId(), bloodThirst);
		Registry.register(ApoliRegistries.POWER_FACTORY, BeaconActivePower.FACTORY_ID, BeaconActivePower.createFactory());
		Registry.register(ApoliRegistries.POWER_FACTORY, BlueFireRingVisualPower.createFactory().getSerializerId(), BlueFireRingVisualPower.createFactory());
		Registry.register(ApoliRegistries.POWER_FACTORY, ConditionalManaAttributePower.createFactory().getSerializerId(), ConditionalManaAttributePower.createFactory());
		Registry.register(ApoliRegistries.POWER_FACTORY, FamiliarSkillPower.createFactory().getSerializerId(), FamiliarSkillPower.createFactory());
		var familiarManaShield = FamiliarManaShieldPower.factory();
		Registry.register(ApoliRegistries.POWER_FACTORY, familiarManaShield.getSerializerId(), familiarManaShield);
		Registry.register(ApoliRegistries.POWER_FACTORY, TrueInvisibilityAbilityPower.createFactory().getSerializerId(), TrueInvisibilityAbilityPower.createFactory());
		Registry.register(ApoliRegistries.POWER_FACTORY, TrueInvisibilityDashAbilityPower.createFactory().getSerializerId(), TrueInvisibilityDashAbilityPower.createFactory());
		Registry.register(ApoliRegistries.POWER_FACTORY, MistFormAbilityPower.createFactory().getSerializerId(), MistFormAbilityPower.createFactory());
		Registry.register(ApoliRegistries.POWER_FACTORY, BatSonicWaveAbilityPower.createFactory().getSerializerId(), BatSonicWaveAbilityPower.createFactory());
		Registry.register(ApoliRegistries.POWER_FACTORY, ParasiticFruitSeedPower.createFactory().getSerializerId(), ParasiticFruitSeedPower.createFactory());
		Registry.register(ApoliRegistries.POWER_FACTORY, ParasiticSporeBombPower.createFactory().getSerializerId(), ParasiticSporeBombPower.createFactory());
		Registry.register(ApoliRegistries.POWER_FACTORY, FruitBatPlantGrowthPower.createFactory().getSerializerId(), FruitBatPlantGrowthPower.createFactory());
		Registry.register(ApoliRegistries.POWER_FACTORY, SnowFoxSpFormSpeedPower.createFactory().getSerializerId(), SnowFoxSpFormSpeedPower.createFactory());
		Registry.register(ApoliRegistries.POWER_FACTORY, EffectEfficiencyReductionPower.createFactory().getSerializerId(), EffectEfficiencyReductionPower.createFactory());
		Registry.register(ApoliRegistries.POWER_FACTORY, FailAwareActiveSelfPower.createFactory().getSerializerId(), FailAwareActiveSelfPower.createFactory());
	}
}
