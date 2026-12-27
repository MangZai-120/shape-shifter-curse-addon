package net.jackcooper.shapeShifterCurseAddon.client;

import it.unimi.dsi.fastutil.ints.IntLinkedOpenHashSet;
import java.util.Map;
import java.util.WeakHashMap;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientEntityEvents;
import net.jackcooper.shapeShifterCurseAddon.entity.LaserBeamEntity;
import net.jackcooper.shapeShifterCurseAddon.entity.TidalOrbEntity;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.Entity;

/** 按客户端世界记住已加载的实体 ID，避免通过实体引用留住旧世界。 */
public final class ClientAxolotlEntities {
    private static final Map<ClientWorld, IntLinkedOpenHashSet> BEAMS = new WeakHashMap<>();
    private static final Map<ClientWorld, IntLinkedOpenHashSet> ORBS = new WeakHashMap<>();
    private ClientAxolotlEntities() {}

    public static void register() {
        ClientEntityEvents.ENTITY_LOAD.register((entity, world) -> {
            var index = indexFor(entity);
            if (index != null) index.computeIfAbsent(world, ignored -> new IntLinkedOpenHashSet(2)).add(entity.getId());
        });
        ClientEntityEvents.ENTITY_UNLOAD.register((entity, world) -> {
            var index = indexFor(entity);
            if (index == null) return;
            var ids = index.get(world);
            if (ids == null) return;
            ids.remove(entity.getId());
            if (ids.isEmpty()) index.remove(world);
        });
    }

    private static Map<ClientWorld, IntLinkedOpenHashSet> indexFor(Entity entity) {
        if (entity instanceof LaserBeamEntity) return BEAMS;
        if (entity instanceof TidalOrbEntity) return ORBS;
        return null;
    }

    static boolean hasTidalOrbs(ClientWorld world) {
        return ORBS.containsKey(world);
    }

    // 同一玩家有多条光束时仍按实体载入顺序查找。
    public static LaserBeamEntity findLaser(ClientPlayerEntity player) {
        if (player == null || !(player.getWorld() instanceof ClientWorld world)) return null;
        var ids = BEAMS.get(world);
        if (ids == null) return null;
        for (var it = ids.iterator(); it.hasNext();) {
            int id = it.nextInt();
            // 拥有者和强化标记可能晚于生成包到达，也可能在加载期间变化。
            if (world.getEntityById(id) instanceof LaserBeamEntity beam && !beam.isRemoved()
                    && !beam.isEnhanced() && beam.getTrackedOwnerId() == player.getId()) return beam;
        }
        return null;
    }
}
