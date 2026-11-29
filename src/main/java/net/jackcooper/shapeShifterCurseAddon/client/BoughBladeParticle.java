package net.jackcooper.shapeShifterCurseAddon.client;

import net.fabricmc.fabric.api.client.particle.v1.ParticleFactoryRegistry;
import net.jackcooper.shapeShifterCurseAddon.ability.BoughTailStrike;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.particle.ParticleTextureSheet;
import net.minecraft.client.particle.SpriteBillboardParticle;
import net.minecraft.client.particle.SpriteProvider;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;

/** Draw a tapered blade in the plane of the attack. The atlas sprite supplies the pixel edge and glints. */
final class BoughBladeParticle extends SpriteBillboardParticle {
    private static final int SEGMENTS = 24;
    private final Vec3d forward, side, up;
    private final double length;
    private final Vec3d[] arc;

    static void register() {
        var factories = ParticleFactoryRegistry.getInstance();
        factories.register(BoughTailStrike.THRUST_BLADE, sprites -> (type, world, x, y, z, dx, dy, dz) ->
                new BoughBladeParticle(world, sprites, x, y, z, new Vec3d(dx, dy, dz), 0));
        factories.register(BoughTailStrike.SWEEP_BLADE, sprites -> (type, world, x, y, z, dx, sign, dz) ->
                new BoughBladeParticle(world, sprites, x, y, z, new Vec3d(dx, 0, dz), sign > 0 ? 1 : -1));
    }

    private BoughBladeParticle(ClientWorld world, SpriteProvider sprites, double x, double y, double z, Vec3d axis, int sign) {
        super(world, x, y, z);
        length = sign == 0 ? axis.length() : BoughTailStrike.SLASH_REACH;
        forward = axis.normalize();
        side = new Vec3d(forward.z, 0, -forward.x).normalize();
        up = forward.crossProduct(side);
        maxAge = sign == 0 ? 5 : 6;
        collidesWithWorld = false;
        setSprite(sprites.getSprite(0, 1));
        setBoundingBox(getBoundingBox().expand(length + .5));
        arc = sign == 0 ? null : new Vec3d[SEGMENTS + 1];
        if (arc != null) {
            Vec3d origin = new Vec3d(x, y, z);
            var viewer = MinecraftClient.getInstance().getCameraEntity();
            for (int i = 0; i <= SEGMENTS; i++) {
                double t = (double) i / SEGMENTS;
                double angle = Math.toRadians(BoughTailStrike.HALF_SWEEP * (1 - 2 * t) * sign);
                // The exported swing rises over the head as it crosses the centerline.
                double lift = .18 - .43 * t + (sign > 0 ? 1.25 : .85) * Math.sin(Math.PI * t);
                Vec3d tip = forward.multiply(Math.cos(angle) * length).add(side.multiply(Math.sin(angle) * length))
                        .add(0, lift, 0);
                if (viewer != null) {
                    var hit = world.raycast(new RaycastContext(origin, origin.add(tip), RaycastContext.ShapeType.COLLIDER,
                            RaycastContext.FluidHandling.NONE, viewer));
                    if (hit.getType() != HitResult.Type.MISS) tip = hit.getPos().subtract(origin).multiply(.98);
                }
                arc[i] = tip;
            }
        }
    }

    @Override public ParticleTextureSheet getType() { return ParticleTextureSheet.PARTICLE_SHEET_TRANSLUCENT; }
    @Override public void tick() { if (++age >= maxAge) markDead(); }

    @Override public void buildGeometry(VertexConsumer out, Camera camera, float delta) {
        float life = MathHelper.clamp((age + delta) / maxAge, 0f, 1f);
        float head = 1 - (float) Math.pow(1 - Math.min(1f, .23f + life * 1.4f), 2);
        float tail = Math.max(0, (life - .19f) / .81f);
        if (tail >= head) return;
        alpha = 1 - tail * tail;
        Vec3d origin = new Vec3d(x, y, z).subtract(camera.getPos());
        if (arc == null) {
            // Two crossing edges keep the lance legible from above and along the crosshair.
            drawStrip(out, origin, head, tail, side.add(up.multiply(.38)).normalize());
            drawStrip(out, origin, head, tail, up.subtract(side.multiply(.38)).normalize());
        } else {
            drawStrip(out, origin, head, tail, null);
        }
    }

    private void drawStrip(VertexConsumer out, Vec3d origin, float head, float tail, Vec3d cross) {
        Vec3d lastOuter = null, lastInner = null;
        for (int i = 0; i <= SEGMENTS; i++) {
            float u = (float) i / SEGMENTS;
            double t = MathHelper.lerp(u, tail, head);
            double taper = Math.sin(Math.PI * u);
            Vec3d outer, inner;
            if (cross == null) {
                double index = t * SEGMENTS;
                int lo = Math.min(SEGMENTS - 1, (int) index);
                Vec3d tip = arc[lo].lerp(arc[lo + 1], index - lo);
                outer = origin.add(tip);
                inner = origin.add(tip.multiply(1 - .17 * taper)).add(0, -.22 * taper, 0);
            } else {
                double extent = Math.min(1, length);
                double flank = (1 - t) * extent;
                // The tail thrusts over the shoulder and the stroke narrows onto the aimed tip.
                double arch = (.6 * (1 - t) + .7 * Math.sin(Math.PI * t)) * extent;
                Vec3d spine = origin.add(forward.multiply(length * (.12 + .88 * t)))
                        .add(side.multiply(.33 * flank)).add(up.multiply(arch));
                double width = .22 * taper * Math.min(1, length);
                outer = spine.add(cross.multiply(width));
                inner = spine.subtract(cross.multiply(width * .72));
            }
            if (i > 0) quad(out, lastOuter, outer, inner, lastInner, (float) (i - 1) / SEGMENTS, u);
            lastOuter = outer;
            lastInner = inner;
        }
    }

    private void quad(VertexConsumer out, Vec3d a, Vec3d b, Vec3d c, Vec3d d, float u0, float u1) {
        float left = MathHelper.lerp(u0, getMinU(), getMaxU());
        float right = MathHelper.lerp(u1, getMinU(), getMaxU());
        boolean front = b.subtract(a).crossProduct(c.subtract(a)).dotProduct(a) <= 0;
        vertex(out, a, left, getMinV());
        if (front) {
            vertex(out, b, right, getMinV()); vertex(out, c, right, getMaxV()); vertex(out, d, left, getMaxV());
        } else {
            vertex(out, d, left, getMaxV()); vertex(out, c, right, getMaxV()); vertex(out, b, right, getMinV());
        }
    }

    private void vertex(VertexConsumer out, Vec3d point, float u, float v) {
        out.vertex(point.x, point.y, point.z).texture(u, v).color(1f, 1f, 1f, alpha).light(0xF000F0).next();
    }
}
