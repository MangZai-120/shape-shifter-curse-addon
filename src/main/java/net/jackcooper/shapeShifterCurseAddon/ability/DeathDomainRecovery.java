package net.jackcooper.shapeShifterCurseAddon.ability;

import java.util.Comparator;
import org.jetbrains.annotations.Nullable;
import java.util.Iterator;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerChunkEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtHelper;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.NbtList;
import net.minecraft.registry.Registries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Identifier;
import net.minecraft.util.WorldSavePath;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.ArrayList;
import net.jackcooper.shapeShifterCurseAddon.util.AtomicNbtFile;

/** Write-ahead terrain log. Each expansion ring is durable before its first block changes. */
public final class DeathDomainRecovery {
    private static final Logger LOGGER = LoggerFactory.getLogger("ssc_addon/death_domain_recovery");
    private static final Map<MinecraftServer, State> SERVERS = new IdentityHashMap<>();
    private static boolean initialized;

    public record Change(BlockState original, BlockState expected) {}

    private DeathDomainRecovery() {}

    public static void init() {
        if (initialized) return;
        initialized = true;
        ServerLifecycleEvents.SERVER_STARTED.register(server -> {
            State state = state(server);
            for (ServerWorld world : server.getWorlds()) recoverLoaded(world, state);
        });
        ServerChunkEvents.CHUNK_LOAD.register((world, chunk) -> {
            State state = SERVERS.get(world.getServer());
            if (state == null) return;
            Identifier dimension = world.getRegistryKey().getValue();
            Set<ChunkPos> waiting = state.waiting.get(dimension);
            if (waiting != null && waiting.contains(chunk.getPos())) {
                state.ready.computeIfAbsent(dimension, ignored -> new HashSet<>()).add(chunk.getPos());
            }
        });
        ServerTickEvents.END_WORLD_TICK.register(world -> {
            recoverReady(world);
            if (world.getTime() % 20 == 0) retryVacated(world);
        });
        ServerLifecycleEvents.SERVER_STOPPED.register(SERVERS::remove);
    }

    /** False means no terrain in this ring may be changed. */
    public static boolean record(ServerWorld world, UUID domain, Map<BlockPos, Change> changes) {
        return record(world, domain, changes, false);
    }

    static boolean record(ServerWorld world, UUID domain, Map<BlockPos, Change> changes, boolean opening) {
        State state = state(world.getServer());
        if (state.failed) return false;
        // Natural soul sand can open an enhanced domain without any blocks to replace.
        // Persist that first ring before granting summons, even when its block list is empty.
        if (changes.isEmpty() && !opening) return true;
        UUID id = UUID.randomUUID();
        Log log = new Log(id, domain, world.getRegistryKey().getValue(), new LinkedHashMap<>(changes));
        log.order = ++state.lastOrder;
        try {
            write(state.directory, log);
            log.active = !log.changes.isEmpty();
            state.remember(log);
            return true;
        } catch (IOException error) {
            state.failed = true;
            LOGGER.error("Cannot persist death-domain rollback; terrain conversion is paused", error);
            return false;
        }
    }

    /** Discard only resolved in-memory snapshots. Keep the original files until a flushing save. */
    public static void resolved(ServerWorld world, UUID domain, Set<BlockPos> positions) {
        resolve(world, domain, positions);
    }

    /** An interruption restores many rings at once. Visit each recorded position just once. */
    static void resolveRestoredDomain(ServerWorld world, UUID domain) {
        resolve(world, domain, null);
    }

    private static void resolve(ServerWorld world, UUID domain, @Nullable Set<BlockPos> positions) {
        State state = state(world.getServer());
        Identifier dimension = world.getRegistryKey().getValue();
        Iterator<Log> logs = state.logs.values().iterator();
        while (logs.hasNext()) {
            Log log = logs.next();
            if (!log.domain.equals(domain) || !log.dimension.equals(dimension)) continue;
            if (positions != null) {
                for (BlockPos pos : positions) {
                    Change change = log.changes.get(pos);
                    if (change != null && noLongerConverted(world, pos, change)) log.changes.remove(pos);
                }
            } else {
                log.changes.entrySet().removeIf(entry -> noLongerConverted(world, entry.getKey(), entry.getValue()));
            }
            state.retireIfResolved(log, logs);
        }
    }

    private static boolean noLongerConverted(ServerWorld world, BlockPos pos, Change change) {
        var chunk = world.getChunkManager().getWorldChunk(pos.getX() >> 4, pos.getZ() >> 4);
        return chunk != null && !chunk.getBlockState(pos).equals(change.expected);
    }

    public static void finished(ServerWorld world, UUID domain) {
        State state = state(world.getServer());
        for (Log log : state.logs.values()) {
            if (log.domain.equals(domain) && log.dimension.equals(world.getRegistryKey().getValue())) log.active = false;
        }
        recoverLoaded(world, state);
    }

    /** Called only after ServerWorld.save has flushed its chunk writes. */
    public static void afterFlushedSave(ServerWorld world) {
        State state = SERVERS.get(world.getServer());
        if (state == null) return;
        Identifier dimension = world.getRegistryKey().getValue();
        var completed = state.awaitingFlush.get(dimension);
        if (completed == null) return;
        var iterator = completed.iterator();
        while (iterator.hasNext()) {
            UUID id = iterator.next();
            try {
                Files.deleteIfExists(state.directory.resolve(id + ".nbt"));
                iterator.remove();
            } catch (IOException error) {
                LOGGER.warn("Keeping death-domain recovery log after failed deletion: {}", id, error);
            }
        }
        if (completed.isEmpty()) state.awaitingFlush.remove(dimension);
    }

    private static State state(MinecraftServer server) {
        return SERVERS.computeIfAbsent(server, ignored -> load(server.getSavePath(WorldSavePath.ROOT)
                .resolve("data/ssc_addon_death_domain_recovery")));
    }

    private static State load(Path directory) {
        State state = new State(directory);
        if (!Files.exists(directory)) return state;
        var journal = new ArrayList<Log>();
        try (var files = Files.list(directory)) {
            for (Path path : files.filter(p -> p.getFileName().toString().endsWith(".nbt")).toList()) {
                try {
                    Log log = read(NbtIo.readCompressed(path.toFile()));
                    if (!path.getFileName().toString().equals(log.id + ".nbt")) throw new IOException("Mismatched journal filename");
                    // Old saves have no sequence. File modification time is the only ordering evidence there.
                    if (log.order == 0) log.order = Files.getLastModifiedTime(path).toMillis();
                    state.lastOrder = Math.max(state.lastOrder, log.order);
                    journal.add(log);
                } catch (Exception error) {
                    state.failed = true;
                    LOGGER.error("Cannot read terrain recovery log {}; original file is retained", path, error);
                }
            }
        } catch (IOException error) {
            state.failed = true;
            LOGGER.error("Cannot read death-domain recovery directory {}", directory, error);
        }
        // Two casts can use the same placeholder before either journal is flushed.
        // Undo the latest conversion first so an older original cannot erase the intervening player edit.
        journal.sort(Comparator.comparingLong((Log log) -> log.order).reversed().thenComparing(log -> log.id));
        journal.forEach(state::remember);
        return state;
    }

    private static void recoverLoaded(ServerWorld world, State state) {
        Set<ChunkPos> chunks = new HashSet<>();
        for (Log log : state.logs.values()) {
            if (!log.active && log.dimension.equals(world.getRegistryKey().getValue())) {
                for (BlockPos pos : log.changes.keySet()) {
                    chunks.add(new ChunkPos(pos));
                }
            }
        }
        Identifier dimension = world.getRegistryKey().getValue();
        state.waiting.put(dimension, chunks);
        chunks.removeIf(chunk -> recoverIfPublished(world, state, dimension, chunk));
        if (chunks.isEmpty()) state.waiting.remove(dimension);
    }

    private static void recoverReady(ServerWorld world) {
        State state = SERVERS.get(world.getServer());
        if (state == null || state.ready.isEmpty()) return;
        Identifier dimension = world.getRegistryKey().getValue();
        Set<ChunkPos> ready = state.ready.remove(dimension);
        Set<ChunkPos> waiting = state.waiting.get(dimension);
        if (ready == null || waiting == null) return;
        for (ChunkPos chunk : ready)
            if (waiting.contains(chunk) && recoverIfPublished(world, state, dimension, chunk)) waiting.remove(chunk);
        if (waiting.isEmpty()) state.waiting.remove(dimension);
    }

    private static boolean recoverIfPublished(ServerWorld world, State state, Identifier dimension, ChunkPos chunk) {
        // Connector can fire CHUNK_LOAD before the FULL chunk future is published.
        // getWorldChunk only returns a published chunk and never requests one.
        if (world.getChunkManager().getWorldChunk(chunk.x, chunk.z) != null) return recoverChunk(world, chunk);
        if (world.isChunkLoaded(chunk.x, chunk.z))
            state.ready.computeIfAbsent(dimension, ignored -> new HashSet<>()).add(chunk);
        return false;
    }

    static void defer(ServerWorld world, BlockPos pos, Change change) {
        state(world.getServer()).deferred.computeIfAbsent(world.getRegistryKey().getValue(), ignored -> new HashMap<>())
                .put(pos, change);
    }

    private static void retryVacated(ServerWorld world) {
        State state = SERVERS.get(world.getServer());
        if (state == null) return;
        Identifier dimension = world.getRegistryKey().getValue();
        var pending = state.deferred.get(dimension);
        if (pending == null || pending.isEmpty()) return;
        Set<ChunkPos> ready = new HashSet<>();
        pending.entrySet().removeIf(entry -> {
            var pos = entry.getKey();
            var chunk = new ChunkPos(pos);
            if (world.getChunkManager().getWorldChunk(chunk.x, chunk.z) == null) return false;
            if (world.getBlockState(pos).equals(entry.getValue().expected)
                    && DeathDomainTerrainRestore.occupied(world, pos, entry.getValue())) return false;
            ready.add(chunk);
            return true;
        });
        Set<ChunkPos> waiting = state.waiting.get(dimension);
        for (ChunkPos chunk : ready)
            if (recoverChunk(world, chunk) && waiting != null) waiting.remove(chunk);
        if (waiting != null && waiting.isEmpty()) state.waiting.remove(dimension);
        if (pending.isEmpty()) state.deferred.remove(dimension);
    }

    private static boolean recoverChunk(ServerWorld world, ChunkPos chunk) {
        State state = state(world.getServer());
        var deferred = state.deferred.getOrDefault(world.getRegistryKey().getValue(), Map.of());
        boolean complete = true;
        var logs = state.logs.values().iterator();
        while (logs.hasNext()) {
            Log log = logs.next();
            if (log.active || !log.dimension.equals(world.getRegistryKey().getValue())) continue;
            var batch = new DeathDomainTerrainRestore(world);
            var processed = new ArrayList<BlockPos>();
            for (var entry : log.changes.entrySet()) {
                BlockPos pos = entry.getKey();
                if (pos.getX() >> 4 != chunk.x || pos.getZ() >> 4 != chunk.z) continue;
                Change change = entry.getValue();
                // A different current block belongs to later gameplay and must be preserved.
                if (world.getBlockState(pos).equals(change.expected)) {
                    if (deferred.containsKey(pos)) {
                        complete = false;
                        continue;
                    }
                    batch.restore(pos, change.original, change.expected, Block.NOTIFY_LISTENERS | Block.FORCE_STATE);
                }
                processed.add(pos);
            }
            batch.finish();
            for (var pos : processed) {
                if (!world.getBlockState(pos).equals(log.changes.get(pos).expected)) log.changes.remove(pos);
                else complete = false;
            }
            state.retireIfResolved(log, logs);
        }
        return complete;
    }

    static void write(Path directory, Log log) throws IOException {
        AtomicNbtFile.write(directory.resolve(log.id + ".nbt"), encode(log));
    }

    static NbtCompound encode(Log log) {
        NbtCompound root = new NbtCompound();
        root.putInt("Version", 1);
        if (log.order > 0) root.putLong("Order", log.order);
        root.putUuid("Id", log.id);
        root.putUuid("Domain", log.domain);
        root.putString("Dimension", log.dimension.toString());
        NbtList blocks = new NbtList();
        log.changes.forEach((pos, change) -> {
            NbtCompound tag = new NbtCompound();
            tag.putLong("Pos", pos.asLong());
            tag.put("Original", NbtHelper.fromBlockState(change.original));
            tag.put("Expected", NbtHelper.fromBlockState(change.expected));
            blocks.add(tag);
        });
        root.put("Blocks", blocks);
        return root;
    }

    static Log read(NbtCompound root) throws IOException {
        Identifier dimension = Identifier.tryParse(root.getString("Dimension"));
        if (root.getInt("Version") != 1 || !root.containsUuid("Id") || !root.containsUuid("Domain") || dimension == null)
            throw new IOException("Invalid terrain recovery header");
        Map<BlockPos, Change> changes = new LinkedHashMap<>();
        NbtList blocks = root.getList("Blocks", NbtElement.COMPOUND_TYPE);
        for (int index = 0; index < blocks.size(); index++) {
            NbtCompound tag = blocks.getCompound(index);
            changes.put(BlockPos.fromLong(tag.getLong("Pos")), new Change(blockState(tag.getCompound("Original")),
                    blockState(tag.getCompound("Expected"))));
        }
        Log log = new Log(root.getUuid("Id"), root.getUuid("Domain"), dimension, changes);
        if (root.contains("Order")) {
            if (!root.contains("Order", NbtElement.LONG_TYPE) || root.getLong("Order") <= 0)
                throw new IOException("Invalid terrain recovery order for " + log.id);
            log.order = root.getLong("Order");
        }
        return log;
    }

    private static BlockState blockState(NbtCompound tag) throws IOException {
        Identifier block = Identifier.tryParse(tag.getString("Name"));
        if (block == null || !Registries.BLOCK.containsId(block)) throw new IOException("Unknown saved block " + block);
        return NbtHelper.toBlockState(Registries.BLOCK.getReadOnlyWrapper(), tag);
    }

    static final class Log {
        final UUID id, domain;
        final Identifier dimension;
        final Map<BlockPos, Change> changes;
        long order;
        boolean active;

        Log(UUID id, UUID domain, Identifier dimension, Map<BlockPos, Change> changes) {
            this.id = id;
            this.domain = domain;
            this.dimension = dimension;
            this.changes = changes;
        }
    }

    private static final class State {
        final Path directory;
        final Map<UUID, Log> logs = new LinkedHashMap<>();
        long lastOrder;
        final Map<Identifier, Set<UUID>> awaitingFlush = new HashMap<>();
        final Map<Identifier, Map<BlockPos, Change>> deferred = new HashMap<>();
        final Map<Identifier, Set<ChunkPos>> waiting = new HashMap<>();
        final Map<Identifier, Set<ChunkPos>> ready = new HashMap<>();
        boolean failed;
        State(Path directory) { this.directory = directory; }

        void remember(Log log) {
            if (!log.changes.isEmpty()) logs.put(log.id, log);
            else awaitingFlush.computeIfAbsent(log.dimension, ignored -> new HashSet<>()).add(log.id);
        }

        void retireIfResolved(Log log, Iterator<Log> iterator) {
            if (!log.changes.isEmpty()) return;
            iterator.remove();
            awaitingFlush.computeIfAbsent(log.dimension, ignored -> new HashSet<>()).add(log.id);
        }
    }
}
