package net.jackcooper.shapeShifterCurseAddon.compat;

import java.util.function.UnaryOperator;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.Identifier;
import net.onixary.shapeShifterCurseFabric.perk.NormalPerk;
import net.onixary.shapeShifterCurseFabric.player_form.IForm;
import net.onixary.shapeShifterCurseFabric.player_form.utils.FormUtils;
import net.onixary.shapeShifterCurseFabric.player_form.utils.PlayerFormComponent;

/** The Origins version applies the perk's ordered changes to this form's source immediately. */
public final class LegacyPerkPowers extends PerkPowers {
    private final NormalPerk perk;
    private final PlayerEntity player;
    private final Identifier source;

    private LegacyPerkPowers(NormalPerk perk, PlayerEntity player, IForm form) {
        super(perk.getID(), PlayerFormComponent.COMPONENT.get(player).formPerkMap.get(form.getPerkTreeID()));
        this.perk = perk;
        this.player = player;
        this.source = form.getFormLayer().getRight();
    }

    static void registerLightBranch(NormalPerk perk) {
        perk.addPower(FormPerks.LIGHT_BRANCH);
    }

    public static boolean load(NormalPerk perk, PlayerEntity player, IForm form) {
        return form != null && "ssc_addon".equals(form.getFormID().getNamespace())
                && new LegacyPerkPowers(perk, player, form).apply(player, form);
    }

    @Override void add(Identifier power) {
        FormUtils.applyPower(player, power, source);
    }

    @Override void remove(Identifier power) {
        FormUtils.removePower(player, power, source);
    }

    @Override void addMapped(UnaryOperator<Identifier> mapping) {
        for (var power : perk.powerAdd) {
            Identifier mapped = mapping.apply(power);
            if (mapped != null) add(mapped);
        }
    }

    @Override void removeMapped(UnaryOperator<Identifier> mapping) {
        for (var power : perk.powerRemove) {
            Identifier mapped = mapping.apply(power);
            if (mapped != null) remove(mapped);
        }
    }
}
