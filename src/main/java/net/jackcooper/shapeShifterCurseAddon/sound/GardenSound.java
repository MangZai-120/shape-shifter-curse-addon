package net.jackcooper.shapeShifterCurseAddon.sound;

import java.util.Locale;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvent;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Vec3d;

public enum GardenSound {
    POD(.41f), LOB(.56f), BERRY(.51f), PULSE(.47f), HONEY(.38f),
    IMPACT(.31f), BURST(.73f), MEND(.38f),
    SPROUT(.27f), GROW(.38f), WILT(.26f), BREAK(.56f),
    ROOT(.30f), BIND(.69f), SNAP(.46f);

    final SoundEvent event;
    private final float volume;

    GardenSound(float volume) {
        this.volume = volume;
        event = SoundEvent.of(new Identifier("ssc_addon", "garden." + name().toLowerCase(Locale.ROOT)));
    }

    public void play(ServerWorld world, Vec3d at) {
        play(world, at, 1f);
    }

    public void play(ServerWorld world, Vec3d at, float pitch) {
        // Turrets are silent entities. Emit only action sounds, positioned where the action happens.
        float varied = pitch * (.965f + world.random.nextFloat() * .07f);
        AddonSoundRange.play(world, null, at.x, at.y, at.z, event, SoundCategory.PLAYERS, volume, varied);
    }

    public void playFor(ServerPlayerEntity player, Vec3d at) {
        player.networkHandler.sendPacket(AddonSoundRange.positionedPacket(RegistryEntry.of(event),
                SoundCategory.PLAYERS, at.x, at.y, at.z, volume, 1, player.getRandom().nextLong()));
    }
}
