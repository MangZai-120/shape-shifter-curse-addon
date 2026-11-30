package net.jackcooper.shapeShifterCurseAddon.item;

import net.jackcooper.shapeShifterCurseAddon.SscAddon;
import net.jackcooper.shapeShifterCurseAddon.block.RegAddonBlocks;
import net.jackcooper.shapeShifterCurseAddon.spell.FormationData;
import net.jackcooper.shapeShifterCurseAddon.spell.FormationElement;
import net.jackcooper.shapeShifterCurseAddon.spell.ScrollData;
import net.jackcooper.shapeShifterCurseAddon.spell.Spell;
import net.jackcooper.shapeShifterCurseAddon.spell.SpellRegistry;
import net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroup;
import net.minecraft.item.ItemGroup;
import net.minecraft.item.ItemStack;
import net.minecraft.text.Text;

public final class AddonItemGroups {
	private AddonItemGroups() {}

	public static ItemGroup general() {
		return FabricItemGroup.builder()
				.displayName(Text.translatable("itemGroup.ssc_addon.group"))
				.icon(() -> new ItemStack(SscAddon.SP_UPGRADE_THING))
				.entries(AddonItemGroups::addGeneralItems)
				.build();
	}

	public static ItemGroup spells() {
		return FabricItemGroup.builder()
				.displayName(Text.translatable("itemGroup.ssc_addon.spells"))
				.icon(() -> new ItemStack(SscAddon.BLANK_FORMATION_PAPER))
				.entries(AddonItemGroups::addSpellItems)
				.build();
	}

	private static void addGeneralItems(ItemGroup.DisplayContext context, ItemGroup.Entries entries) {
		entries.add(SscAddon.SP_UPGRADE_THING);
		entries.add(SscAddon.INSTINCT_ANCHOR);
		entries.add(SscAddon.INSTINCT_RELEASE);
		entries.add(SscAddon.MOON_DUST_SPELLBOOK);
		entries.add(SscAddon.FORMATION_INK_NORMAL);
		entries.add(SscAddon.FORMATION_INK_ICE);
		entries.add(SscAddon.FORMATION_INK_FIRE);
		entries.add(SscAddon.FORMATION_INK_LUNAR);
		entries.add(SscAddon.FORMATION_INK_CURSE);
		entries.add(SscAddon.FORMATION_INK_SUMMON);
		entries.add(SscAddon.FORMATION_INK_VOID);
		entries.add(SscAddon.FORMATION_INK_SPACE);
		entries.add(SscAddon.BLANK_FORMATION_PAPER);
		entries.add(SscAddon.EVOLUTION_STONE);
		entries.add(SscAddon.PSIONIC_ORB);
		entries.add(SscAddon.LIFESAVING_CAT_TAIL);
		entries.add(SscAddon.PHANTOM_BELL);
		entries.add(SscAddon.FROST_AMULET);
		entries.add(SscAddon.BLUE_FIRE_AMULET);
		entries.add(SscAddon.INVISIBILITY_CLOAK);
		entries.add(SscAddon.PORTABLE_MOISTURIZER);
		entries.add(SscAddon.PORTABLE_FRIDGE);
		entries.add(SscAddon.SNOWBALL_LAUNCHER);
		entries.add(SscAddon.WATER_SPEAR);
		entries.add(SscAddon.CORAL_BALL);
		entries.add(SscAddon.ACTIVE_CORAL_NECKLACE);
		entries.add(SscAddon.SEA_CRYSTAL_PENDANT);
		entries.add(SscAddon.WIND_SPIRIT_STAMINA_NECKLACE);
		entries.add(SscAddon.NOVA_REVIVE_NECKLACE);
		entries.add(SscAddon.ANUBIS_CRYSTAL);
		entries.add(SscAddon.ANKH_STONE);
		entries.add(SscAddon.BINDING_ANKLET);
		entries.add(SscAddon.EROSION_SAND_PRISM);
		entries.add(SscAddon.WITHERED_SAND_RING);
		entries.add(SscAddon.NIGHTMARE_RING);
		entries.add(SscAddon.FROST_SPINE_COLLAR);
		entries.add(SscAddon.VENOM_GLAND);
		entries.add(SscAddon.BLOOD_GARNET);
		entries.add(SscAddon.BLOODLUST_RING);
		entries.add(SscAddon.HUMUS_RING);
		entries.add(SscAddon.TWIN_POD);
		entries.add(SscAddon.ALLAY_HEAL_WAND);
		entries.add(SscAddon.ALLAY_JUKEBOX);
		entries.add(SscAddon.MUSIC_DISC_SHAPE_SHIFTERS_DREAM);
		entries.add(SscAddon.FRIEND_MARKER);
		entries.add(SscAddon.CLEAR_FRIEND_MARKER);
		entries.add(SscAddon.WITCH_FAMILIAR_SPAWN_EGG);
		entries.add(SscAddon.AXOLOTL_SHIFTER_SPAWN_EGG);
		entries.add(SscAddon.ORCAFIS_SPAWN_EGG);
		entries.add(SscAddon.INFINITE_ENERGY_POTION);
		entries.add(SscAddon.INFINITE_ENERGY_POTION_SPLASH);
		entries.add(SscAddon.INFINITE_ENERGY_POTION_LINGERING);
		entries.add(SscAddon.UNIVERSAL_ENERGY_POTION);
		entries.add(SscAddon.UNIVERSAL_ENERGY_POTION_SPLASH);
		entries.add(SscAddon.UNIVERSAL_ENERGY_POTION_LINGERING);
		entries.add(SscAddon.WITHER_POTION);
		entries.add(SscAddon.WITHER_POTION_SPLASH);
		entries.add(SscAddon.WITHER_POTION_LINGERING);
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
