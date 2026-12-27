package net.jackcooper.shapeShifterCurseAddon.ability;

import net.jackcooper.shapeShifterCurseAddon.evolution.BoughTree;
import net.jackcooper.shapeShifterCurseAddon.evolution.EvolutionTalents;
import io.github.apace100.apoli.component.PowerHolderComponent;
import io.github.apace100.apoli.power.PowerTypeRegistry;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.jackcooper.shapeShifterCurseAddon.forms.BoughForm;
import net.minecraft.entity.EquipmentSlot;
import net.jackcooper.shapeShifterCurseAddon.item.BoughTailWeaponItem;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.item.AxeItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.RangedWeaponItem;
import net.minecraft.item.SwordItem;
import net.minecraft.item.ToolItem;
import net.minecraft.item.TridentItem;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.tag.ItemTags;
import net.minecraft.registry.tag.TagKey;
import net.minecraft.util.Identifier;

public final class BoughWeapons {
    public enum Handling {
        ORDINARY(1), UPRIGHT(1.2f), FERAL(0.65f);

        public final float damageFactor;
        Handling(float damageFactor) { this.damageFactor = damageFactor; }
    }

    public record Launch(PlayerEntity shooter, Handling handling, BoughAttunement.Volley volley) {}
    private static final Identifier FERAL_WEAPONS = new Identifier("ssc_addon", "bough_feral_weapons");
    private static final TagKey<Item> WEAPONS = TagKey.of(RegistryKeys.ITEM, new Identifier("ssc_addon", "bough_weapons"));
    private static final TagKey<Item> WEAPONS_AND_TOOLS = TagKey.of(RegistryKeys.ITEM,
            new Identifier("ssc_addon", "bough_weapons_and_tools"));
    // Snapshot the attack before release can consume the item or change hands.
    private static final ThreadLocal<Launch> LAUNCH = new ThreadLocal<>();
    private BoughWeapons() {}

    public static boolean isSword(ItemStack stack) {
        return stack.getItem() instanceof SwordItem || stack.isIn(ItemTags.SWORDS);
    }

    public static boolean isTailCompatible(ItemStack stack) {
        return isSword(stack) || stack.getItem() instanceof BoughTailWeaponItem;
    }

    public static boolean mainHandOnTail(PlayerEntity player) {
        return isTailCompatible(player.getMainHandStack()) && BoughForm.isProne(player) && BoughTailWeaponItem.equipped(player).isEmpty();
    }

    public static boolean hasArmedTail(PlayerEntity player) {
        return BoughForm.isProne(player) && (isTailCompatible(player.getMainHandStack()) || !BoughTailWeaponItem.equipped(player).isEmpty());
    }

    public static boolean penalized(LivingEntity user, ItemStack stack) {
        if (!(user instanceof PlayerEntity player) || stack.isEmpty()) return false;
        if (BoughStance.contactAccessory(player) == stack
                || stack == player.getMainHandStack() && mainHandOnTail(player)) return false;
        return isWeapon(stack) && PowerTypeRegistry.contains(FERAL_WEAPONS)
                && PowerHolderComponent.KEY.get(player).hasPower(PowerTypeRegistry.get(FERAL_WEAPONS));
    }

    private static boolean isWeapon(ItemStack stack) {
        Item item = stack.getItem();
        return isTailCompatible(stack) || item instanceof AxeItem || item instanceof RangedWeaponItem
                || item instanceof TridentItem || stack.isIn(ItemTags.AXES)
                || stack.isIn(WEAPONS);
    }

    public static Handling handling(LivingEntity user, ItemStack stack) {
        if (!(user instanceof PlayerEntity player) || stack.isEmpty()) return Handling.ORDINARY;
        if (BoughForm.isStanding(player) && EvolutionTalents.isActive(player, BoughTree.GIFT)
                && (isWeapon(stack) || stack.getItem() instanceof ToolItem
                || stack.isIn(WEAPONS_AND_TOOLS)
                || stack.getAttributeModifiers(EquipmentSlot.MAINHAND).containsKey(EntityAttributes.GENERIC_ATTACK_DAMAGE))) {
            return Handling.UPRIGHT;
        }
        return penalized(player, stack) ? Handling.FERAL : Handling.ORDINARY;
    }

    public static Launch currentLaunch() { return LAUNCH.get(); }

    public static Launch beginLaunch(LivingEntity user, ItemStack stack) {
        Launch previous = LAUNCH.get();
        Handling handling = handling(user, stack);
        var volley = BoughAttunement.beginVolley(user, stack);
        if (handling != Handling.ORDINARY || volley != null) LAUNCH.set(new Launch((PlayerEntity)user, handling, volley));
        else if (previous != null) LAUNCH.remove();
        return previous;
    }

    public static void endLaunch(Launch previous) {
        if (previous == null) LAUNCH.remove();
        else LAUNCH.set(previous);
    }

    public interface Shot {
        void ssca$setWeaponHandling(Handling handling);
        Handling ssca$weaponHandling();
    }
}
