package net.jackcooper.shapeShifterCurseAddon.client;

import net.minecraft.client.particle.ParticleTextureSheet;
import net.minecraft.client.particle.SpriteBillboardParticle;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.LightmapTextureManager;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.texture.Sprite;
import net.minecraft.client.world.ClientWorld;

/** 蜜露和踏跃共用水平粒子面。用最大范围裁剪，从上方或下方都能看见。 */
abstract class GroundPulseParticle extends SpriteBillboardParticle {
    GroundPulseParticle(ClientWorld world, double x, double y, double z, Sprite sprite, float radius, int lifetime) {
        super(world, x, y, z);
        setSprite(sprite);
        maxAge = lifetime;
        collidesWithWorld = false;
        setBoundingBoxSpacing(radius * 2, .6f);
        setPos(x, y, z);
    }

    @Override public void tick() {
        if (++age >= maxAge) markDead();
    }

    final void drawPulse(VertexConsumer v, Camera camera, float radius, float opacity) {
        var eye = camera.getPos();
        float cx = (float) (x - eye.x), h = (float) (y - eye.y), cz = (float) (z - eye.z);
        float dz = h > 0 ? -radius : radius;
        corner(v, cx - radius, h, cz - dz, getMinU(), getMinV(), opacity);
        corner(v, cx - radius, h, cz + dz, getMinU(), getMaxV(), opacity);
        corner(v, cx + radius, h, cz + dz, getMaxU(), getMaxV(), opacity);
        corner(v, cx + radius, h, cz - dz, getMaxU(), getMinV(), opacity);
    }

    private void corner(VertexConsumer v, float x, float y, float z, float u, float w, float opacity) {
        v.vertex(x, y, z).texture(u, w).color(red, green, blue, opacity)
                .light(LightmapTextureManager.MAX_LIGHT_COORDINATE).next();
    }

    @Override public ParticleTextureSheet getType() { return ParticleTextureSheet.PARTICLE_SHEET_TRANSLUCENT; }
}
