package net.jackcooper.shapeShifterCurseAddon.forms;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.api.EnvironmentInterface;
import net.jackcooper.shapeShifterCurseAddon.client.OrcafisBabyAnimation;
import net.jackcooper.shapeShifterCurseAddon.compat.FormPerks;
import net.jackcooper.shapeShifterCurseAddon.util.FormIdentifiers;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.entity.EntityDimensions;
import net.minecraft.entity.EntityPose;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Vec3d;
import net.onixary.shapeShifterCurseFabric.player_form.NormalForm;
import net.onixary.shapeShifterCurseFabric.player_form.PlayerFormBodyType;
import net.onixary.shapeShifterCurseFabric.player_form.utils.FormUtils;
import net.onixary.shapeShifterCurseFabric.player_form.utils.ModifyCapeRender;

@EnvironmentInterface(value = EnvType.CLIENT, itf = ModifyCapeRender.class)
public final class OrcafisBabyForm extends NormalForm implements ModifyCapeRender {
    public static final Identifier ID = FormIdentifiers.ORCAFIS_BABY;
    private static final float WIDTH = 1.5f;
    public static final EntityDimensions STANDING = EntityDimensions.changing(WIDTH, 3f);
    private static final EntityDimensions CROUCHING = EntityDimensions.changing(WIDTH, 1.5f);
    private static final EntityDimensions PRONE = EntityDimensions.changing(WIDTH, .6f);

    public static EntityDimensions dimensions(EntityPose pose, EntityDimensions original) {
        return switch (pose) {
            case STANDING -> STANDING;
            case CROUCHING -> CROUCHING;
            case SWIMMING, FALL_FLYING, SPIN_ATTACK -> PRONE;
            default -> original;
        };
    }

    public OrcafisBabyForm(Identifier id) {
        super(id);
        perkTree(FormPerks.ORCAFIS_BABY);
        formFlag(FormUtils.NoInstinct, FormUtils.NoCursedMoonEffect, FormUtils.SpecialForm, FormUtils.InhibitorImmune);
        bodyType(PlayerFormBodyType.FERAL);
        applyScaleFunc(RESET_SCALE_FUNC);
    }

    public static boolean is(PlayerEntity player) {
        return FormUtils.getPlayerForm(player) instanceof OrcafisBabyForm;
    }

    @Override @Environment(EnvType.CLIENT)
    public Vec3d getCapeIdleLoc(AbstractClientPlayerEntity player) {
        return OrcafisBabyAnimation.capePose(player).anchor();
    }

    @Override @Environment(EnvType.CLIENT)
    public float getCapeBaseRotateAngle(AbstractClientPlayerEntity player) {
        return OrcafisBabyAnimation.capePose(player).pitch();
    }

    @Override @Environment(EnvType.CLIENT)
    public boolean NeedModifyXRotationAngle() { return true; }
}
