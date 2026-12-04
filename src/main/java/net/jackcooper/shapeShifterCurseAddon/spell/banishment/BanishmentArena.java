package net.jackcooper.shapeShifterCurseAddon.spell.banishment;

import java.util.List;
import java.util.UUID;
import net.jackcooper.shapeShifterCurseAddon.spell.DomainRules;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.util.math.Vec3d;

public final class BanishmentArena {
    public static final double RADIUS = 12;
    public final UUID caster;
    public final UUID target;
    public final Vec3d center;
    public final List<DomainRules.Shell> shells;

    BanishmentArena(UUID caster, UUID target, Vec3d center) {
        this.caster = caster;
        this.target = target;
        this.center = center;
        this.shells = List.of(new DomainRules.Shell(center, RADIUS, RADIUS, true));
    }

    void write(PacketByteBuf buffer) {
        buffer.writeUuid(caster);
        buffer.writeUuid(target);
        buffer.writeDouble(center.x);
        buffer.writeDouble(center.y);
        buffer.writeDouble(center.z);
    }

    public static BanishmentArena read(PacketByteBuf buffer) {
        return new BanishmentArena(buffer.readUuid(), buffer.readUuid(),
                new Vec3d(buffer.readDouble(), buffer.readDouble(), buffer.readDouble()));
    }
}
