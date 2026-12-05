package net.jackcooper.shapeShifterCurseAddon.power;

import io.github.apace100.apoli.power.Power;
import io.github.apace100.apoli.power.PowerType;
import io.github.apace100.apoli.power.factory.PowerFactory;
import io.github.apace100.calio.data.SerializableData;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.attribute.EntityAttributeModifier;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;

import java.util.UUID;

public final class BoughTakeRootPower extends Power {
    private static final EntityAttributeModifier RESISTANCE = new EntityAttributeModifier(
            UUID.fromString("83563049-d3f7-4cf1-813b-1964756780ae"), "Bough roots", 1,
            EntityAttributeModifier.Operation.ADDITION);
    private Vec3d previousPosition;

    private BoughTakeRootPower(PowerType<?> type, LivingEntity entity) {
        super(type, entity);
        setTicking(true);
    }

    @Override
    public void tick() {
        if (entity.getWorld().isClient) return;
        // Remote players move by position packets. Their velocity can be zero while walking.
        Vec3d position = entity.getPos();
        boolean still = previousPosition == null
                ? position.squaredDistanceTo(entity.prevX, entity.prevY, entity.prevZ) == 0
                : position.equals(previousPosition);
        previousPosition = position;
        boolean rooted = isActive() && still && entity.isOnGround() && !entity.hasVehicle() && hasSupport();
        var resistance = entity.getAttributeInstance(EntityAttributes.GENERIC_KNOCKBACK_RESISTANCE);
        if (rooted && !resistance.hasModifier(RESISTANCE)) resistance.addTemporaryModifier(RESISTANCE);
        if (!rooted && resistance.hasModifier(RESISTANCE)) resistance.removeModifier(RESISTANCE);
    }

    private boolean hasSupport() {
        Box box = entity.getBoundingBox();
        Box feet = new Box(box.minX, box.minY - 1.0E-6, box.minZ, box.maxX, box.minY, box.maxZ);
        return entity.getWorld().findSupportingBlockPos(entity, feet).isPresent();
    }

    @Override
    public void onRemoved() {
        if (!entity.getWorld().isClient) {
            entity.getAttributeInstance(EntityAttributes.GENERIC_KNOCKBACK_RESISTANCE).removeModifier(RESISTANCE);
        }
    }

    public static PowerFactory<Power> createFactory() {
        return new PowerFactory<Power>(new Identifier("ssc_addon", "bough_take_root"),
                new SerializableData(), data -> BoughTakeRootPower::new).allowCondition();
    }
}
