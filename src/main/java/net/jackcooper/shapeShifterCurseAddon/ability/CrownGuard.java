package net.jackcooper.shapeShifterCurseAddon.ability;

import io.github.apace100.apoli.power.CooldownPower;
import io.github.apace100.apoli.power.PowerType;
import io.github.apace100.apoli.power.PowerTypeReference;
import net.jackcooper.shapeShifterCurseAddon.compat.FormPerks;
import net.jackcooper.shapeShifterCurseAddon.cooldown.SkillCooldowns;
import net.jackcooper.shapeShifterCurseAddon.network.SustainedVisuals;
import net.jackcooper.shapeShifterCurseAddon.network.VisualRecipe.Kind;
import net.jackcooper.shapeShifterCurseAddon.util.AbilityUseGuard;
import net.jackcooper.shapeShifterCurseAddon.util.FormIdentifiers;
import net.jackcooper.shapeShifterCurseAddon.util.SkillBlocker;
import net.jackcooper.shapeShifterCurseAddon.util.WhitelistUtils;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.onixary.shapeShifterCurseFabric.mana.ManaUtils;

public final class CrownGuard {
    private static final PowerType<?> HELD = new PowerTypeReference<>(
            new Identifier("shape-shifter-curse", "form_sika_deer_3_antler_block_held"));
    private static final int WALL_TICKS = 30;
    private static final String SHELTER = FormPerks.CROWN_SHELTER.toString();
    private final ServerPlayerEntity player;
    private long raisedSince = -1;
    private Vec3d anchor;
    private long plantedSince, blockUntil = -1;
    private double halfWidth = 2.5;
    private Wall wall;
    private long wallEnd;

    private record Wall(Vec3d origin, float yaw, double width) {}

    CrownGuard(ServerPlayerEntity player) {
        this.player = player;
    }

    private static boolean raised(PlayerEntity player) {
        return HELD.get(player) instanceof CooldownPower held && held.getRemainingTicks() > 0;
    }

    public static Vec3d strafe(PlayerEntity player, Vec3d motion) {
        if (motion.horizontalLengthSquared() < 1.0e-12 || !FormPerks.has(player, FormPerks.CROWN_STRAFE)
                || !raised(player) || AbilityUseGuard.blocked(player)) return motion;
        // Work after vanilla normalizes diagonal input. The forward component stays unchanged.
        Vec3d side = Vec3d.fromPolar(0, player.getYaw() - 90);
        return motion.add(side.multiply(motion.dotProduct(side) * .5));
    }

    private boolean available() {
        return !AbilityUseGuard.blocked(player)
                && !SkillBlocker.isSkillBlocked(player, FormIdentifiers.CROWNWOOD.getPath(), "crown_guard");
    }

    boolean guarding() {
        return raised(player) && available();
    }

    void blocked() {
        if (FormPerks.has(player, FormPerks.CROWN_SHELTER) && guarding())
            blockUntil = player.getWorld().getTime() + 40;
    }

    // Only SSC's release action can leave shade. Expiry from lost courage or crowd control cannot.
    void lower() {
        long now = player.getWorld().getTime();
        if (now > blockUntil || !guarding() || !FormPerks.has(player, FormPerks.CROWN_SHELTER)
                || player.isUsingItem() || ManaUtils.getPlayerMana(player) <= 25
                || SkillCooldowns.remaining(player, SHELTER) > 0) return;
        wall = new Wall(player.getPos(), player.getYaw(), halfWidth);
        wallEnd = now + WALL_TICKS;
        blockUntil = -1;
        SkillCooldowns.force(player, SHELTER, 200);
    }

    void tick() {
        long now = player.getWorld().getTime();
        if (guarding()) {
            wall = null;
            if (raisedSince < 0) raisedSince = now;
            if (anchor == null || player.squaredDistanceTo(anchor) > 1) {
                anchor = player.getPos();
                plantedSince = now;
            }
            halfWidth = now - plantedSince >= 20 && FormPerks.has(player, FormPerks.CROWN_SPREAD) ? 3.5 : 2.5;
            SustainedVisuals.touch(player, Kind.CROWN_GUARD, (int) (now - raisedSince), 0, halfWidth, 0);
            return;
        }
        raisedSince = -1;
        anchor = null;
        halfWidth = 2.5;
        blockUntil = -1;
        if (wall == null) return;
        if (now >= wallEnd || !FormPerks.has(player, FormPerks.CROWN_SHELTER) || !available()) {
            wall = null;
            return;
        }
        // A timed guard uses a fixed position and heading instead of the current player transform.
        SustainedVisuals.touchAt(player, Kind.CROWN_GUARD, wall.origin, (int) (now + WALL_TICKS - wallEnd),
                WALL_TICKS, wall.width, Math.toRadians(MathHelper.wrapDegrees(wall.yaw)));
    }

    boolean shelters(LivingEntity victim, LivingEntity attacker) {
        return wall != null && !raised(player) && player.getWorld().getTime() < wallEnd
                && FormPerks.has(player, FormPerks.CROWN_SHELTER) && available()
                && crosses(victim, attacker, wall.origin, wall.yaw, wall.width);
    }

    boolean covers(LivingEntity victim, LivingEntity attacker) {
        return victim != player && guarding() && crosses(victim, attacker, player.getPos(), player.getYaw(), halfWidth);
    }

    private boolean crosses(LivingEntity victim, LivingEntity attacker, Vec3d origin, float yaw, double width) {
        if (origin.squaredDistanceTo(victim.getPos()) > 32) return false;
        Vec3d normal = Vec3d.fromPolar(0, yaw);
        Vec3d center = origin.add(normal.multiply(.85)).add(0, 1.2, 0);
        Vec3d start = attacker.getEyePos().subtract(center), end = victim.getEyePos().subtract(center);
        double from = start.dotProduct(normal), to = end.dotProduct(normal);
        if (from <= 0 || to >= 0 || to < -5) return false;
        Vec3d crossing = start.lerp(end, from / (from - to));
        return Math.abs(crossing.y) <= 1.3 && crossing.horizontalLengthSquared() <= width * width
                && WhitelistUtils.isBuffTarget(player, victim);
    }
}
