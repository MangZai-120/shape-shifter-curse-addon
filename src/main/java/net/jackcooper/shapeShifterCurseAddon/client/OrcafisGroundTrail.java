package net.jackcooper.shapeShifterCurseAddon.client;

import com.mojang.blaze3d.systems.RenderSystem;
import java.util.ArrayDeque;
import java.util.IdentityHashMap;
import java.util.Map;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.jackcooper.shapeShifterCurseAddon.ability.OrcafisBabySkills;
import net.jackcooper.shapeShifterCurseAddon.util.IrisShadowPassDetector;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.particle.BlockStateParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;

/** The bow follows the moving chest. The short marks left by each flipper stay on the ground. */
final class OrcafisGroundTrail {
    private record Mark(Vec3d pos, Vec3d forward, long tick) {}
    private static final ArrayDeque<Mark> marks = new ArrayDeque<>();
    private static final ArrayDeque<OrcafisSternWake> trails = new ArrayDeque<>();
    private static final Map<PlayerEntity, OrcafisBowWave> waves = new IdentityHashMap<>();
    private static final Map<PlayerEntity, OrcafisDiveWake> dives = new IdentityHashMap<>();
    private static final BufferBuilder FOAM = new BufferBuilder(16384);
    private static ClientWorld activeWorld;
    // Client world time may advance between END_WORLD_TICK and AFTER_ENTITIES.
    private static long waveTick;
    private static final int LIFE = 5;

    private OrcafisGroundTrail() {}

    static void clear() {
        marks.clear();
        trails.clear();
        waves.clear();
        dives.clear();
        activeWorld = null;
    }

    static void tick(ClientWorld world) {
        if (world != activeWorld) {
            clear();
            activeWorld = world;
        }
        waveTick++;
        while (!trails.isEmpty() && trails.getFirst().expired(waveTick)) trails.removeFirst();
        if (!trails.isEmpty()) {
            for (var trail : trails) trail.update(world, waveTick);
        }
        if (!waves.isEmpty()) waves.values().removeIf(wave -> wave.expired(waveTick));
        if (!dives.isEmpty()) dives.values().removeIf(wake -> wake.expired(waveTick));
        while (!marks.isEmpty() && world.getTime() - marks.getFirst().tick() >= LIFE) marks.removeFirst();
    }

    static void dive(ClientWorld world, PlayerEntity player, Vec3d delta, boolean rushing) {
        dives.computeIfAbsent(player, ignored -> new OrcafisDiveWake()).update(world, player, delta, waveTick, rushing);
    }

    static void stroke(ClientWorld world, PlayerEntity player, Vec3d dir, boolean afloat, double level) {
        waves.computeIfAbsent(player, ignored -> new OrcafisBowWave()).update(world, player, dir, waveTick, afloat, level);
        if (trails.size() >= 192) trails.removeFirst();
        trails.addLast(new OrcafisSternWake(world, player, dir, afloat, level, waveTick));
        if (afloat) return;
        // Six power strokes per eight seconds of animation. Lift the pads clear on recovery.
        float phase = OrcafisBabySkills.landTicks(player, 0) * (6f / 160) % 1;
        if (phase < .32f || phase > .84f || OrcafisBabySkills.attack(player) != 0) return;
        for (int side = -1; side <= 1; side += 2) {
            Vec3d pad = OrcafisBabyAnimation.paddle(player, side > 0);
            BlockPos pos = BlockPos.ofFloored(pad.x, player.getY() - .015, pad.z);
            var state = world.getBlockState(pos);
            var shape = state.getCollisionShape(world, pos);
            if (shape.isEmpty() || !state.getFluidState().isEmpty()) continue;
            double y = pos.getY() + shape.getMax(Direction.Axis.Y);
            if (Math.abs(y - player.getY()) > .18) continue;
            double spray = side * .18;
            world.addParticle(new BlockStateParticleEffect(ParticleTypes.BLOCK, state),
                    pad.x, y + .07, pad.z, dir.z * spray - dir.x * .18, .095, -dir.x * spray - dir.z * .18);
            if (marks.size() >= 96) marks.removeFirst();
            marks.addLast(new Mark(new Vec3d(pad.x, y + .016, pad.z), dir, world.getTime()));
        }
    }

    // The emissive layer writes color only. Submit the surface foam after translucent water
    // so the surface cannot wash out the crests. Terrain and the swimmer still occlude them.
    static void renderSurface(WorldRenderContext context) {
        if ((waves.isEmpty() && trails.isEmpty()) || context.world() != activeWorld
                || IrisShadowPassDetector.isRenderingShadowPass()) return;
        var layer = RenderLayer.getEntityTranslucentEmissive(OrcafisBowWave.TEXTURE);
        for (var wave : waves.values()) {
            if (!wave.afloat()) continue;
            if (!FOAM.isBuilding()) FOAM.begin(layer.getDrawMode(), layer.getVertexFormat());
            wave.draw(FOAM, context.matrixStack(), context.camera().getPos(), waveTick, context.tickDelta());
        }
        if (FOAM.isBuilding()) layer.draw(FOAM, RenderSystem.getVertexSorting());
        if (trails.isEmpty()) return;
        var pixels = RenderLayer.getDebugQuads();
        FOAM.begin(pixels.getDrawMode(), pixels.getVertexFormat());
        Matrix4f pose = context.matrixStack().peek().getPositionMatrix();
        for (var trail : trails) trail.draw(FOAM, pose, context.camera().getPos(), waveTick, context.tickDelta());
        pixels.draw(FOAM, RenderSystem.getVertexSorting());
    }

    static void render(WorldRenderContext context) {
        if ((marks.isEmpty() && waves.isEmpty() && dives.isEmpty()) || context.world() != activeWorld
                || context.consumers() == null) return;
        Vec3d eye = context.camera().getPos();
        Matrix4f matrix = context.matrixStack().peek().getPositionMatrix();
        if (!waves.isEmpty()) {
            var layer = RenderLayer.getEntityTranslucentEmissive(OrcafisBowWave.TEXTURE);
            for (var wave : waves.values()) {
                if (!wave.afloat()) wave.draw(context.consumers().getBuffer(layer), context.matrixStack(),
                        eye, waveTick, context.tickDelta());
            }
        }
        if (marks.isEmpty() && dives.isEmpty()) return;
        VertexConsumer out = context.consumers().getBuffer(RenderLayer.getDebugQuads());
        for (var wake : dives.values()) wake.draw(context, out, waveTick);
        for (Mark mark : marks) {
            float fade = 1 - (activeWorld.getTime() - mark.tick() + context.tickDelta()) / LIFE;
            if (fade <= 0) continue;
            Vec3d dir = mark.forward();
            float x = (float)(mark.pos.x - eye.x);
            float y = (float)(mark.pos.y - eye.y);
            float z = (float)(mark.pos.z - eye.z);
            float dx = (float) dir.x, dz = (float) dir.z;
            float sx = dz / 32, sz = -dx / 32;
            float length = (1 + (int)(4 * fade)) / 16f;
            float tx = x - dx * length, tz = z - dz * length;
            out.vertex(matrix, x - sx, y, z - sz).color(.65f, .87f, 1f, .68f * fade).next();
            out.vertex(matrix, x + sx, y, z + sz).color(.65f, .87f, 1f, .68f * fade).next();
            out.vertex(matrix, tx + sx, y, tz + sz).color(.65f, .87f, 1f, .68f * fade).next();
            out.vertex(matrix, tx - sx, y, tz - sz).color(.65f, .87f, 1f, .68f * fade).next();
        }
    }
}
