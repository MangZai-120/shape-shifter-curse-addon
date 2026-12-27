package net.jackcooper.shapeShifterCurseAddon.energy;

import it.unimi.dsi.fastutil.longs.LongArrayList;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import net.minecraft.util.math.ChunkPos;
import java.util.HashMap;
import net.minecraft.block.entity.BlockEntity;
import net.jackcooper.shapeShifterCurseAddon.block.EnergyExtractorBlockEntity;
import net.jackcooper.shapeShifterCurseAddon.block.EnergyStorageTankBlockEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.lang.ref.WeakReference;
import java.util.Map;
import java.util.WeakHashMap;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerChunkEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;

/**
 * 能量网络工具（jackcooper）：负责连通分量收集、共享池的注入/抽取、以及事件驱动的缓存失效广播。
 * <p>全部为静态方法；能量在相邻 {@link EnergyNetworkMember} 之间按「共享池」语义流动。
 * 拓扑遍历仅在成员放置/破坏时触发（见 {@link #broadcastInvalidate}），运行期不做每 tick 高频扫描。
 */
public final class EnergyNetwork {

	private EnergyNetwork() {}

	/** 单个网络最多遍历的成员数上限，防止超大网络造成卡顿。 */
	public static final int MAX_NETWORK = 256;
	private static final Direction[] DIRECTIONS = Direction.values();
	private static final Map<World, Long2ObjectOpenHashMap<ChunkMembers>> TOPOLOGY = new WeakHashMap<>();

	public static void init() {
		ServerChunkEvents.CHUNK_LOAD.register((world, chunk) -> invalidate(world, chunk.getPos().x, chunk.getPos().z));
		ServerChunkEvents.CHUNK_UNLOAD.register((world, chunk) -> invalidate(world, chunk.getPos().x, chunk.getPos().z));
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> TOPOLOGY.clear());
	}

	// Adjacency is face-only. A change across a chunk border can also join a formerly
	// separate network, including a consumer that previously had no neighbours.
	private static void invalidate(World world, int x, int z) {
		var index = TOPOLOGY.get(world);
		if (index == null || index.isEmpty()) return;
		invalidateChunk(index, x, z);
		invalidateChunk(index, x - 1, z);
		invalidateChunk(index, x + 1, z);
		invalidateChunk(index, x, z - 1);
		invalidateChunk(index, x, z + 1);
	}

	private static void invalidateChunk(Long2ObjectOpenHashMap<ChunkMembers> index, int x, int z) {
		var removed = index.remove(ChunkPos.toLong(x, z));
		if (removed != null) {
			removed.valid = false;
			removed.members.clear();
		}
	}

	/** Share weak member references across sources without sharing their distinct BFS orders. */
	private static final class ChunkMembers {
		final int x, z;
		final Map<BlockPos, WeakReference<EnergyNetworkMember>> members = new HashMap<>();
		boolean valid = true;

		ChunkMembers(long pos) {
			x = ChunkPos.getPackedX(pos);
			z = ChunkPos.getPackedZ(pos);
		}

		WeakReference<EnergyNetworkMember> reference(BlockPos pos, EnergyNetworkMember member) {
			var ref = members.get(pos);
			if (ref == null || ref.get() != member) {
				ref = new WeakReference<>(member);
				members.put(pos.toImmutable(), ref);
			}
			return ref;
		}
	}

	public static final class Cache {
		private final WeakReference<World> owner;
		private final List<ChunkMembers> chunks = new ArrayList<>();
		private final List<WeakReference<EnergyNetworkMember>> ordered;
		private @Nullable LongArrayList unavailableBorders;

		public Cache(World world, List<EnergyNetworkMember> members) {
			this(world, null, members);
		}

		public Cache(World world, @Nullable BlockPos origin, List<EnergyNetworkMember> members) {
			owner = new WeakReference<>(world);
			ordered = new ArrayList<>(members.size());
			if (world == null || world.isClient) return;
			var index = TOPOLOGY.computeIfAbsent(world, ignored -> new Long2ObjectOpenHashMap<>());
			if (origin != null) track(world, index, origin);
			for (var member : members) {
				BlockPos pos = ((BlockEntity) member).getPos();
				ordered.add(track(world, index, pos).reference(pos, member));
			}
		}

		private ChunkMembers track(World world, Long2ObjectOpenHashMap<ChunkMembers> index, BlockPos pos) {
			int x = pos.getX() >> 4, z = pos.getZ() >> 4;
			if ((pos.getX() & 15) == 0) checkBorder(world, x - 1, z);
			if ((pos.getX() & 15) == 15) checkBorder(world, x + 1, z);
			if ((pos.getZ() & 15) == 0) checkBorder(world, x, z - 1);
			if ((pos.getZ() & 15) == 15) checkBorder(world, x, z + 1);
			long key = ChunkPos.toLong(x, z);
			ChunkMembers chunk = index.get(key);
			if (chunk == null) {
				chunk = new ChunkMembers(key);
				index.put(key, chunk);
			}
			if (!chunks.contains(chunk)) chunks.add(chunk);
			return chunk;
		}

		// A chunk can temporarily lose FULL status and become accessible again without
		// either lifecycle event. Remember missing sides even for an empty consumer.
		private void checkBorder(World world, int x, int z) {
			if (world.getChunkManager().isChunkLoaded(x, z)) return;
			long key = ChunkPos.toLong(x, z);
			if (unavailableBorders == null) unavailableBorders = new LongArrayList(4);
			if (!unavailableBorders.contains(key)) unavailableBorders.add(key);
		}

		/** Read live values. A removed entity or any touched chunk change requires a fresh flood fill. */
		public @Nullable List<EnergyNetworkMember> resolve(World world) {
			if (world == null || owner.get() != world || chunks.isEmpty()) return null;
			for (int i = 0; i < chunks.size(); i++) {
				ChunkMembers chunk = chunks.get(i);
				if (!chunk.valid || !world.getChunkManager().isChunkLoaded(chunk.x, chunk.z)) return null;
			}
			if (unavailableBorders != null) {
				for (int i = 0; i < unavailableBorders.size(); i++) {
					long key = unavailableBorders.getLong(i);
					if (world.getChunkManager().isChunkLoaded(ChunkPos.getPackedX(key), ChunkPos.getPackedZ(key))) return null;
				}
			}
			List<EnergyNetworkMember> members = new ArrayList<>(ordered.size());
			for (int i = 0; i < ordered.size(); i++) {
				EnergyNetworkMember member = ordered.get(i).get();
				if (member == null || ((BlockEntity) member).isRemoved()) return null;
				members.add(member);
			}
			return members;
		}
	}

	public static BlockEntity getLoadedBlockEntity(World world, BlockPos pos) {
		return world != null && world.getChunkManager().isChunkLoaded(pos.getX() >> 4, pos.getZ() >> 4)
				? world.getBlockEntity(pos) : null;
	}

	/** 消费者取第一个相邻成员所在的网络。装瓶器的底面不连接能量。 */
	public static List<EnergyNetworkMember> collectAdjacent(World world, BlockPos consumer, @Nullable Direction excludedSide) {
		if (world != null) {
			for (Direction direction : DIRECTIONS) {
				if (direction == excludedSide) continue;
				BlockPos neighbor = consumer.offset(direction);
				if (getLoadedBlockEntity(world, neighbor) instanceof EnergyNetworkMember) {
					return collect(world, neighbor);
				}
			}
		}
		return List.of();
	}

	/**
	 * 从 {@code start} 起经 6 邻接方向洪泛收集同一连通网络内的全部能量成员。
	 * 若 {@code start} 本身不是成员则返回空列表。
	 */
	public static List<EnergyNetworkMember> collect(World world, BlockPos start) {
		List<EnergyNetworkMember> members = new ArrayList<>();
		if (world == null) return members;
		Set<BlockPos> visited = new HashSet<>();
		Deque<BlockPos> queue = new ArrayDeque<>();
		queue.add(start.toImmutable());
		visited.add(start.toImmutable());
		while (!queue.isEmpty() && members.size() < MAX_NETWORK) {
			BlockPos p = queue.poll();
			BlockEntity be = getLoadedBlockEntity(world, p);
			if (be instanceof EnergyNetworkMember member && !be.isRemoved()) {
				members.add(member);
				for (Direction dir : DIRECTIONS) {
					BlockPos np = p.offset(dir);
					if (visited.add(np)) {
						queue.add(np);
					}
				}
			}
		}
		return members;
	}

	/** Partial acceptance is allowed. A tank or extractor with one free unit still counts. */
	public static boolean hasSpace(List<EnergyNetworkMember> members) {
		for (int i = 0; i < members.size(); i++) {
			var member = members.get(i);
			if (member.getStoredEnergy() < member.getEnergyCapacity()) return true;
		}
		return false;
	}

	/** 网络当前总能量。 */
	public static int getTotalEnergy(List<EnergyNetworkMember> members) {
		int sum = 0;
		for (EnergyNetworkMember m : members) {
			sum += m.getStoredEnergy();
		}
		return sum;
	}

	/** 网络总能量上限。 */
	public static int getTotalCapacity(List<EnergyNetworkMember> members) {
		int sum = 0;
		for (EnergyNetworkMember m : members) {
			sum += m.getEnergyCapacity();
		}
		return sum;
	}

	/** 向网络注入 {@code amount} 点能量（按成员顺序填满），返回实际接受量。 */
	public static int insert(List<EnergyNetworkMember> members, int amount) {
		return transfer(members, amount, true);
	}

	/** 从网络抽取 {@code amount} 点能量（按成员顺序排空），返回实际抽取量。 */
	public static int extract(List<EnergyNetworkMember> members, int amount) {
		return transfer(members, amount, false);
	}

	/** inserting 为 true 时存入，否则取出；仅实际存取后均分储罐并刷新液面。 */
	private static int transfer(List<EnergyNetworkMember> members, int amount, boolean inserting) {
		if (amount <= 0) {
			return 0;
		}
		int remaining = amount;
		for (EnergyNetworkMember m : members) {
			if (remaining == 0) {
				break;
			}
			int stored = m.getStoredEnergy();
			int available = inserting ? m.getEnergyCapacity() - stored : stored;
			if (available > 0) {
				int moved = Math.min(available, remaining);
				m.setStoredEnergy(inserting ? stored + moved : stored - moved);
				remaining -= moved;
			}
		}
		int transferred = amount - remaining;
		if (transferred > 0) {
			equalizeTanks(members);
			refreshTankDisplays(members);
		}
		return transferred;
	}

	/**
	 * 事件驱动的缓存失效广播：某能量成员在 {@code origin} 放置或破坏后调用。
	 * 从 {@code origin} 及其 6 邻接洪泛遍历所有仍存在的成员，逐个 {@link EnergyNetworkMember#markNetworkDirty()}；
	 * 同时把与这些成员相邻的能量消费者（{@link EnergyNetworkConsumer}，如装瓶器）一并标脏，使其重新定位能量源。
	 */
	public static void broadcastInvalidate(World world, BlockPos origin) {
		if (world.isClient) {
			return;
		}
		invalidate(world, origin.getX() >> 4, origin.getZ() >> 4);
		Set<BlockPos> visited = new HashSet<>();
		Deque<BlockPos> queue = new ArrayDeque<>();
		// origin 自身也入队（放置成员时 origin 是成员，破坏时 origin 已空会被跳过）
		visited.add(origin.toImmutable());
		queue.add(origin.toImmutable());
		for (Direction dir : DIRECTIONS) {
			BlockPos np = origin.offset(dir);
			if (visited.add(np)) {
				queue.add(np);
			}
			// 显式标脏 origin 邻接的消费者：覆盖「消费者唯一相邻能量源被放置/移除」的场景
			BlockEntity nbe = getLoadedBlockEntity(world, np);
			if (nbe instanceof EnergyNetworkConsumer consumer) {
				consumer.markNetworkDirty();
			}
		}
		BlockPos firstMember = null;
		int guard = 0;
		int limit = MAX_NETWORK * 7;
		while (!queue.isEmpty() && guard++ < limit) {
			BlockPos p = queue.poll();
			BlockEntity be = getLoadedBlockEntity(world, p);
			if (be instanceof EnergyNetworkMember member) {
				if (firstMember == null) {
					firstMember = p;
				}
				member.markNetworkDirty();
				// 顺带标脏与该成员相邻的消费者（装瓶器）
				for (Direction dir : DIRECTIONS) {
					BlockPos np = p.offset(dir);
					BlockEntity nbe = getLoadedBlockEntity(world, np);
					if (nbe instanceof EnergyNetworkConsumer consumer) {
						consumer.markNetworkDirty();
					}
					if (visited.add(np)) {
						queue.add(np);
					}
				}
			}
		}
		// 拓扑变化后：重建幸存网络并均分储罐能量、刷新档位显示（放置/破坏任一成员都会走到这里）
		if (firstMember != null) {
			BlockEntity fbe = getLoadedBlockEntity(world, firstMember);
			List<EnergyNetworkMember> net = null;
			if (fbe instanceof EnergyStorageTankBlockEntity tank) {
				net = tank.getNetwork();
			} else if (fbe instanceof EnergyExtractorBlockEntity extractor) {
				net = extractor.getNetwork();
			}
			if (net != null) {
				equalizeTanks(net);
				refreshTankDisplays(net);
			}
		}
	}

	/**
	 * 事件驱动刷新网络内所有能量储罐的液面显示（仅服务端生效）。
	 * 所有储罐统一显示所在网络的总能量/总容量比例；比例变化超过阈值时经 BE 数据包同步客户端
	 * （见 {@link EnergyStorageTankBlockEntity#syncFillRatio}，BER 无级液面渲染）。
	 */
	public static void refreshTankDisplays(List<EnergyNetworkMember> members) {
		if (members == null || members.isEmpty()) {
			return;
		}
		int capacity = 0, energy = 0, firstTank = -1;
		for (int i = 0; i < members.size(); i++) {
			var member = members.get(i);
			if (firstTank == -1 && member instanceof EnergyStorageTankBlockEntity) firstTank = i;
			capacity += member.getEnergyCapacity();
			energy += member.getStoredEnergy();
		}
		if (firstTank == -1) return;
		float ratio = capacity > 0 ? (float) energy / capacity : 0f;
		for (int i = firstTank; i < members.size(); i++) {
			if (members.get(i) instanceof EnergyStorageTankBlockEntity tank
					&& tank.getWorld() != null && !tank.getWorld().isClient) tank.syncFillRatio(ratio);
		}
	}

	/**
	 * 把网络内所有储罐的能量均分（仅服务端）。
	 * 总量取各储罐之和，按「每罐 total/n、前 rem 罐 +1」分配，结果相等或最多相差 1。
	 */
	public static void equalizeTanks(List<EnergyNetworkMember> members) {
		equalizeTanksWithBonus(members, 0);
	}

	/** 被破坏储罐的能量回归网络：并入储罐总量后整体均分（须存在至少一个储罐，否则能量丢失）。 */
	public static void donateBrokenTankEnergy(List<EnergyNetworkMember> members, int amount) {
		equalizeTanksWithBonus(members, amount);
	}

	/**
	 * 破坏储罐后调用：把 {@code amount} 能量就近交给任一相邻储罐所在网络均分并刷新显示；
	 * 周围没有任何相邻储罐时返回 false，能量按设计丢失。
	 */
	public static boolean transferBrokenTankEnergy(World world, BlockPos origin, int amount) {
		if (amount <= 0 || world.isClient) {
			return false;
		}
		for (Direction dir : DIRECTIONS) {
			BlockEntity be = getLoadedBlockEntity(world, origin.offset(dir));
			if (be instanceof EnergyStorageTankBlockEntity tank) {
				List<EnergyNetworkMember> net = tank.getNetwork();
				donateBrokenTankEnergy(net, amount);
				refreshTankDisplays(net);
				return true;
			}
		}
		return false;
	}

	private static void equalizeTanksWithBonus(List<EnergyNetworkMember> members, int bonus) {
		int count = 0;
		long total = bonus;
		for (int i = 0; i < members.size(); i++) {
			if (members.get(i) instanceof EnergyStorageTankBlockEntity tank
					&& tank.getWorld() != null && !tank.getWorld().isClient) {
				count++;
				total += tank.getStoredEnergy();
			}
		}
		if (count == 0 || count == 1 && bonus == 0) return;
		int per = (int) (total / count);
		int remainder = (int) (total % count);
		for (int i = 0; i < members.size(); i++) {
			if (!(members.get(i) instanceof EnergyStorageTankBlockEntity tank)
					|| tank.getWorld() == null || tank.getWorld().isClient) continue;
			int target = Math.min(tank.getEnergyCapacity(), per + (remainder-- > 0 ? 1 : 0));
			if (tank.getStoredEnergy() != target) tank.setStoredEnergy(target);
		}
	}
}
