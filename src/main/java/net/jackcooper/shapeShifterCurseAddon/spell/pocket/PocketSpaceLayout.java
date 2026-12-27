package net.jackcooper.shapeShifterCurseAddon.spell.pocket;

/**
 * 口袋空间布局：网格从 (0,0) 起、每 512 格一个槽位、方形螺旋向外编号（越靠近原点编号越小），
 * 全部房间同一水平高度（地面 Y=64），永不垂直叠放。
 */
public record PocketSpaceLayout(int index, int level) {
	public static final int FLOOR_Y = 64;
	public static final double PORTAL_BASE_HEIGHT = 1.5 / 16.0;
	public static final double PORTAL_TOP_HEIGHT = 2.0 / 16.0;
	public static final double PORTAL_INSET = 2.0 / 16.0;
	public static final int SPACING = 512;
	/** 螺旋最大圈数（±1024 圈），槽位数 = (2*1024+1)^2。 */
	private static final int MAX_RING = 1024;
	public static final int MAX_ROOMS = (2 * MAX_RING + 1) * (2 * MAX_RING + 1);

	public PocketSpaceLayout {
		if (index < 0 || index >= MAX_ROOMS || level < 1 || level > 5) {
			throw new IllegalArgumentException("Invalid pocket space layout");
		}
	}

	/** 只计算调用者需要的那一轴，查询边界时不创建坐标数组。 */
	private static int grid(int index, boolean x) {
		if (index == 0) return 0;
		int ring = (int) Math.ceil((Math.sqrt(index + 1) - 1) / 2);
		int ringStart = (2 * ring - 1) * (2 * ring - 1);
		int offset = index - ringStart;
		int side = 2 * ring;
		int leg = offset / side;
		int step = offset % side;
		return switch (leg) {
			case 0 -> x ? ring : -ring + 1 + step;
			case 1 -> x ? ring - 1 - step : ring;
			case 2 -> x ? -ring : ring - 1 - step;
			default -> x ? -ring + 1 + step : -ring;
		};
	}

	static int[] spiral(int index) {
		return new int[] {grid(index, true), grid(index, false)};
	}

	/** 世界坐标 → 所在网格槽位编号（超出螺旋范围返回 -1）。 */
	public static int indexAt(int blockX, int blockZ) {
		int column = Math.floorDiv(blockX + SPACING / 2, SPACING);
		int row = Math.floorDiv(blockZ + SPACING / 2, SPACING);
		int ring = Math.max(Math.abs(column), Math.abs(row));
		if (ring > MAX_RING) return -1;
		if (ring == 0) return 0;
		int ringStart = (2 * ring - 1) * (2 * ring - 1);
		int side = 2 * ring;
		int offset;
		if (column == ring && row > -ring) offset = row + ring - 1;
		else if (row == ring) offset = side + (ring - 1 - column);
		else if (column == -ring) offset = 2 * side + (ring - 1 - row);
		else offset = 3 * side + (column + ring - 1);
		return ringStart + offset;
	}

	public int size() {
		return 16 + (level - 1) * 6;
	}

	/** 房间内部起点 X：网格点为房间中心。 */
	public int minX() {
		return centerX() - size() / 2;
	}

	public int minZ() {
		return grid(index, false) * SPACING - size() / 2;
	}

	public int centerX() {
		return grid(index, true) * SPACING;
	}

	public boolean isInterior(int blockX, int blockY, int blockZ) {
		return interior(blockX - minX(), blockY - FLOOR_Y, blockZ - minZ());
	}

	// 建房循环使用相对内室西北角地板的坐标，整间房只需换算一次螺旋槽位。
	private boolean interior(int x, int y, int z) {
		int side = size();
		if (y < 1 || y > side) return false;
		if (z >= 0) return z < side && x >= 0 && x < side;
		return z >= -4 && y <= 4 && x >= side / 2 - 2 && x < side / 2 + 2;
	}

	public boolean isShell(int blockX, int blockY, int blockZ) {
		return shell(blockX - minX(), blockY - FLOOR_Y, blockZ - minZ());
	}

	boolean shell(int x, int y, int z) {
		return !interior(x, y, z) && (interior(x - 1, y, z) || interior(x + 1, y, z)
				|| interior(x, y - 1, z) || interior(x, y + 1, z)
				|| interior(x, y, z - 1) || interior(x, y, z + 1));
	}

	public boolean isPortal(int blockX, int blockY, int blockZ) {
		return portal(blockX - minX(), blockY - FLOOR_Y, blockZ - minZ());
	}

	boolean portal(int x, int y, int z) {
		return y == 1 && x >= size() / 2 - 1 && x < size() / 2 + 1 && z >= -3 && z < -1;
	}

	public boolean isAlcove(int blockX, int blockY, int blockZ) {
		int z = blockZ - minZ();
		return z < 0 && interior(blockX - minX(), blockY - FLOOR_Y, z);
	}

	public int portalRotation(int blockX, int blockZ) {
		boolean east = blockX >= centerX();
		boolean south = blockZ >= minZ() - 2;
		return south ? (east ? 180 : 270) : (east ? 90 : 0);
	}

	/** 真实外包围盒（按等级）：完全覆盖外壳 + 凹槽 + 顶盖的实际生成范围，用于区块过滤。 */
	public int boundsMinX() { return minX() - 1; }
	public int boundsMaxX() { return minX() + size(); }
	public int boundsMinZ() { return minZ() - 5; }
	public int boundsMaxZ() { return minZ() + size(); }
	public int boundsMaxY() { return FLOOR_Y + size() + 1; }

	/** 该槽位按 Lv5 尺寸算的最大外包围盒（含外壳与凹槽）：用于消除时清空与逐玩家区块过滤。 */
	public static int slotBoundsMinX(int index) { return grid(index, true) * SPACING - 20 - 1; }
	public static int slotBoundsMinZ(int index) { return grid(index, false) * SPACING - 20 - 5; }
	public static int slotBoundsMaxX(int index) { return grid(index, true) * SPACING + 20; }
	public static int slotBoundsMaxZ(int index) { return grid(index, false) * SPACING + 20; }
	public static int slotBoundsMaxY() { return FLOOR_Y + 40 + 1; }
}
