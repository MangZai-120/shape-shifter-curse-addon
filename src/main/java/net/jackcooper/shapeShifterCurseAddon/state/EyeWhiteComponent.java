package net.jackcooper.shapeShifterCurseAddon.state;

import dev.onyxstudios.cca.api.v3.component.ComponentKey;
import dev.onyxstudios.cca.api.v3.component.ComponentRegistry;
import dev.onyxstudios.cca.api.v3.component.sync.AutoSyncedComponent;
import net.jackcooper.shapeShifterCurseAddon.palette.EyeWhites;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Identifier;

/** SSC's skin component carries the other five colors. CCA also syncs these two on tracking and respawn. */
public final class EyeWhiteComponent implements AutoSyncedComponent {
    public static final Identifier ID = new Identifier("ssc_addon", "eye_whites");
    static final ComponentKey<EyeWhiteComponent> KEY = ComponentRegistry.getOrCreate(ID, EyeWhiteComponent.class);
    private EyeWhites colors = EyeWhites.ORIGINAL;

    public static EyeWhites get(PlayerEntity player) {
        return KEY.get(player).colors;
    }

    public static void set(PlayerEntity player, EyeWhites colors) {
        var component = KEY.get(player);
        if (component.colors.equals(colors)) return;
        component.colors = colors;
        if (player instanceof ServerPlayerEntity) KEY.sync(player);
    }

    @Override
    public void readFromNbt(NbtCompound tag) {
        colors = tag.contains("left") && tag.contains("right")
                ? new EyeWhites(tag.getInt("left"), tag.getInt("right")) : EyeWhites.ORIGINAL;
    }

    @Override
    public void writeToNbt(NbtCompound tag) {
        tag.putInt("left", colors.left());
        tag.putInt("right", colors.right());
    }
}
