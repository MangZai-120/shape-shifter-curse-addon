package net.jackcooper.shapeShifterCurseAddon.ability.snowfox;

import net.jackcooper.shapeShifterCurseAddon.sound.AddonSoundRange;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvent;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Vec3d;

import java.util.List;

public final class SnowFoxSounds {
    public static final SoundEvent GATHER = event("gather");
    public static final SoundEvent FROST_FORGE = event("frost_forge");
    public static final SoundEvent FROST_STORM = event("frost_storm");
    static final SoundEvent PLUNGE = event("plunge");

    private SnowFoxSounds() {}
    static void init() {}

    public static List<SoundEvent> events() {
        return List.of(GATHER, FROST_STORM, PLUNGE, FROST_FORGE);
    }

    private static SoundEvent event(String name) {
        return SoundEvent.of(new Identifier("ssc_addon", "snow_fox." + name));
    }

    static void play(ServerPlayerEntity player, Vec3d pos, SoundEvent event, float volume, float pitch) {
        AddonSoundRange.play(player.getWorld(), null, pos.x, pos.y, pos.z, event, SoundCategory.PLAYERS, volume, pitch);
    }
}
