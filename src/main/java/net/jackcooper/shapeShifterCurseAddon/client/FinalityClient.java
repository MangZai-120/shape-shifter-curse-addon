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
import net.jackcooper.shapeShifterCurseAddon.client.renderer.FinalityRenderer;
import net.jackcooper.shapeShifterCurseAddon.network.visual.ParametricVisuals;
import net.jackcooper.shapeShifterCurseAddon.spell.Finality;
import net.jackcooper.shapeShifterCurseAddon.spell.ScrollData;
import net.jackcooper.shapeShifterCurseAddon.spell.spells.FinalitySpell;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.util.math.Vec3d;

public final class FinalityClient {
    public record Fragment(Vec3d offset, BlockState state) {}
    public record View(Vec3d center, double radius, long start, int liftedAt, List<Fragment> debris) {}

    private static final Map<UUID, View> FIELDS = new HashMap<>();
    private static ClientWorld world;
    private static View aim;

    private FinalityClient() {}

    public static void register() {
        FinalityRenderer.register();
        ClientPlayNetworking.registerGlobalReceiver(Finality.SNAPSHOT, (client, handler, buf, sender) -> {
            var dimension = buf.readIdentifier();
            UUID id = buf.readUuid();
            Vec3d center = ParametricVisuals.vector(buf);
            double radius = ParametricVisuals.finite(buf.readDouble());
            if (radius <= 0 || radius > Finality.MAX_RADIUS)
                throw new IllegalArgumentException("Invalid finality radius " + radius);
            int age = ParametricVisuals.bounded(buf.readVarInt(), 0, Finality.COLLAPSE + Finality.FADE);
            int lifted = ParametricVisuals.bounded(buf.readVarInt(), 0, age);
            int count = ParametricVisuals.bounded(buf.readVarInt(), 0, Finality.MAX_BLOCKS);
            List<Fragment> fragments = new ArrayList<>(count);
            for (int i = 0; i < count; i++) {
                Vec3d offset = buf.readBlockPos().toCenterPos().subtract(center);
                BlockState state = Block.getStateFromRawId(buf.readVarInt());
                if (offset.lengthSquared() <= radius * radius + 100 && !state.isAir() && !state.hasBlockEntity())
                    fragments.add(new Fragment(offset, state));
            }
            client.execute(() -> {
                if (client.world == null || !client.world.getRegistryKey().getValue().equals(dimension)) return;
                setWorld(client.world);
                if (age >= Finality.COLLAPSE + Finality.FADE) FIELDS.remove(id);
                else FIELDS.put(id, new View(center, radius, world.getTime() - age, lifted, fragments));
            });
        });
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> setWorld(null));
        ClientTickEvents.END_CLIENT_TICK.register(FinalityClient::tick);
        WorldRenderEvents.AFTER_ENTITIES.register(context -> {
            if (world == context.world()) for (View field : FIELDS.values()) FinalityRenderer.blocks(context, field);
        });
        // Iris can still replace the main color buffer after LAST. END keeps the world
        // matrices and depth test, and runs after the shader pack has composed the scene.
        WorldRenderEvents.END.register(context -> {
            if (world == context.world() && (aim != null || !FIELDS.isEmpty()))
                FinalityRenderer.render(context, FIELDS.values(), aim);
        });
    }

    private static void setWorld(ClientWorld next) {
        if (world == next) return;
        world = next;
        aim = null;
        FIELDS.clear();
    }

    private static void tick(MinecraftClient client) {
        setWorld(client.world);
        if (world == null) return;
        FIELDS.values().removeIf(field -> world.getTime() - field.start() >= Finality.COLLAPSE + Finality.FADE);
        // The red spell selects its point locally. No channel exists until the cast key is released.
        if (client.player == null || client.currentScreen != null
                || !(ScrollData.getSpell(SpellcastClient.heldAimScroll(client.player)) instanceof FinalitySpell spell)) {
            aim = null;
            return;
        }
        Vec3d center = spell.getAimPoint(client.player, 1);
        aim = center == null ? null : new View(center, spell.getAimRadius(1), world.getTime(), 0, List.of());
    }
}
