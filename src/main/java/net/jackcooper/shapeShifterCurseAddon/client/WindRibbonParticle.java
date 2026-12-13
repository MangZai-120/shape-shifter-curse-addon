package net.jackcooper.shapeShifterCurseAddon.client;

import net.minecraft.client.particle.ParticleTextureSheet;
import net.minecraft.client.particle.SpriteBillboardParticle;
import net.minecraft.client.particle.SpriteProvider;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.LightmapTextureManager;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

/** 风带以独立半透明粒子沿圆周升起。窄边标出判定面，旋风则上宽下窄。 */
final class WindRibbonParticle extends SpriteBillboardParticle {
    private WindFieldClient field;
    private float arc, phase, lift, thickness, angularSpeed, base;
    private boolean rim;

    WindRibbonParticle(ClientWorld world, double x, double y, double z, SpriteProvider sprites) {
        super(world, x, y, z);
        setSprite(sprites);
        maxAge = 1;
        collidesWithWorld = false;
    }

    void attach(WindFieldClient f, int layer, float angle) {
        field = f;
        maxAge = f.wall ? 17 : 14;
        phase = angle;
        rim = f.wall && layer < 2;
        base = rim ? (layer == 0 ? .04f : .965f) : f.wall ? (layer-2) * .155f + random.nextFloat()*.12f
                : random.nextFloat()*.42f;
        lift = rim ? .012f : f.wall ? .18f : .64f;
        angularSpeed = (f.wall ? .067f : .22f) * (.8f + random.nextFloat()*.4f);
        thickness = rim ? .14f : (f.wall ? .32f : .42f) * (.42f + random.nextFloat());
        arc = (rim ? 1.2f : f.wall ? .72f : 1.84f) * (.7f + random.nextFloat()*.66f);
        boolean white = random.nextInt(4)==0;
        setColor(white ? .96f : f.boosted ? .48f : .31f, white ? 1f : .96f, white ? 1f : f.boosted ? .61f : .91f);
        setBoundingBoxSpacing(f.radius*2, f.height);
        setPos(f.pos.x, f.pos.y, f.pos.z);
    }

    @Override public void tick() {
        if (field == null || ++age >= maxAge || field.left < -2) { markDead(); return; }
        phase += angularSpeed * (field.boosted ? 1.5f : 1);
        setPos(field.pos.x, field.pos.y, field.pos.z);
    }

    @Override public void buildGeometry(VertexConsumer vertices, Camera camera, float delta) {
        if (field == null || field.left < -2) return;
        float t = (age + delta) / maxAge;
        float fade = MathHelper.clamp(Math.min(t * 5, (1-t) * 3), 0, 1)
                * MathHelper.clamp((field.left + 1 - delta) / 5, 0, 1);
        if (fade <= 0) return;
        Vec3d eye = camera.getPos();
        double cx = MathHelper.lerp(delta, field.previous.x, field.pos.x) - eye.x;
        double cy = MathHelper.lerp(delta, field.previous.y, field.pos.y) - eye.y;
        double cz = MathHelper.lerp(delta, field.previous.z, field.pos.z) - eye.z;
        float a = phase + angularSpeed * delta * (field.boosted ? 1.5f : 1);
        int slices = field.wall ? 4 : 7;
        float opacity = fade * (rim ? .95f : field.wall ? .75f : .88f);
        double px = 0, py = 0, pz = 0;
        float pu = getMinU();
        for (int i=0; i<=slices; i++) {
            float q = i / (float)slices;
            float angle = a + arc*q;
            float h = base + lift*t + (q-.5f) * (rim ? .018f : field.wall ? .10f : .17f);
            float r = field.wall ? field.radius : field.radius * (.13f + .75f*h*h + .05f*MathHelper.sin(3*angle));
            double nx = cx + r*MathHelper.cos(angle), nz = cz + r*MathHelper.sin(angle);
            double ny = cy + MathHelper.clamp(h, .025f, .99f)*field.height;
            float u = MathHelper.lerp(q, getMinU(), getMaxU());
            if (i > 0) {
                // 粒子层会剔除背面。逐段朝向观察者，仅提交一面，避免内外两面重复混色。
                boolean outside = (nz-pz)*px < (nx-px)*pz;
                float w = outside ? -thickness : thickness;
                float strength = outside && field.wall && !rim ? opacity * .53f : opacity;
                vertex(vertices, px, py-w, pz, pu, getMaxV(), strength);
                vertex(vertices, nx, ny-w, nz, u, getMaxV(), strength);
                vertex(vertices, nx, ny+w, nz, u, getMinV(), strength);
                vertex(vertices, px, py+w, pz, pu, getMinV(), strength);
            }
            px = nx; py = ny; pz = nz; pu = u;
        }
    }

    private void vertex(VertexConsumer buffer, double x, double y, double z, float u, float v, float opacity) {
        buffer.vertex(x, y, z).texture(u, v).color(red, green, blue, opacity)
                .light(LightmapTextureManager.MAX_LIGHT_COORDINATE).next();
    }

    @Override public ParticleTextureSheet getType() { return ParticleTextureSheet.PARTICLE_SHEET_TRANSLUCENT; }
}
