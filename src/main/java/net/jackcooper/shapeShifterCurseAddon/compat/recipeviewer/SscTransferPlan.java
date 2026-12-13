package net.jackcooper.shapeShifterCurseAddon.compat.recipeviewer;

import net.minecraft.item.ItemStack;
import net.minecraft.recipe.Ingredient;
import net.minecraft.text.Text;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.function.Predicate;

/** Plans on copies before sending any clicks. Slot indices are grid first, then the main inventory. */
public final class SscTransferPlan {
    public enum Outcome {
        SUCCESS, NOT_ENOUGH, NO_ROOM, CURSOR_NOT_EMPTY, BREWING, FAILED;

        public Text error() {
            return switch (this) {
                case NOT_ENOUGH -> Text.translatable("error.ssc_addon.transfer.not_enough_materials");
                case NO_ROOM -> Text.translatable("error.ssc_addon.transfer.no_room");
                case CURSOR_NOT_EMPTY -> Text.translatable("error.ssc_addon.transfer.cursor_not_empty");
                case BREWING -> Text.translatable("error.ssc_addon.transfer.brewing");
                case FAILED -> Text.translatable("error.ssc_addon.transfer.failed");
                case SUCCESS -> throw new IllegalStateException("Successful transfer has no error");
            };
        }
    }
    public record Click(int slot, int button) {}
    public record Plan(Outcome outcome, List<Click> clicks, List<ItemStack> result) {}
    private SscTransferPlan() {}

    public static Plan create(List<List<ItemStack>> required, List<ItemStack> grid, List<ItemStack> inventory, ItemStack cursor) {
        return create(ingredients(required), grid, inventory, cursor, stack -> true);
    }

    static List<Predicate<ItemStack>> ingredients(List<List<ItemStack>> examples) {
        return examples.stream().<Predicate<ItemStack>>map(options -> options.isEmpty() ? Ingredient.EMPTY
                : stack -> options.stream().anyMatch(want -> SscViewerRecipes.matches(stack, want))).toList();
    }

    // Ingredient.EMPTY marks an unused slot. Other inputs can use the actual recipe's predicates.
    static Plan create(List<? extends Predicate<ItemStack>> required, List<ItemStack> grid, List<ItemStack> inventory,
                       ItemStack cursor, Predicate<ItemStack> usable) {
        if (!cursor.isEmpty()) return failure(Outcome.CURSOR_NOT_EMPTY);
        if (required.size() != grid.size()) return failure(Outcome.FAILED);
        var slots = new ArrayList<ItemStack>();
        grid.forEach(stack -> slots.add(stack.copy()));
        inventory.forEach(stack -> slots.add(stack.copy()));
        // Keep ingredients already in place. Only surplus items in those stacks can fill other slots.
        var missing = new ArrayList<Predicate<ItemStack>>(required);
        int[] available = availableCounts(slots, usable);
        for (int i = 0; i < grid.size(); i++) {
            if (available[i] > 0 && required.get(i).test(grid.get(i))) {
                missing.set(i, Ingredient.EMPTY);
                available[i]--;
            }
        }
        int[] sources = new int[required.size()];
        if (!allocate(missing, slots, available, sources)) {
            // With overlapping alternatives a retained ingredient may be the only match elsewhere.
            if (missing.equals(required) || !allocate(required, slots, availableCounts(slots, usable), sources))
                return failure(Outcome.NOT_ENOUGH);
            missing = new ArrayList<>(required);
        }

        var clicks = new ArrayList<Click>();
        // Simulate clearing, including NBT-aware merge limits. Failure never picks up a real stack.
        for (int i = 0; i < grid.size(); i++) {
            if (required.get(i) != Ingredient.EMPTY && missing.get(i) == Ingredient.EMPTY) continue;
            ItemStack remaining = slots.get(i).copy();
            if (remaining.isEmpty()) continue;
            clicks.add(new Click(i, 0));
            slots.set(i, ItemStack.EMPTY);
            for (int pass = 0; pass < 2 && !remaining.isEmpty(); pass++) {
                for (int j = grid.size(); j < slots.size() && !remaining.isEmpty(); j++) {
                    ItemStack destination = slots.get(j);
                    if (pass == 0 && (destination.isEmpty() || !ItemStack.canCombine(destination, remaining))) continue;
                    if (pass == 1 && !destination.isEmpty()) continue;
                    int capacity = destination.isEmpty() ? remaining.getMaxCount() : destination.getMaxCount() - destination.getCount();
                    int count = Math.min(capacity, remaining.getCount());
                    if (count <= 0) continue;
                    clicks.add(new Click(j, 0));
                    if (destination.isEmpty()) { destination = remaining.copy(); destination.setCount(count); slots.set(j, destination); }
                    else destination.increment(count);
                    remaining.decrement(count);
                }
            }
            if (!remaining.isEmpty()) return failure(Outcome.NO_ROOM);
        }
        if (!clicks.isEmpty()) {
            available = availableCounts(slots, usable);
            for (int i = 0; i < grid.size(); i++) {
                if (!slots.get(i).isEmpty()) available[i]--;
            }
            if (!allocate(missing, slots, available, sources)) return failure(Outcome.NOT_ENOUGH);
        }
        for (int i = 0; i < sources.length; i++) {
            if (missing.get(i) == Ingredient.EMPTY) continue;
            int source = sources[i];
            ItemStack stack = slots.get(source);
            clicks.add(new Click(source, 0));
            clicks.add(new Click(i, 1));
            ItemStack one = stack.copy(); one.setCount(1); slots.set(i, one);
            stack.decrement(1);
            if (!stack.isEmpty()) clicks.add(new Click(source, 0));
            else slots.set(source, ItemStack.EMPTY);
        }
        return new Plan(Outcome.SUCCESS, List.copyOf(clicks), slots);
    }

    // Only the number of input slots can ever be needed from each source.
    private static boolean allocate(List<? extends Predicate<ItemStack>> required, List<ItemStack> slots, int[] available, int[] chosen) {
        var units = new ArrayList<Integer>();
        for (int i = 0; i < available.length; i++)
            for (int count = 0; count < Math.min(required.size(), available[i]); count++) units.add(i);
        int[] owners = new int[units.size()]; Arrays.fill(owners, -1);
        for (int target = 0; target < required.size(); target++) {
            if (required.get(target) == Ingredient.EMPTY) continue;
            if (!assign(target, required, slots, units, owners, new boolean[units.size()])) return false;
        }
        for (int i = 0; i < owners.length; i++) if (owners[i] >= 0) chosen[owners[i]] = units.get(i);
        return true;
    }

    private static boolean assign(int target, List<? extends Predicate<ItemStack>> required, List<ItemStack> slots,
                                  List<Integer> units, int[] owners, boolean[] visited) {
        for (int unit = 0; unit < units.size(); unit++) {
            if (visited[unit] || !required.get(target).test(slots.get(units.get(unit)))) continue;
            visited[unit] = true;
            if (owners[unit] < 0 || assign(owners[unit], required, slots, units, owners, visited)) {
                owners[unit] = target; return true;
            }
        }
        return false;
    }

    private static int[] availableCounts(List<ItemStack> slots, Predicate<ItemStack> usable) {
        return slots.stream().mapToInt(stack -> usable.test(stack) ? stack.getCount() : 0).toArray();
    }

    private static Plan failure(Outcome outcome) { return new Plan(outcome, List.of(), List.of()); }
}
