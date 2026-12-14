package net.jackcooper.shapeShifterCurseAddon.client;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.jackcooper.shapeShifterCurseAddon.SscAddon;
import net.jackcooper.shapeShifterCurseAddon.ability.silk.MoonSilk.Action;
import net.jackcooper.shapeShifterCurseAddon.ability.silk.MoonSilk;
import net.jackcooper.shapeShifterCurseAddon.ability.silk.SilkSpan.Pin;
import net.jackcooper.shapeShifterCurseAddon.ability.silk.SilkSpan.Placement;
import net.jackcooper.shapeShifterCurseAddon.ability.silk.SilkSpan;
import net.jackcooper.shapeShifterCurseAddon.sound.RegAddonSounds;
import net.jackcooper.shapeShifterCurseAddon.util.AbilityUseGuard;
import net.jackcooper.shapeShifterCurseAddon.util.FormIdentifiers;
import net.jackcooper.shapeShifterCurseAddon.util.FormUtils;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.onixary.shapeShifterCurseFabric.mana.RegManaComponent;

public final class MoonSilkClient {
    record Line(MoonSilk type, SilkSpan span, boolean open, long expires, boolean onGround) {}
    record Preview(Vec3d a, Vec3d b, double rise, boolean onGround, boolean valid) {}
    static final Map<UUID, List<Line>> LINES = new HashMap<>();
    private static ClientWorld world;
    private static ClientPlayerEntity owner;
    private static MoonSilk held;
    private static Pin first;
    private static long pressedAt;
    private static boolean clicked;
    private static final int HOLD = 5;

    private MoonSilkClient() {}

    public static void register() {
        ClientPlayNetworking.registerGlobalReceiver(MoonSilk.SYNC, (mc, handler, buf, sender) -> {
            var dimension = buf.readIdentifier();
            UUID id = buf.readUuid();
            int count = buf.readUnsignedByte();
            if (count > 4) return;
            var snapshot = new ArrayList<Line>(count);
            for (int i = 0; i < count; i++) {
                int kind = buf.readUnsignedByte();
                boolean hanging = buf.readBoolean(), open = buf.readBoolean();
                int left = buf.readVarInt();
                if (kind > 1 || left < 0 || left > (open ? MoonSilk.OPEN_TIME : MoonSilk.LIFETIME)
                        || buf.readableBytes() < 48) return;
                var span = new SilkSpan(point(buf), point(buf), hanging);
                double length = span.start().squaredDistanceTo(span.end());
                if (!Double.isFinite(length) || length > 257 || length < .01) return;
                snapshot.add(new Line(MoonSilk.values()[kind], span, open, left, false));
            }
            if (buf.isReadable()) return;
            AbilityVisualLifecycle.receive(mc, handler, dimension, () -> {
                bind(mc.world, mc.player);
                long now = world.getTime();
                List<Line> old = LINES.getOrDefault(id, List.of());
                for (Line line : old) {
                    if (line.type == MoonSilk.SNARE && line.expires > now
                            && snapshot.stream().noneMatch(n -> n.span.equals(line.span))) {
                        SilkRenderer.retract(line, now);
                    }
                }
                if (snapshot.isEmpty()) LINES.remove(id);
                else LINES.put(id, snapshot.stream().map(l -> new Line(l.type, l.span, l.open, now + l.expires,
                        !l.span.hanging() && onFloor(l.span))).toList());
            });
        });
        ClientPlayConnectionEvents.DISCONNECT.register((handler, mc) -> bind(null, null));
        ClientTickEvents.END_CLIENT_TICK.register(MoonSilkClient::tick);
        WorldRenderEvents.LAST.register(SilkRenderer::render);
    }

    // A ray aimed at a wall foot can hit its side just below the adjacent top-face pin.
    // Check both supports after sync instead of guessing from the height of one endpoint.
    private static boolean onFloor(SilkSpan span) {
        return owner != null && Math.abs(span.end().y - span.start().y) <= .05
                && floorBelow(span.start()) && floorBelow(span.end());
    }

    private static boolean floorBelow(Vec3d point) {
        var hit = SilkSpan.ray(owner, point.add(0, .002, 0), point.add(0, -.05, 0));
        return hit.getType() == HitResult.Type.BLOCK && hit.getSide() == Direction.UP;
    }

    private static Vec3d point(PacketByteBuf buf) {
        return new Vec3d(buf.readDouble(), buf.readDouble(), buf.readDouble());
    }

    private static void bind(ClientWorld current, ClientPlayerEntity player) {
        if (current == world && player == owner) return;
        world = current;
        owner = player;
        LINES.clear();
        SilkRenderer.clear();
        held = null;
        first = null;
    }

    private static boolean enabled(MinecraftClient mc) {
        return owner != null && owner.isAlive() && !owner.isSpectator() && mc.currentScreen == null
                && mc.isWindowFocused() && FormUtils.isForm(owner, FormIdentifiers.SPIDER_MOON_WEAVER)
                && !AbilityUseGuard.blocked(owner) && !owner.hasStatusEffect(SscAddon.PURIFIED);
    }

    private static boolean down(MoonSilk type) {
        int slot = type.slot(owner);
        return slot >= 0 && SscAddonKeybindings.slotPressed(FormIdentifiers.SPIDER_MOON_WEAVER.getPath(), slot == 0);
    }

    private static void selectHeld() {
        if (held != null) return;
        held = down(MoonSilk.SNARE) ? MoonSilk.SNARE : down(MoonSilk.CURTAIN) ? MoonSilk.CURTAIN : null;
        if (held != null) {
            first = null;
            clicked = false;
            pressedAt = world.getTime();
        }
    }

    private static void tick(MinecraftClient mc) {
        bind(mc.world, mc.player);
        if (world == null) return;
        long now = world.getTime();
        if (!LINES.isEmpty() && now % 10 == 0) LINES.values().removeIf(lines -> lines.stream().allMatch(line -> line.expires <= now));
        SilkRenderer.tick(now);
        boolean allowed = enabled(mc);
        if (held != null && (!allowed || !down(held))) {
            if (allowed && held == MoonSilk.CURTAIN && !clicked && now - pressedAt < HOLD && selected() != null) {
                send(Action.TOGGLE);
            } else if (first != null) send(Action.CANCEL);
            held = null;
            first = null;
        }
        if (allowed) selectHeld();
    }

    private static void send(Action action) {
        if (!ClientPlayNetworking.canSend(MoonSilk.INPUT)) return;
        PacketByteBuf b = PacketByteBufs.create();
        b.writeByte(action.ordinal()).writeFloat(owner.getPitch()).writeFloat(owner.getYaw());
        ClientPlayNetworking.send(MoonSilk.INPUT, b);
    }

    private static boolean ready(MoonSilk type) {
        if (AbilityUseGuard.cannotStart(owner) || RegManaComponent.MANA.get(owner).getMana() < type.cost) return false;
        var a = SkillCooldownClient.get(type.first.toString());
        var b = SkillCooldownClient.get(type.second.toString());
        return a == null || b == null || a.remainingNow(world.getTime()) == 0 || b.remainingNow(world.getTime()) == 0;
    }

    private static Placement layout(Pin hit) {
        if (first != null) return SilkSpan.between(owner, held, first, hit);
        if (held == MoonSilk.CURTAIN && hit.face().getAxis().isHorizontal()) return SilkSpan.wall(owner, hit);
        return null;
    }

    private static boolean firstPoint(Pin hit) {
        return first == null && (held == MoonSilk.SNARE || hit.face() == Direction.UP);
    }

    /** Capture the mouse down edge, including clicks between two client ticks. */
    public static boolean click() {
        var mc = MinecraftClient.getInstance();
        bind(mc.world, mc.player);
        if (!enabled(mc)) return false;
        selectHeld();
        if (held == null || !down(held)) return false;
        clicked = true;
        if (!ready(held)) return true;
        Pin hit = SilkSpan.aim(owner, owner.getRotationVec(1));
        if (hit == null) return true;
        if (firstPoint(hit)) {
            first = hit;
            send(held == MoonSilk.SNARE ? Action.SNARE_START : Action.FLOOR_START);
            mc.getSoundManager().play(PositionedSoundInstance.master(RegAddonSounds.SILK_PIN, 1f, .52f));
        } else if (layout(hit) != null) {
            send(held == MoonSilk.SNARE ? Action.SNARE_END : first == null ? Action.WALL : Action.FLOOR_END);
            first = null;
        }
        return true;
    }

    static Preview preview() {
        if (held == null || owner == null || !down(held) || !enabled(MinecraftClient.getInstance())) return null;
        if (held == MoonSilk.CURTAIN && !clicked && world.getTime() - pressedAt < HOLD) return null;
        Vec3d look = owner.getRotationVec(1);
        Pin hit = SilkSpan.aim(owner, look);
        Vec3d aim = hit == null ? owner.getEyePos().add(look.multiply(MoonSilk.REACH)) : hit.point();
        Placement place = hit == null ? null : layout(hit);
        if (place != null) {
            var span = place.span();
            boolean ground = !span.hanging() && onFloor(span);
            return new Preview(span.start(), span.end(), held == MoonSilk.CURTAIN ? span.rise() : 0, ground, ready(held));
        }
        return new Preview(first == null ? aim : first.point(), aim, 0, false, hit != null && firstPoint(hit) && ready(held));
    }

    static Line selected() {
        if (owner == null || MoonSilk.CURTAIN.slot(owner) < 0) return null;
        Line best = null;
        double limit = 3;
        for (Line line : LINES.getOrDefault(owner.getUuid(), List.of())) {
            if (line.type != MoonSilk.CURTAIN || line.expires <= world.getTime()) continue;
            double d = line.span.aimDistance(owner.getEyePos(), owner.getRotationVec(1), line.open);
            if (d <= limit) {
                best = line;
                limit = d;
            }
        }
        return best;
    }

    public static boolean canToggle() { return selected() != null; }

    /** Positive for stored silk and negative for deployed curtains. */
    public static double lifetime(MoonSilk type, int segment) {
        if (owner == null || world == null) return 0;
        for (Line line : LINES.getOrDefault(owner.getUuid(), List.of())) {
            if (line.type != type || line.expires <= world.getTime()) continue;
            if (segment-- != 0) continue;
            double ticks = line.expires - world.getTime();
            return line.open ? -ticks / MoonSilk.OPEN_TIME : ticks / MoonSilk.LIFETIME;
        }
        return 0;
    }
}
