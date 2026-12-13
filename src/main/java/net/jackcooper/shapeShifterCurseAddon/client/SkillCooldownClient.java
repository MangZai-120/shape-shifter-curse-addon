package net.jackcooper.shapeShifterCurseAddon.client;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.jackcooper.shapeShifterCurseAddon.cooldown.SkillCooldownSync;
import net.minecraft.client.MinecraftClient;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.util.Identifier;
import net.jackcooper.shapeShifterCurseAddon.network.SkillBarSync;
import net.jackcooper.shapeShifterCurseAddon.cooldown.SkillCastManager;
import net.jackcooper.shapeShifterCurseAddon.cooldown.SkillCooldownPacket;

public final class SkillCooldownClient {
    public record State(int phase, int remaining, int total, long anchor) {
        public int remainingNow(long now) { return (int)Math.max(0, remaining - Math.max(0, now - anchor)); }
    }
    public record BarTime(long start, int duration, int warmup) {
        public boolean charging(long now) {
            return now - start < warmup;
        }

        public double fraction(long now) {
            long age = Math.max(0, now - start);
            if (age < warmup) return (double) age / warmup;
            if (age >= duration) return -1;
            return (double) (duration - age) / (duration - warmup);
        }
    }

    private static final Map<Identifier, BarTime> BARS = new HashMap<>();

    public static BarTime barTime(Identifier skill, long now) {
        BarTime time = BARS.get(skill);
        if (time != null && now - time.start >= time.duration) {
            BARS.remove(skill);
            return null;
        }
        return time;
    }

    private static final State READY = new State(0, 0, 0, 0);
    private static Map<String, State> states;
    public static State get(String skill) {
        return get(skill, false);
    }
    public static State get(String skill, boolean managedCooldown) {
        var client = MinecraftClient.getInstance();
        AbilityVisualLifecycle.ensureWorld(client.world);
        // A missing managed skill in a full owner snapshot is ready. Before the first snapshot, use local data.
        return states == null ? null : states.getOrDefault(
                SkillCastManager.domain(skill), managedCooldown ? READY : null);
    }
    static void clear() { states = null; BARS.clear(); }
    public static long now() { return MinecraftClient.getInstance().world == null ? 0 : MinecraftClient.getInstance().world.getTime(); }
    public static void init() {
        ClientPlayNetworking.registerGlobalReceiver(SkillBarSync.ID, (client, handler, buf, response) -> {
            var dimension = buf.readIdentifier();
            int owner = buf.readVarInt();
            Identifier skill = buf.readIdentifier();
            int duration = buf.readVarInt();
            int warmup = buf.readVarInt();
            if (duration < 0 || warmup < 0 || warmup > duration || buf.isReadable()) return;
            AbilityVisualLifecycle.receiveOwner(client, handler, dimension, owner, () -> {
                if (duration == 0) BARS.remove(skill);
                else BARS.put(skill, new BarTime(now(), duration, warmup));
            });
        });
        ClientPlayNetworking.registerGlobalReceiver(SkillCooldownSync.ID, (client, handler, buf, response) -> {
            Map<String, State> received = new HashMap<>();
            for (var view : SkillCooldownPacket.read(buf)) {
                received.put(view.skill(), new State(view.phase(), view.remaining(), view.total(), 0));
            }
            boolean scoped = buf.isReadable();
            int entityId = scoped ? buf.readVarInt() : -1;
            var dimension = scoped ? buf.readIdentifier() : null;
            AbilityVisualLifecycle.receiveOwner(client, handler, dimension, entityId, () -> {
                long time = now();
                Map<String, State> anchored = new HashMap<>();
                received.forEach((id, s) -> anchored.put(id, new State(s.phase(), s.remaining(), s.total(), time)));
                states = Map.copyOf(anchored);
            });
        });
    }
}
