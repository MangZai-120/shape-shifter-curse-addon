package net.jackcooper.shapeShifterCurseAddon.client;

import net.fabricmc.fabric.api.client.particle.v1.ParticleFactoryRegistry;
import net.jackcooper.shapeShifterCurseAddon.SscAddon;
import net.jackcooper.shapeShifterCurseAddon.ability.fruit.PlantKind;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.particle.ParticleTextureSheet;
import net.minecraft.client.particle.SpriteBillboardParticle;
import net.minecraft.client.particle.SpriteProvider;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.LightmapTextureManager;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.util.math.MathHelper;

/** One status per heal. The client builds the ripple, pollen shell and lingering heal signs locally. */
final class DewPulseParticle extends SpriteBillboardParticle {
    private static final float RADIUS = PlantKind.DEW.range;
    private static final int EXPAND = 12;

    static void register() {
        ParticleFactoryRegistry.getInstance().register(SscAddon.DEW_PULSE, sprites ->
                (type, world, x, y, z, vx, vy, vz) -> new DewPulseParticle(world, x, y, z, sprites));
    }

    private DewPulseParticle(ClientWorld world, double x, double y, double z, SpriteProvider sprites) {
        super(world, x, y + .09, z);
        setSprite(sprites.getSprite(0, 2));
        maxAge = 20;
        collidesWithWorld = false;
        setBoundingBoxSpacing(RADIUS * 2, .6f);
        setPos(x, y + .09, z);
        var mc = MinecraftClient.getInstance();
        double distance = mc.gameRenderer.getCamera().getPos().squaredDistanceTo(x, y, z);
        if (distance > 48 * 48) {
            markDead();
            return;
        }
        int count = switch (mc.options.getParticles().getValue()) {
            case ALL -> 72;
            case DECREASED -> 36;
            case MINIMAL -> 12;
        };
        if (distance > 24 * 24) count /= 2;
        float offset = random.nextFloat() * MathHelper.TAU;
        // Opposite motes share the same colour, size, path height and lifetime in every quality tier.
        int pairs = count / 2;
        for (int i = 0; i < pairs; i++) {
            float theta = offset + MathHelper.PI * (i / 2) / (pairs / 2) + (i % 2) * .27f;
            float up = i % 2 == 0 ? .06f : (i + .3f) / pairs;
            boolean sign = i % 6 == 0;
            float reach = sign ? .42f + random.nextFloat() * .45f : .9f + random.nextFloat() * .1f;
            float side = MathHelper.sqrt(1 - up * up) * reach;
            float dx = MathHelper.cos(theta) * side, dz = MathHelper.sin(theta) * side;
            int lifetime = (sign ? 21 : 14) + random.nextInt(6);
            float size = sign ? .18f : .075f + .105f * random.nextFloat();
            boolean mint = !sign && random.nextBoolean();
            for (int direction = -1; direction <= 1; direction += 2) {
                mc.particleManager.addParticle(new Pollen(world, x, y, z, sprites, sign, mint, size, lifetime,
                        direction * dx, up * reach, direction * dz));
            }
        }
    }

    private static float spread(float t) {
        float remaining = MathHelper.clamp(1 - t / EXPAND, 0, 1);
        return RADIUS * (1 - remaining * remaining);
    }

    @Override public void tick() {
        if (++age >= maxAge) markDead();
    }

    @Override public void buildGeometry(VertexConsumer v, Camera camera, float delta) {
        var eye = camera.getPos();
        float t = age + delta;
        float r = spread(t);
        float h = (float)(y - eye.y);
        float opacity = .91f * MathHelper.clamp((maxAge - t) / 10, 0, 1);
        float u = (float)(x - eye.x), w = (float)(z - eye.z);
        float dz = h > 0 ? -r : r;
        corner(v, u-r, h, w-dz, getMinU(), getMinV(), opacity);
        corner(v, u-r, h, w+dz, getMinU(), getMaxV(), opacity);
        corner(v, u+r, h, w+dz, getMaxU(), getMaxV(), opacity);
        corner(v, u+r, h, w-dz, getMaxU(), getMinV(), opacity);
    }

    private static void corner(VertexConsumer v, float x, float y, float z, float u, float w, float alpha) {
        v.vertex(x, y, z).texture(u, w).color(1f, 1f, 1f, alpha)
                .light(LightmapTextureManager.MAX_LIGHT_COORDINATE).next();
    }

    @Override public ParticleTextureSheet getType() { return ParticleTextureSheet.PARTICLE_SHEET_TRANSLUCENT; }

    private static final class Pollen extends SpriteBillboardParticle {
        private final boolean sign;
        private final float dx, dy, dz;

        Pollen(ClientWorld world, double x, double y, double z, SpriteProvider sprites, boolean sign,
               boolean mint, float size, int lifetime, float dx, float dy, float dz) {
            super(world, x, y + .85, z);
            this.sign = sign;
            this.dx = dx;
            this.dy = dy;
            this.dz = dz;
            collidesWithWorld = false;
            setSprite(sprites.getSprite(sign ? 2 : 1, 2));
            maxAge = lifetime;
            scale = size;
            if (mint) setColor(.46f, 1f, .85f);
            else setColor(1f, .98f, .62f);
            alpha = 0;
        }

        @Override public void tick() {
            if (++age >= maxAge) { markDead(); return; }
            prevPosX = x;
            prevPosY = y;
            prevPosZ = z;
            float step = spread(age) - spread(age - 1);
            double lift = sign ? .026 : -.01;
            setPos(x + step * dx, y + step * (dy - .13f) + lift, z + step * dz);
            alpha = MathHelper.clamp(Math.min(age / (sign ? 7f : 3f), (maxAge - age) / 8f), 0, 1);
        }

        @Override public float getSize(float delta) {
            return scale * MathHelper.sin(MathHelper.PI * (age + delta) / maxAge);
        }
        @Override public int getBrightness(float delta) { return LightmapTextureManager.MAX_LIGHT_COORDINATE; }
        @Override public ParticleTextureSheet getType() { return ParticleTextureSheet.PARTICLE_SHEET_TRANSLUCENT; }
    }
}
