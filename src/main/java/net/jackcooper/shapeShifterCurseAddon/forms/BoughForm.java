package net.jackcooper.shapeShifterCurseAddon.forms;

import io.github.apace100.apoli.component.PowerHolderComponent;
import io.github.apace100.apoli.power.ConditionedAttributePower;
import io.github.apace100.apoli.power.PowerType;
import io.github.apace100.apoli.power.PowerTypeRegistry;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.api.EnvironmentInterface;
import net.jackcooper.shapeShifterCurseAddon.ability.BoughAttunement;
import net.jackcooper.shapeShifterCurseAddon.ability.BoughStance;
import net.jackcooper.shapeShifterCurseAddon.ability.BoughStoredEffects;
import net.jackcooper.shapeShifterCurseAddon.client.BoughAnimation;
import net.jackcooper.shapeShifterCurseAddon.compat.FormPerks;
import net.jackcooper.shapeShifterCurseAddon.compat.SscSnapshotCompatibility;
import net.jackcooper.shapeShifterCurseAddon.cooldown.SkillCooldowns;
import net.jackcooper.shapeShifterCurseAddon.util.FormIdentifiers;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Vec3d;
import net.onixary.shapeShifterCurseFabric.event.SSCEvent;
import net.onixary.shapeShifterCurseFabric.player_form.NormalForm;
import net.onixary.shapeShifterCurseFabric.player_form.NormalGroup;
import net.onixary.shapeShifterCurseFabric.player_form.PlayerFormBodyType;
import net.onixary.shapeShifterCurseFabric.player_form.RegPlayerForms;
import net.onixary.shapeShifterCurseFabric.player_form.utils.FormUtils;
import net.onixary.shapeShifterCurseFabric.player_form.utils.ModifyCapeRender;
import net.onixary.shapeShifterCurseFabric.player_form.utils.PlayerFormComponent;

/** SSC asks for body type without a player argument. Both posture profiles share the one registered form ID. */
@EnvironmentInterface(value = EnvType.CLIENT, itf = ModifyCapeRender.class)
public final class BoughForm extends NormalForm implements ModifyCapeRender {
    public static final Identifier ID = FormIdentifiers.BOUGH;
    public static final String PRONE_TAG = "sscaBoughProne";
    private static final Identifier POWER_SOURCE = new Identifier("ssc_addon", "bough_stance");
    private static final Identifier STANDING_SPEED = new Identifier("ssc_addon", "bough_upright_speed");
    private static final Identifier PRONE_SPEED = new Identifier("ssc_addon", "bough_feral_speed");
    private static final Identifier PRONE_WEAPONS = new Identifier("ssc_addon", "bough_feral_weapons");
    private static final Identifier BEAST_TAG = new Identifier("shape-shifter-curse", "beast_form_tag");
    private static final BoughForm STANDING = new BoughForm(false);
    private static final BoughForm PRONE = new BoughForm(true);

    private BoughForm(boolean prone) {
        super(ID);
        perkTree(FormPerks.BOUGH);
        formFlag(FormUtils.NoInstinct, FormUtils.NoCursedMoonEffect, FormUtils.FinalForm, FormUtils.InhibitorImmune);
        bodyType(prone ? PlayerFormBodyType.FERAL : PlayerFormBodyType.NORMAL);
        applyScaleFunc(prone ? NORMAL_SCALE_FUNC_BUILDER.apply(1f, 0.6f) : RESET_SCALE_FUNC);
    }

    @Override
    @Environment(EnvType.CLIENT)
    public Vec3d getCapeIdleLoc(AbstractClientPlayerEntity player) {
        return BoughAnimation.capePose(player).anchor();
    }

    @Override
    @Environment(EnvType.CLIENT)
    public float getCapeBaseRotateAngle(AbstractClientPlayerEntity player) {
        return BoughAnimation.capePose(player).pitch();
    }

    @Override
    @Environment(EnvType.CLIENT)
    public boolean NeedModifyXRotationAngle() {
        return true;
    }

    public static void register() {
        RegPlayerForms.registerPlayerForm(STANDING);
        var group = new NormalGroup(new Identifier("ssc_addon", "group_bough"));
        group.registerForm(4, 1, STANDING);
        PRONE.setFormGroup(group, 4);
        RegPlayerForms.registerPlayerFormGroup(group);
        SSCEvent.FORM_CHANGE_END.register((player, previous, current) -> {
            if (previous instanceof BoughForm && !(current instanceof BoughForm)) removeStancePowers(player);
            if ((previous instanceof BoughForm) != (current instanceof BoughForm))
                ((BoughStoredEffects)player).ssca$reconcileStoredEffects();
        });
    }

    public static boolean isProne(PlayerEntity player) {
        return FormUtils.getPlayerForm(player) == PRONE;
    }

    public static boolean isStanding(PlayerEntity player) {
        return FormUtils.getPlayerForm(player) == STANDING;
    }

    public static void restoreProne(PlayerFormComponent component) {
        // SSC already restored the canonical ID. Recover its saved posture without initiating a form change.
        if (ID.equals(component.nowFormID)) component.nowForm = PRONE;
    }

    public static void setProne(ServerPlayerEntity player, boolean prone) {
        var component = PlayerFormComponent.COMPONENT.get(player);
        var next = prone ? PRONE : STANDING;
        String cooldown = BoughStance.TOGGLE.toString();
        if (!ID.equals(component.nowFormID) || component.nowForm == next || SkillCooldowns.remaining(player, cooldown) > 0) return;
        applyPosture(player, next, true);
    }

    public static void restorePosture(ServerPlayerEntity player, boolean prone) {
        var next = prone ? PRONE : STANDING;
        if (FormUtils.getPlayerForm(player) != next) applyPosture(player, next, false);
    }

    private static void applyPosture(ServerPlayerEntity player, BoughForm next, boolean manual) {
        var component = PlayerFormComponent.COMPONENT.get(player);
        component.setForm(next);
        if (component.nowForm != next) return;
        if (manual) SkillCooldowns.force(player, BoughStance.TOGGLE.toString(), 30);
        next.applyScale(player);
        next.applyStancePowers(player);
        component.sync();
        BoughStance.stanceChanged(player, next == PRONE);
        if (manual && next == STANDING) BoughAttunement.rise(player);
    }

    @Override public void afterApplyLayer(PlayerEntity player) {
        applyStancePowers(player);
    }

    @Override public void onApplyPowerEnd(PlayerEntity player) {
        // The power engine no longer invokes the Origins layer callback.
        if (SscSnapshotCompatibility.usesPowerEngine()) applyStancePowers(player);
    }

    private void applyStancePowers(PlayerEntity player) {
        if (!(player instanceof ServerPlayerEntity)) return;
        var powers = PowerHolderComponent.KEY.get(player);
        boolean changed = setPower(powers, STANDING_SPEED, this == STANDING);
        changed |= setPower(powers, PRONE_SPEED, this == PRONE);
        changed |= setPower(powers, PRONE_WEAPONS, this == PRONE);
        changed |= setPower(powers, BEAST_TAG, this == PRONE);
        if (!changed) return;
        // Switch the conditional modifier in the same tick as the underlying gait.
        if (PowerTypeRegistry.contains(FormPerks.LIGHT_BRANCH)) {
            PowerType<?> type = PowerTypeRegistry.get(FormPerks.LIGHT_BRANCH);
            if (powers.getPower(type) instanceof ConditionedAttributePower branch) branch.tick();
        }
        PowerHolderComponent.sync(player);
    }

    private static boolean setPower(PowerHolderComponent powers, Identifier id, boolean enabled) {
        if (!PowerTypeRegistry.contains(id)) return false;
        var type = PowerTypeRegistry.get(id);
        if (enabled == powers.hasPower(type, POWER_SOURCE)) return false;
        if (enabled) powers.addPower(type, POWER_SOURCE);
        else powers.removePower(type, POWER_SOURCE);
        return true;
    }

    private static void removeStancePowers(PlayerEntity player) {
        if (player instanceof ServerPlayerEntity && PowerHolderComponent.KEY.get(player).removeAllPowersFromSource(POWER_SOURCE) > 0)
            PowerHolderComponent.sync(player);
    }
}
