package net.jackcooper.shapeShifterCurseAddon.ability;

import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

final class SpiderSilk {
	private SpiderSilk() {}

	/** 两端各留出 0.6 格，让贴墙的锚点和玩家不计入丝线穿过的墙厚。 */
	static boolean isObstructed(World world, Vec3d from, Vec3d to, double maxObscuredBlocks) {
		double length = from.distanceTo(to);
		if (length < 2.0) return false;

		int samples = MathHelper.ceil(length * 2.0);
		double endpointMargin = 0.6 / length;
		Vec3d direction = to.subtract(from).normalize();
		double obscured = 0.0;
		for (int i = 0; i < samples; i++) {
			double fraction = (i + 0.5) / samples;
			if (fraction < endpointMargin || fraction > 1.0 - endpointMargin) continue;

			BlockPos pos = BlockPos.ofFloored(from.add(direction.multiply(length * fraction)));
			if (world.getBlockState(pos).isSolidBlock(world, pos)) {
				obscured += 0.5;
				if (obscured > maxObscuredBlocks) return true;
			}
		}
		return false;
	}
}
