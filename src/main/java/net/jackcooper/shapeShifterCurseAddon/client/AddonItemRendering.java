package net.jackcooper.shapeShifterCurseAddon.client;

import net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback;
import net.fabricmc.fabric.api.client.rendering.v1.ColorProviderRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.TooltipComponentCallback;
import net.jackcooper.shapeShifterCurseAddon.SscAddon;
import net.jackcooper.shapeShifterCurseAddon.item.RegAddonItems;
import net.jackcooper.shapeShifterCurseAddon.client.tooltip.AddonTooltipFormatter;
import net.jackcooper.shapeShifterCurseAddon.client.tooltip.SpellIconTooltipComponent;
import net.jackcooper.shapeShifterCurseAddon.item.InfiniteEnergyPotionItem;
import net.jackcooper.shapeShifterCurseAddon.item.MagicScrollItem;
import net.jackcooper.shapeShifterCurseAddon.item.MoonDustReliefItem;
import net.jackcooper.shapeShifterCurseAddon.item.PotionTestTubes;
import net.jackcooper.shapeShifterCurseAddon.spell.FormationData;
import net.jackcooper.shapeShifterCurseAddon.spell.FormationElement;
import net.jackcooper.shapeShifterCurseAddon.spell.ScrollData;
import net.jackcooper.shapeShifterCurseAddon.spell.Spell;
import net.jackcooper.shapeShifterCurseAddon.util.RenderContextTracker;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.item.ClampedModelPredicateProvider;
import net.minecraft.client.item.CompassAnglePredicateProvider;
import net.jackcooper.shapeShifterCurseAddon.item.SoulCompassItem;
import net.minecraft.client.item.ModelPredicateProviderRegistry;
import net.minecraft.client.resource.language.I18n;
import net.minecraft.item.SpawnEggItem;
import net.minecraft.item.Item;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.potion.PotionUtil;
import net.minecraft.registry.Registries;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;
import net.minecraft.world.World;
import net.onixary.shapeShifterCurseFabric.items.accessory.AccessoryItem;

import java.util.List;

final class AddonItemRendering {
	private AddonItemRendering() {}

	static void registerPotionColors() {
		ColorProviderRegistry.ITEM.register((stack, tint) -> {
			if (tint != 0) return -1;
			return stack.hasNbt() && stack.getNbt().contains("CustomPotionColor")
					? PotionUtil.getColor(stack) : MoonDustReliefItem.COLOR;
		}, MoonDustReliefItem.VIAL, MoonDustReliefItem.BOTTLE, MoonDustReliefItem.SPLASH);
		ColorProviderRegistry.ITEM.register((stack, tint) -> tint == 0 ? PotionUtil.getColor(stack) : -1,
				PotionTestTubes.FILLED);
	}

	static void registerTooltips() {
		ItemTooltipCallback.EVENT.register((stack, context, lines) -> {
			if (stack.getItem() == RegAddonItems.CORAL_BALL) {
				addSplitTooltip(lines, "item.ssc_addon.coral_ball.tooltip");
			}
			if (stack.getTooltipData().filter(MagicScrollItem.SpellIconTooltipData.class::isInstance).isPresent()
					&& !lines.isEmpty()) {
				var client = MinecraftClient.getInstance();
				SpellIconTooltipComponent.formatTooltip(client.textRenderer, lines, client.getWindow().getScaledWidth());
			} else if (stack.getItem() instanceof AccessoryItem
					|| "ssc_addon".equals(Registries.ITEM.getId(stack.getItem()).getNamespace())) {
				var client = MinecraftClient.getInstance();
				AddonTooltipFormatter.wrap(client.textRenderer, lines, client.getWindow().getScaledWidth());
			}
		});
		TooltipComponentCallback.EVENT.register(data -> data instanceof MagicScrollItem.SpellIconTooltipData iconData
				? new SpellIconTooltipComponent(iconData.texture())
				: null);
	}

	private static void addSplitTooltip(List<Text> lines, String key) {
		if (I18n.hasTranslation(key)) {
			String translated = I18n.translate(key);
			for (String line : translated.split("\n")) {
				lines.add(Text.literal(line).formatted(Formatting.GRAY));
			}
		}
	}

	private static void registerTailWeaponRenderers() {
        if (!FabricLoader.getInstance().isModLoaded("accessories")) return;
        // Accessories otherwise draws a second copy of the item on the belt of every form.
        try {
            var registry = Class.forName("io.wispforest.accessories.api.client.AccessoriesRendererRegistry");
            var hideBelt = registry.getMethod("registerNoRenderer", Item.class);
            for (var spear : RegAddonItems.TAIL_BLADES) hideBelt.invoke(null, spear);
            hideBelt.invoke(null, RegAddonItems.METEOR_HAMMER);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Could not register SSCA tail weapons with AccessoriesRendererRegistry", e);
        }
    }

    static void registerModelsAndColors() {
        registerTailWeaponRenderers();
        ModelPredicateProviderRegistry.register(RegAddonItems.SOUL_COMPASS, new Identifier("angle"),
                new CompassAnglePredicateProvider((world, stack, holder) -> SoulCompassItem.target(stack, holder)));
		ColorProviderRegistry.ITEM.register(
				(stack, tintIndex) -> ((SpawnEggItem) stack.getItem()).getColor(tintIndex),
				SscAddon.WITCH_FAMILIAR_SPAWN_EGG
		);

		ColorProviderRegistry.ITEM.register(
				(stack, tintIndex) -> tintIndex == 0 ? 0x4A403A : 0xFFFFFF,
				RegAddonItems.WITHER_POTION, RegAddonItems.WITHER_POTION_SPLASH, RegAddonItems.WITHER_POTION_LINGERING
		);

		// HUD 和背包中的水矛使用平面图标，即使该物品正在手中蓄力。
		ModelPredicateProviderRegistry.register(RegAddonItems.WATER_SPEAR, new Identifier("ssc_addon", "held"), (stack, world, entity, seed) ->
				RenderContextTracker.isGuiContext() ? 0.0F :
				(entity != null && (entity.getMainHandStack() == stack || entity.getOffHandStack() == stack) ? 1.0F : 0.0F)
		);

		ModelPredicateProviderRegistry.register(RegAddonItems.WATER_SPEAR, new Identifier("ssc_addon", "throwing"), (stack, world, entity, seed) ->
				RenderContextTracker.isGuiContext() ? 0.0F :
				(entity != null && entity.isUsingItem() && entity.getActiveItem() == stack ? 1.0F : 0.0F)
		);

		ClampedModelPredicateProvider infiniteEnergyEmptyPredicate = (stack, world, entity, seed) -> {
			World activeWorld = world != null ? world : (entity != null ? entity.getWorld() : null);
			if (activeWorld != null) {
				return InfiniteEnergyPotionItem.isRecharging(stack, activeWorld) ? 1.0F : 0.0F;
			}
			return InfiniteEnergyPotionItem.isEmptyByNbt(stack) ? 1.0F : 0.0F;
		};
		ModelPredicateProviderRegistry.register(RegAddonItems.INFINITE_ENERGY_POTION, new Identifier("ssc_addon", "empty"), infiniteEnergyEmptyPredicate);
		ModelPredicateProviderRegistry.register(RegAddonItems.INFINITE_ENERGY_POTION_SPLASH, new Identifier("ssc_addon", "empty"), infiniteEnergyEmptyPredicate);
		ModelPredicateProviderRegistry.register(RegAddonItems.INFINITE_ENERGY_POTION_LINGERING, new Identifier("ssc_addon", "empty"), infiniteEnergyEmptyPredicate);

		ModelPredicateProviderRegistry.register(RegAddonItems.FORMATION, new Identifier("ssc_addon", "universal"),
				(stack, world, entity, seed) ->
						FormationData.getElement(stack) == FormationElement.UNIVERSAL ? 1.0F : 0.0F);

		ColorProviderRegistry.ITEM.register(
				(stack, tintIndex) -> {
					if (tintIndex != 1) {
						return 0xFFFFFF; // layer0 纸体不染色
					}
					return formationTint(FormationData.getElement(stack));
				},
				RegAddonItems.FORMATION
		);
		ColorProviderRegistry.ITEM.register(
				(stack, tintIndex) -> {
					if (tintIndex != 1) {
						return 0xFFFFFF; // layer0 纸体不染色
					}
					Spell spell = ScrollData.getSpell(stack);
					if (spell == null) {
						return 0xB8B8B8; // 空白卷轴：灰白图案
					}
					return formationTint(FormationElement.byId(spell.getConfig().element));
				},
				RegAddonItems.MAGIC_SCROLL, RegAddonItems.SPELL_FORMATION
		);
	}

	private static int formationTint(FormationElement element) {
		return element == null ? 0xB8B8B8 : element.color;
	}
}
