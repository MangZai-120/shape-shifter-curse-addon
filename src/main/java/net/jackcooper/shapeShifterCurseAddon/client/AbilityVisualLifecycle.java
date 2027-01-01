package net.jackcooper.shapeShifterCurseAddon.client;

import net.jackcooper.shapeShifterCurseAddon.client.renderer.BrainFruitRenderer;
import net.jackcooper.shapeShifterCurseAddon.client.renderer.DreamSpiritVisuals;
import net.jackcooper.shapeShifterCurseAddon.ability.MancianimaMarkClientState;
import net.jackcooper.shapeShifterCurseAddon.entity.SpiderSwingBullet;
import net.minecraft.entity.player.PlayerEntity;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientEntityEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.jackcooper.shapeShifterCurseAddon.client.hud.SkillHudCatalog;
import net.jackcooper.shapeShifterCurseAddon.client.hud.SpellbookHudRenderer;
import net.jackcooper.shapeShifterCurseAddon.client.renderer.SnowFoxEffects;
import net.jackcooper.shapeShifterCurseAddon.util.ClientResourceCache;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayNetworkHandler;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.util.Identifier;
import net.minecraft.client.network.ClientPlayerEntity;

/** Scope transient ability mirrors to the current world and tracked entities. */
@Environment(EnvType.CLIENT)
public final class AbilityVisualLifecycle {
    private static ClientWorld world;
    private static ClientPlayerEntity player;
    private AbilityVisualLifecycle() {}

    public static void ensureWorld(ClientWorld next) {
        var nextPlayer = MinecraftClient.getInstance().player;
        if (next != world) {
            BrainFruitRenderer.clearItemPreview();
            SnowFoxEffects.setWorld(next);
            DreamSpiritVisuals.clear();
            MancianimaMarkClientState.clear();
            FrostSpikeChargeClientState.clear();
            FrostSpikeClient.onWorldChange();
            UpgradeAxolotlSpearRenderState.clear();
            SpiderMoonWeaverSwingClient.clear();
            JumpKillSilkClient.clear();
            AddonClientPackets.clearJukeboxes();
        }
        if (next != world || nextPlayer != player) {
            clearHudCaches();
            WebHighlightClient.clear();
            DeathDomainOutlineClient.clear();
            DeerPerkClient.clear();
            ClawClientState.reset();
            DashClientState.reset();
            NovaLeapClientState.clear();
            FallenAllayVexClientState.clear();
            SkillCooldownClient.clear();
        }
        world = next;
        player = nextPlayer;
    }

    public static void register() {
        ClientPlayConnectionEvents.JOIN.register((handler, sender, client) -> clear());
        onDisconnect((handler, client) -> clear());
        ClientTickEvents.START_CLIENT_TICK.register(client -> ensureWorld(client.world));
        ClientEntityEvents.ENTITY_LOAD.register((entity, loadedWorld) -> {
            if (!(entity instanceof SpiderSwingBullet bullet) || MinecraftClient.getInstance().world != loadedWorld) return;
            // 首个生成包可能先于新世界的 START_CLIENT_TICK。
            ensureWorld(loadedWorld);
            SpiderMoonWeaverSwingClient.track(bullet);
        });
        ClientEntityEvents.ENTITY_UNLOAD.register((entity, unloadedWorld) -> {
            if (MinecraftClient.getInstance().world != unloadedWorld) return;
            if (entity instanceof SpiderSwingBullet bullet) SpiderMoonWeaverSwingClient.untrack(bullet);
            WebHighlightClient.untrack(entity.getId());
            UpgradeAxolotlSpearRenderState.set(entity.getUuid(), false);
            SpiderMoonWeaverSwingClient.remove(entity.getUuid());
            if (entity instanceof PlayerEntity) {
                FrostSpikeChargeClientState.remove(entity.getUuid());
                JumpKillSilkClient.remove(entity.getUuid());
                AddonClientPackets.stopJukebox(entity.getUuid());
            }
        });
    }

    /** 保留各模块原有的事件顺序。服务端主动断开时，Fabric 也可能在网络线程通知。 */
    public static void onDisconnect(ClientPlayConnectionEvents.Disconnect cleanup) {
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> dispatchDisconnect(handler, client, cleanup));
    }

    private static void dispatchDisconnect(ClientPlayNetworkHandler handler, MinecraftClient client,
                                           ClientPlayConnectionEvents.Disconnect cleanup) {
        if (client.isOnThread()) {
            cleanIfCurrent(handler, client, cleanup);
        } else {
            client.execute(() -> cleanIfCurrent(handler, client, cleanup));
        }
    }

    private static void cleanIfCurrent(ClientPlayNetworkHandler handler, MinecraftClient client,
                                       ClientPlayConnectionEvents.Disconnect cleanup) {
        // 连接判断也必须在客户端线程执行，避免迟到的旧任务清掉新会话的状态。
        ClientPlayNetworkHandler active = client.getNetworkHandler();
        if (active == null || active == handler) cleanup.onPlayDisconnect(handler, client);
    }

    /** New packets carry a dimension; legacy packets are tied to their received world object. */
    public static void receive(MinecraftClient client, ClientPlayNetworkHandler handler,
                               Identifier dimension, Runnable apply) {
        receive(client, handler, dimension, false, -1, apply);
    }

    public static void receiveOwner(MinecraftClient client, ClientPlayNetworkHandler handler,
                                    Identifier dimension, int entityId, Runnable apply) {
        receive(client, handler, dimension, true, entityId, apply);
    }

    private static void receive(MinecraftClient client, ClientPlayNetworkHandler handler,
                                Identifier dimension, boolean ownerOnly, int entityId, Runnable apply) {
        var receivedWorld = client.world;
        var receivedPlayer = client.player;
        client.execute(() -> {
            if (client.getNetworkHandler() != handler || client.world == null) return;
            if (dimension == null ? client.world != receivedWorld
                    : !dimension.equals(client.world.getRegistryKey().getValue())) return;
            if (ownerOnly && (client.player == null || (entityId >= 0 ? client.player.getId() != entityId
                    : client.player != receivedPlayer))) return;
            ensureWorld(client.world);
            apply.run();
        });
    }

    private static void clearHudCaches() {
        SkillHudCatalog.clearHudCache();
        SpellbookHudRenderer.clearSnapshot();
        ClientResourceCache.clear();
        ClientTickCache.invalidate();
        FrostSpikeClient.clearSlots();
    }

    private static void clear() {
        BrainFruitRenderer.clearItemPreview();
        SnowFoxEffects.setWorld(null);
        DreamSpiritVisuals.clear();
        WebHighlightClient.clear();
        clearHudCaches();
        FrostSpikeChargeClientState.clear();
        DeathDomainOutlineClient.clear();
        DeerPerkClient.clear();
        UpgradeAxolotlSpearRenderState.clear();
        SpiderMoonWeaverSwingClient.clear();
        JumpKillSilkClient.clear();
        AddonClientPackets.clearJukeboxes();
        ClawClientState.reset(); DashClientState.reset();
        NovaLeapClientState.clear(); FallenAllayVexClientState.clear(); SkillCooldownClient.clear();
        world = null; player = null;
    }
}
