package net.jackcooper.shapeShifterCurseAddon.ability;

import net.fabricmc.fabric.api.event.player.AttackBlockCallback;
import net.jackcooper.shapeShifterCurseAddon.forms.OrcafisBabyForm;
import net.jackcooper.shapeShifterCurseAddon.spell.DomainManager;
import net.jackcooper.shapeShifterCurseAddon.spell.pocket.PocketSpaceManager;
import net.jackcooper.shapeShifterCurseAddon.util.PowerUtils;
import net.minecraft.block.BlockState;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.RegistryKey;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.stat.Stats;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

/** One pickaxe swing, oriented by the first hit even if the player turns before finishing. */
public final class OrcafisMining {
    // The same talent scales breaking progress by 1 / 1.33 on both sides.
    private static final Identifier POWER = new Identifier("ssc_addon", "orca_mining");
    private static final BlockPos[][] OFFSETS = new BlockPos[Direction.values().length][17];

    static {
        // The center is mined by vanilla. Finish the front layer before moving one block inward.
        for (Direction face : Direction.values()) {
            int x = face.getAxis() == Direction.Axis.X ? 0 : 1;
            int y = face.getAxis() == Direction.Axis.Y ? 0 : 1;
            int z = face.getAxis() == Direction.Axis.Z ? 0 : 1;
            int i = 0;
            for (int depth = 0; depth < 2; depth++) {
                BlockPos center = BlockPos.ORIGIN.offset(face.getOpposite(), depth);
                for (BlockPos offset : BlockPos.iterateOutwards(center, x, y, z)) {
                    if (!offset.equals(BlockPos.ORIGIN)) OFFSETS[face.ordinal()][i++] = offset.toImmutable();
                }
            }
        }
    }

    private final RegistryKey<World> dimension;
    private final BlockPos origin;
    private final Direction face;
    private final ItemStack pickaxe;
    private BlockState center;
    private BlockPos target;
    private int mined;

    private OrcafisMining(ServerPlayerEntity miner, BlockPos pos, Direction face) {
        dimension = miner.getWorld().getRegistryKey();
        origin = pos.toImmutable();
        target = origin;
        this.face = face;
        pickaxe = miner.getMainHandStack();
    }

    static void register() {
        AttackBlockCallback.EVENT.register((player, world, hand, pos, face) -> {
            if (player instanceof ServerPlayerEntity miner && OrcafisBabyForm.is(miner)) {
                OrcafisBabySkills.STATE.get(miner).mining = PowerUtils.isActive(miner, POWER)
                        ? new OrcafisMining(miner, pos, face) : null;
            }
            return ActionResult.PASS;
        });
    }

    public static OrcafisMining take(ServerPlayerEntity miner, BlockPos pos) {
        OrcafisBabySkills skills = OrcafisBabySkills.STATE.get(miner);
        OrcafisMining hit = skills.mining;
        if (hit == null || !hit.origin.equals(pos)) return null;
        skills.mining = null;
        ServerWorld world = miner.getServerWorld();
        if (hit.dimension != world.getRegistryKey() || hit.pickaxe != miner.getMainHandStack()
                || !PowerUtils.isActive(miner, POWER)) return null;
        hit.center = world.getBlockState(pos);
        return hit.pickaxe.isSuitableFor(hit.center) ? hit : null;
    }

    /** Count only removals in this swing, not canceled or unrelated breaks from other callbacks. */
    public boolean postMine(ServerPlayerEntity miner, ItemStack stack, BlockState state, BlockPos pos, boolean removed) {
        if (stack != pickaxe || !target.equals(pos)) return true;
        if (!removed) return false;
        // Let the pickaxe apply its normal durability modifiers on every second block.
        boolean charge = ++mined % 2 == 0;
        if (charge && state.getHardness(miner.getWorld(), pos) != 0) return true;
        miner.incrementStat(Stats.USED.getOrCreateStat(stack.getItem()));
        // Vanilla normally skips wear at zero hardness. This block still completes a pair.
        if (charge) stack.damage(1, miner, player -> player.sendEquipmentBreakStatus(EquipmentSlot.MAINHAND));
        return false;
    }

    public void mineArea(ServerPlayerEntity miner) {
        ServerWorld world = miner.getServerWorld();
        if (world.getRegistryKey() != dimension || !miner.isAlive() || miner.isSpectator()
                || world.getBlockState(origin) == center) return;
        Vec3d eyes = DomainManager.hasFields(world) ? miner.getEyePos() : null;
        OrcafisBabySkills skills = OrcafisBabySkills.STATE.get(miner);
        skills.miningArea = true;
        try {
            BlockPos.Mutable cursor = new BlockPos.Mutable();
            for (BlockPos offset : OFFSETS[face.ordinal()]) {
                if (pickaxe.isEmpty() || miner.getMainHandStack() != pickaxe) return;
                cursor.set(origin, offset);
                if (!world.isInBuildLimit(cursor) || !world.isChunkLoaded(cursor)) continue;
                BlockState state = world.getBlockState(cursor);
                if (state.isAir() || !pickaxe.isSuitableFor(state) || !world.canPlayerModifyAt(miner, cursor)
                        || !PocketSpaceManager.canChangeBlock(world, cursor)
                        || (eyes != null && DomainManager.blocksCrossBoundary(world, eyes, cursor.toCenterPos()))) continue;
                // Other mods may keep a reference to the position passed into mining callbacks.
                target = cursor.toImmutable();
                if (state.calcBlockBreakingDelta(miner, world, target) > 0) miner.interactionManager.tryBreakBlock(target);
            }
        } finally {
            skills.miningArea = false;
        }
    }
}
