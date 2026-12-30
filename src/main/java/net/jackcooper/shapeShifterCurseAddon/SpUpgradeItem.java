package net.jackcooper.shapeShifterCurseAddon;

import net.minecraft.client.item.TooltipContext;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.damage.DamageType;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.*;
import net.minecraft.world.World;
import net.onixary.shapeShifterCurseFabric.cursed_moon.CursedMoon;
import net.onixary.shapeShifterCurseFabric.data.StaticParams;
import net.onixary.shapeShifterCurseFabric.player_form.IForm;
import net.onixary.shapeShifterCurseFabric.player_form.RegPlayerForms;
import net.onixary.shapeShifterCurseFabric.player_form.utils.TransformManager;
import net.jackcooper.shapeShifterCurseAddon.story.MoonScarStoryManager;
import net.jackcooper.shapeShifterCurseAddon.story.TideSpiritStoryManager;
import net.jackcooper.shapeShifterCurseAddon.util.AdvancementUtils;
import net.jackcooper.shapeShifterCurseAddon.util.FormUtils;
import net.jackcooper.shapeShifterCurseAddon.util.FormIdMigration;
import net.jackcooper.shapeShifterCurseAddon.evolution.EvolutionManager;
import net.jackcooper.shapeShifterCurseAddon.util.MoonMarrowFormAdvancements;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.HashSet;
import net.jackcooper.shapeShifterCurseAddon.util.FormIdentifiers;

public class SpUpgradeItem extends Item {

	public static final RegistryKey<DamageType> CURSED_EROSION = RegistryKey.of(RegistryKeys.DAMAGE_TYPE, new Identifier("ssc_addon", "cursed_erosion"));
	public static final RegistryKey<DamageType> CURSED_BURST = RegistryKey.of(RegistryKeys.DAMAGE_TYPE, new Identifier("ssc_addon", "cursed_burst"));
	/**
	 * Map storing the mapping from Base Form ID to Target SP Form ID
	 * Key: Current Origin ID (Identifier), Value: Target Origin ID (Identifier)
	 */
	protected static final Map<Identifier, Identifier> UPGRADE_MAP = new HashMap<>();

	static {
		// Registers the SP evolution for Familiar Fox
		// From: shape-shifter-curse:form_familiar_fox_3
		// To:   ssc_addon:form_familiar_fox_sp
		registerUpgrade("shape-shifter-curse", "familiar_fox_3", "ssc_addon", "familiar_fox_sp");
		UPGRADE_MAP.put(FormIdentifiers.UPGRADE_SIKA_DEER, FormIdentifiers.MISTVEIL);
		UPGRADE_MAP.put(FormIdentifiers.SIKA_DEER, FormIdentifiers.MISTVEIL);
		registerUpgrade("shape-shifter-curse", "axolotl_3", "ssc_addon", "axolotl_sp");
		registerUpgrade("shape-shifter-curse", "allay_sp", "ssc_addon", "fallen_allay_sp");
		UPGRADE_MAP.put(FormIdentifiers.ALLAY_SP, FormIdentifiers.DREAM_SPIRIT);
		registerUpgrade("shape-shifter-curse", "anubis_wolf_3", "ssc_addon", "anubis_wolf_sp");
		registerUpgrade("ssc_addon", "anubis_wolf_upgrade", "ssc_addon", "anubis_wolf_netherjudge");
		// 吸血蝙蝠：原版蝙蝠三阶段永久态 → desmodus（月髓环 + 诅咒之月夜进化）
		registerUpgrade("shape-shifter-curse", "bat_3", "ssc_addon", "bat_desmodus");
		registerUpgrade("ssc_addon", "bat_upgrade", "ssc_addon", "bat_desmodus");
		// 永久豹猫可直接进化，进化豹猫须先选择风灵分支。
		registerUpgrade("shape-shifter-curse", "ocelot_3", "ssc_addon", "ocelot_wind_spirit");
		registerUpgrade("ssc_addon", "ocelot_upgrade", "ssc_addon", "ocelot_wind_spirit");
		// 月织蛛：原版蜘蛛三阶段永久态 → 月织蛛（月髓环 + 诅咒之月夜进化）
		registerUpgrade("shape-shifter-curse", "spider_3", "ssc_addon", "spider_moon_weaver");
		registerUpgrade("ssc_addon", "spider_upgrade", "ssc_addon", "spider_moon_weaver");
		// 食梦魔：原版野猫 SP 形态 → 食梦魔（月髓环 + 诅咒之月夜进化）
		registerUpgrade("shape-shifter-curse", "feral_cat_sp", "ssc_addon", "wild_cat_nightmare");
		// 永久雪狐可直接进化，进化雪狐须先选择寒棘狐分支。
		registerUpgrade("shape-shifter-curse", "snow_fox_3", "ssc_addon", "snow_fox_frostspine");
		registerUpgrade("ssc_addon", "snow_fox_upgrade", "ssc_addon", "snow_fox_frostspine");
		// 进化使魔选择灵界之主后可用月髓环。
		registerUpgrade("ssc_addon", "upgrade_familiar_fox", "ssc_addon", "familiar_fox_sp");
		// 进化美西螈选择深渊霸主后可用月髓环。
		registerUpgrade("ssc_addon", "upgrade_axolotl", "ssc_addon", "axolotl_sp");
	}

	public SpUpgradeItem(Settings settings) {
		super(settings);
	}

	public static void registerUpgrade(String fromNamespace, String fromPath, String toNamespace, String toPath) {
		UPGRADE_MAP.put(FormIdMigration.canonical(new Identifier(fromNamespace, fromPath)),
				FormIdMigration.canonical(new Identifier(toNamespace, toPath)));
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
			// 剧情「月痕之力」：处于剧情触发的 red 形态时，月髓环可随时免费变回 sp 使魔（不消耗）
			if (MoonScarStoryManager.tryFreeRevertFromStoryRed(player)) {
				return stack;
			}
			// 剧情「潮汐之灵」：阿澪形态下使用月髓环可免费变回荧光幼灵（不消耗）
			if (TideSpiritStoryManager.tryFreeRevertFromAling(player)) {
				return stack;
			}
			Identifier currentFormId = FormUtils.getCurrentFormId(player);
			Identifier targetFormId = getEvolutionTarget(currentFormId);
			// 先检查目标分支，再按月相结算道具效果。
			if (targetFormId != null && player instanceof ServerPlayerEntity spEvo
					&& !EvolutionManager.canEvolveTo(spEvo, targetFormId)) {
				player.sendMessage(Text.translatable("message.ssc_addon.evolution.fail.branches_locked").formatted(Formatting.RED, Formatting.ITALIC), false);
				world.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.BLOCK_FIRE_EXTINGUISH, SoundCategory.PLAYERS, 1.0F, 1.0F);
				return stack;
			}
			boolean isCursedMoon = CursedMoon.isCursedMoonDay(world) && CursedMoon.isNight(world);
			boolean isValidForm = targetFormId != null;
			boolean isAlreadySP = currentFormId != null && UPGRADE_MAP.containsValue(currentFormId);

			if (isCursedMoon && isAlreadySP && !isValidForm) {
				// Deadly Resonance: Already SP + Cursed Moon
				player.sendMessage(Text.translatable("message.ssc_addon.evolution.fail.already_sp").formatted(Formatting.RED, Formatting.ITALIC), false);
				world.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.BLOCK_FIRE_EXTINGUISH, SoundCategory.PLAYERS, 1.0F, 1.0F);
				world.createExplosion(player, player.getX(), player.getY(), player.getZ(), 6.0f, World.ExplosionSourceType.BLOCK);
				player.damage(world.getDamageSources().create(CURSED_BURST), 100000.0f);
				if (!player.getAbilities().creativeMode) {
					stack.decrement(1);
				}
				// 成就：Boom Boom Boom! - 错误使用月髓环导致爆炸
				AdvancementUtils.grant(player, new Identifier("ssc_addon", "boom_boom_boom"));
			} else if (isValidForm && isCursedMoon) {
				// Success: Base Form + Cursed Moon

				// Choose one final target before starting the transformation animation.
				IForm formBase = RegPlayerForms.getPlayerForm(targetFormId);
				boolean temporaryRed = false;
				if (targetFormId.equals(FormIdentifiers.FAMILIAR_FOX_SP)
						&& new Identifier("shape-shifter-curse", "familiar_fox_3").equals(currentFormId)
						&& world.random.nextFloat() < 0.05f) {
					IForm redForm = RegPlayerForms.getPlayerForm(FormIdentifiers.FAMILIAR_FOX_RED);
					if (redForm != null) {
						formBase = redForm;
						temporaryRed = true;
					}
				}

				if (formBase != null) {
					// 带黑屏淡入淡出动画变身（startTransform），STUN 在动画期间定身
					if (!TransformManager.startTransform(player, formBase, null)) return stack;
					if (temporaryRed) {
						for (String tag : new HashSet<>(player.getCommandTags())) {
							if (tag.startsWith("ssc_addon_red_expire:")) player.removeScoreboardTag(tag);
						}
						player.addCommandTag("ssc_addon_red_expire:" + (world.getTime() + 12000));
						player.sendMessage(Text.translatable("message.ssc_addon.red_transformation_special").formatted(Formatting.GREEN), false);
					}

					// 变身演出（黑屏淡入 IN + 淡出 OUT，共 160 tick）期间定身玩家，避免演出过程中走动
					player.addStatusEffect(new StatusEffectInstance(SscAddon.STUN,
							StaticParams.TRANSFORM_FX_DURATION_IN + StaticParams.TRANSFORM_FX_DURATION_OUT, 0, false, false, false));
					player.sendMessage(Text.translatable("message.ssc_addon.evolution.success").formatted(Formatting.GREEN, Formatting.ITALIC), false);
					if (FormIdentifiers.FALLEN_ALLAY_SP.equals(targetFormId))
						player.sendMessage(Text.translatable("message.ssc_addon.dream.use_stone").formatted(Formatting.LIGHT_PURPLE), false);
					world.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.ENTITY_PLAYER_LEVELUP, SoundCategory.PLAYERS, 1.0F, 1.0F);
					if (!player.getAbilities().creativeMode) {
						stack.decrement(1);
					}
					// 成就：今晚月色真美 - 首次使用月髓环成功变形
					AdvancementUtils.grant(player, new Identifier("ssc_addon", "tonight_moon_beautiful"));
					// 成就（可选）：每种目标形态对应的子成就，未注册时静默跳过
					Identifier subAdv = MoonMarrowFormAdvancements.get(targetFormId);
					if (subAdv != null) {
						AdvancementUtils.grant(player, subAdv);
					}
				}
			} else {
				// Failure Logic
				if (!player.getAbilities().creativeMode) {
					stack.decrement(1);
				}

				if (!isCursedMoon) {
					// No Moon Condition
					if (isValidForm || isAlreadySP) {
						// Correct Form (or SP), but No Moon
						player.sendMessage(Text.translatable("message.ssc_addon.evolution.fail.no_moon").formatted(Formatting.RED, Formatting.ITALIC), false);
						world.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.BLOCK_FIRE_EXTINGUISH, SoundCategory.PLAYERS, 1.0F, 1.0F);
						// No damage in no moon condition
						// player.damage(player.getDamageSources().magic(), 0.0f);
					} else {
						// Wrong Form AND No Moon -> Fatal Fail
						player.sendMessage(Text.translatable("message.ssc_addon.evolution.fail.both").formatted(Formatting.RED, Formatting.ITALIC), false);
						world.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.BLOCK_FIRE_EXTINGUISH, SoundCategory.PLAYERS, 1.0F, 1.0F);
						// No damage in no moon condition
					}
				} else {
					// Cursed Moon Present, but Wrong Form (and not SP)
					player.sendMessage(Text.translatable("message.ssc_addon.evolution.fail.bad_form").formatted(Formatting.RED, Formatting.ITALIC), false);
					world.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.BLOCK_FIRE_EXTINGUISH, SoundCategory.PLAYERS, 1.0F, 1.0F);
					player.damage(world.getDamageSources().create(CURSED_EROSION), 10.0f);
					player.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, 20 * 20, 1));
					player.addStatusEffect(new StatusEffectInstance(StatusEffects.WEAKNESS, 20 * 20, 1));
					player.addStatusEffect(new StatusEffectInstance(StatusEffects.MINING_FATIGUE, 20 * 20, 1));
				}
			}
		}
		return stack;
	}

	public static @Nullable Identifier getEvolutionTarget(@Nullable Identifier formId) {
		return UPGRADE_MAP.get(formId);
	}

	@Override
	public void appendTooltip(ItemStack stack, @Nullable World world, List<Text> tooltip, TooltipContext context) {
		super.appendTooltip(stack, world, tooltip, context);
		tooltip.add(Text.translatable("item.ssc_addon.sp_upgrade_thing.tooltip"));
	}
}
