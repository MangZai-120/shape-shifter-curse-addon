package net.jackcooper.shapeShifterCurseAddon.client.renderer;

import com.mojang.blaze3d.systems.RenderSystem;
import java.util.Random;
import net.fabricmc.fabric.api.client.rendering.v1.CoreShaderRegistrationCallback;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.ShaderProgram;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.client.render.WorldRenderer;
import net.minecraft.client.texture.Sprite;
import net.minecraft.client.texture.SpriteAtlasTexture;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;

/** One shared mesh of 20 overlapping emissions, each with 120 dust and smoke quads.
 * The shader advances the individual motes. Only the birth time, angle and radius vary per cast. */
public final class ExplosionWarningRing {
    private static final int POINTS = 120;
    private static final int LIFETIME = 40;
    private static final int WAVES = LIFETIME / 2;
    private static final double STEP = 2 * Math.PI / POINTS;
    private static final SpellMesh MESH = new SpellMesh(ExplosionWarningRing::build);
    private static final Identifier[] SPRITES = new Identifier[8];
    private static final float[] UV = new float[8 * 4];
    private static ShaderProgram program;

    private final long[] born = new long[WAVES];
    private final float[] waves = new float[WAVES * 3];
    private final float[] lights = new float[POINTS];
    private long nextLightUpdate;
    private int nextWave;
    private Box bounds;

    static void register() {
        for (int i = 0; i < SPRITES.length; i++) SPRITES[i] = new Identifier("minecraft", "generic_" + (7 - i));
        CoreShaderRegistrationCallback.EVENT.register(registry -> registry.register(
                new Identifier("ssc_addon", "explosion_warning"), VertexFormats.POSITION_COLOR, shader -> program = shader));
    }

    public void emit(long now, int ticksSinceWarning, double radius) {
        born[nextWave] = now;
        waves[nextWave * 3 + 1] = ticksSinceWarning * .02f;
        waves[nextWave * 3 + 2] = (float)radius;
        nextWave = (nextWave + 1) % WAVES;
    }

    private static void build(VertexConsumer vertices) {
        Random random = new Random(0x53534341L);
        for (int i = 0; i < WAVES * POINTS; i++) {
            // Position stores velocity in the local radial / vertical / tangential basis.
            int kind = i % 3;
            boolean smoke = kind == 1;
            double x = random.nextDouble() * .8 - .4;
            double y = random.nextDouble() * .8 - .4 + (smoke ? 0 : .04);
            double z = random.nextDouble() * .8 - .4 + (smoke ? 0 : .05);
            double speed = (1 + random.nextDouble() + random.nextDouble()) * .006;
            double factor = speed / Math.max(1e-8, Math.sqrt(x*x + y*y + z*z));
            float gray = random.nextFloat() * .3f;
            float shade = .6f + random.nextFloat() * .4f;
            float red = smoke ? gray : (kind == 0 ? 1 : .55f) * shade * (.8f + .2f * random.nextFloat());
            float green = smoke ? gray : .12f * shade * (.8f + .2f * random.nextFloat());
            float blue = smoke ? gray : (kind == 0 ? .08f : .85f) * shade * (.8f + .2f * random.nextFloat());
            float size = .5f + random.nextFloat() * .5f;
            for (int corner = 0; corner < 4; corner++) {
                vertices.vertex(x * factor, y * factor + (smoke ? .034 : .01), z * factor + (smoke ? .03 : 0))
                        .color(red, green, blue, size).next();
            }
        }
    }

    void render(WorldRenderContext context, Vec3d center, Matrix4f matrix) {
        long now = context.world().getTime();
        float radius = 0;
        for (int i = 0; i < WAVES; i++) {
            long ticks = now - born[i];
            int slot = i * 3;
            if (ticks >= LIFETIME || ticks < 0 || waves[slot+2] == 0) {
                waves[slot] = -1;
                continue;
            }
            waves[slot] = ticks + context.tickDelta();
            radius = Math.max(radius, waves[slot+2]);
        }
        if (radius == 0) return;
        // Include the full smoke rise, lateral drift and billboard corners, even while a cast is fading.
        double reach = radius + 1.5;
        if (bounds == null || bounds.maxX != center.x + reach) {
            bounds = new Box(center.x-reach, center.y-.6, center.z-reach,
                    center.x+reach, center.y+4, center.z+reach);
            nextLightUpdate = now;
        }
        if (context.frustum() != null && !bounds.contains(context.camera().getPos())
                && !context.frustum().isVisible(bounds)) return;
        if (now >= nextLightUpdate) {
            updateLight(context.world(), center, radius);
            nextLightUpdate = now + 2;
        }

        MinecraftClient client = MinecraftClient.getInstance();
        var atlas = (SpriteAtlasTexture)client.getTextureManager().getTexture(SpriteAtlasTexture.PARTICLE_ATLAS_TEXTURE);
        // Resolve the live atlas so F3+T and resource packs cannot leave stale UVs in the shared mesh.
        for (int i = 0; i < SPRITES.length; i++) {
            Sprite sprite = atlas.getSprite(SPRITES[i]);
            UV[i*4] = sprite.getMinU();
            UV[i*4+1] = sprite.getMinV();
            UV[i*4+2] = sprite.getMaxU();
            UV[i*4+3] = sprite.getMaxV();
        }
        program.getUniform("Wave").set(waves);
        program.getUniform("SectorLight").set(lights);
        program.getUniform("SpriteUV").set(UV);
        int texture = RenderSystem.getShaderTexture(0);
        int lightmap = RenderSystem.getShaderTexture(2);
        ShaderProgram previous = RenderSystem.getShader();
        try {
            client.gameRenderer.getLightmapTextureManager().enable();
            RenderSystem.setShaderTexture(0, SpriteAtlasTexture.PARTICLE_ATLAS_TEXTURE);
            RenderSystem.setShader(() -> program);
            MESH.draw(matrix);
        } finally {
            RenderSystem.setShaderTexture(0, texture);
            RenderSystem.setShaderTexture(2, lightmap);
            RenderSystem.setShader(() -> previous);
        }
    }

    private void updateLight(ClientWorld world, Vec3d center, float radius) {
        BlockPos.Mutable pos = new BlockPos.Mutable();
        for (int i = 0; i < POINTS; i++) {
            pos.set(center.x + Math.cos(STEP * i) * radius, center.y + .25, center.z + Math.sin(STEP * i) * radius);
            lights[i] = world.isChunkLoaded(pos) ? WorldRenderer.getLightmapCoordinates(world, pos) : 0;
        }
    }
}
