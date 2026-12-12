package net.jackcooper.shapeShifterCurseAddon.block;

import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

public final class OrcafisHeadBlockEntity extends BlockEntity {
    private int poweredTicks;
    private boolean powered;

    public OrcafisHeadBlockEntity(BlockPos pos, BlockState state) {
        super(RegAddonBlockEntities.ORCAFIS_HEAD, pos, state);
    }

    static void tick(World world, BlockPos pos, BlockState state, OrcafisHeadBlockEntity head) {
        head.powered = world.isReceivingRedstonePower(pos);
        if (head.powered) head.poweredTicks = (head.poweredTicks + 1) % 10;
    }

    public float poweredTicks(float tickDelta) {
        return powered ? poweredTicks + tickDelta : poweredTicks;
    }
}
