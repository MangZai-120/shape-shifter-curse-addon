package net.jackcooper.shapeShifterCurseAddon.mixin;

import net.jackcooper.shapeShifterCurseAddon.util.FormIdMigration;
import net.jackcooper.shapeShifterCurseAddon.forms.BoughForm;
import net.jackcooper.shapeShifterCurseAddon.forms.OrcafisBabyForm;
import net.jackcooper.shapeShifterCurseAddon.ability.BoughStance;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Identifier;
import net.onixary.shapeShifterCurseFabric.perk.RegPerks;
import net.onixary.shapeShifterCurseFabric.player_form.IForm;
import net.onixary.shapeShifterCurseFabric.player_form.PlayerFormBodyType;
import net.onixary.shapeShifterCurseFabric.player_form.utils.PlayerFormComponent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Desc;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Migrate before SSC resolves forms, avoiding a temporary reset to its default player form. */
@Mixin(value = PlayerFormComponent.class, remap = false)
public abstract class FormComponentMigrationMixin {
    @ModifyVariable(method = "readFromNbt", at = @At("HEAD"), argsOnly = true, remap = false)
    private NbtCompound ssca$migrateSavedForms(NbtCompound tag) {
        return FormIdMigration.migrateComponentNbt(tag);
    }

    @Inject(method = "readFromNbt", at = @At("RETURN"))
    private void ssca$readBoughPosture(NbtCompound tag, CallbackInfo ci) {
        var component = (PlayerFormComponent)(Object)this;
        if (tag.getBoolean(BoughForm.PRONE_TAG)) BoughForm.restoreProne(component);
        // Older saves recorded an empty tree even when already in one of these forms.
        if ((component.nowForm instanceof BoughForm || component.nowForm instanceof OrcafisBabyForm)
                && RegPerks.EMPTY_PERK_TREE.equals(component.nowPerkTree)) {
            component.nowPerkTree = component.nowForm.getPerkTreeID();
        }
        ssca$updateBoughDefender();
    }

    @Inject(target = {@Desc(value = "setForm", args = IForm.class), @Desc(value = "setForm", args = Identifier.class),
            @Desc("clear")}, at = @At("RETURN"), remap = false, require = 3)
    private void ssca$formAssigned(CallbackInfo ci) { ssca$updateBoughDefender(); }

    @Unique private void ssca$updateBoughDefender() {
        var component = (PlayerFormComponent)(Object)this;
        if (component.player instanceof ServerPlayerEntity player && player.getWorld() instanceof ServerWorld world) {
            boolean prone = component.nowForm instanceof BoughForm && component.nowForm.getBodyType() == PlayerFormBodyType.FERAL;
            BoughStance.updateDefender(world, player, prone);
        }
    }

    @Inject(method = "writeToNbt", at = @At("RETURN"))
    private void ssca$writeBoughPosture(NbtCompound tag, CallbackInfo ci) {
        var component = (PlayerFormComponent)(Object)this;
        if (component.nowForm instanceof BoughForm && component.nowForm.getBodyType() == PlayerFormBodyType.FERAL) {
            tag.putBoolean(BoughForm.PRONE_TAG, true);
        } else {
            tag.remove(BoughForm.PRONE_TAG);
        }
    }

    @ModifyVariable(target = {@Desc(value = "setForm", args = Identifier.class),
            @Desc(value = "setFallbackForm", args = Identifier.class)},
            at = @At("HEAD"), argsOnly = true, remap = false, require = 2)
    private Identifier ssca$canonicalAssignedForm(Identifier id) {
        return FormIdMigration.canonical(id);
    }
}
