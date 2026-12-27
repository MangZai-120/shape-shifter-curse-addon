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
 * 药品存储箱方块（jackcooper）：专存压缩能量药水（feed_potion），支持漏斗互通。
 * <p>右键打开界面（8 个存储槽）；破坏时掉落槽内物品。
 * <p>储药柜造型（门面朝 {@link #FACING}），放置时门面朝向放置者（同汲取器/装瓶器的开口朝向逻辑）。
 */
public class PotionStorageBoxBlock extends HorizontalInventoryBlock {

	/** 门面所朝的水平方向。 */
	public static final DirectionProperty FACING = Properties.HORIZONTAL_FACING;

	public PotionStorageBoxBlock(Settings settings) {
		super(settings);
	}

	@Nullable
	@Override
	public BlockEntity createBlockEntity(BlockPos pos, BlockState state) {
		return new PotionStorageBoxBlockEntity(pos, state);
	}

	@Nullable
	@Override
	public <T extends BlockEntity> BlockEntityTicker<T> getTicker(World world, BlockState state, BlockEntityType<T> type) {
		// 仅服务端 tick（自动合并同类药水）
		return world.isClient ? null
				: checkType(type, RegAddonBlockEntities.POTION_STORAGE_BOX_BE, PotionStorageBoxBlockEntity::tick);
	}

	@Nullable
	@Override
	Inventory inventoryAt(World world, BlockPos pos) {
		return world.getBlockEntity(pos) instanceof PotionStorageBoxBlockEntity inventory ? inventory : null;
	}
}
