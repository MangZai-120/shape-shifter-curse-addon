package net.jackcooper.shapeShifterCurseAddon;

import net.minecraft.client.resource.language.I18n;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.*;
import net.minecraft.world.World;
import net.onixary.shapeShifterCurseFabric.player_form.IForm;
import net.onixary.shapeShifterCurseFabric.data.StaticParams;
import net.onixary.shapeShifterCurseFabric.player_form.RegPlayerForms;
import net.onixary.shapeShifterCurseFabric.player_form.utils.TransformManager;
import net.jackcooper.shapeShifterCurseAddon.evolution.EvolutionManager;
import net.jackcooper.shapeShifterCurseAddon.util.AdvancementUtils;
import net.jackcooper.shapeShifterCurseAddon.util.FormUtils;
import net.jackcooper.shapeShifterCurseAddon.util.FormIdentifiers;
import java.util.List;
import java.util.Map;
import net.minecraft.client.item.TooltipContext;
import org.jetbrains.annotations.Nullable;

public class EvolutionStoneItem extends Item {
	private static final Map<Identifier, Identifier> TARGETS = Map.ofEntries(
			Map.entry(new Identifier("shape-shifter-curse", "feral_cat_sp"), FormIdentifiers.WILD_CAT_SP),
			Map.entry(new Identifier("shape-shifter-curse", "snow_fox_3"), FormIdentifiers.SNOW_FOX_SP),
			Map.entry(FormIdentifiers.UPGRADE_SNOW_FOX, FormIdentifiers.SNOW_FOX_SP),
			Map.entry(new Identifier("shape-shifter-curse", "allay_sp"), FormIdentifiers.ALLAY_SP),
			Map.entry(FormIdentifiers.FALLEN_ALLAY_SP, FormIdentifiers.DREAM_SPIRIT),
			Map.entry(new Identifier("shape-shifter-curse", "anubis_wolf_3"), FormIdentifiers.GOLDEN_SANDSTORM_SP),
			Map.entry(FormIdentifiers.UPGRADE_ANUBIS_WOLF, FormIdentifiers.GOLDEN_SANDSTORM_SP),
			Map.entry(new Identifier("shape-shifter-curse", "familiar_fox_3"), FormIdentifiers.FAMILIAR_FOX_MANCIANIMA),
			Map.entry(FormIdentifiers.UPGRADE_FAMILIAR_FOX, FormIdentifiers.FAMILIAR_FOX_MANCIANIMA),
			Map.entry(new Identifier("shape-shifter-curse", "bat_3"), FormIdentifiers.BAT_PARASITIC_FRUIT),
			Map.entry(FormIdentifiers.UPGRADE_BAT, FormIdentifiers.BAT_PARASITIC_FRUIT),
			Map.entry(new Identifier("shape-shifter-curse", "axolotl_3"), FormIdentifiers.AXOLOTL_FLUORESCENT),
			Map.entry(FormIdentifiers.UPGRADE_AXOLOTL, FormIdentifiers.AXOLOTL_FLUORESCENT),
			Map.entry(new Identifier("shape-shifter-curse", "ocelot_3"), FormIdentifiers.OCELOT_NOVA),
			Map.entry(FormIdentifiers.UPGRADE_OCELOT, FormIdentifiers.OCELOT_NOVA),
			Map.entry(FormIdentifiers.UPGRADE_SIKA_DEER, FormIdentifiers.CROWNWOOD),
			Map.entry(FormIdentifiers.SIKA_DEER, FormIdentifiers.CROWNWOOD),
			Map.entry(new Identifier("shape-shifter-curse", "spider_3"), FormIdentifiers.SPIDER_SALTICIDAE),
			Map.entry(FormIdentifiers.UPGRADE_SPIDER, FormIdentifiers.SPIDER_SALTICIDAE));

	public static boolean isTarget(@Nullable Identifier form) {
		return form != null && TARGETS.containsValue(form);
	}


	public EvolutionStoneItem(Settings settings) {
		super(settings);
	}

	@Override
	public UseAction getUseAction(ItemStack stack) {
		return UseAction.BOW;
	}

	@Override
	public int getMaxUseTime(ItemStack stack) {
		return 32;
	}

	@Override
	public TypedActionResult<ItemStack> use(World world, PlayerEntity user, Hand hand) {
		user.setCurrentHand(hand);
		return TypedActionResult.consume(user.getStackInHand(hand));
	}

	@Override
	public ItemStack finishUsing(ItemStack stack, World world, LivingEntity user) {
		if (!world.isClient && user instanceof PlayerEntity player) {
			Identifier playerFormID = FormUtils.getCurrentFormId(player);

			Identifier targetFormId = playerFormID == null ? null : TARGETS.get(playerFormID);
			if (targetFormId != null) {
				// 在开始变身和扣除进化石前检查对应目标。
				if (player instanceof ServerPlayerEntity spStone
						&& !EvolutionManager.canEvolveTo(spStone, targetFormId)) {
					player.sendMessage(Text.translatable("message.ssc_addon.evolution.fail.branches_locked").formatted(Formatting.RED, Formatting.ITALIC), false);
					world.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.BLOCK_FIRE_EXTINGUISH, SoundCategory.PLAYERS, 1.0F, 1.0F);
					return stack;
				}
				IForm formBase = RegPlayerForms.getPlayerForm(targetFormId);
				if (formBase != null) {
					// 带黑屏淡入淡出动画变身（startTransform），STUN 在动画期间定身
					if (!TransformManager.startTransform(player, formBase, null)) return stack;
					// 变身演出（黑屏淡入 IN + 淡出 OUT，共 160 tick）期间定身玩家，避免演出过程中走动
					player.addStatusEffect(new StatusEffectInstance(SscAddon.STUN,
							StaticParams.TRANSFORM_FX_DURATION_IN + StaticParams.TRANSFORM_FX_DURATION_OUT, 0, false, false, false));
					player.sendMessage(Text.translatable("message.ssc_addon.evolution_stone.success").formatted(Formatting.GREEN, Formatting.BOLD), false);
					if (FormIdentifiers.ALLAY_SP.equals(targetFormId))
						player.sendMessage(Text.translatable("message.ssc_addon.dream.use_ring").formatted(Formatting.LIGHT_PURPLE), false);
					world.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.ENTITY_PLAYER_LEVELUP, SoundCategory.PLAYERS, 1.0F, 1.0F);
					if (!player.getAbilities().creativeMode) {
						stack.decrement(1);
					}
					// 成就：哦？玩家的样子......！- 首次使用进化石进化
					AdvancementUtils.grant(player, new Identifier("ssc_addon", "player_form_shock"));
				} else {
					// 走 lang key，避免硬编码（合规 #48）
					player.sendMessage(Text.translatable("message.ssc_addon.evolution_stone.target_not_found", targetFormId).formatted(Formatting.RED), false);
				}
			} else {
				player.sendMessage(Text.translatable("message.ssc_addon.evolution_stone.no_response").formatted(Formatting.RED), true);
				world.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.BLOCK_FIRE_EXTINGUISH, SoundCategory.PLAYERS, 1.0F, 1.0F);
			}
		}
		return stack;
	}

	@Override
	public void appendTooltip(ItemStack stack, @Nullable World world, List<Text> tooltip, TooltipContext context) {
		super.appendTooltip(stack, world, tooltip, context);
		String key = "item.ssc_addon.evolution_stone.tooltip";
		if (I18n.hasTranslation(key)) {
			String translated = I18n.translate(key);
			for (String line : translated.split("\n")) {
				tooltip.add(Text.literal(line).formatted(Formatting.GRAY));
			}
		} else {
			tooltip.add(Text.translatable(key).formatted(Formatting.GRAY));
		}
	}
}
