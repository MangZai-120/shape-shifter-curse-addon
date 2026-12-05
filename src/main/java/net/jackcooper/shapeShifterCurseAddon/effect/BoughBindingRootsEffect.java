package net.jackcooper.shapeShifterCurseAddon.effect;

import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.attribute.EntityAttributeModifier;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.entity.effect.StatusEffectCategory;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.minecraft.util.shape.VoxelShapes;

import java.util.UUID;

public final class BoughBindingRootsEffect extends StatusEffect {
    public static final double REACH = 3.0;
    public static final UUID SPEED_MODIFIER = UUID.fromString("fb2cf73f-a6fb-4972-925c-c6370cced5a1");

    public BoughBindingRootsEffect() {
        super(StatusEffectCategory.HARMFUL, 0x715334);
        addAttributeModifier(EntityAttributes.GENERIC_MOVEMENT_SPEED, SPEED_MODIFIER.toString(),
                -0.35, EntityAttributeModifier.Operation.MULTIPLY_TOTAL);
    }

    /** Top of the nearest block surface under the feet, or NaN at and beyond the roots' reach. */
    public static double groundYInReach(LivingEntity target) {
        Box body = target.getBoundingBox();
        Box belowFeet = new Box(body.minX, body.minY - REACH - 1.0E-6, body.minZ,
                body.maxX, body.minY, body.maxZ);
        var surfaces = target.getWorld().getBlockCollisions(target, belowFeet);
        double drop = VoxelShapes.calculateMaxOffset(Direction.Axis.Y, body, surfaces, -REACH);
        return drop > -REACH ? body.minY + drop : Double.NaN;
    }
}
