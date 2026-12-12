package net.jackcooper.shapeShifterCurseAddon.ability;

import net.jackcooper.shapeShifterCurseAddon.mixin.entity.BoughFireBlockAccessor;
import net.jackcooper.shapeShifterCurseAddon.spell.banishment.Banishment;
import net.minecraft.block.AbstractFireBlock;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.block.CampfireBlock;
import net.minecraft.entity.LivingEntity;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.registry.tag.FluidTags;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.GameRules;
import net.minecraft.world.RaycastContext;

public final class BoughFire {
    private static final int CONTACT_SECONDS = 8;
    public interface BurnClock {
        boolean ssca$heldBurnTick();
    }

    private BoughFire() {}

    public static void tick(ServerPlayerEntity player) {
        if (!BoughStance.isBough(player)) return;
        boolean burning = player.isOnFire();
        if ((!burning && player.age % 20 != 0) || !player.isAlive() || player.isSpectator()
                || player.isWet() || player.isFireImmune() || player.inPowderSnow) return;
        ServerWorld world = player.getServerWorld();
        if (burning) {
            for (LivingEntity other : world.getEntitiesByClass(LivingEntity.class, player.getBoundingBox().expand(.05),
                    // Fire protection can only shorten the vanilla contact duration.
                    e -> e != player && e.getFireTicks() < CONTACT_SECONDS * 20
                            && e.isAlive() && !e.isSpectator() && !e.isFireImmune() && !e.isWet()
                            && !Banishment.separated(player, e)))
                other.setOnFireFor(CONTACT_SECONDS);
        }
        if (player.age % 20 != 0) return;
        if (burning && (Banishment.isReserved(player) || !world.getGameRules().getBoolean(GameRules.DO_FIRE_TICK))) return;
        if (player.getRandom().nextInt(3) != 0) return;
        Box body = player.getBoundingBox();
        Vec3d center = body.getCenter();
        BlockPos seed = null;
        int candidates = 0;
        for (BlockPos pos : BlockPos.iterate(BlockPos.ofFloored(body.minX - 1, body.minY - 1, body.minZ - 1),
                BlockPos.ofFloored(body.maxX + 1, body.maxY + 1, body.maxZ + 1))) {
            if (!world.isInBuildLimit(pos) || !world.isChunkLoaded(pos) || !world.getWorldBorder().contains(pos)) continue;
            var state = world.getBlockState(pos);
            if (!burning) {
                if (!(state.isIn(BlockTags.FIRE) || state.getFluidState().isIn(FluidTags.LAVA) || CampfireBlock.isLitCampfire(state))) continue;
            } else if (!state.isAir() || !world.canPlayerModifyAt(player, pos) || world.hasRain(pos)
                    || ((BoughFireBlockAccessor)Blocks.FIRE).ssca$burnChance(world, pos) == 0) continue;
            var hit = world.raycast(new RaycastContext(center, Vec3d.ofCenter(pos), RaycastContext.ShapeType.COLLIDER,
                    RaycastContext.FluidHandling.NONE, player));
            if (hit.getType() != HitResult.Type.MISS && !hit.getBlockPos().equals(pos)) continue;
            if (!burning) {
                player.setOnFireFor(4);
                return;
            }
            if (player.getRandom().nextInt(++candidates) == 0) seed = pos.toImmutable();
        }
        if (seed != null) {
            var fire = AbstractFireBlock.getState(world, seed);
            if (fire.canPlaceAt(world, seed)) world.setBlockState(seed, fire, Block.NOTIFY_ALL);
        }
    }
}
