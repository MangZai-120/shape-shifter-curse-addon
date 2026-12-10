package net.jackcooper.shapeShifterCurseAddon.client;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.jackcooper.shapeShifterCurseAddon.item.RegAddonItems;
import net.jackcooper.shapeShifterCurseAddon.sound.RegAddonSounds;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.Camera;
import net.minecraft.client.sound.MovingSoundInstance;
import net.minecraft.client.sound.SoundInstance;
import net.minecraft.entity.ItemEntity;
import net.minecraft.sound.SoundCategory;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

final class FamiliarSoulSound extends MovingSoundInstance {
    private static final double RADIUS = RegAddonSounds.FAMILIAR_SOUL_SIGNAL.getDistanceToTravel(1.0F);
    private static final Map<UUID, FamiliarSoulSound> playing = new HashMap<>();
    private final ItemEntity item;

    private FamiliarSoulSound(ItemEntity item) {
        super(RegAddonSounds.FAMILIAR_SOUL_SIGNAL, SoundCategory.AMBIENT, SoundInstance.createRandom());
        this.item = item;
        repeat = true;
        position();
    }

    static void register() {
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            playing.values().removeIf(FamiliarSoulSound::isDone);
            if (client.world == null || client.player == null || client.world.getTime() % 5 != 0) return;
            Camera camera = client.gameRenderer.getCamera();
            if (!camera.isReady()) return;
            Vec3d listener = camera.getPos();
            double diameter = RADIUS * 2;
            Box bounds = Box.of(listener, diameter, diameter, diameter);
            for (ItemEntity item : client.world.getEntitiesByClass(ItemEntity.class, bounds,
                    nearby -> audible(client, nearby, listener))) {
                if (playing.containsKey(item.getUuid())) continue;
                FamiliarSoulSound sound = new FamiliarSoulSound(item);
                playing.put(item.getUuid(), sound);
                client.getSoundManager().play(sound);
            }
        });
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> {
            playing.values().forEach(FamiliarSoulSound::setDone);
            playing.clear();
        });
    }

    private static boolean audible(MinecraftClient client, ItemEntity item, Vec3d listener) {
        return client.player != null && item.getWorld() == client.world && !item.isRemoved() && item.isOnGround()
                && item.getStack().isOf(RegAddonItems.FAMILIAR_SOUL)
                && listener.squaredDistanceTo(item.getPos()) < RADIUS * RADIUS;
    }

    @Override public void tick() {
        MinecraftClient client = MinecraftClient.getInstance();
        Camera camera = client.gameRenderer.getCamera();
        if (camera.isReady() && audible(client, item, camera.getPos())) position();
        else setDone();
    }
    private void position() { x = item.getX(); y = item.getY(); z = item.getZ(); }
}
