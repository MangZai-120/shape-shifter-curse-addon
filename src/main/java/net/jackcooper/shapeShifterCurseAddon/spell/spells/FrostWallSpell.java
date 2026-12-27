package net.jackcooper.shapeShifterCurseAddon.spell.spells;

import net.jackcooper.shapeShifterCurseAddon.ability.NightmareSpookManager;
import java.util.ArrayList;
import java.util.List;
import java.util.WeakHashMap;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricEntityTypeBuilder;
import net.jackcooper.shapeShifterCurseAddon.balance.BalanceReader;
import net.jackcooper.shapeShifterCurseAddon.entity.FrostWallPillarEntity;
import net.jackcooper.shapeShifterCurseAddon.network.DecorationParticles;
import net.jackcooper.shapeShifterCurseAddon.sound.AddonSoundRange;
import net.jackcooper.shapeShifterCurseAddon.spell.DomainManager;
import net.jackcooper.shapeShifterCurseAddon.spell.NeoLegacyCasting;
import net.jackcooper.shapeShifterCurseAddon.spell.Spell;
import net.jackcooper.shapeShifterCurseAddon.spell.SpellRarity;
import net.jackcooper.shapeShifterCurseAddon.spell.research.RuneCastContext;
import net.jackcooper.shapeShifterCurseAddon.spell.research.RuneModifiers.Stat;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.SpawnGroup;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.Identifier;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

/** The same row is checked for the local preview, release lock and final placement. */
public final class FrostWallSpell extends Spell {
    private static final BalanceReader BAL = new BalanceReader("spells.frost_wall");
    private static final double MAX_RANGE = 24.0;
    private static final int DURATION_TICKS = 80;
    private final WeakHashMap<ServerPlayerEntity, Direction> lockedRows = new WeakHashMap<>();

    public static final EntityType<FrostWallPillarEntity> PILLAR =
            FabricEntityTypeBuilder.<FrostWallPillarEntity>create(SpawnGroup.MISC, FrostWallPillarEntity::new)
                    .dimensions(FrostWallPillarEntity.SIZE).trackRangeChunks(6)
                    .disableSaving().disableSummon().build();

    public FrostWallSpell() {
        super(new Identifier("ssc_addon", "frost_wall"), SpellRarity.WHITE);
    }

    @Override public double getAimMaxRange() {
        return RuneCastContext.current().scale(BAL.d("max_range", MAX_RANGE), Stat.DISTANCE)
                * RuneCastContext.formationRange();
    }

    @Override public Vec3d getAimPoint(PlayerEntity caster, int level) {
        BlockHitResult hit = computeAimHit(caster, getAimMaxRange(caster, level));
        if (hit == null || hit.getSide() != Direction.UP || hit.isInsideBlock()) return null;
        // Use the struck cell even when the hit lies exactly on an edge shared by two blocks.
        BlockPos block = hit.getBlockPos();
        return new Vec3d(block.getX() + 0.5, hit.getPos().y, block.getZ() + 0.5);
    }

    public List<Vec3d> preview(PlayerEntity caster, int level) {
        return row(caster, getAimPoint(caster, level), caster.getHorizontalFacing().rotateYClockwise());
    }

    @Override public Vec3d captureCastTarget(ServerPlayerEntity caster, int level) {
        Vec3d target = getAimPoint(caster, level);
        Direction across = caster.getHorizontalFacing().rotateYClockwise();
        if (row(caster, target, across).isEmpty()) return null;
        // A quick release may lock a point several ticks before the cast completes.
        lockedRows.put(caster, across);
        return target;
    }

    @Override public void onChannelEnded(ServerPlayerEntity caster, boolean interrupted) {
        if (interrupted) lockedRows.remove(caster);
    }

    @Override public boolean canCast(ServerPlayerEntity caster) {
        return !preview(caster, 1).isEmpty();
    }

    private static List<Vec3d> row(PlayerEntity caster, Vec3d target, Direction across) {
        if (target == null) return List.of();
        World world = caster.getWorld();
        BlockPos ground = BlockPos.ofFloored(target.x, target.y - 1.0e-5, target.z);
        List<Vec3d> positions = new ArrayList<>(5);
        for (int offset = -2; offset <= 2; offset++) {
            BlockPos support = ground.offset(across, offset);
            if (!world.isChunkLoaded(support.getX() >> 4, support.getZ() >> 4)
                    || !world.isInBuildLimit(support) || !world.getWorldBorder().contains(support)) continue;
            double surface = FrostWallPillarEntity.surface(world, support);
            if (!Double.isFinite(surface) || Math.abs(surface - target.y) > 1.0e-5) continue;
            Vec3d feet = new Vec3d(support.getX() + 0.5, surface, support.getZ() + 0.5);
            Box bounds = FrostWallPillarEntity.SIZE.getBoxAt(feet);
            if (bounds.maxY > world.getTopY()
                    || DomainManager.blocksAimBoundary(world, caster.getPos(), feet)
                    || DomainManager.blocksAimBoundary(world, feet, feet.add(0, bounds.getYLength(), 0))
                    || world.getBlockCollisions(null, bounds).iterator().hasNext()
                    || !world.getOtherEntities(null, bounds, entity -> entity.isAlive() && !entity.isSpectator()
                            && (entity instanceof LivingEntity || entity.isCollidable())
                            && (!(caster instanceof ServerPlayerEntity server) || !NightmareSpookManager.isIllusion(entity)
                                    || entity.canBeSpectated(server))).isEmpty()) continue;
            positions.add(feet);
        }
        return positions;
    }

    @Override public void cast(ServerPlayerEntity caster, float power, boolean solo) {
        cast(caster, power, solo, 1);
    }

    @Override public void cast(ServerPlayerEntity caster, float power, boolean solo, int level) {
        Vec3d target = getCastTarget(caster, level);
        Direction across = lockedRows.remove(caster);
        if (across == null) across = caster.getHorizontalFacing().rotateYClockwise();
        ServerWorld world = caster.getServerWorld();
        int baseTicks = Math.round(BAL.i("duration_ticks", DURATION_TICKS) * getSpeedMultiplier(level));
        int duration = RuneCastContext.current().duration(baseTicks, Stat.SHIELD_DURATION);
        boolean placed = false;
        for (Vec3d feet : row(caster, target, across)) {
            FrostWallPillarEntity pillar = new FrostWallPillarEntity(PILLAR, world);
            // 位置由锁定时的整排坐标决定，跳过被占用的格子不会挪动其余冰段。
            int offset = (int) ((feet.x - target.x) * across.getOffsetX()
                    + (feet.z - target.z) * across.getOffsetZ());
            pillar.raise(caster, feet, across, offset, power, duration);
            if (!world.spawnEntity(pillar)) continue;
            placed = true;
            DecorationParticles.spawn(world, caster, ParticleTypes.SNOWFLAKE,
                    feet.x, feet.y + 0.3, feet.z, 8, 0.33, 0.23, 0.33, 0.045);
        }
        if (!placed) {
            caster.sendMessage(getCastFailureMessage(caster), true);
            NeoLegacyCasting.miss();
            return;
        }
        AddonSoundRange.play(world, null, target.x, target.y, target.z,
                SoundEvents.BLOCK_AMETHYST_CLUSTER_PLACE, SoundCategory.PLAYERS, 1.1f, 0.65f);
        AddonSoundRange.play(world, null, target.x, target.y, target.z,
                SoundEvents.ENTITY_PLAYER_HURT_FREEZE, SoundCategory.PLAYERS, 0.6f, 0.85f);
    }
}
