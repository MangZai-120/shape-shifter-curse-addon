package net.jackcooper.shapeShifterCurseAddon.item;

import net.jackcooper.shapeShifterCurseAddon.SscAddon;
import net.jackcooper.shapeShifterCurseAddon.block.RegAddonBlocks;
import net.jackcooper.shapeShifterCurseAddon.spell.FormationData;
import net.jackcooper.shapeShifterCurseAddon.spell.FormationElement;
import net.jackcooper.shapeShifterCurseAddon.spell.ScrollData;
import net.jackcooper.shapeShifterCurseAddon.spell.Spell;
import net.jackcooper.shapeShifterCurseAddon.spell.SpellRegistry;
import net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroup;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.minecraft.item.ItemGroup;
import net.minecraft.item.ItemGroups;
import net.minecraft.item.ItemStack;
import net.minecraft.text.Text;

public final class AddonItemGroups {
	private AddonItemGroups() {}

	static void registerOrcafisSpawnEgg() {
		ItemGroupEvents.modifyEntriesEvent(ItemGroups.SPAWN_EGGS).register(entries -> entries.add(SscAddon.ORCAFIS_SPAWN_EGG));
	}

	public static ItemGroup general() {
		return FabricItemGroup.builder()
				.displayName(Text.translatable("itemGroup.ssc_addon.group"))
				.icon(() -> new ItemStack(RegAddonItems.SP_UPGRADE_THING))
				.entries(AddonItemGroups::addGeneralItems)
				.build();
	}

	public static ItemGroup spells() {
		return FabricItemGroup.builder()
				.displayName(Text.translatable("itemGroup.ssc_addon.spells"))
				.icon(() -> new ItemStack(RegAddonItems.BLANK_FORMATION_PAPER))
				.entries(AddonItemGroups::addSpellItems)
				.build();
	}

	private static void addGeneralItems(ItemGroup.DisplayContext context, ItemGroup.Entries entries) {
		entries.add(RegAddonItems.SP_UPGRADE_THING);
		entries.add(RegAddonItems.INSTINCT_ANCHOR);
		entries.add(RegAddonItems.INSTINCT_RELEASE);
		entries.add(RegAddonItems.MOON_DUST_SPELLBOOK);
		entries.add(RegAddonItems.FORMATION_INK_NORMAL);
		entries.add(RegAddonItems.FORMATION_INK_ICE);
		entries.add(RegAddonItems.FORMATION_INK_FIRE);
		entries.add(RegAddonItems.FORMATION_INK_LUNAR);
		entries.add(RegAddonItems.FORMATION_INK_CURSE);
		entries.add(RegAddonItems.FORMATION_INK_SUMMON);
		entries.add(RegAddonItems.FORMATION_INK_VOID);
		entries.add(RegAddonItems.FORMATION_INK_SPACE);
		entries.add(RegAddonItems.BLANK_FORMATION_PAPER);
		entries.add(RegAddonItems.EVOLUTION_STONE);
		entries.add(RegAddonItems.FORM_MEMORY_SHARD);
		entries.add(RegAddonItems.EVOLUTION_MEMORY_STONE);
		entries.add(RegAddonItems.MOONMARROW_MEMORY_RING);
		entries.add(RegAddonItems.PSIONIC_ORB);
		entries.add(RegAddonItems.LIFESAVING_CAT_TAIL);
		entries.add(RegAddonItems.PHANTOM_BELL);
		entries.add(RegAddonItems.FROST_AMULET);
		entries.add(RegAddonItems.BLUE_FIRE_AMULET);
		entries.add(RegAddonItems.INVISIBILITY_CLOAK);
		entries.add(RegAddonItems.PORTABLE_MOISTURIZER);
		entries.add(RegAddonItems.PORTABLE_FRIDGE);
		entries.add(RegAddonItems.SNOWBALL_LAUNCHER);
		entries.add(RegAddonItems.WATER_SPEAR);
		RegAddonItems.TAIL_BLADES.forEach(entries::add);
		entries.add(RegAddonItems.METEOR_HAMMER);
		entries.add(RegAddonItems.CORAL_BALL);
		entries.add(RegAddonItems.ACTIVE_CORAL_NECKLACE);
		entries.add(RegAddonItems.SEA_CRYSTAL_PENDANT);
		entries.add(RegAddonItems.WIND_SPIRIT_STAMINA_NECKLACE);
		entries.add(RegAddonItems.NOVA_REVIVE_NECKLACE);
		entries.add(RegAddonItems.ANUBIS_CRYSTAL);
		entries.add(RegAddonItems.ANKH_STONE);
		entries.add(RegAddonItems.BINDING_ANKLET);
		entries.add(RegAddonItems.EROSION_SAND_PRISM);
		entries.add(RegAddonItems.WITHERED_SAND_RING);
		entries.add(RegAddonItems.NIGHTMARE_RING);
		entries.add(RegAddonItems.FROST_SPINE_COLLAR);
		entries.add(RegAddonItems.VENOM_GLAND);
		entries.add(RegAddonItems.MISTBOUND_BELL);
		entries.add(RegAddonItems.FROSTTRAIL_RING);
		entries.add(RegAddonItems.FIRST_RAIN_AMBER);
		entries.add(RegAddonItems.ROOTGUARD_RING);
		entries.add(RegAddonItems.TIDEBREATH_PENDANT);
		entries.add(RegAddonItems.WAVECHASER_RING);
		entries.add(RegAddonItems.BLOOD_GARNET);
		entries.add(RegAddonItems.BLOODLUST_RING);
		entries.add(RegAddonItems.HUMUS_RING);
		entries.add(RegAddonItems.TWIN_POD);
		entries.add(RegAddonItems.ALLAY_HEAL_WAND);
		entries.add(RegAddonItems.ALLAY_JUKEBOX);
		entries.add(RegAddonItems.MUSIC_DISC_SHAPE_SHIFTERS_DREAM);
		entries.add(RegAddonItems.FRIEND_MARKER);
		entries.add(RegAddonItems.CLEAR_FRIEND_MARKER);
		entries.add(SscAddon.WITCH_FAMILIAR_SPAWN_EGG);
		entries.add(SscAddon.AXOLOTL_SHIFTER_SPAWN_EGG);
		entries.add(SscAddon.ORCAFIS_SPAWN_EGG);
		entries.add(RegAddonItems.ORCAFIS_BAIT);
		entries.add(RegAddonItems.ORCAFIS_HEART);
		entries.add(RegAddonItems.ORCAFIS_EGG);
		entries.add(RegAddonItems.ORCAFIS_SPINE);
		entries.add(RegAddonItems.ORCAFIS_MEAT);
		entries.add(RegAddonItems.COOKED_ORCAFIS_MEAT);
		entries.add(RegAddonItems.ORCAFIS_SCALE);
		entries.add(RegAddonItems.ORCAFIS_SCALE_UPGRADE_TEMPLATE);
		entries.add(RegAddonItems.ORCAFIS_HEAD);
		entries.add(RegAddonItems.ORCAFIS_FATHER_HEAD);
		entries.add(RegAddonItems.ORCAFIS_SCALE_HELMET);
		entries.add(RegAddonItems.ORCAFIS_SCALE_CHESTPLATE);
		entries.add(RegAddonItems.ORCAFIS_SCALE_LEGGINGS);
		entries.add(RegAddonItems.ORCAFIS_SCALE_BOOTS);
		entries.add(RegAddonItems.INFINITE_ENERGY_POTION);
		entries.add(RegAddonItems.INFINITE_ENERGY_POTION_SPLASH);
		entries.add(RegAddonItems.INFINITE_ENERGY_POTION_LINGERING);
		entries.add(RegAddonItems.UNIVERSAL_ENERGY_POTION);
		entries.add(RegAddonItems.UNIVERSAL_ENERGY_POTION_SPLASH);
		entries.add(RegAddonItems.UNIVERSAL_ENERGY_POTION_LINGERING);
		entries.add(RegAddonItems.WITHER_POTION);
		entries.add(RegAddonItems.WITHER_POTION_SPLASH);
		entries.add(RegAddonItems.WITHER_POTION_LINGERING);
		entries.add(RegAddonBlocks.WEB_MEMBRANE);
	}

	private static void addSpellItems(ItemGroup.DisplayContext context, ItemGroup.Entries entries) {
		entries.add(PotionTestTubes.EMPTY);
		ItemStack moonTube = PotionTestTubes.divide(new ItemStack(MoonDustReliefItem.BOTTLE));
		moonTube.setCount(1);
		entries.add(moonTube);
		entries.add(MoonDustReliefItem.BOTTLE);
		entries.add(MoonDustReliefItem.SPLASH);

		for (Spell spell : SpellRegistry.all()) {
			for (int level = 1; level <= spell.getMaxLevel(); level++) {
				entries.add(ScrollData.create(spell.getId().getPath(), level));
			}
		}

		for (FormationElement element : FormationElement.values()) {
			if (element == FormationElement.UNIVERSAL) {
				addFormationLevels(entries, element, FormationData.VARIANT_REGEN);
				addFormationLevels(entries, element, FormationData.VARIANT_MANA);
				addFormationLevels(entries, element, FormationData.VARIANT_EXP);
				addFormationLevels(entries, element, FormationData.VARIANT_RECOVERY);
			} else {
				addFormationLevels(entries, element, null);
			}
		}
	}

	private static void addFormationLevels(ItemGroup.Entries entries, FormationElement element, String variant) {
		for (int level = 1; level <= FormationData.MAX_FORMATION_LEVEL; level++) {
			entries.add(FormationData.create(element, level, variant));
		}
	}
}
