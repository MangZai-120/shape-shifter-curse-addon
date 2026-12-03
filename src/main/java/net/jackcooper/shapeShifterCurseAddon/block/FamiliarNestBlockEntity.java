package net.jackcooper.shapeShifterCurseAddon.block;

import net.jackcooper.shapeShifterCurseAddon.familiar.FamiliarSouls;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Hand;
import net.minecraft.util.ItemScatterer;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.World;

import java.util.UUID;

public final class FamiliarNestBlockEntity extends BlockEntity {
    private static final int HATCH_TICKS = 6000;
    private ItemStack meatball = ItemStack.EMPTY;
    private int progress;
    private UUID sleeper;
    private long reservationUntil;

    public FamiliarNestBlockEntity(BlockPos pos, BlockState state) { super(RegAddonBlockEntities.FAMILIAR_NEST, pos, state); }

    public boolean available(UUID familiar) {
        return meatball.isEmpty() && (sleeper == null || sleeper.equals(familiar) || world.getTime() >= reservationUntil);
    }
    public boolean reserve(UUID familiar) {
        if (!available(familiar)) return false;
        sleeper = familiar;
        reservationUntil = world.getTime() + 50;
        return true;
    }
    public void release(UUID familiar) {
        if (familiar.equals(sleeper)) sleeper = null;
    }

    boolean insert(ServerPlayerEntity player, Hand hand) {
        ItemStack held = player.getStackInHand(hand);
        if (!available(null) || !FamiliarSouls.get(player.getServerWorld()).putInNest(player, held, pos)) return false;
        meatball = held.copyWithCount(1);
        held.decrement(1);
        progress = 0;
        markDirty();
        world.setBlockState(pos, getCachedState().with(FamiliarNestBlock.INCUBATING, true), Block.NOTIFY_ALL);
        return true;
    }

    static void tick(World world, BlockPos pos, BlockState state, FamiliarNestBlockEntity nest) {
        if (nest.meatball.isEmpty()) return;
        int previous = nest.progress;
        if (nest.progress < HATCH_TICKS) {
            nest.progress++;
            nest.markDirty();
        }
        if (nest.progress == HATCH_TICKS && (previous != nest.progress || world.getTime() % 20 == 0)) {
            if (FamiliarSouls.get((ServerWorld)world).hatch((ServerWorld)world, pos, nest.meatball)) {
                nest.meatball = ItemStack.EMPTY;
                nest.progress = 0;
                nest.markDirty();
                world.setBlockState(pos, state.with(FamiliarNestBlock.INCUBATING, false), Block.NOTIFY_ALL);
            }
        }
    }

    void spill(ServerWorld world) {
        if (meatball.isEmpty()) return;
        FamiliarSouls.get(world).removeFromNest(world, pos, meatball);
        ItemScatterer.spawn(world, pos.getX(), pos.getY(), pos.getZ(), meatball);
        meatball = ItemStack.EMPTY;
        progress = 0;
        markDirty();
    }

    @Override protected void writeNbt(NbtCompound tag) {
        super.writeNbt(tag);
        if (!meatball.isEmpty()) {
            tag.put("Meatball", meatball.writeNbt(new NbtCompound()));
            tag.putInt("Progress", progress);
        }
    }
    @Override public void readNbt(NbtCompound tag) {
        super.readNbt(tag);
        meatball = ItemStack.fromNbt(tag.getCompound("Meatball"));
        progress = MathHelper.clamp(tag.getInt("Progress"), 0, HATCH_TICKS);
    }
}
