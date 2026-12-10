package net.jackcooper.shapeShifterCurseAddon.client.sound;

import java.util.IdentityHashMap;
import java.util.Map;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientEntityEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.jackcooper.shapeShifterCurseAddon.entity.SoulLanternEntity;
import net.jackcooper.shapeShifterCurseAddon.sound.RegAddonSounds;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.sound.MovingSoundInstance;
import net.minecraft.client.sound.SoundInstance;
import net.minecraft.sound.SoundCategory;

public final class SoulLanternAmbience extends MovingSoundInstance {
    private static final float GAIN = 0.62F;
    private static final float RANGE = RegAddonSounds.SOUL_LANTERN_AMBIENCE.getDistanceToTravel(1.0F);
    private final SoulLanternEntity lamp;
    private boolean releasing;

    private SoulLanternAmbience(SoulLanternEntity lamp) {
        super(RegAddonSounds.SOUL_LANTERN_AMBIENCE, SoundCategory.PLAYERS, SoundInstance.createRandom());
        this.lamp = lamp;
        repeat = true;
        repeatDelay = 0;
        volume = GAIN / 8;
        x = lamp.getX();
        y = lamp.getBodyY(0.5);
        z = lamp.getZ();
    }

    @Override public void tick() {
        if (MinecraftClient.getInstance().world != lamp.getWorld() || lamp.isSilent()) {
            setDone();
        } else if (releasing || lamp.isRemoved()) {
            volume = Math.max(0, volume - GAIN / 4);
            if (volume == 0) setDone();
        } else {
            volume = Math.min(GAIN, volume + GAIN / 8);
            x = lamp.getX();
            y = lamp.getBodyY(0.5);
            z = lamp.getZ();
        }
    }

    public static void register() {
        Map<SoulLanternEntity, SoulLanternAmbience> tracked = new IdentityHashMap<>();
        ClientEntityEvents.ENTITY_LOAD.register((entity, world) -> {
            if (entity instanceof SoulLanternEntity lamp) tracked.put(lamp, null);
        });
        ClientEntityEvents.ENTITY_UNLOAD.register((entity, world) -> {
            var sound = tracked.remove(entity);
            if (sound != null) sound.releasing = true;
        });
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> {
            tracked.values().forEach(sound -> { if (sound != null) client.getSoundManager().stop(sound); });
            tracked.clear();
        });
        ClientTickEvents.END_WORLD_TICK.register(world -> {
            var client = MinecraftClient.getInstance();
            var camera = client.gameRenderer.getCamera();
            if (!camera.isReady()) return;
            var manager = client.getSoundManager();
            for (var entry : tracked.entrySet()) {
                var lamp = entry.getKey();
                var sound = entry.getValue();
                if (lamp.getWorld() != world || lamp.isRemoved() || lamp.isSilent()) {
                    if (sound != null) {
                        manager.stop(sound);
                        entry.setValue(null);
                    }
                } else if (camera.getPos().squaredDistanceTo(lamp.getBoundingBox().getCenter()) < RANGE * RANGE
                        && (sound == null || (world.getTime() % 20 == 0 && !manager.isPlaying(sound)))) {
                    // Once started, native positional attenuation keeps the loop in phase across the hearing boundary.
                    var next = new SoulLanternAmbience(lamp);
                    entry.setValue(next);
                    manager.play(next);
                }
            }
        });
    }
}
