package net.jackcooper.shapeShifterCurseAddon.util;

import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtList;
import net.minecraft.nbt.NbtString;

import java.util.Set;
import java.util.UUID;

/** Story and spell saves store UUID sets as lists of strings. */
public final class UuidStringList {
    private UuidStringList() {}

    public static void read(NbtCompound nbt, String key, Set<UUID> target) {
        for (NbtElement entry : nbt.getList(key, NbtElement.STRING_TYPE)) {
            try {
                target.add(UUID.fromString(entry.asString()));
            } catch (IllegalArgumentException ignored) {
                // An invalid saved entry must not prevent the remaining players or targets from loading.
            }
        }
    }

    public static void write(NbtCompound nbt, String key, Set<UUID> ids) {
        NbtList list = new NbtList();
        for (UUID id : ids) {
            list.add(NbtString.of(id.toString()));
        }
        nbt.put(key, list);
    }
}
