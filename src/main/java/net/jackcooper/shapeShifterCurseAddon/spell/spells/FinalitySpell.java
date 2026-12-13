package net.jackcooper.shapeShifterCurseAddon.spell.spells;

import net.jackcooper.shapeShifterCurseAddon.balance.BalanceReader;
import net.jackcooper.shapeShifterCurseAddon.spell.DomainManager;
import net.jackcooper.shapeShifterCurseAddon.spell.Finality;
import net.jackcooper.shapeShifterCurseAddon.spell.Spell;
import net.jackcooper.shapeShifterCurseAddon.spell.SpellBacklash;
import net.jackcooper.shapeShifterCurseAddon.spell.SpellRarity;
import net.jackcooper.shapeShifterCurseAddon.spell.research.RuneCastContext;
import net.jackcooper.shapeShifterCurseAddon.spell.research.RuneModifiers.Stat;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Identifier;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;

public final class FinalitySpell extends Spell {
    private static final BalanceReader BALANCE = new BalanceReader("spells.finality");
    private static final double MAX_RANGE = 20;
    private static final double BASE_RADIUS = 8;

    public FinalitySpell() {
        super(new Identifier("ssc_addon", "finality"), SpellRarity.RED);
    }

    @Override
    public boolean requiresTargetBeforeChannel() { return true; }

    @Override
    public double getAimMaxRange() {
        return Math.min(MAX_RANGE, BALANCE.d("max_range", MAX_RANGE));
    }

    @Override
    public double getAimRadius(int level) {
        double radius = BALANCE.d("base_radius", BASE_RADIUS) * getSpeedMultiplier(level);
        return Math.min(Finality.MAX_RADIUS, RuneCastContext.current().scale(radius, Stat.AREA));
    }

    @Override
    public Vec3d getAimPoint(PlayerEntity caster, int level) {
        double range = getAimMaxRange();
        var hit = raycastAim(caster, range);
        Vec3d point = hit.getPos();
        var world = caster.getWorld();
        if (DomainManager.blocksAimBoundary(world, caster.getPos(), point)) return null;
        // Only lift ground hits. The end of a sky ray is already the center of the hole.
        Vec3d center = hit.getType() == HitResult.Type.BLOCK && hit.getSide() == Direction.UP
                ? point.add(0, Finality.HEIGHT, 0) : point;
        Vec3d eye = caster.getEyePos();
        Vec3d offset = center.subtract(eye);
        if (offset.lengthSquared() > range * range) center = eye.add(offset.normalize().multiply(range));
        if (DomainManager.blocksAimBoundary(world, point, center)
                || DomainManager.blocksAimBoundary(world, caster.getPos(), center)) return null;
        return center;
    }

    @Override
    public SpellBacklash.Effects backlashEffects(ServerPlayerEntity caster, float power, boolean solo, int level) {
        return SpellBacklash.Effects.hit(power);
    }

    @Override
    public void cast(ServerPlayerEntity caster, float power, boolean solo) {
        cast(caster, power, solo, 1);
    }

    @Override
    public void cast(ServerPlayerEntity caster, float power, boolean solo, int level) {
        Vec3d center = getCastTarget(caster, level);
        if (center == null || DomainManager.blocksPath(caster.getWorld(), caster.getPos(), center, 0)) return;
        double radius = getAimRadius(level);
        if (radius <= 0) return;
        Finality.open(caster, center, radius, power,
                solo ? null : ssc_addon$getRefundCastId(), ssc_addon$takePendingExp());
    }
}
