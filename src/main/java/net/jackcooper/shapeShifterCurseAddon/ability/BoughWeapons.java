package net.jackcooper.shapeShifterCurseAddon.ability;

import io.github.apace100.apoli.component.PowerHolderComponent;
import io.github.apace100.apoli.power.PowerTypeRegistry;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.*;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.tag.ItemTags;
import net.minecraft.registry.tag.TagKey;
import net.minecraft.util.Identifier;

public final class BoughWeapons {
    public static final float DAMAGE_FACTOR = 0.65f;
    private static final Identifier FERAL_WEAPONS = new Identifier("ssc_addon", "bough_feral_weapons");
    private static final TagKey<Item> WEAPONS = TagKey.of(RegistryKeys.ITEM, new Identifier("ssc_addon", "bough_weapons"));
    // Only projectiles spawned by the weapon's actual use/release belong to this attack.
    private static final ThreadLocal<PlayerEntity> SHOOTER = new ThreadLocal<>();
    private BoughWeapons() {}

    public static boolean penalized(LivingEntity user, ItemStack stack) {
        if (!(user instanceof PlayerEntity player) || stack.isEmpty()) return false;
        Item item = stack.getItem();
        return (item instanceof SwordItem || item instanceof AxeItem || item instanceof RangedWeaponItem
                || item instanceof TridentItem || stack.isIn(ItemTags.SWORDS) || stack.isIn(ItemTags.AXES)
                || stack.isIn(WEAPONS)) && PowerTypeRegistry.contains(FERAL_WEAPONS)
                && PowerHolderComponent.KEY.get(player).hasPower(PowerTypeRegistry.get(FERAL_WEAPONS));
    }

    public static PlayerEntity launchOwner() { return SHOOTER.get(); }

    public static PlayerEntity beginLaunch(LivingEntity user, ItemStack stack) {
        PlayerEntity previous = SHOOTER.get();
        if (penalized(user, stack)) SHOOTER.set((PlayerEntity)user);
        else if (previous != null) SHOOTER.remove();
        return previous;
    }

    public static void endLaunch(PlayerEntity previous) {
        if (previous == null) SHOOTER.remove();
        else SHOOTER.set(previous);
    }

    public interface Shot {
        void ssca$markFeralShot();
        boolean ssca$isFeralShot();
    }
}
