package net.jackcooper.shapeShifterCurseAddon.client;

import net.fabricmc.fabric.api.client.particle.v1.ParticleFactoryRegistry;
import net.jackcooper.shapeShifterCurseAddon.SscAddon;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.particle.ParticleManager;
import net.minecraft.client.particle.ParticleTextureSheet;
import net.minecraft.client.particle.SpriteBillboardParticle;
import net.minecraft.client.particle.SpriteProvider;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.LightmapTextureManager;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.particle.BlockStateParticleEffect;
import net.minecraft.particle.DefaultParticleType;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;

/** 每次接触只同步一次落点，客户端按粒子设置生成冲击波、火花和地表碎屑。 */
final class StompImpactParticle extends GroundPulseParticle {
    private final float radius;
    private final int spreadTicks;

    static void register() {
        var particles = ParticleFactoryRegistry.getInstance();
        for (var kind : new DefaultParticleType[] {SscAddon.STOMP_BOUNCE, SscAddon.STOMP_STRIKE, SscAddon.STOMP_SLAM}) {
            particles.register(kind, sprites -> (type, world, x, y, z, vx, vy, vz) ->
                    new StompImpactParticle(world, x, y, z, sprites, type));
        }
    }

    private StompImpactParticle(ClientWorld world, double x, double y, double z, SpriteProvider sprites,
                                DefaultParticleType type) {
        super(world, x, y + .065, z, sprites.getSprite(0, 1), radius(type),
                type == SscAddon.STOMP_SLAM ? 16 : type == SscAddon.STOMP_STRIKE ? 11 : 8);
        boolean ground = type == SscAddon.STOMP_SLAM;
        boolean light = type == SscAddon.STOMP_BOUNCE;
        radius = radius(type);
        spreadTicks = ground ? 9 : light ? 4 : 6;
        if (light) setColor(.59f, 1, .74f);
        else setColor(1, ground ? .63f : .85f, .28f);
        var client = MinecraftClient.getInstance();
        int count = switch (client.options.getParticles().getValue()) {
            case ALL -> 16;
            case DECREASED -> 8;
            case MINIMAL -> 4;
        };
        if (client.gameRenderer.getCamera().getPos().squaredDistanceTo(x, y, z) > 24 * 24) count /= 2;
        if (ground) count *= 2;
        else if (light) count /= 2;
        float offset = random.nextFloat() * MathHelper.TAU;
        for (int i = 0; i < count; i++) {
            float a = offset + MathHelper.TAU * i / count;
            float dx = MathHelper.cos(a), dz = MathHelper.sin(a);
            float speed = (.55f + random.nextFloat() * .6f) * radius / spreadTicks;
            float up = (ground ? .12f : .09f) + random.nextFloat() * (light ? .1f : .23f);
            client.particleManager.addParticle(new Spark(world, x + dx * .25, y + .08, z + dz * .25,
                    sprites, dx * speed, up, dz * speed, light, ground));
            if (ground) debris(client.particleManager, dx, dz, i);
        }
    }

    private static float radius(DefaultParticleType type) {
        if (type == SscAddon.STOMP_SLAM) return 4;
        return type == SscAddon.STOMP_STRIKE ? 1.65f : 1.05f;
    }

    private void debris(ParticleManager particles, float dx, float dz, int i) {
        float r = .55f + 1.35f * random.nextFloat();
        double px = x + r * dx, pz = z + r * dz;
        var block = world.getBlockState(BlockPos.ofFloored(px, y - .1, pz));
        if (!block.isAir() && block.getFluidState().isEmpty()) {
            var chip = particles.addParticle(new BlockStateParticleEffect(ParticleTypes.BLOCK, block), px, y, pz, 0, 0, 0);
            if (chip != null) {
                chip.setVelocity(.18 * dx, .18 + random.nextDouble() * .26, .18 * dz);
                chip.setMaxAge(10 + random.nextInt(7));
            }
        }
        if (i % 2 == 0) {
            var puff = particles.addParticle(ParticleTypes.CLOUD, px, y + .04, pz, 0, 0, 0);
            if (puff != null) {
                puff.setVelocity(.23 * dx, .04, .23 * dz);
                puff.setColor(.89f, .76f, .59f);
                puff.setMaxAge(10 + random.nextInt(5));
                puff.scale(.76f);
            }
        }
    }

    @Override public void buildGeometry(VertexConsumer v, Camera camera, float delta) {
        float t = age + delta;
        float left = Math.max(0, 1 - (t + 1) / spreadTicks);
        drawPulse(v, camera, radius * (1 - left * left), .95f * Math.min(1, (maxAge - t) / (maxAge - spreadTicks)));
    }

    private static final class Spark extends SpriteBillboardParticle {
        Spark(ClientWorld world, double x, double y, double z, SpriteProvider sprites,
              float dx, float dy, float dz, boolean light, boolean ground) {
            super(world, x, y, z);
            setSprite(sprites.getSprite(1, 1));
            setVelocity(dx, dy, dz);
            velocityMultiplier = .86f;
            gravityStrength = .78f;
            maxAge = (ground ? 10 : 6) + random.nextInt(5);
            scale = (light ? .09f : .15f) + random.nextFloat() * .1f;
            if (light) setColor(.65f, 1, .72f);
            else setColor(1, .48f + random.nextFloat() * .48f, .22f);
        }

        @Override public float getSize(float delta) {
            return scale * MathHelper.clamp((maxAge - age - delta) / (maxAge * .7f), 0, 1);
        }

        @Override public int getBrightness(float delta) { return LightmapTextureManager.MAX_LIGHT_COORDINATE; }
        @Override public ParticleTextureSheet getType() { return ParticleTextureSheet.PARTICLE_SHEET_TRANSLUCENT; }
    }
}
