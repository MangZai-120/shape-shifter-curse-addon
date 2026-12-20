package net.jackcooper.shapeShifterCurseAddon.recipe;

import net.minecraft.recipe.RecipeSerializer;
import net.minecraft.recipe.SpecialRecipeSerializer;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.util.Identifier;
import net.onixary.shapeShifterCurseFabric.recipes.altar.AltarShapedRecipe;

public final class RegAddonRecipeSerializers {
	private RegAddonRecipeSerializers() {}

	public static final RecipeSerializer<RefillMoisturizerRecipe> REFILL_MOISTURIZER_SERIALIZER =
			new SpecialRecipeSerializer<>(RefillMoisturizerRecipe::new);
	public static final RecipeSerializer<UpgradeMoisturizerRecipe> UPGRADE_MOISTURIZER_SERIALIZER =
			new SpecialRecipeSerializer<>(UpgradeMoisturizerRecipe::new);
	public static final RecipeSerializer<UpgradeMoisturizerRecipe> MOISTURIZER_TO_2 =
			new SpecialRecipeSerializer<>((id, category) -> new UpgradeMoisturizerRecipe(id, category, 1));
	public static final RecipeSerializer<UpgradeMoisturizerRecipe> MOISTURIZER_TO_3 =
			new SpecialRecipeSerializer<>((id, category) -> new UpgradeMoisturizerRecipe(id, category, 2));
	public static final RecipeSerializer<ReloadSnowballLauncherRecipe> RELOAD_SNOWBALL_LAUNCHER_SERIALIZER =
			new SpecialRecipeSerializer<>(ReloadSnowballLauncherRecipe::new);
	public static final RecipeSerializer<BlizzardTankRechargeRecipe> BLIZZARD_TANK_RECHARGE_SERIALIZER =
			new SpecialRecipeSerializer<>(BlizzardTankRechargeRecipe::new);
	public static final RecipeSerializer<SpUpgradeRecipe> SP_UPGRADE_SERIALIZER =
			new SpecialRecipeSerializer<>(SpUpgradeRecipe::new);
	public static final RecipeSerializer<AltarShapedRecipe> MOON_RING_ALTAR = new MoonRingAltarRecipe.Serializer();
	public static final RecipeSerializer<InfiniteEnergyPotionRecipe> INFINITE_ENERGY_POTION_SERIALIZER =
			new SpecialRecipeSerializer<>(InfiniteEnergyPotionRecipe::new);
	// 毒液腺体合成（8蜘蛛眼夹剧毒药水，特殊配方按药水 NBT 匹配三级剧毒）
	public static final RecipeSerializer<VenomGlandRecipe> VENOM_GLAND_SERIALIZER =
			new SpecialRecipeSerializer<>(VenomGlandRecipe::new);

    public static final RecipeSerializer<FamiliarSoulRecipe> SOUL_COMPASS =
            new SpecialRecipeSerializer<>((id, category) -> new FamiliarSoulRecipe(id, category, false));
    public static final RecipeSerializer<FamiliarSoulRecipe> FAMILIAR_MEATBALL =
            new SpecialRecipeSerializer<>((id, category) -> new FamiliarSoulRecipe(id, category, true));

	public static void register() {
        register("soul_compass", SOUL_COMPASS);
        register("familiar_meatball", FAMILIAR_MEATBALL);
		register("refill_moisturizer", REFILL_MOISTURIZER_SERIALIZER);
		register("upgrade_moisturizer", UPGRADE_MOISTURIZER_SERIALIZER);
		register("upgrade_moisturizer_to_2", MOISTURIZER_TO_2);
		register("upgrade_moisturizer_to_3", MOISTURIZER_TO_3);
		register("reload_snowball_launcher", RELOAD_SNOWBALL_LAUNCHER_SERIALIZER);
		register("blizzard_tank_recharge", BLIZZARD_TANK_RECHARGE_SERIALIZER);
		register("sp_upgrade_crafting", SP_UPGRADE_SERIALIZER);
		register("moon_ring_altar", MOON_RING_ALTAR);
		register("infinite_energy_potion_crafting", INFINITE_ENERGY_POTION_SERIALIZER);
		register("venom_gland_crafting", VENOM_GLAND_SERIALIZER);
		Registry.register(Registries.RECIPE_SERIALIZER, new Identifier("ssc_addon", "test_tube_filling"), TestTubeFillingRecipe.SERIALIZER);
	}

	private static void register(String id, RecipeSerializer<?> serializer) {
		Registry.register(Registries.RECIPE_SERIALIZER, new Identifier("ssc_addon", id), serializer);
	}
}
