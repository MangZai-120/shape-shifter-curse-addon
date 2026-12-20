package net.jackcooper.shapeShifterCurseAddon.loot;

import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonObject;
import net.minecraft.item.ItemStack;
import net.minecraft.loot.condition.LootCondition;
import net.minecraft.loot.context.LootContext;
import net.minecraft.loot.function.ConditionalLootFunction;
import net.minecraft.loot.function.LootFunctionType;

/** Kept registered for old loot tables; natural scrolls no longer gain rune enhancements. */
public final class RandomRuneLootFunction extends ConditionalLootFunction {
    static final LootFunctionType TYPE = new LootFunctionType(new Serializer());

    private RandomRuneLootFunction(LootCondition[] conditions) { super(conditions); }
    public static ConditionalLootFunction.Builder<?> builder() { return builder(RandomRuneLootFunction::new); }
    @Override public LootFunctionType getType() { return TYPE; }
    @Override protected ItemStack process(ItemStack stack, LootContext context) {
        return stack;
    }
    public static final class Serializer extends ConditionalLootFunction.Serializer<RandomRuneLootFunction> {
        @Override public RandomRuneLootFunction fromJson(JsonObject json, JsonDeserializationContext context,
                                                         LootCondition[] conditions) {
            return new RandomRuneLootFunction(conditions);
        }
    }
}
