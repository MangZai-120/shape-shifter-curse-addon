package net.jackcooper.shapeShifterCurseAddon.client;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.jackcooper.shapeShifterCurseAddon.network.SscAddonNetworking;
import net.minecraft.client.network.ClientPlayNetworkHandler;
import net.minecraft.entity.player.PlayerEntity;
import net.onixary.shapeShifterCurseFabric.integration.origins.integration.OriginDataLoadedCallback;
import net.onixary.shapeShifterCurseFabric.integration.origins.origin.OriginLayers;
import net.onixary.shapeShifterCurseFabric.integration.origins.origin.OriginRegistry;
import net.onixary.shapeShifterCurseFabric.integration.origins.registry.ModComponents;
import net.onixary.shapeShifterCurseFabric.player_form.IForm;
import org.slf4j.LoggerFactory;

/** Only loaded on clients with SSC's embedded Origins implementation. */
final class LegacyOriginAppearance {
    private static ClientPlayNetworkHandler joiningConnection;
    private static boolean originDataLoaded;

    private LegacyOriginAppearance() { }

    static void registerLocalFormSync() {
        ClientPlayConnectionEvents.INIT.register((handler, client) -> {
            joiningConnection = handler;
            originDataLoaded = false;
        });
        AbilityVisualLifecycle.onDisconnect((handler, client) -> {
            if (joiningConnection == handler) joiningConnection = null;
        });
        // A cold Connector login can receive its own CCA components before the registries.
        OriginDataLoadedCallback.EVENT.register(isClient -> {
            if (isClient && joiningConnection != null) originDataLoaded = true;
        });
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (joiningConnection == null || !originDataLoaded || client.player == null
                    || client.world == null || client.getNetworkHandler() != joiningConnection) return;
            if (ClientPlayNetworking.canSend(SscAddonNetworking.PACKET_REQUEST_SELF_FORM_SYNC)) {
                ClientPlayNetworking.send(SscAddonNetworking.PACKET_REQUEST_SELF_FORM_SYNC, PacketByteBufs.empty());
                joiningConnection = null;
            }
        });
    }

    static void repair(PlayerEntity player, IForm form) {
        var layerData = form.getFormLayer();
        if (layerData == null || layerData.getLeft() == null || layerData.getRight() == null) return;
        try {
            var layer = OriginLayers.getLayer(layerData.getLeft());
            var origin = OriginRegistry.get(layerData.getRight());
            var component = ModComponents.ORIGIN.get(player);
            // Mirror PlayerOriginComponent.readFromNbt for remote appearance only. setOrigin
            // grants the base powers again, even those the server replaced through perks.
            component.getOrigins().put(layer, origin);
        } catch (IllegalArgumentException unavailable) {
            LoggerFactory.getLogger("ssc_addon/player_appearance").debug(
                    "Origin not ready for remote form {}", form.getFormID(), unavailable);
        }
    }
}
