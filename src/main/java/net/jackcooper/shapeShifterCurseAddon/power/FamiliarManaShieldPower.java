package net.jackcooper.shapeShifterCurseAddon.power;

import io.github.apace100.apoli.power.ModifyDamageTakenPower;
import io.github.apace100.apoli.power.PowerType;
import io.github.apace100.apoli.power.factory.PowerFactory;
import io.github.apace100.apoli.util.modifier.Modifier;
import io.github.apace100.apoli.util.modifier.ModifierOperation;
import io.github.apace100.apoli.util.modifier.ModifierUtil;
import io.github.apace100.calio.data.SerializableData;
import net.jackcooper.shapeShifterCurseAddon.util.FormIdentifiers;
import net.jackcooper.shapeShifterCurseAddon.util.FormUtils;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.Identifier;
import net.onixary.shapeShifterCurseFabric.mana.ManaUtils;

import java.util.List;

/** 灵能护幕与已有的高魔力减伤在 Apoli 的同一乘区结算。 */
public final class FamiliarManaShieldPower extends ModifyDamageTakenPower {
    public static final int START_MANA = 40;
    public static final int FULL_MANA = 60;
    private static final double MAX_REDUCTION = 0.5;
    private static final List<Modifier> FULL_SHIELD = reduction(MAX_REDUCTION);

    private FamiliarManaShieldPower(PowerType<?> type, LivingEntity entity) {
        super(type, entity, hit -> true, null);
    }

    public static boolean supports(Identifier form) {
        return FormIdentifiers.FAMILIAR_FOX_SP.equals(form) || FormIdentifiers.FAMILIAR_FOX_RED.equals(form);
    }

    @Override
    public List<Modifier> getModifiers() {
        if (!(entity instanceof PlayerEntity player) || !supports(FormUtils.getCurrentFormId(player))) return List.of();
        double mana = ManaUtils.getPlayerMana(player);
        if (mana <= START_MANA) return List.of();
        if (mana >= FULL_MANA) return FULL_SHIELD;
        return reduction(MAX_REDUCTION * (mana - START_MANA) / (FULL_MANA - START_MANA));
    }

    private static List<Modifier> reduction(double value) {
        return List.of(ModifierUtil.createSimpleModifier(ModifierOperation.MULTIPLY_TOTAL_MULTIPLICATIVE, -value));
    }

    public static PowerFactory<FamiliarManaShieldPower> factory() {
        return new PowerFactory<FamiliarManaShieldPower>(new Identifier("ssc_addon", "familiar_mana_shield"),
                new SerializableData(), data -> FamiliarManaShieldPower::new).allowCondition();
    }
}
