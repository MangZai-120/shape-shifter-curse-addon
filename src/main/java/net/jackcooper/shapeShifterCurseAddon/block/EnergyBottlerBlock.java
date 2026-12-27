package net.jackcooper.shapeShifterCurseAddon.block;

import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.BlockEntityTicker;
import net.minecraft.block.entity.BlockEntityType;
import net.minecraft.inventory.Inventory;
import net.minecraft.state.property.DirectionProperty;
import net.minecraft.state.property.Properties;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;

/**
 * 能量装瓶器方块（jackcooper）：类炼药台的三线并行装瓶机。
 * <p>右键打开界面（3 空瓶输入槽 + 3 能量瓶输出槽 + 能量条 + 手动/自动按钮）；逻辑由
 * {@link EnergyBottlerBlockEntity#tick} 驱动。从相邻能量网络抽能量，破坏时掉落槽内物品。
 */
public class EnergyBottlerBlock extends HorizontalInventoryBlock {

	/** 开口所朝的水平方向（同汲取器：放置时开口朝向放置者）。 */
	public static final DirectionProperty FACING = Properties.HORIZONTAL_FACING;

	public EnergyBottlerBlock(Settings settings) {
		super(settings);
	}

	@Nullable
	@Override
	public BlockEntity createBlockEntity(BlockPos pos, BlockState state) {
		return new EnergyBottlerBlockEntity(pos, state);
	}

	@Nullable
	@Override
	public <T extends BlockEntity> BlockEntityTicker<T> getTicker(World world, BlockState state, BlockEntityType<T> type) {
		return world.isClient ? null
				: checkType(type, RegAddonBlockEntities.ENERGY_BOTTLER_BE, EnergyBottlerBlockEntity::tick);
	}

	@Nullable
	@Override
	Inventory inventoryAt(World world, BlockPos pos) {
		return world.getBlockEntity(pos) instanceof EnergyBottlerBlockEntity inventory ? inventory : null;
	}
}
