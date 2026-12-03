package net.jackcooper.shapeShifterCurseAddon.client;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.jackcooper.shapeShifterCurseAddon.item.RegAddonItems;
import net.jackcooper.shapeShifterCurseAddon.sound.RegAddonSounds;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.sound.MovingSoundInstance;
import net.minecraft.client.sound.SoundInstance;
import net.minecraft.entity.ItemEntity;
import net.minecraft.sound.SoundCategory;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

final class FamiliarSoulSound extends MovingSoundInstance {
    private static final Map<UUID, FamiliarSoulSound> playing = new HashMap<>();
    private final ItemEntity item;

    private FamiliarSoulSound(ItemEntity item) {
        super(RegAddonSounds.FAMILIAR_SOUL_SIGNAL, SoundCategory.AMBIENT, SoundInstance.createRandom());
        this.item = item;
        repeat = true;
        volume = 0.22F;
        position();
    }

    static void register() {
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            playing.values().removeIf(FamiliarSoulSound::isDone);
            if (client.world == null || client.player == null || client.world.getTime() % 5 != 0) return;
            for (ItemEntity item : client.world.getEntitiesByClass(ItemEntity.class, client.player.getBoundingBox().expand(8),
                    nearby -> audible(client, nearby))) {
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

    private static boolean audible(MinecraftClient client, ItemEntity item) {
        return client.player != null && item.getWorld() == client.world && !item.isRemoved() && item.isOnGround()
                && item.getStack().isOf(RegAddonItems.FAMILIAR_SOUL) && client.player.squaredDistanceTo(item) <= 64;
    }
    @Override public void tick() {
        if (audible(MinecraftClient.getInstance(), item)) position();
        else setDone();
    }
    private void position() { x = item.getX(); y = item.getY(); z = item.getZ(); }
}
