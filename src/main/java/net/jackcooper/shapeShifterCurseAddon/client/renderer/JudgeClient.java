package net.jackcooper.shapeShifterCurseAddon.client.renderer;

import net.minecraft.entity.player.PlayerEntity;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.particle.v1.ParticleFactoryRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.jackcooper.shapeShifterCurseAddon.SscAddon;
import net.jackcooper.shapeShifterCurseAddon.ability.NetherSever;
import net.jackcooper.shapeShifterCurseAddon.ability.SoulFall;
import net.jackcooper.shapeShifterCurseAddon.client.AbilityVisualLifecycle;
import net.jackcooper.shapeShifterCurseAddon.client.SkillCooldownClient;
import net.jackcooper.shapeShifterCurseAddon.client.SscAddonKeybindings;
import net.jackcooper.shapeShifterCurseAddon.resource.BarKeys;
import net.jackcooper.shapeShifterCurseAddon.resource.ResourceBars;
import net.jackcooper.shapeShifterCurseAddon.skill.FormSkillLoadout;
import net.jackcooper.shapeShifterCurseAddon.util.AbilityUseGuard;
import net.jackcooper.shapeShifterCurseAddon.util.FormIdentifiers;
import net.jackcooper.shapeShifterCurseAddon.util.FormUtils;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.particle.ParticleTextureSheet;
import net.minecraft.client.particle.SpriteBillboardParticle;
import net.minecraft.client.particle.SpriteProvider;
import net.minecraft.client.render.LightmapTextureManager;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RotationAxis;
import net.minecraft.util.math.Vec3d;

public final class JudgeClient {
    private static final RenderLayer LIGHT = RenderLayer.getEntityTranslucentEmissive(
            new Identifier("minecraft", "textures/misc/white.png"));
    private static final float[] GOLD = {1, .69f, .15f, .98f};
    private static final float[] SOUL = {.16f, 1, .94f, .92f};
    private static final float[] AURA = {.08f, .76f, 1, .2f};
    private record Effect(int kind, int owner, Vec3d at, int target, boolean full, long tick) {}
    private static final List<Effect> EFFECTS = new ArrayList<>();
    private static ClientWorld world;
    private static Vec3d preview;
    private static int slot = -1;
    private static boolean fallDown, severDown, full;

    private static int litPlayer = -1;

    public static boolean hasSeverTarget(PlayerEntity player) {
        return player != null && player.getWorld() == world && player.getId() == litPlayer;
    }

    private JudgeClient() {}

    public static void register() {
        ParticleFactoryRegistry.getInstance().register(SscAddon.JUDGE_WOLF, sprites ->
                (type, level, x, y, z, vx, vy, vz) -> new WolfSeal(level, x, y, z, sprites));
        ClientPlayNetworking.registerGlobalReceiver(NetherSever.TARGET_HINT, (mc, handler, buf, response) -> {
            var dim = buf.readIdentifier();
            int id = buf.readVarInt();
            if (buf.readableBytes() != 1) return;
            boolean lit = buf.readBoolean();
            AbilityVisualLifecycle.receiveOwner(mc, handler, dim, id, () -> {
                useWorld(mc.world);
                litPlayer = lit ? id : -1;
            });
        });
        ClientPlayNetworking.registerGlobalReceiver(SoulFall.VISUAL, (mc, handler, buf, response) -> {
            var dim = buf.readIdentifier();
            int kind = buf.readUnsignedByte(), owner = buf.readInt();
            var at = new Vec3d(buf.readDouble(), buf.readDouble(), buf.readDouble());
            int target = buf.readInt();
            boolean enhanced = buf.readBoolean();
            if (kind > SoulFall.UNLOCK || buf.isReadable()) return;
            AbilityVisualLifecycle.receive(mc, handler, dim, () -> {
                useWorld(mc.world);
                if (kind != SoulFall.FALL) EFFECTS.removeIf(e -> e.owner == owner && e.kind == SoulFall.LOCK);
                if (kind == SoulFall.UNLOCK) return;
                var effect = new Effect(kind, owner, at, target, enhanced, world.getTime());
                if (kind == SoulFall.FLASH) {
                    var hit = world.getEntityById(target);
                    var end = hit == null ? at : hit.getPos();
                    for (int i = 0; i < 4; i++) spawn(mc, effect, at.lerp(end, i / 4d).add(0, .8, 0), .32f + i * .08f);
                } else {
                    EFFECTS.add(effect);
                    var victim = world.getEntityById(target);
                    Vec3d start = kind == SoulFall.FALL ? at.add(0, 3.2, 0)
                            : at.add(0, (victim == null ? 1.8 : victim.getHeight()) + .85, 0);
                    spawn(mc, effect, start, kind == SoulFall.FALL ? (enhanced ? 1.24f : 1f) : .72f);
                }
            });
        });
        ClientPlayConnectionEvents.DISCONNECT.register((handler, mc) -> useWorld(null));
        ClientTickEvents.END_CLIENT_TICK.register(JudgeClient::tick);
        WorldRenderEvents.AFTER_ENTITIES.register(JudgeClient::render);
    }

    private static void useWorld(ClientWorld next) {
        if (world == next) return;
        world = next;
        litPlayer = -1;
        EFFECTS.clear();
        slot = -1;
        fallDown = severDown = false;
        preview = null;
    }

    private static void send(int action) {
        if (!ClientPlayNetworking.canSend(SoulFall.INPUT)) return;
        var buf = PacketByteBufs.create();
        buf.writeByte(action);
        ClientPlayNetworking.send(SoulFall.INPUT, buf);
    }

    private static void tick(MinecraftClient mc) {
        useWorld(mc.world);
        if (world == null) return;
        long now = world.getTime();
        if (!EFFECTS.isEmpty()) EFFECTS.removeIf(e -> {
            long age = now - e.tick;
            if (e.kind == SoulFall.FALL && age < 10) {
                for (int i = 0; i < 12; i++) {
                    double a = i * Math.PI / 6 + age * .19;
                    double r = SoulFall.radius(e.full);
                    world.addParticle(ParticleTypes.SOUL_FIRE_FLAME, e.at.x + Math.cos(a)*r, e.at.y,
                            e.at.z + Math.sin(a)*r, 0, .045, 0);
                }
            }
            return age >= NetherSever.CHARGE;
        });
        preview = null;
        var player = mc.player;
        if (player == null || !player.isAlive() || player.isSpectator() || mc.currentScreen != null
                || !mc.isWindowFocused() || AbilityUseGuard.blocked(player) || player.hasStatusEffect(SscAddon.PURIFIED)
                || !FormUtils.isAnubisWolfSP(player)) {
            if (slot >= 0) send(SoulFall.CANCEL);
            slot = -1;
            return;
        }
        var form = FormIdentifiers.ANUBIS_WOLF_SP;
        int fall = FormSkillLoadout.slotOf(player, form, 2);
        int sever = FormSkillLoadout.slotOf(player, form, 3);
        boolean hold = fall >= 0 && SscAddonKeybindings.slotPressed(form.getPath(), fall == 0);
        boolean click = sever >= 0 && SscAddonKeybindings.slotPressed(form.getPath(), sever == 0);
        if (slot >= 0 && slot != fall) {
            send(SoulFall.CANCEL);
            slot = -1;
        }
        if (hold && !fallDown) {
            var cd = SkillCooldownClient.get(SoulFall.SKILL);
            if (cd == null || cd.remainingNow(now) == 0) {
                send(SoulFall.AIM);
                slot = fall;
            }
        }
        if (slot >= 0) {
            if (hold) {
                preview = SoulFall.ground(player);
                int max = ResourceBars.maxOf(player, BarKeys.ANUBIS_SOUL);
                full = max > 0 && ResourceBars.get(player, BarKeys.ANUBIS_SOUL) >= max;
            } else {
                send(SoulFall.RELEASE);
                slot = -1;
            }
        }
        if (click && !severDown) send(SoulFall.SEVER);
        fallDown = hold;
        severDown = click;
    }

    private static void render(WorldRenderContext ctx) {
        if (world != ctx.world() || ctx.consumers() == null || ctx.matrixStack() == null
                || EFFECTS.isEmpty() && preview == null) return;
        var buf = ctx.consumers().getBuffer(LIGHT);
        var ms = ctx.matrixStack();
        Vec3d camera = ctx.camera().getPos();
        float delta = ctx.tickDelta();
        if (preview != null && !MinecraftClient.getInstance().options.hudHidden)
            seal(ms, buf, preview.subtract(camera), full, (world.getTime() % 1200 + delta) * .022f);
        for (var effect : EFFECTS) {
            if (effect.kind == SoulFall.FALL) {
                float age = world.getTime() - effect.tick + delta;
                seal(ms, buf, effect.at.subtract(camera), effect.full, age * .045f);
            }
        }
    }

    private static void seal(MatrixStack ms, VertexConsumer buf, Vec3d relative, boolean full, float angle) {
        ms.push();
        ms.translate(relative.x, relative.y, relative.z);
        ms.multiply(RotationAxis.POSITIVE_X.rotationDegrees(90));
        ms.multiply(RotationAxis.POSITIVE_Z.rotation(angle));
        int radius = SoulFall.radius(full);
        var m = ms.peek().getPositionMatrix();
        var n = ms.peek().getNormalMatrix();
        SpellArrayMesh.ring(buf,m,n,radius-.16f,.16f,96,0,AURA);
        SpellArrayMesh.ring(buf,m,n,radius,.033f,96,0,GOLD);
        SpellArrayMesh.ring(buf,m,n,radius-.31f,.023f,96,0,SOUL);
        for (int i=0;i<24;i++) {
            float a = i * MathHelper.PI/12, x = MathHelper.cos(a), y = MathHelper.sin(a);
            float r = radius - (i%3==0 ? .68f : .22f);
            SpellArrayMesh.line(buf,m,n,r*x,r*y,radius*x,radius*y,.039f,i%3==0?GOLD:SOUL);
            if (full && i%2==0) {
                float bx = x*(r-.76f)-.35f*y, by = y*(r-.76f)+.35f*x;
                SpellArrayMesh.line(buf,m,n,r*x,r*y,bx,by,.04f,GOLD);
                SpellArrayMesh.line(buf,m,n,bx,by,(r-1.6f)*x,(r-1.6f)*y,.024f,GOLD);
            }
        }
        SpellArrayMesh.ring(buf,m,n,.34f,.035f,4,0,GOLD);
        ms.pop();
    }

    private static void spawn(MinecraftClient mc, Effect effect, Vec3d at, float size) {
        if (mc.particleManager.addParticle(SscAddon.JUDGE_WOLF, at.x, at.y, at.z, 0, 0, 0)
                instanceof WolfSeal seal) {
            seal.effect = effect;
            seal.scaleTo(size);
        }
    }

    // 狼首始终使用同一张 32×32 透明精灵，位置与缩放跟随裁决阶段。
    private static final class WolfSeal extends SpriteBillboardParticle {
        private Effect effect;
        private float size;

        WolfSeal(ClientWorld level, double x, double y, double z, SpriteProvider sprites) {
            super(level, x, y, z);
            setSprite(sprites);
            collidesWithWorld = false;
        }

        void scaleTo(float initial) {
            size = scale = initial;
            maxAge = effect.kind == SoulFall.FLASH ? 9 : NetherSever.CHARGE;
        }

        @Override public void tick() {
            if (effect == null || ++age >= maxAge) {
                markDead();
                return;
            }
            prevPosX = x;
            prevPosY = y;
            prevPosZ = z;
            float t = (float) age / maxAge;
            if (effect.kind == SoulFall.LOCK) {
                var entity = world.getEntityById(effect.target);
                if (entity == null || !entity.isAlive() || !EFFECTS.contains(effect)) {
                    markDead();
                    return;
                }
                setPos(entity.getX(), entity.getY() + entity.getHeight() + .85 - t * .36, entity.getZ());
                scale = size * (1 - .48f * t);
            } else if (effect.kind == SoulFall.FALL) {
                double height = 3.2 - 2.6 * Math.min(1, age * age / 100d);
                setPos(x, effect.at.y + height, z);
                alpha = Math.min(1, (maxAge - age) / 5f);
            } else {
                alpha = .72f * (1 - t);
                scale = size * (1 - .5f * t);
            }
        }

        @Override public ParticleTextureSheet getType() { return ParticleTextureSheet.PARTICLE_SHEET_TRANSLUCENT; }
        @Override protected int getBrightness(float delta) { return LightmapTextureManager.MAX_LIGHT_COORDINATE; }
    }
}
