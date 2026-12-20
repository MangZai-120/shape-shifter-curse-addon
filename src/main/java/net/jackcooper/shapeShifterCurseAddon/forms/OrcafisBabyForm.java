package net.jackcooper.shapeShifterCurseAddon.forms;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.api.EnvironmentInterface;
import net.jackcooper.shapeShifterCurseAddon.client.OrcafisBabyAnimation;
import net.jackcooper.shapeShifterCurseAddon.util.FormIdentifiers;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.entity.EntityDimensions;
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
    static final float HEIGHT_SCALE = .92f;
    // PlayerEntity starts from a 1.5-block crouch. Preserve any additional Pehkui scaling.
    private static final float CROUCH_RATIO = .94f / (1.5f * HEIGHT_SCALE);

    public OrcafisBabyForm(Identifier id) {
        super(id);
        formFlag(FormUtils.NoInstinct, FormUtils.NoCursedMoonEffect, FormUtils.SpecialForm, FormUtils.InhibitorImmune);
        bodyType(PlayerFormBodyType.FERAL);
        applyScaleFunc(NORMAL_SCALE_FUNC_BUILDER.apply(1f, HEIGHT_SCALE)).OverwriteEyeScale(HEIGHT_SCALE);
    }

    public static EntityDimensions crouchingDimensions(PlayerEntity player, EntityDimensions original) {
        return is(player) ? original.scaled(1, CROUCH_RATIO) : original;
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
