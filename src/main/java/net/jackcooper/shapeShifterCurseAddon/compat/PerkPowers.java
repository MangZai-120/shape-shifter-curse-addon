package net.jackcooper.shapeShifterCurseAddon.compat;

import java.util.List;
import java.util.function.UnaryOperator;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.Identifier;
import net.onixary.shapeShifterCurseFabric.player_form.IForm;

/** One purchased SSC perk. Both ability systems use the same form-specific replacements. */
abstract class PerkPowers {
    final Identifier id;
    private final List<Identifier> purchased;

    PerkPowers(Identifier id, List<Identifier> purchased) {
        this.id = id;
        this.purchased = purchased;
    }

    final boolean purchased(Identifier other) {
        return purchased != null && purchased.contains(other);
    }

    final boolean superseded(Identifier first, Identifier second) {
        return id.equals(first) && purchased(second);
    }

    abstract void add(Identifier power);
    abstract void remove(Identifier power);
    abstract void addMapped(UnaryOperator<Identifier> mapping);
    abstract void removeMapped(UnaryOperator<Identifier> mapping);

    final void removeAll() {
        removeMapped(UnaryOperator.identity());
    }

    final boolean apply(PlayerEntity player, IForm form) {
        return AxolotlSpPerks.loadMapped(this, form)
                || UpgradeAxolotlPerks.loadMapped(this, form)
                || FluorescentAxolotlPerks.loadMapped(this, form)
                || FamiliarFoxSpPerks.loadMapped(this, form)
                || UpgradeFamiliarFoxPerks.loadMapped(this, form)
                || SnowFoxSpPerks.loadMapped(this, form)
                || WindSpiritPerks.loadMapped(this, player, form)
                || NovaPerks.loadMapped(this, player, form)
                || AnubisWolfSpPerks.loadMapped(this, form)
                || GoldenSandstormPerks.loadMapped(this, form)
                || BatFormPerks.loadMapped(this, form)
                || SpiderMoonWeaverPerks.loadMapped(this, form)
                || SpiderSalticidaePerks.loadMapped(this, form);
    }
}
