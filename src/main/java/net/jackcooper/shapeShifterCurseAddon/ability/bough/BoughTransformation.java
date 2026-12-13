package net.jackcooper.shapeShifterCurseAddon.ability.bough;

import java.util.UUID;
import net.jackcooper.shapeShifterCurseAddon.entity.BrainFruitOccupant;
import net.jackcooper.shapeShifterCurseAddon.forms.BoughForm;
import net.jackcooper.shapeShifterCurseAddon.mixin.TransformManagerAccessor;
import net.minecraft.server.network.ServerPlayerEntity;
import net.onixary.shapeShifterCurseFabric.networking.ModPacketsS2CServer;
import net.onixary.shapeShifterCurseFabric.player_form.IForm;
import net.onixary.shapeShifterCurseFabric.player_form.RegPlayerForms;
import net.onixary.shapeShifterCurseFabric.player_form.utils.InstinctUtils;
import net.onixary.shapeShifterCurseFabric.player_form.utils.TransformManager.PlayerTransformData;

public final class BoughTransformation {
    public static final int DRAG_TICKS = 300;

    private BoughTransformation() {}

    public static boolean matches(String from, String to) {
        return BoughForm.ID.toString().equals(to)
                && (RegPlayerForms.ORIGINAL_SHIFTER.getFormID().toString().equals(from)
                || RegPlayerForms.ORIGINAL_BEFORE_ENABLE.getFormID().toString().equals(from));
    }

    public static boolean active(PlayerTransformData data) {
        return data != null && data.transformTimer >= 0 && data.transformEndForm instanceof BoughForm
                && (data.transformStartForm == RegPlayerForms.ORIGINAL_SHIFTER
                || data.transformStartForm == RegPlayerForms.ORIGINAL_BEFORE_ENABLE);
    }

    static boolean startsBirth(ServerPlayerEntity player, IForm previous) {
        var data = TransformManagerAccessor.ssca$playerData().get(player.getUuid());
        return active(data) && data.transformTimer == DRAG_TICKS && previous == data.transformStartForm;
    }

    public static boolean openingForBirth(UUID owner) {
        var data = TransformManagerAccessor.ssca$playerData().get(owner);
        return active(data) && data.transformTimer >= DRAG_TICKS;
    }

    public static boolean applyControls(ServerPlayerEntity player, int duration) {
        var data = TransformManagerAccessor.ssca$playerData().get(player.getUuid());
        if (!active(data)) return false;
        lockMovement(player, data.transformTimer == 0 ? DRAG_TICKS : BrainFruitOccupant.SPROUT + duration);
        return true;
    }

    // SSC 1.10.1 overwrites an interrupted animation without sending the usual end packet.
    public static void interrupt(ServerPlayerEntity player) {
        var data = TransformManagerAccessor.ssca$playerData().get(player.getUuid());
        if (!active(data) || data.transformTimer == 0) return;
        ModPacketsS2CServer.sendTransformState(player, false, data.transformStartForm.getFormID(), BoughForm.ID);
        InstinctUtils.playerInstinctLock.remove(player.getUuid());
        lockMovement(player, 0);
    }

    private static void lockMovement(ServerPlayerEntity player, int ticks) {
        ModPacketsS2CServer.sendNoMoveTick(player, ticks);
        ModPacketsS2CServer.sendNoJumpTick(player, ticks);
    }
}
