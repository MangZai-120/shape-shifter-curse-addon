package net.jackcooper.shapeShifterCurseAddon.compat;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.UnaryOperator;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.Identifier;
import net.onixary.shapeShifterCurseFabric.perk.NormalPerk;
import net.onixary.shapeShifterCurseFabric.perk.RegPerks;
import net.onixary.shapeShifterCurseFabric.player_form.ability.NormalModifyLayer;
import net.onixary.shapeShifterCurseFabric.player_form.ability.PlayerAbilityUtils;
import net.onixary.shapeShifterCurseFabric.player_form.ability.PowerCalcContext;
import net.onixary.shapeShifterCurseFabric.player_form.ability.PowerSet;
import net.onixary.shapeShifterCurseFabric.player_form.utils.FormUtils;
import net.onixary.shapeShifterCurseFabric.player_form.utils.PlayerFormComponent;

/** Loaded only with SSC's power engine. SSC owns validation, purchases, the final diff and sync. */
final class PowerEnginePerks extends PerkPowers {
    private static final Identifier BASE_IMMUNITY = new Identifier("ssc_addon", "form_upgrade_familiar_fox_buff_immunity");
    private static final Identifier CAPACITY_1 = new Identifier("shape-shifter-curse", "perks/familiar_fox_mana_capacity_1");
    private static final Identifier CAPACITY_2 = new Identifier("shape-shifter-curse", "perks/familiar_fox_mana_capacity_2");
    private static final Identifier UPGRADE_CAPACITY_1 = UpgradeFamiliarFoxPerks.mapped("familiar_fox_mana_capacity_1");
    private static final Identifier UPGRADE_CAPACITY_2 = UpgradeFamiliarFoxPerks.mapped("familiar_fox_mana_capacity_2");
    private final Map<Identifier, Integer> original;
    private final Map<Identifier, Integer> result;

    private PowerEnginePerks(Identifier id, List<Identifier> purchased,
                             PowerCalcContext contribution, Map<Identifier, Integer> result) {
        super(id, purchased);
        original = contribution.powerMap;
        this.result = result;
    }

    static void register() {
        PlayerAbilityUtils.MODIFY_LAYER_CALC_AFTER.register(PowerEnginePerks::mapPerks);
        PowerEngine.registerPowerChanges(PowerEnginePerks::beforeApply);
    }

    private static void mapPerks(PowerCalcContext context, PlayerEntity player) {
        var component = PlayerFormComponent.COMPONENT.get(player);
        var form = component.nowForm;
        if (!"ssc_addon".equals(form.getFormID().getNamespace())
                || !"shape-shifter-curse".equals(component.nowPerkTree.getNamespace())) return;
        List<Identifier> purchased = component.formPerkMap.get(component.nowPerkTree);
        if (purchased == null || purchased.isEmpty()) return;

        // SSC has already validated purchases and applied every layer. Read each data pack
        // contribution in isolation so a replacement cannot redirect an accessory's power.
        var contribution = new PowerCalcContext();
        var mapped = new HashMap<Identifier, Integer>();
        for (Identifier id : purchased) {
            if (!(RegPerks.getPerk(id) instanceof NormalPerk)) continue;
            var layer = PowerEngine.layer(new Identifier(id.getNamespace(), "perk/" + id.getPath()));
            if (!(layer instanceof NormalModifyLayer)) continue;
            contribution.powerMap.clear();
            layer.modify(contribution, player);
            if (contribution.powerMap.isEmpty()) continue;
            var perk = new PowerEnginePerks(id, purchased, contribution, mapped);
            if (perk.apply(player, form)) {
                contribution.powerMap.forEach((power, weight) -> context.powerMap.merge(power, -weight, Integer::sum));
            }
        }
        if (mapped.isEmpty()) return;
        // Rank II can remove rank I even when our rules already skipped it. Only subtract
        // powers supplied by this form, leaving independent accessory contributions intact.
        contribution.powerMap.clear();
        var formId = form.getFormID();
        var base = PowerEngine.layer(new Identifier(formId.getNamespace(), "form/" + formId.getPath()));
        if (base instanceof NormalModifyLayer) base.modify(contribution, player);
        mapped.forEach((power, weight) -> {
            int available = Math.max(0, contribution.powerMap.getOrDefault(power, 0));
            int change = Math.max(-available, weight);
            if (change != 0) context.powerMap.merge(power, change, Integer::sum);
        });
    }

    @Override void add(Identifier power) {
        result.merge(power, 1, Integer::sum);
    }

    @Override void remove(Identifier power) {
        result.merge(power, -1, Integer::sum);
    }

    @Override void addMapped(UnaryOperator<Identifier> mapping) {
        mapWeights(true, mapping);
    }

    @Override void removeMapped(UnaryOperator<Identifier> mapping) {
        mapWeights(false, mapping);
    }

    private void mapWeights(boolean adding, UnaryOperator<Identifier> mapping) {
        original.forEach((power, weight) -> {
            if (weight == 0 || adding != (weight > 0)) return;
            Identifier mapped = mapping.apply(power);
            if (mapped != null) result.merge(mapped, weight, Integer::sum);
        });
    }

    private static void beforeApply(PowerSet now, PowerSet target, PowerSet add, PowerSet remove, PlayerEntity player) {
        var form = FormUtils.getPlayerForm(player);
        if (UpgradeFamiliarFoxPerks.isSupported(form)) {
            switchCapacity(player, add, remove, UPGRADE_CAPACITY_1, UPGRADE_CAPACITY_2);
            // SSC expands multiple powers before the diff. Apoli also grants children when
            // adding their parent, so an initial grant needs an explicit same-pass removal.
            if (target.powers.contains(BASE_IMMUNITY) && (target.powers.contains(UpgradeFamiliarFoxPerks.FIELD_1)
                    || target.powers.contains(UpgradeFamiliarFoxPerks.FIELD_2))) {
                var immunity = UpgradeFamiliarFoxPerks.BASE_EFFECT_IMMUNITY;
                target.powers.remove(immunity);
                add.powers.remove(immunity);
                if ((now.powers.contains(immunity) || add.powers.contains(BASE_IMMUNITY))
                        && !remove.powers.contains(immunity)) remove.powers.add(immunity);
            }
        } else if (FamiliarFoxSpPerks.isSupported(form)) {
            switchCapacity(player, add, remove, CAPACITY_1, CAPACITY_2);
        }
    }

    private static void switchCapacity(PlayerEntity player, PowerSet add, PowerSet remove,
                                       Identifier first, Identifier second) {
        // Both ranks write the same mana modifier ID. SSC normally adds before removing.
        if (add.powers.contains(second) && remove.powers.remove(first)) {
            FormUtils.removePower(player, first, PlayerAbilityUtils.PowerSource);
        } else if (add.powers.contains(first) && remove.powers.remove(second)) {
            FormUtils.removePower(player, second, PlayerAbilityUtils.PowerSource);
        }
    }
}
