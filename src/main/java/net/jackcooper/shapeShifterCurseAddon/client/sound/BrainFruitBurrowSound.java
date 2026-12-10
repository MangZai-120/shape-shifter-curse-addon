package net.jackcooper.shapeShifterCurseAddon.client.sound;

import java.util.IdentityHashMap;
import java.util.Map;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientEntityEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.jackcooper.shapeShifterCurseAddon.entity.BrainFruitEntity;
import net.jackcooper.shapeShifterCurseAddon.sound.RegAddonSounds;
import net.jackcooper.shapeShifterCurseAddon.sound.ExtendedRangeSound;
import net.jackcooper.shapeShifterCurseAddon.sound.SoundRangeRules;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.sound.MovingSoundInstance;
import net.minecraft.client.sound.SoundInstance;

public final class BrainFruitBurrowSound extends MovingSoundInstance implements ExtendedRangeSound {
    private static final float GAIN = .82f;
    private static final double RANGE = SoundRangeRules.distance(RegAddonSounds.BRAIN_FRUIT_MOVE.getDistanceToTravel(1));
    private final BrainFruitEntity fruit;

    private BrainFruitBurrowSound(BrainFruitEntity fruit) {
        super(RegAddonSounds.BRAIN_FRUIT_MOVE, fruit.getSoundCategory(), SoundInstance.createRandom());
        this.fruit = fruit;
        repeat = true;
        volume = GAIN / 10;
        follow();
    }

    @Override public boolean ssca$hasExtendedRange() { return true; }

    private void follow() {
        x = fruit.getX();
        y = fruit.getY() - .18;
        z = fruit.getZ();
    }

    @Override public void tick() {
        if (fruit.getWorld() != MinecraftClient.getInstance().world) {
            setDone();
            return;
        }
        follow();
        if (fruit.isAlive() && !fruit.isSilent() && fruit.hasBurrowSound()) {
            volume = Math.min(GAIN, volume + GAIN / 10);
        } else {
            volume = Math.max(0, volume - GAIN / 7);
            if (volume == 0) setDone();
        }
    }

    public static void register() {
        Map<BrainFruitEntity, BrainFruitBurrowSound> tracked = new IdentityHashMap<>();
        ClientEntityEvents.ENTITY_LOAD.register((entity, world) -> {
            if (entity instanceof BrainFruitEntity fruit) tracked.put(fruit, null);
        });
        ClientEntityEvents.ENTITY_UNLOAD.register((entity, world) -> tracked.remove(entity));
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> tracked.clear());
        ClientTickEvents.END_WORLD_TICK.register(world -> {
            var client = MinecraftClient.getInstance();
            var camera = client.gameRenderer.getCamera();
            if (tracked.isEmpty() || !camera.isReady()) return;
            var manager = client.getSoundManager();
            for (var entry : tracked.entrySet()) {
                var fruit = entry.getKey();
                if (fruit.getWorld() != world || !fruit.hasBurrowSound() || fruit.isSilent()
                        || !fruit.isAlive() || fruit.squaredDistanceTo(camera.getPos()) > RANGE * RANGE) continue;
                var sound = entry.getValue();
                if (sound == null || sound.isDone() || (fruit.age % 20 == 0 && !manager.isPlaying(sound))) {
                    var next = new BrainFruitBurrowSound(fruit);
                    entry.setValue(next);
                    manager.play(next);
                }
            }
        });
    }
}
