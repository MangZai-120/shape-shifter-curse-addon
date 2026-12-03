package net.jackcooper.shapeShifterCurseAddon.client;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.jackcooper.shapeShifterCurseAddon.client.screen.FamiliarScreen;
import net.jackcooper.shapeShifterCurseAddon.familiar.FamiliarSettings.Command;
import net.jackcooper.shapeShifterCurseAddon.familiar.FamiliarSettings.Filter;
import net.jackcooper.shapeShifterCurseAddon.familiar.FamiliarSettings.Result;
import net.jackcooper.shapeShifterCurseAddon.familiar.FamiliarSettings.Status;
import net.jackcooper.shapeShifterCurseAddon.familiar.FamiliarSettings.View;
import net.jackcooper.shapeShifterCurseAddon.familiar.FamiliarNetworking;
import net.minecraft.client.MinecraftClient;
import net.minecraft.network.PacketByteBuf;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

/** Client side of the familiar's management screen. */
public final class FamiliarClient {
    private static final Map<Integer, CompletableFuture<Result>> actions = new HashMap<>();
    private static int serial;

    private FamiliarClient() {}
    private static boolean available() {
        return MinecraftClient.getInstance().getNetworkHandler() != null && ClientPlayNetworking.canSend(FamiliarNetworking.CONTROL);
    }

    public static CompletableFuture<Result> execute(UUID pet, Command command) {
        if (!available()) return CompletableFuture.completedFuture(new Result(Status.UNAVAILABLE, null));
        if (command instanceof Filter filter && filter.items().size() > 3) {
            return CompletableFuture.completedFuture(new Result(Status.TOO_MANY_ITEMS, null));
        }
        int id = nextId();
        PacketByteBuf out = PacketByteBufs.create();
        out.writeVarInt(id);
        out.writeUuid(pet);
        FamiliarNetworking.writeCommand(out, command);
        CompletableFuture<Result> result = pending(actions, id);
        ClientPlayNetworking.send(FamiliarNetworking.CONTROL, out);
        return result;
    }

    private static int nextId() {
        serial = serial == Integer.MAX_VALUE ? 1 : serial + 1;
        return serial;
    }

    private static <T> CompletableFuture<T> pending(Map<Integer, CompletableFuture<T>> requests, int id) {
        CompletableFuture<T> result = new CompletableFuture<>();
        requests.put(id, result);
        result.orTimeout(10, TimeUnit.SECONDS).whenComplete((value, error) -> {
            if (error != null) MinecraftClient.getInstance().execute(() -> requests.remove(id, result));
        });
        return result;
    }

    static void register() {
        ClientPlayNetworking.registerGlobalReceiver(FamiliarNetworking.RESULT, (client, handler, buf, sender) -> {
            int id = buf.readVarInt();
            Result result = new Result(buf.readEnumConstant(Status.class), buf.readNullable(FamiliarNetworking::readView));
            client.execute(() -> {
                if (client.getNetworkHandler() != handler) return;
                if (id == 0 && result.view() != null) {
                    client.setScreen(new FamiliarScreen(result.view()));
                } else if (id == -1 && result.view() != null && client.currentScreen instanceof FamiliarScreen panel) {
                    panel.update(result.view());
                } else {
                    CompletableFuture<Result> call = actions.remove(id);
                    if (call != null) call.complete(result);
                }
            });
        });
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> {
            List.copyOf(actions.values()).forEach(call -> call.complete(new Result(Status.UNAVAILABLE, null)));
            actions.clear();
        });
    }
}
