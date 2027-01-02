package net.jackcooper.shapeShifterCurseAddon.condition;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import io.github.apace100.apoli.integration.PrePowerLoadCallback;
import net.fabricmc.loader.api.FabricLoader;
import net.jackcooper.shapeShifterCurseAddon.compat.ConnectorCompat;
import net.minecraft.fluid.Fluid;
import net.minecraft.registry.tag.TagKey;

import io.github.apace100.apoli.data.ApoliDataTypes;
import io.github.apace100.apoli.power.factory.condition.ConditionFactory;
import io.github.apace100.apoli.registry.ApoliRegistries;
import io.github.apace100.apoli.util.Comparison;
import io.github.apace100.calio.data.SerializableData;
import io.github.apace100.calio.data.SerializableDataTypes;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Identifier;
import net.jackcooper.shapeShifterCurseAddon.util.FormUtils;
import net.jackcooper.shapeShifterCurseAddon.skill.FormSkillLoadout;
import net.minecraft.util.Pair;
import net.onixary.shapeShifterCurseFabric.ShapeShifterCurseFabric;
import net.onixary.shapeShifterCurseFabric.mana.ManaUtils;
import net.jackcooper.shapeShifterCurseAddon.SscAddon;
import net.jackcooper.shapeShifterCurseAddon.ability.AnubisWolfSpDeathDomain;
import net.jackcooper.shapeShifterCurseAddon.ability.ErosionBrandClientState;
import net.jackcooper.shapeShifterCurseAddon.ability.GoldenSandstormErosionBrand;
import net.jackcooper.shapeShifterCurseAddon.ability.MancianimaMarkClientState;
import net.jackcooper.shapeShifterCurseAddon.ability.MancianimaMarkManager;
import net.jackcooper.shapeShifterCurseAddon.util.SkillBlocker;
import net.jackcooper.shapeShifterCurseAddon.util.TrinketUtils;
import net.jackcooper.shapeShifterCurseAddon.util.WhitelistUtils;
import net.jackcooper.shapeShifterCurseAddon.effect.BoughBindingRootsEffect;
import net.jackcooper.shapeShifterCurseAddon.evolution.EvolutionTalents;
import net.jackcooper.shapeShifterCurseAddon.spell.DomainManager;
import net.jackcooper.shapeShifterCurseAddon.spell.UniversalFormationManager;
import io.github.apace100.apoli.component.PowerHolderComponent;
import io.github.apace100.apoli.power.PowerType;
import io.github.apace100.apoli.power.PowerTypeRegistry;
import io.github.apace100.apoli.power.VariableIntPower;
import net.jackcooper.shapeShifterCurseAddon.ability.KillEmpowerState;
import net.jackcooper.shapeShifterCurseAddon.ability.NightmareDreamManager;
import net.jackcooper.shapeShifterCurseAddon.ability.OrcafisBabySkills;
import net.jackcooper.shapeShifterCurseAddon.client.MancianimaCrosshairTracker;
import net.jackcooper.shapeShifterCurseAddon.cooldown.SkillCooldowns;
import net.jackcooper.shapeShifterCurseAddon.util.FormIdentifiers;
import net.minecraft.item.Item;

public class SscAddonConditions {

	private SscAddonConditions() {
		// This utility class should not be instantiated
	}

	public static void register() {
		if (ConnectorCompat.isConnector()) registerConnectorFluidConditions();
		register(new ConditionFactory<>(new Identifier("ssc_addon", "form"),
				new SerializableData().add("form", SerializableDataTypes.IDENTIFIER),
				(data, entity) -> entity instanceof PlayerEntity player && FormUtils.isForm(player, data.getId("form"))));

		register(new ConditionFactory<>(new Identifier("ssc_addon", "orca_rushing"),
				new SerializableData(), (data, entity) -> entity instanceof PlayerEntity player
						&& OrcafisBabySkills.rushing(player)));

		register(new ConditionFactory<>(new Identifier("ssc_addon", "orca_land_rushing"),
				new SerializableData(), (data, entity) -> entity instanceof PlayerEntity player
						&& OrcafisBabySkills.landRushing(player)));

		register(new ConditionFactory<>(new Identifier("ssc_addon", "in_bough_root_reach"),
				new SerializableData(), (data, entity) -> entity instanceof LivingEntity target
						&& Double.isFinite(BoughBindingRootsEffect.groundYInReach(target))));

		// Gate intrinsic diets without granting the separate morph-scale food exemption.
		register(new ConditionFactory<>(new Identifier("ssc_addon", "food_habit_enabled"),
				new SerializableData(),
				(data, entity) -> ShapeShifterCurseFabric.commonConfig.enableFoodHabitSystem));

		register(new ConditionFactory<>(new Identifier("ssc_addon", "not_universal_formation_charging"),
				new SerializableData(),
				(data, entity) -> !(entity instanceof PlayerEntity player)
						|| !UniversalFormationManager.isCharging(player)));

		register(new ConditionFactory<>(new Identifier("ssc_addon", "has_reverse_thermometer"),
				new SerializableData(),
				(data, entity) -> {
					if (entity instanceof PlayerEntity player) {
						return TrinketUtils.isWearing(player,
								Registries.ITEM.get(new Identifier("shape-shifter-curse", "charm_of_reverse_thermometer")));
					}
					return false;
				}));

		register(new ConditionFactory<>(new Identifier("ssc_addon", "has_trinket"),
				new SerializableData()
						.add("item", SerializableDataTypes.ITEM),
				(data, entity) -> {
					if (entity instanceof PlayerEntity player) {
						return TrinketUtils.isWearing(player, (Item) data.get("item"));
					}
					return false;
				}));

		register(new ConditionFactory<>(new Identifier("ssc_addon", "item_on_cooldown"),
				new SerializableData()
						.add("item", SerializableDataTypes.ITEM),
				(data, entity) -> {
					if (entity instanceof PlayerEntity player) {
						return player.getItemCooldownManager().isCoolingDown(data.get("item"));
					}
					return false;
				}));

		register(new ConditionFactory<>(new Identifier("ssc_addon", "has_blue_fire_amulet"),
				new SerializableData(),
				(data, entity) -> {
					if (entity instanceof PlayerEntity player) {
						return TrinketUtils.isWearing(player, SscAddon.BLUE_FIRE_AMULET);
					}
					return false;
				}));

		register(new ConditionFactory<>(new Identifier("ssc_addon", "has_mana_percent_safe"),
				new SerializableData()
						.add("mana_percent", SerializableDataTypes.DOUBLE)
						.add("comparison", ApoliDataTypes.COMPARISON),
				(data, entity) -> {
					if (!(entity instanceof PlayerEntity player)) return false;
					double requiredPercent = data.getDouble("mana_percent");
					Comparison comparison = data.get("comparison");

					double current = ManaUtils.getPlayerMana(player);
					double max = ManaUtils.getPlayerMaxMana(player);

					if (max <= 0) return false;

					return comparison.compare(current / max, requiredPercent);
				}));

		registerBiEntity(new ConditionFactory<>(new Identifier("ssc_addon", "not_actor_whitelisted"),
				new SerializableData(),
				(data, pair) -> {
					Entity actor = pair.getLeft();
					Entity target = pair.getRight();
					if (!(actor instanceof ServerPlayerEntity player)) return true;
					if (!(target instanceof LivingEntity living)) return true;
					return !WhitelistUtils.isProtected(player, living);
				}));

		// 主动汲取只保护明确列出的玩家。先检查目标，避免其他数据包的生物标签绕过保护。
		registerBiEntity(new ConditionFactory<>(new Identifier("ssc_addon", "player_drain_allowed"),
				new SerializableData(), (data, pair) -> {
					if (!(pair.getRight() instanceof PlayerEntity target)) return true;
					return pair.getLeft() instanceof ServerPlayerEntity actor
							&& target.isAlive() && !target.isSpectator() && !target.isCreative() && !target.isInvulnerable()
							&& actor.getServer().isPvpEnabled() && actor.shouldDamagePlayer(target)
							&& !WhitelistUtils.explicitFriend(actor, target) && !DomainManager.blocksTargeting(actor, target);
				}));

		// 食梦魔「入梦」门控（Apoli JSON 侧用）：actor（施加者）被 target（食梦魔）入梦 → false（效果不施加）。
		// 用于 apply_effect 等无法带 source 的 JSON 动作，与服务端 addStatusEffect 拦截器同语义。
		registerBiEntity(new ConditionFactory<>(new Identifier("ssc_addon", "not_dream_blocked"),
				new SerializableData(),
				(data, pair) -> {
					Entity actor = pair.getLeft();
					Entity target = pair.getRight();
					if (!(actor instanceof LivingEntity livingActor)) return true;
					if (!(target instanceof LivingEntity livingTarget)) return true;
					if (actor.getWorld().isClient()) return true;
					return !NightmareDreamManager
							.isBlocked(livingActor, livingTarget);
				}));

		// 侵蚀烙印颜色状态条件 - 用于entity_glow
		// 参数 "color"：yellow / orange / red / green
		// 服务端使用服务器HashMap，客户端使用S2C同步的缓存数据
		registerBiEntity(new ConditionFactory<>(new Identifier("ssc_addon", "erosion_brand_state"),
				new SerializableData()
						.add("color", SerializableDataTypes.STRING),
				(data, pair) -> {
					Entity actor = pair.getLeft();
					Entity target = pair.getRight();
					String color = data.getString("color");
					// 服务端检查（actor是ServerPlayerEntity）
					if (actor instanceof ServerPlayerEntity) {
						return GoldenSandstormErosionBrand.hasColor(actor.getUuid(), target.getUuid(), color);
					}
					// 客户端检查（使用网络同步的本地缓存）
					if (actor.getWorld().isClient()) {
						return ErosionBrandClientState.hasColor(target.getUuid(), color);
					}
					return false;
				}));

		// 契灵标记颜色条件 - 用于 entity_glow（黄/橙/红三档）
		// 服务端：从 MancianimaMarkManager 查询；客户端：从 MancianimaMarkClientState 查询
		registerBiEntity(new ConditionFactory<>(new Identifier("ssc_addon", "mancianima_mark_color"),
				new SerializableData()
						.add("color", SerializableDataTypes.STRING),
				(data, pair) -> {
					Entity actor = pair.getLeft();
					Entity target = pair.getRight();
					String color = data.getString("color");
					if (actor instanceof ServerPlayerEntity) {
						String c = MancianimaMarkManager.getColorString(actor.getUuid(), target.getUuid());
						return c != null && c.equals(color);
					}
					if (actor.getWorld().isClient()) {
						return MancianimaMarkClientState.hasColor(target.getUuid(), color);
					}
					return false;
				}));

		// 契灵准星目标条件（仅客户端有效）：用于绿色高亮覆盖
		registerBiEntity(new ConditionFactory<>(new Identifier("ssc_addon", "mancianima_crosshair_target"),
				new SerializableData(),
				(data, pair) -> {
					Entity actor = pair.getLeft();
					Entity target = pair.getRight();
					if (actor == null || target == null) return false;
					// 仅在客户端、且 actor 是本地玩家时才查询
					if (!actor.getWorld().isClient()) return false;
					try {
						return MancianimaCrosshairTracker.isCurrent(target.getUuid());
					} catch (Throwable t) { return false; }
				}));

		// Skill blocking condition - returns true when skill is NOT blocked (normal behavior)
		// Add this condition to action_over_time powers so they don't execute when disabled
		register(new ConditionFactory<>(new Identifier("ssc_addon", "skill_disabled"),
				new SerializableData()
						.add("form", SerializableDataTypes.STRING)
						.add("skill", SerializableDataTypes.STRING),
				(data, entity) -> {
					if (entity instanceof ServerPlayerEntity player) {
						String form = data.getString("form");
						String skill = data.getString("skill");
						return !SkillBlocker.isSkillBlocked(player, form, skill);
					}
					return true; // Non-player entities not blocked
				}));

        // 保留旧数据包的雪狐条件名称，新形态共用同一套配装检查。
        for (String name : List.of("equipped_snow_skill", "equipped_form_skill")) {
            register(new ConditionFactory<>(new Identifier("ssc_addon", name),
                    new SerializableData().add("index", SerializableDataTypes.INT),
                    (data, entity) -> entity instanceof PlayerEntity player
                            && FormSkillLoadout.slotOf(player, FormUtils.getCurrentFormId(player), data.getInt("index")) >= 0));
        }

        register(new ConditionFactory<>(new Identifier("ssc_addon", "equipped_familiar_ring"),
                new SerializableData(), (data, entity) -> entity instanceof PlayerEntity player
                        && FormSkillLoadout.slotOf(player, FormUtils.getCurrentFormId(player), 0) >= 0));
		register(new ConditionFactory<>(new Identifier("ssc_addon", "not_empowered"),
				new SerializableData().add("primary", SerializableDataTypes.BOOLEAN, false),
				(data, entity) -> {
					if (entity instanceof PlayerEntity player) {
						PowerType<?> type = PowerTypeRegistry.get(FormIdentifiers.EMPOWER_STATE);
						var power = PowerHolderComponent.KEY.get(player).getPower(type);
						int state = power instanceof VariableIntPower resource ? resource.getValue() : 0;
						return KillEmpowerState.allowsNormalSkill(state, data.getBoolean("primary"));
					}
					return true;
				}));

		register(new ConditionFactory<>(new Identifier("ssc_addon", "in_own_death_domain"),
				new SerializableData(),
				(data, entity) -> {
					if (entity instanceof ServerPlayerEntity player) {
						return AnubisWolfSpDeathDomain.isInActiveDomain(player.getUuid(), player.getBlockPos());
					}
					return false;
				}));

		// SSCA 进化加点系统 - 天赋节点解锁条件
		// 给「可解锁能力」的 power 挂在此条件后：未解锁则该 power 不生效（解锁后自动生效）
		register(new ConditionFactory<>(new Identifier("ssc_addon", "has_talent"),
				new SerializableData()
						.add("talent_id", SerializableDataTypes.STRING),
				(data, entity) -> {
					if (entity instanceof PlayerEntity player) {
						return EvolutionTalents.isActive(player, data.getString("talent_id"));
					}
					return false;
				}));

		// 技能就绪（未在施放且不在冷却）：仅服务端权威，客户端恒为 true
		register(new ConditionFactory<>(new Identifier("ssc_addon", "skill_ready"),
				new SerializableData()
						.add("power", SerializableDataTypes.IDENTIFIER),
				(data, entity) -> !(entity instanceof ServerPlayerEntity player)
						|| SkillCooldowns.ready(player, data.<Identifier>get("power").toString())));
	}

	// Forge maintains its own fluid heights and eye tags. Apoli's Fabric-only mirrors
	// stay empty on Connector. Adapt only unmodified SSCA powers, once at load time.
	private static void registerConnectorFluidConditions() {
		Identifier height = new Identifier("shape-shifter-curse", "fluid_height");
		Identifier submerged = new Identifier("ssc_addon", "submerged_in");
		register(new ConditionFactory<>(submerged,
				new SerializableData().add("fluid", SerializableDataTypes.FLUID_TAG), (data, entity) -> {
					TagKey<Fluid> fluid = data.get("fluid");
					return entity.isSubmergedIn(fluid);
				}));

		var addon = FabricLoader.getInstance().getModContainer("ssc_addon").orElseThrow();
		PrePowerLoadCallback.EVENT.register((id, power) -> {
			if (!id.getNamespace().equals("ssc_addon")) return;
			List<JsonObject> conditions = new ArrayList<>();
			findFluidConditions(power, conditions);
			if (conditions.isEmpty()) return;

			var source = addon.findPath("data/ssc_addon/powers/" + id.getPath() + ".json");
			if (source.isEmpty()) return;
			try (var reader = Files.newBufferedReader(source.get())) {
				if (!power.equals(JsonParser.parseReader(reader))) return;
			} catch (IOException e) {
				throw new UncheckedIOException("Cannot read SSCA power " + id, e);
			}
			for (JsonObject condition : conditions) {
				if ("apoli:submerged_in".equals(condition.get("type").getAsString())) {
					condition.addProperty("type", submerged.toString());
				} else if (ApoliRegistries.ENTITY_CONDITION.containsId(height)) {
					condition.addProperty("type", height.toString());
				}
			}
		});
	}

	private static void findFluidConditions(JsonElement value, List<JsonObject> conditions) {
		if (value.isJsonArray()) {
			for (JsonElement child : value.getAsJsonArray()) findFluidConditions(child, conditions);
		} else if (value.isJsonObject()) {
			JsonObject object = value.getAsJsonObject();
			JsonElement type = object.get("type");
			if (type != null && type.isJsonPrimitive()
					&& ("apoli:fluid_height".equals(type.getAsString()) || "apoli:submerged_in".equals(type.getAsString()))) {
				conditions.add(object);
			}
			for (var entry : object.entrySet()) findFluidConditions(entry.getValue(), conditions);
		}
	}

	private static void register(ConditionFactory<Entity> factory) {
		Registry.register(ApoliRegistries.ENTITY_CONDITION, factory.getSerializerId(), factory);
	}

	private static void registerBiEntity(ConditionFactory<Pair<Entity, Entity>> factory) {
		Registry.register(ApoliRegistries.BIENTITY_CONDITION, factory.getSerializerId(), factory);
	}
}
