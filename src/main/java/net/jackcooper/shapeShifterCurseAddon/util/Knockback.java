package net.jackcooper.shapeShifterCurseAddon.util;

import net.jackcooper.shapeShifterCurseAddon.forms.OrcafisBabyForm;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;

/** Combat impulses only. Pulls, movement skills and head-on Surf recoil have their own rules. */
public final class Knockback {
    private Knockback() {}

    public static boolean immune(Entity target) {
        return target instanceof PlayerEntity player && OrcafisBabyForm.is(player);
    }

    public static void add(LivingEntity target, double x, double y, double z) {
        if (immune(target)) return;
        target.addVelocity(x, y, z);
        target.velocityModified = true;
    }
}
