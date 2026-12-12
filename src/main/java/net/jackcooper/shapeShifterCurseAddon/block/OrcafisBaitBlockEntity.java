package net.jackcooper.shapeShifterCurseAddon.block;

import java.util.UUID;
import net.jackcooper.shapeShifterCurseAddon.entity.OrcafisLure;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.registry.tag.FluidTags;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

public final class OrcafisBaitBlockEntity extends BlockEntity {
    private static final int FLOAT_TICKS = 20, SINK_TICKS = 20;
    private UUID angler;
    private long readyAt;
    private int sinkAge, depth;

    OrcafisBaitBlockEntity(BlockPos pos, BlockState state) {
        super(RegAddonBlockEntities.ORCAFIS_BAIT, pos, state);
    }

    void offer(ServerWorld world, PlayerEntity player) {
        if (angler != null) return;
        angler = player.getUuid();
        readyAt = world.getTime() + FLOAT_TICKS;
        markDirty();
        world.scheduleBlockTick(pos, getCachedState().getBlock(), FLOAT_TICKS);
    }

    void tryLure(ServerWorld world) {
        if (angler == null) return;
        // A tick for a replaced bait can fire early. A longer delay means the chunk was
        // saved ahead of the world clock, so trust the scheduled tick's saved delay.
        long remaining = readyAt - world.getTime();
        if (remaining > 0 && remaining <= FLOAT_TICKS) {
            world.scheduleBlockTick(pos, getCachedState().getBlock(), (int)remaining);
            return;
        }
        PlayerEntity player = world.getPlayerByUuid(angler);
        angler = null;
        markDirty();
        if (player == null || !player.isAlive() || player.isSpectator() || !pos.isWithinDistance(player.getPos(), 128)) return;
        Text failure = OrcafisLure.attract(world, pos, player);
        if (failure != null) {
            player.sendMessage(failure, true);
            return;
        }
        world.setBlockState(pos, getCachedState().with(OrcafisBaitBlock.SINKING, true), Block.NOTIFY_ALL);
        world.scheduleBlockTick(pos, getCachedState().getBlock(), SINK_TICKS);
    }

    static void sink(World world, BlockPos pos, BlockState state, OrcafisBaitBlockEntity bait) {
        if (bait.sinkAge == 0) {
            while (bait.depth < 4 && world.getFluidState(pos.down(bait.depth + 1)).isIn(FluidTags.WATER)) bait.depth++;
        }
        bait.sinkAge++;
        double y = pos.getY() - .2 - bait.sinkDistance(0);
        for (int i = 0; i < 2; i++) {
            world.addParticle(ParticleTypes.BUBBLE, pos.getX() + .25 + world.random.nextDouble() * .5, y,
                    pos.getZ() + .25 + world.random.nextDouble() * .5, 0, .06, 0);
        }
    }

    public float sinkDistance(float tickDelta) {
        float t = Math.min(1, (sinkAge + tickDelta) / SINK_TICKS);
        return Math.max(0, depth - .25f) * t * t;
    }

    @Override protected void writeNbt(NbtCompound tag) {
        super.writeNbt(tag);
        if (angler != null) {
            tag.putUuid("Angler", angler);
            tag.putLong("ReadyAt", readyAt);
        }
    }

    @Override public void readNbt(NbtCompound tag) {
        super.readNbt(tag);
        angler = tag.containsUuid("Angler") ? tag.getUuid("Angler") : null;
        readyAt = tag.getLong("ReadyAt");
    }
}
