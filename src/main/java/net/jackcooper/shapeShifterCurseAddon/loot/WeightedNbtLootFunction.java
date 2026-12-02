package net.jackcooper.shapeShifterCurseAddon.loot;

import com.google.gson.JsonArray;
import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonSerializationContext;
import com.google.gson.JsonSyntaxException;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.item.ItemStack;
import net.minecraft.loot.condition.LootCondition;
import net.minecraft.loot.context.LootContext;
import net.minecraft.loot.function.ConditionalLootFunction;
import net.minecraft.loot.function.LootFunctionType;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.StringNbtReader;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.util.Identifier;
import net.minecraft.util.JsonHelper;
import net.minecraft.util.collection.DataPool;
import net.minecraft.util.collection.Weighted;

/** Select the stack's NBT after the item roll so chest viewers see one entry for the whole item. */
final class WeightedNbtLootFunction extends ConditionalLootFunction {
	private static final LootFunctionType TYPE = Registry.register(Registries.LOOT_FUNCTION_TYPE,
			new Identifier("ssc_addon", "weighted_nbt"), new LootFunctionType(new Serializer()));
	private final DataPool<NbtCompound> variants;

	private WeightedNbtLootFunction(LootCondition[] conditions, DataPool<NbtCompound> variants) {
		super(conditions);
		this.variants = variants;
	}

	static void register() {
		// Register before resource reload can deserialize loot functions.
	}

	static Builder<?> builder(DataPool<NbtCompound> variants) {
		return builder(conditions -> new WeightedNbtLootFunction(conditions, variants));
	}

	@Override
	public LootFunctionType getType() {
		return TYPE;
	}

	@Override
	protected ItemStack process(ItemStack stack, LootContext context) {
		stack.getOrCreateNbt().copyFrom(variants.getDataOrEmpty(context.getRandom()).orElseThrow());
		return stack;
	}

	private static final class Serializer extends ConditionalLootFunction.Serializer<WeightedNbtLootFunction> {
		@Override
		public void toJson(JsonObject json, WeightedNbtLootFunction function, JsonSerializationContext context) {
			super.toJson(json, function, context);
			JsonArray entries = new JsonArray();
			for (Weighted.Present<NbtCompound> variant : function.variants.getEntries()) {
				JsonObject entry = new JsonObject();
				entry.addProperty("weight", variant.getWeight().getValue());
				entry.addProperty("tag", variant.getData().asString());
				entries.add(entry);
			}
			json.add("variants", entries);
		}

		@Override
		public WeightedNbtLootFunction fromJson(JsonObject json, JsonDeserializationContext context, LootCondition[] conditions) {
			DataPool.Builder<NbtCompound> variants = DataPool.builder();
			JsonArray entries = JsonHelper.getArray(json, "variants");
			if (entries.isEmpty()) throw new JsonSyntaxException("weighted_nbt needs at least one variant");
			for (JsonElement element : entries) {
				JsonObject entry = JsonHelper.asObject(element, "variant");
				int weight = JsonHelper.getInt(entry, "weight");
				if (weight <= 0) throw new JsonSyntaxException("weighted_nbt expects a positive weight, got " + weight);
				try {
					variants.add(StringNbtReader.parse(JsonHelper.getString(entry, "tag")), weight);
				} catch (CommandSyntaxException e) {
					throw new JsonSyntaxException("Invalid weighted_nbt variant tag", e);
				}
			}
			return new WeightedNbtLootFunction(conditions, variants.build());
		}
	}
}
