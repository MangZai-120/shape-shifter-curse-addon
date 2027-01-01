package net.jackcooper.shapeShifterCurseAddon.client;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.jackcooper.shapeShifterCurseAddon.client.renderer.DomainRenderer;
import net.jackcooper.shapeShifterCurseAddon.network.DeerSignals;
import net.jackcooper.shapeShifterCurseAddon.network.DeerSignals.Kind;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.Entity;
import org.joml.Vector4f;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public final class DeerPerkClient {
    private record Mark(UUID owner, Kind kind, long end) {}
    private static final Map<UUID, List<Mark>> MARKS = new HashMap<>();
    private static final Vector4f SCREEN = new Vector4f();
    private static int obstructed = -1;

    private DeerPerkClient() {}

    public static void register() {
        ClientPlayNetworking.registerGlobalReceiver(DeerSignals.MARK, (client, handler, buf, sender) -> {
            var dimension = buf.readIdentifier();
            int viewer = buf.readVarInt();
            UUID owner = buf.readUuid();
            Kind kind = buf.readEnumConstant(Kind.class);
            int id = buf.readVarInt();
            UUID target = buf.readUuid();
            int duration = buf.readVarInt();
            AbilityVisualLifecycle.receiveOwner(client, handler, dimension, viewer, () -> {
                boolean echo = kind == Kind.ECHO || kind == Kind.OBSTRUCTED;
                if (echo) obstructed = duration > 0 && kind == Kind.OBSTRUCTED ? id : -1;
                var marks = MARKS.computeIfAbsent(target, ignored -> new ArrayList<>());
                marks.removeIf(mark -> mark.owner.equals(owner) && (mark.kind == kind
                        || echo && (mark.kind == Kind.ECHO || mark.kind == Kind.OBSTRUCTED)));
                if (duration > 0) marks.add(new Mark(owner, kind, client.world.getTime() + duration));
                if (marks.isEmpty()) MARKS.remove(target);
            });
        });
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (client.world == null || client.player == null) return;
            if (!MARKS.isEmpty()) {
                long now = client.world.getTime();
                MARKS.values().removeIf(marks -> {
                    marks.removeIf(mark -> mark.end <= now);
                    return marks.isEmpty();
                });
            }
        });
        WorldRenderEvents.AFTER_ENTITIES.register(DeerPerkClient::projectHooves);
        HudRenderCallback.EVENT.register(DeerPerkClient::drawCross);
    }

    static void clear() {
        MARKS.clear();
        SCREEN.zero();
        obstructed = -1;
    }

    // World renderers also query outlines for visibility. They only need membership here.
    public static boolean highlights(Entity entity) {
        return !MARKS.isEmpty() && MARKS.containsKey(entity.getUuid())
                && entity.isAlive() && !DomainRenderer.blocksTargetingClient(entity);
    }

    public static int color(Entity entity) {
        if (MARKS.isEmpty()) return 0;
        var marks = MARKS.get(entity.getUuid());
        if (marks == null || !entity.isAlive() || DomainRenderer.blocksTargetingClient(entity)) return 0;
        for (int i = 0; i < marks.size(); i++) {
            Mark mark = marks.get(i);
            if (mark.kind == Kind.OBSTRUCTED) return 0xff5045;
            if (mark.kind == Kind.MOON) return 0xffdc75;
        }
        return 0x83eaff;
    }

    private static void projectHooves(WorldRenderContext context) {
        SCREEN.zero();
        if (obstructed < 0 || MARKS.isEmpty()) return;
        Entity echo = context.world().getEntityById(obstructed);
        if (echo == null || color(echo) != 0xff5045) return;
        var at = echo.getLerpedPos(context.tickDelta()).subtract(context.camera().getPos());
        SCREEN.set((float) at.x, (float) at.y, (float) at.z, 1);
        SCREEN.mul(context.matrixStack().peek().getPositionMatrix()).mul(context.projectionMatrix());
    }

    private static void drawCross(DrawContext draw, float delta) {
        if (obstructed < 0 || SCREEN.w <= 0 || Math.abs(SCREEN.x) > SCREEN.w || Math.abs(SCREEN.y) > SCREEN.w) return;
        int x = Math.round((1 + SCREEN.x / SCREEN.w) * draw.getScaledWindowWidth() * .5f);
        int y = Math.round((1 - SCREEN.y / SCREEN.w) * draw.getScaledWindowHeight() * .5f) + 7;
        draw.fill(x - 6, y - 6, x + 7, y + 7, 0xb8181012);
        for (int i = -4; i <= 4; i++) {
            draw.fill(x + i - 1, y + i, x + i + 2, y + i + 1, 0xffff4a3f);
            draw.fill(x - i - 1, y + i, x - i + 2, y + i + 1, 0xffff4a3f);
        }
    }
}
