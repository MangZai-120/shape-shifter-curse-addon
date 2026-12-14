package net.jackcooper.shapeShifterCurseAddon.client;

import com.mojang.blaze3d.systems.RenderSystem;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.jackcooper.shapeShifterCurseAddon.ability.silk.MoonSilk;
import net.jackcooper.shapeShifterCurseAddon.util.IrisShadowPassDetector;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.render.BufferRenderer;
import net.minecraft.client.render.GameRenderer;
import net.minecraft.client.render.VertexFormat;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;

final class SilkRenderer {
    private static final int SILK = 0xe8f2f2f2;
    private static final int SHADE = 0xda818389;
    private record Recoil(MoonSilkClient.Line line, long start) {}
    private static final List<Recoil> RECOILS = new ArrayList<>();
    private static final BufferBuilder QUADS = new BufferBuilder(65536);
    private final Matrix4f matrix;
    private final Vec3d eye;
    private final SilkMembrane membrane;

    static void clear() { RECOILS.clear(); }
    static void tick(long now) { RECOILS.removeIf(r -> now - r.start >= 5); }
    static void retract(MoonSilkClient.Line line, long now) { RECOILS.add(new Recoil(line, now)); }

    private SilkRenderer(WorldRenderContext context) {
        matrix = context.matrixStack().peek().getPositionMatrix();
        eye = context.camera().getPos();
        membrane = new SilkMembrane(matrix, eye);
    }

    static void render(WorldRenderContext context) {
        var player = MinecraftClient.getInstance().player;
        if (player == null || IrisShadowPassDetector.isRenderingShadowPass()) return;
        var preview = MoonSilkClient.preview();
        var lines = MoonSilkClient.LINES;
        if (preview == null && lines.isEmpty() && RECOILS.isEmpty()) return;
        var draw = new SilkRenderer(context);
        var selected = MoonSilkClient.selected();
        long now = context.world().getTime();
        float delta = context.tickDelta();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableCull();
        RenderSystem.depthMask(false);
        RenderSystem.setShader(GameRenderer::getPositionColorProgram);
        try {
            QUADS.begin(VertexFormat.DrawMode.QUADS, VertexFormats.POSITION_COLOR);
            for (var group : lines.values()) {
                for (var line : group) {
                    if (line.expires() <= now) continue;
                    var span = line.span();
                    if (draw.eye.squaredDistanceTo(span.start()) > 96 * 96) continue;
                    if (line.type() == MoonSilk.SNARE) {
                        draw.snare(span.start(), span.end(), line.onGround());
                    } else {
                        draw.base(span.start(), span.end(), line.onGround(), span.rise(), 0xffffffff);
                        if (line.open()) {
                            float phase = MathHelper.clamp((MoonSilk.OPEN_TIME - line.expires() + now + delta) / 6f, 0, 1);
                            draw.curtain(span.start(), span.end(), span.rise(), phase, SILK);
                        }
                    }
                }
            }
            for (Recoil coil : RECOILS) {
                double f = MathHelper.clamp((now - coil.start + delta) / 5d, 0, 1);
                var span = coil.line.span();
                draw.snare(span.start(), span.end().lerp(span.start(), f), coil.line.onGround());
            }
            flush();
            // Only the owner's aiming guides bypass depth. The public silk stays occluded by terrain.
            RenderSystem.disableDepthTest();
            QUADS.begin(VertexFormat.DrawMode.QUADS, VertexFormats.POSITION_COLOR);
            for (var line : lines.getOrDefault(player.getUuid(), List.of())) {
                if (line.type() != MoonSilk.CURTAIN || line.expires() <= now) continue;
                var span = line.span();
                Vec3d d = span.end().subtract(span.start());
                double u = MathHelper.clamp(draw.eye.subtract(span.start()).dotProduct(d) / d.lengthSquared(), 0, 1);
                if (draw.eye.squaredDistanceTo(span.start().lerp(span.end(), u)) > 32*32) continue;
                boolean focus = selected == line;
                draw.strand(span.start(), span.end(), focus ? .024 : .012,
                        focus ? 0xecffffff : 0x9bc0e5ff);
                double knot = line.open() ? .055 : .084;
                draw.knot(span.start(), focus ? knot * 1.4 : knot, SILK);
                draw.knot(span.end(), focus ? knot * 1.4 : knot, SILK);
            }
            if (preview != null) {
                int color = preview.valid() ? 0xe551ff79 : 0xefff4950;
                draw.knot(preview.a(), .097, color);
                draw.knot(preview.b(), .075, color);
                draw.base(preview.a(), preview.b(), preview.onGround(), preview.rise(), color);
                if (preview.rise() != 0) draw.curtain(preview.a(), preview.b(), preview.rise(), 1, color);
            }
            flush();
        } finally {
            RenderSystem.enableDepthTest();
            RenderSystem.depthMask(true);
            RenderSystem.enableCull();
            RenderSystem.disableBlend();
        }
    }

    private static void flush() {
        SilkMembrane.flush();
        var data = QUADS.endNullable();
        if (data != null) BufferRenderer.drawWithGlobalProgram(data);
    }

    private void base(Vec3d a, Vec3d b, boolean ground, double rise, int color) {
        if (ground) membrane.ground(a, b, color);
        else if (rise != 0) membrane.edge(a, b, rise, color);
        // A fine core keeps the trigger line legible at grazing angles.
        strand(a, b, ground || rise != 0 ? .009 : .024, color == 0xffffffff ? 0xafdeefff : color);
    }

    private void snare(Vec3d a, Vec3d b, boolean ground) {
        if (ground) {
            base(a, b, true, 0, 0xffffffff);
            Vec3d axis = b.subtract(a).multiply(1, 0, 1).normalize();
            Vec3d side = new Vec3d(-axis.z, 0, axis.x);
            crescent(a.add(0, .035, 0).add(axis.multiply(.15)), side, axis.negate());
        } else {
            strand(a, b, .039, SHADE);
            strand(a, b, .022, SILK);
            Vec3d up = new Vec3d(0, 1, 0);
            crescent(a, up, a.subtract(eye).crossProduct(up).normalize());
        }
        knot(b, .065, SILK);
    }

    private void crescent(Vec3d centre, Vec3d up, Vec3d right) {
        Vec3d prev = centre.add(up.multiply(.15));
        for (int i = 1; i <= 8; i++) {
            double t = Math.PI * i / 8;
            Vec3d next = centre.add(right.multiply(.135 * Math.sin(t))).add(up.multiply(.15 * Math.cos(t)));
            strand(prev, next, .018 + .04 * Math.sin(t), 0xfffcfcff);
            prev = next;
        }
    }

    private void curtain(Vec3d a, Vec3d b, double rise, float phase, int color) {
        Vec3d axis = b.subtract(a);
        double width = axis.horizontalLength();
        if (width < .001 || phase <= 0) return;
        double nx = -axis.z / width, nz = axis.x / width;
        Vec3d origin = a.subtract(eye);
        double distance = origin.length();
        double scale = MathHelper.clamp(distance / 18, 1, 1.65);
        double spokes = Math.min(1, phase * 1.65);
        double rings = Math.max(0, (phase - .13) / .87);
        int pattern = BlockPos.ofFloored(a).hashCode();
        double band = MathHelper.clamp(width / 3, .55, 1);
        for (var thread : MoonWebMesh.forSpan(a, width).strands) {
            pattern++;
            Vec3d from = thread.from(), to = thread.to();
            if (phase < 1) {
                // The radial threads run ahead of the scallops. Clip at the advancing front so that
                // the woven part never looks like a flattened web being scaled up from the ground.
                double front = thread.support() ? spokes : rings;
                if (from.y > front && to.y > front) continue;
                if (from.y > front) from = to.lerp(from, (front - to.y) / (from.y - to.y));
                else if (to.y > front) to = from.lerp(to, (front - from.y) / (to.y - from.y));
            }
            int tint = (color & 0xffffff) | (thread.opacity() << 24);
            double ax = origin.x + axis.x * from.x + nx * from.z;
            double ay = origin.y + axis.y * from.x + rise * from.y;
            double az = origin.z + axis.z * from.x + nz * from.z;
            double bx = origin.x + axis.x * to.x + nx * to.z;
            double by = origin.y + axis.y * to.x + rise * to.y;
            double bz = origin.z + axis.z * to.x + nz * to.z;
            double halfWidth = thread.radius() * band * (thread.support() ? 4.4 : 3.5);
            membrane.strand(ax, ay, az, bx, by, bz, nx, nz, halfWidth, tint, pattern);
            ribbon(ax, ay, az, bx, by, bz, thread.radius() * scale * .5, tint);
        }
    }

    private void knot(Vec3d p, double r, int color) {
        strand(p.add(0, -r, 0), p.add(0, r, 0), r * .54, color);
        strand(p.add(-r, 0, 0), p.add(r, 0, 0), r * .48, color);
        strand(p.add(0, 0, -r), p.add(0, 0, r), r * .48, color);
    }

    private void strand(Vec3d start, Vec3d end, double width, int color) {
        ribbon(start.x - eye.x, start.y - eye.y, start.z - eye.z,
                end.x - eye.x, end.y - eye.y, end.z - eye.z, width, color);
    }

    // A camera-facing strip for each short piece of silk. Avoid allocating vectors for every quad.
    private void ribbon(double ax, double ay, double az, double bx, double by, double bz, double width, int color) {
        double x = ay*bz - az*by, y = az*bx - ax*bz, z = ax*by - ay*bx;
        double squared = x*x + y*y + z*z;
        if (squared < 1e-12) return;
        double scale = width / Math.sqrt(squared);
        x *= scale;
        y *= scale;
        z *= scale;
        vertex(ax+x, ay+y, az+z, color);
        vertex(bx+x, by+y, bz+z, color);
        vertex(bx-x, by-y, bz-z, color);
        vertex(ax-x, ay-y, az-z, color);
    }

    private void vertex(double x, double y, double z, int color) {
        QUADS.vertex(matrix, (float)x, (float)y, (float)z).color(color).next();
    }
}
