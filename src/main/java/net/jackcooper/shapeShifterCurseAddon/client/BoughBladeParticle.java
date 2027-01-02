package net.jackcooper.shapeShifterCurseAddon.client;

import com.mojang.blaze3d.systems.RenderSystem;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.particle.v1.ParticleFactoryRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.jackcooper.shapeShifterCurseAddon.ability.BoughTailStrike;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.particle.ParticleTextureSheet;
import net.minecraft.client.particle.SpriteBillboardParticle;
import net.minecraft.client.particle.SpriteProvider;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.player.PlayerEntity;
import net.jackcooper.shapeShifterCurseAddon.ability.BoughStance;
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
    private final int sign;
    private int attackerId = -1;
    private Vec3d[] firstPersonArc;
    private static SpriteProvider thrustSprites, sweepSprites;
    private final BoughStingerTrail tracked;
    private PlayerEntity attacker;
    private MatrixStack.Entry localView;

    static void register() {
        var factories = ParticleFactoryRegistry.getInstance();
        BoughStingerTrail.register();
        factories.register(BoughTailStrike.THRUST_BLADE, sprites -> {
            thrustSprites = sprites;
            return (type, world, x, y, z, dx, dy, dz) ->
                    new BoughBladeParticle(world, sprites, x, y, z, new Vec3d(dx, dy, dz), 0, null);
        });
        factories.register(BoughTailStrike.SWEEP_BLADE, sprites -> {
            sweepSprites = sprites;
            return (type, world, x, y, z, dx, signedPitch, dz) -> new BoughBladeParticle(world, sprites,
                    x, y, z, new Vec3d(dx, Math.abs(signedPitch) - 1, dz), signedPitch > 0 ? 1 : -1, null);
        });
        ClientPlayNetworking.registerGlobalReceiver(BoughTailStrike.OWN_TRAIL, (client, handler, packet, sender) -> {
            int attack = packet.readUnsignedByte();
            Vec3d origin = new Vec3d(packet.readDouble(), packet.readDouble(), packet.readDouble());
            Vec3d direction = new Vec3d(packet.readFloat(), packet.readFloat(), packet.readFloat());
            client.execute(() -> spawnOwned(client, attack, origin, direction));
        });
    }

    private static void spawnOwned(MinecraftClient client, int attack, Vec3d origin, Vec3d direction) {
        if (client.player == null || client.world == null) return;
        var type = attack == 3 ? BoughTailStrike.THRUST_BLADE : BoughTailStrike.SWEEP_BLADE;
        var particle = client.particleManager.addParticle(type, origin.x, origin.y, origin.z, direction.x, direction.y, direction.z);
        if (particle instanceof BoughBladeParticle blade) blade.attackerId = client.player.getId();
    }

    static BoughStingerTrail start(PlayerEntity player, BoughAction action, float started, float pitch) {
        MinecraftClient client = MinecraftClient.getInstance();
        boolean thrust = action == BoughAction.THRUST;
        SpriteProvider sprites = thrust ? thrustSprites : sweepSprites;
        if (client.world != player.getWorld() || sprites == null) return null;
        if (player != client.player && client.gameRenderer.getCamera().getPos().squaredDistanceTo(player.getPos()) > 32 * 32) return null;
        BoughStingerTrail trail = new BoughStingerTrail(action, started, pitch);
        var particle = new BoughBladeParticle(client.world, sprites, player.getX(), player.getEyeY(), player.getZ(),
                Vec3d.ZERO, thrust ? 0 : action == BoughAction.SLASH_1 || action == BoughAction.HAMMER_LEFT ? 1 : -1, trail);
        particle.attacker = player;
        if (player == client.player) {
            trail.localBlade = particle;
        } else {
            particle.setBoundingBox(player.getBoundingBox().expand(7));
            client.particleManager.addParticle(particle);
        }
        return trail;
    }

    // Submit the owner's ribbon with the model. Particle renderers can batch, cull or simulate on another thread.
    void drawLocal(WorldRenderContext ctx) {
        var layer = BoughFirstPersonTail.trailLayer(sprite.getAtlasId());
        localView = ctx.matrixStack().peek();
        try {
            tracked.draw(this, ctx.consumers().getBuffer(layer), ctx.camera(), attacker, ctx.tickDelta());
        } finally {
            localView = null;
        }
    }

    private BoughBladeParticle(ClientWorld world, SpriteProvider sprites, double x, double y, double z, Vec3d axis, int sign, BoughStingerTrail tracked) {
        super(world, x, y, z);
        this.tracked = tracked;
        this.sign = sign;
        length = sign == 0 ? axis.length() : BoughTailStrike.SLASH_REACH;
        forward = axis.normalize();
        side = new Vec3d(forward.z, 0, -forward.x).normalize();
        up = forward.crossProduct(side);
        maxAge = tracked != null ? 17 : sign == 0 ? 5 : 6;
        collidesWithWorld = false;
        setSprite(sprites.getSprite(0, 1));
        setBoundingBox(getBoundingBox().expand(length + .5));
        arc = tracked != null || sign == 0 ? null : sweepArc(Math.toRadians(BoughTailStrike.HALF_SWEEP), 0);
    }

    private Vec3d[] sweepArc(double spread, double viewHeight) {
        Vec3d[] points = new Vec3d[SEGMENTS + 1];
        Vec3d origin = new Vec3d(x, y, z);
        var viewer = MinecraftClient.getInstance().getCameraEntity();
        for (int i = 0; i <= SEGMENTS; i++) {
            double t = (double) i / SEGMENTS;
            double angle = spread * (1 - 2 * t) * sign;
            double depth = Math.cos(angle) * length;
            double arch = Math.sin(Math.PI * t);
            double lift = viewHeight > 0 ? MathHelper.clamp(depth * viewHeight * (.18 - .36 * t + .33 * arch), -.45, .45)
                    : .10 - .25 * t + (sign > 0 ? .46 : .32) * arch;
            Vec3d tip = forward.multiply(depth).add(side.multiply(Math.sin(angle) * length)).add(0, lift, 0);
            if (viewer != null) {
                var hit = world.raycast(new RaycastContext(origin, origin.add(tip), RaycastContext.ShapeType.COLLIDER,
                        RaycastContext.FluidHandling.NONE, viewer));
                if (hit.getType() != HitResult.Type.MISS) tip = hit.getPos().subtract(origin).multiply(.98);
            }
            points[i] = tip;
        }
        return points;
    }

    @Override public ParticleTextureSheet getType() { return ParticleTextureSheet.PARTICLE_SHEET_TRANSLUCENT; }
    @Override public void tick() {
        if (++age >= maxAge || tracked != null && (tracked.finished(attacker.age) || attacker.isRemoved()
                || !attacker.isAlive() || attacker.isSleeping() || !BoughStance.hasTailAttack(attacker))) {
            markDead();
        } else if (tracked != null) {
            setBoundingBox(attacker.getBoundingBox().expand(7));
        }
    }

    @Override public void buildGeometry(VertexConsumer out, Camera camera, float delta) {
        if (tracked != null) {
            tracked.draw(this, out, camera, attacker, delta);
            return;
        }
        float life = MathHelper.clamp((age + delta) / maxAge, 0f, 1f);
        float head = 1 - (float) Math.pow(1 - Math.min(1f, .23f + life * 1.4f), 2);
        float tail = Math.max(0, (life - .19f) / .81f);
        if (tail >= head) return;
        alpha = 1 - tail * tail;
        Vec3d origin = new Vec3d(x, y, z).subtract(camera.getPos());
        boolean ownView = !camera.isThirdPerson() && camera.getFocusedEntity() != null
                && camera.getFocusedEntity().getId() == attackerId;
        var projection = RenderSystem.getProjectionMatrix();
        double halfWidth = ownView ? 1 / Math.max(.01, Math.abs(projection.m00())) : 0;
        double halfHeight = ownView ? 1 / Math.max(.01, Math.abs(projection.m11())) : 0;
        if (arc == null) {
            // Two crossing edges keep the lance legible from above and along the crosshair.
            drawStrip(out, origin, head, tail, null, side.add(up.multiply(.38)).normalize(), halfWidth, halfHeight);
            drawStrip(out, origin, head, tail, null, up.subtract(side.multiply(.38)).normalize(), halfWidth, halfHeight);
        } else {
            if (ownView && firstPersonArc == null) {
                double spread = Math.min(Math.toRadians(BoughTailStrike.HALF_SWEEP), Math.atan(.78 * halfWidth));
                firstPersonArc = sweepArc(spread, halfHeight);
            }
            drawStrip(out, origin, head, tail, ownView ? firstPersonArc : arc, null, halfWidth, halfHeight);
        }
    }

    private void drawStrip(VertexConsumer out, Vec3d origin, float head, float tail, Vec3d[] sweep,
                           Vec3d cross, double halfWidth, double halfHeight) {
        Vec3d lastOuter = null, lastInner = null;
        for (int i = 0; i <= SEGMENTS; i++) {
            float u = (float) i / SEGMENTS;
            double t = MathHelper.lerp(u, tail, head);
            double taper = Math.sin(Math.PI * u);
            Vec3d outer, inner;
            if (sweep != null) {
                double index = t * SEGMENTS;
                int lo = Math.min(SEGMENTS - 1, (int) index);
                Vec3d tip = sweep[lo].lerp(sweep[lo + 1], index - lo);
                outer = origin.add(tip);
                inner = origin.add(tip.multiply(1 - .17 * taper)).add(0, -.22 * taper, 0);
            } else {
                double extent = Math.min(1, length);
                double depth = length * (.12 + .88 * t);
                // The tail thrusts over the shoulder and the stroke narrows onto the aimed tip.
                double flank = .33 * (1 - t) * extent;
                double arch = (.6 * (1 - t) + .7 * Math.sin(Math.PI * t)) * extent;
                double width = .22 * taper * extent;
                if (halfHeight > 0) {
                    flank = .68 * halfWidth * depth * (1 - t);
                    arch = (.26 + .19 * Math.sin(Math.PI * t)) * halfHeight * depth * (1 - t);
                    width = Math.min(width, .12 * halfHeight * depth * taper);
                }
                Vec3d spine = origin.add(forward.multiply(depth)).add(side.multiply(flank)).add(up.multiply(arch));
                outer = spine.add(cross.multiply(width));
                inner = spine.subtract(cross.multiply(width * .72));
            }
            if (i > 0) quad(out, lastOuter, outer, inner, lastInner, (float) (i - 1) / SEGMENTS, u);
            lastOuter = outer;
            lastInner = inner;
        }
    }

    void opacity(float value) { alpha = value; }

    void quad(VertexConsumer out, Vec3d a, Vec3d b, Vec3d c, Vec3d d, float u0, float u1) {
        // The legacy sprite tapers to transparent corners. Its luminous interior meets the tracked edge.
        float endU = tracked == null ? getMaxU() : MathHelper.lerp(.85f, getMinU(), getMaxU());
        float top = tracked == null ? getMinV() : MathHelper.lerp(.30f, getMinV(), getMaxV());
        float left = MathHelper.lerp(u0, getMinU(), endU);
        float right = MathHelper.lerp(u1, getMinU(), endU);
        boolean front = b.subtract(a).crossProduct(c.subtract(a)).dotProduct(a) <= 0;
        vertex(out, a, left, top);
        if (front) {
            vertex(out, b, right, top); vertex(out, c, right, getMaxV()); vertex(out, d, left, getMaxV());
        } else {
            vertex(out, d, left, getMaxV()); vertex(out, c, right, getMaxV()); vertex(out, b, right, top);
        }
    }

    private void vertex(VertexConsumer out, Vec3d point, float u, float v) {
        if (localView == null) {
            out.vertex(point.x, point.y, point.z).texture(u, v).color(1f, 1f, 1f, alpha).light(0xF000F0).next();
        } else {
            out.vertex(localView.getPositionMatrix(), (float)point.x, (float)point.y, (float)point.z)
                    .color(1f, 1f, 1f, alpha).texture(u, v).overlay(OverlayTexture.DEFAULT_UV)
                    .light(0xF000F0).normal(localView.getNormalMatrix(), 0, 1, 0).next();
        }
    }
}
