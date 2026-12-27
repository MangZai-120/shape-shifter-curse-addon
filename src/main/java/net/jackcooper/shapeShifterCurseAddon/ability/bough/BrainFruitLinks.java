package net.jackcooper.shapeShifterCurseAddon.ability.bough;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtList;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.PersistentState;
import net.minecraft.world.World;

/** The overworld index lets a Bough die away from home, even when its fruit's chunk is unloaded. */
final class BrainFruitLinks extends PersistentState {
    private final Map<UUID, Link> owners = new HashMap<>();

    static final class Link {
        UUID fruit;
        UUID droppedItem;
        RegistryKey<World> dropDimension;
        RegistryKey<World> dimension;
        BlockPos pos;
        boolean carried;
        boolean destroyed;
        boolean awaitingReplant;
        boolean guardWhenAway;
        long emergeAt;
        long fruitLoadDeadline;
        int previousMode = -1;
        final NbtList belongings;

        Link(UUID fruit, ServerWorld world, BlockPos pos) {
            this.fruit = fruit;
            this.dimension = world.getRegistryKey();
            this.pos = pos;
            this.belongings = new NbtList();
        }

        Link(NbtCompound nbt) {
            fruit = nbt.getUuid("Fruit");
            if (nbt.containsUuid("DroppedItem")) {
                droppedItem = nbt.getUuid("DroppedItem");
                dropDimension = RegistryKey.of(RegistryKeys.WORLD, new Identifier(nbt.getString("DropDimension")));
            }
            dimension = RegistryKey.of(RegistryKeys.WORLD, new Identifier(nbt.getString("Dimension")));
            pos = BlockPos.fromLong(nbt.getLong("Pos"));
            carried = nbt.getBoolean("Carried");
            destroyed = nbt.getBoolean("Destroyed");
            awaitingReplant = nbt.getBoolean("AwaitingReplant");
            guardWhenAway = nbt.getBoolean("GuardWhenAway");
            emergeAt = nbt.getLong("EmergeAt");
            previousMode = nbt.contains("PreviousMode") ? nbt.getInt("PreviousMode") : -1;
            belongings = nbt.getList("Belongings", NbtElement.COMPOUND_TYPE);
        }

        NbtCompound save(UUID owner) {
            NbtCompound nbt = new NbtCompound();
            nbt.putUuid("Owner", owner);
            nbt.putUuid("Fruit", fruit);
            if (droppedItem != null) {
                nbt.putUuid("DroppedItem", droppedItem);
                nbt.putString("DropDimension", dropDimension.getValue().toString());
            }
            nbt.putString("Dimension", dimension.getValue().toString());
            nbt.putLong("Pos", pos.asLong());
            nbt.putBoolean("Carried", carried);
            nbt.putBoolean("Destroyed", destroyed);
            nbt.putBoolean("AwaitingReplant", awaitingReplant);
            if (guardWhenAway) nbt.putBoolean("GuardWhenAway", true);
            nbt.putLong("EmergeAt", emergeAt);
            nbt.putInt("PreviousMode", previousMode);
            nbt.put("Belongings", belongings);
            return nbt;
        }
    }

    static BrainFruitLinks get(MinecraftServer server) {
        return server.getOverworld().getPersistentStateManager().getOrCreate(BrainFruitLinks::read,
                BrainFruitLinks::new, "ssc_addon_brain_fruits");
    }

    Link find(UUID owner) { return owners.get(owner); }

    void put(UUID owner, Link link) {
        owners.put(owner, link);
        markDirty();
    }

    void remove(UUID owner) {
        if (owners.remove(owner) != null) markDirty();
    }

    private static BrainFruitLinks read(NbtCompound nbt) {
        BrainFruitLinks state = new BrainFruitLinks();
        NbtList entries = nbt.getList("Links", NbtElement.COMPOUND_TYPE);
        for (int i = 0; i < entries.size(); i++) {
            NbtCompound entry = entries.getCompound(i);
            state.owners.put(entry.getUuid("Owner"), new Link(entry));
        }
        return state;
    }

    @Override public NbtCompound writeNbt(NbtCompound nbt) {
        NbtList entries = new NbtList();
        owners.forEach((owner, link) -> entries.add(link.save(owner)));
        nbt.put("Links", entries);
        return nbt;
    }
}
