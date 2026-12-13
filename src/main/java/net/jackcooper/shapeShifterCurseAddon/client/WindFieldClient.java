package net.jackcooper.shapeShifterCurseAddon.client;

import java.util.HashMap;
import java.util.Map;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.particle.v1.ParticleFactoryRegistry;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.jackcooper.shapeShifterCurseAddon.SscAddon;
import net.jackcooper.shapeShifterCurseAddon.ability.WindFields;
import net.jackcooper.shapeShifterCurseAddon.skill.FormSkillLoadout;
import net.jackcooper.shapeShifterCurseAddon.sound.RegAddonSounds;
import net.jackcooper.shapeShifterCurseAddon.util.FormIdentifiers;
import net.jackcooper.shapeShifterCurseAddon.util.FormUtils;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.sound.MovingSoundInstance;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvent;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.random.Random;

final class WindFieldClient {
    private static final Map<Long, WindFieldClient> FIELDS = new HashMap<>();
    private static final boolean[] DOWN = new boolean[2];
    private final ClientWorld world;
    final boolean wall;
    final float radius, height;
    private final Vec3d step;
    private final WindLoop sound;
    boolean boosted;
    Vec3d pos, previous;
    int left, age;
    private float turn;

    private WindFieldClient(ClientWorld world, boolean wall, Vec3d pos, Vec3d step, float radius, float height) {
        this.world = world;
        this.wall = wall;
        this.radius = radius;
        this.height = height;
        this.step = step;
        this.pos = previous = pos;
        sound = new WindLoop(this);
    }

    static void register() {
        ParticleFactoryRegistry.getInstance().register(SscAddon.WIND_RIBBON, sprites ->
                (type, world, x, y, z, vx, vy, vz) -> new WindRibbonParticle(world, x, y, z, sprites));
        ClientPlayNetworking.registerGlobalReceiver(WindFields.VISUAL, (mc, handler, buf, reply) -> {
            var dim = buf.readIdentifier();
            long cast = buf.readLong();
            boolean wall = buf.readBoolean(), boosted = buf.readBoolean();
            int left = buf.readVarInt();
            Vec3d pos = new Vec3d(buf.readDouble(), buf.readDouble(), buf.readDouble());
            Vec3d step = new Vec3d(buf.readFloat(), 0, buf.readFloat());
            float radius = buf.readFloat(), height = buf.readFloat();
            AbilityVisualLifecycle.receive(mc, handler, dim, () -> {
                WindFieldClient field = FIELDS.get(cast);
                if (left == 0) {
                    if (field != null) field.end(mc, true);
                    FIELDS.remove(cast);
                    return;
                }
                if (field == null) {
                    field = new WindFieldClient(mc.world, wall, pos, step, radius, height);
                    FIELDS.put(cast, field);
                    field.left = left;
                    field.play(RegAddonSounds.WIND_RISE, .64f, wall ? .92f : 1.18f);
                    mc.getSoundManager().play(field.sound);
                }
                if (boosted && !field.boosted) field.play(RegAddonSounds.WIND_RISE, .48f, 1.4f);
                field.boosted = boosted;
                field.left = left;
                field.pos = pos;
            });
        });
        ClientPlayNetworking.registerGlobalReceiver(WindFields.REBOUND, (mc, handler, buf, reply) -> {
            var dim = buf.readIdentifier();
            Vec3d hit = new Vec3d(buf.readDouble(), buf.readDouble(), buf.readDouble());
            Vec3d dir = new Vec3d(buf.readFloat(), buf.readFloat(), buf.readFloat()).normalize();
            AbilityVisualLifecycle.receive(mc, handler, dim, () -> {
                var w = mc.world;
                w.playSound(hit.x, hit.y, hit.z, RegAddonSounds.WIND_REBOUND, SoundCategory.PLAYERS, .68f,
                        .95f + .15f * w.random.nextFloat(), false);
                w.addParticle(ParticleTypes.SWEEP_ATTACK, hit.x, hit.y, hit.z, .5, 0, 0);
                for (int i = 0; i < 14; i++) {
                    Vec3d v = dir.multiply(.09 + w.random.nextDouble() * .31).addRandom(w.random, .32f);
                    w.addParticle(ParticleTypes.ELECTRIC_SPARK, hit.x, hit.y, hit.z, v.x, v.y, v.z);
                }
            });
        });
        ClientTickEvents.END_CLIENT_TICK.register(WindFieldClient::input);
        ClientTickEvents.END_WORLD_TICK.register(world -> {
            if (FIELDS.isEmpty()) return;
            MinecraftClient mc = MinecraftClient.getInstance();
            FIELDS.values().removeIf(f -> {
                if (f.world != world || f.left < -2) {
                    f.end(mc, f.world == world);
                    return true;
                }
                f.tick(mc);
                return false;
            });
        });
        ClientPlayConnectionEvents.DISCONNECT.register((handler, mc) -> {
            DOWN[0] = DOWN[1] = false;
            FIELDS.values().forEach(f -> f.end(mc, false));
            FIELDS.clear();
        });
    }

    private static void input(MinecraftClient mc) {
        var id = FormIdentifiers.OCELOT_SP;
        if (mc.player == null || !id.equals(FormUtils.getCurrentFormId(mc.player))) {
            DOWN[0] = DOWN[1] = false;
            return;
        }
        for (int i = 0; i < 2; i++) {
            int slot = FormSkillLoadout.slotOf(mc.player, id, i + 2);
            boolean pressed = slot >= 0 && SscAddonKeybindings.slotPressed(id.getPath(), slot == 0);
            if (pressed && !DOWN[i] && ClientPlayNetworking.canSend(WindFields.INPUT)) {
                var buf = PacketByteBufs.create();
                buf.writeByte(i + 2);
                ClientPlayNetworking.send(WindFields.INPUT, buf);
            }
            DOWN[i] = pressed;
        }
    }

    private void play(SoundEvent event, float volume, float pitch) {
        world.playSound(pos.x, pos.y + 1, pos.z, event, SoundCategory.PLAYERS, volume, pitch, false);
    }

    private void end(MinecraftClient mc, boolean fade) {
        left = -10;
        mc.getSoundManager().stop(sound);
        if (fade) play(RegAddonSounds.WIND_FADE, .52f, wall ? .94f : 1.14f);
    }

    private void tick(MinecraftClient mc) {
        previous = pos;
        if (left-- <= 0) return;
        if (!wall) pos = pos.add(step);
        age++;
        turn += wall ? .095f : boosted ? .44f : .29f;
        double dist = mc.gameRenderer.getCamera().getPos().squaredDistanceTo(pos);
        if (dist > 48 * 48) return;
        int count = switch (mc.options.getParticles().getValue()) {
            case ALL -> wall ? 9 : 8;
            case DECREASED -> 5;
            case MINIMAL -> 2;
        };
        if (dist > 24 * 24) count = Math.max(1, count / 2);
        for (int i = 0; i < count; i++) {
            int layer = (i + age) % 7;
            double azimuth = turn + i * 2.39996 + age * 1.22;
            double x = pos.x + radius * Math.cos(azimuth), z = pos.z + radius * Math.sin(azimuth);
            if (mc.particleManager.addParticle(SscAddon.WIND_RIBBON, x, pos.y, z, 0, 0, 0)
                    instanceof WindRibbonParticle ribbon) ribbon.attach(this, layer, (float)azimuth);
        }
        if (count > 2 && (!wall || age % 3 == 0)) {
            double a = age * 2.4, x = Math.cos(a), z = Math.sin(a);
            world.addParticle(ParticleTypes.CLOUD, pos.x + radius*x, pos.y + .1, pos.z + radius*z,
                    -z*.12 - (wall ? 0 : x*.3), .04, x*.12 - (wall ? 0 : z*.3));
        }
    }

    private static final class WindLoop extends MovingSoundInstance {
        private final WindFieldClient field;
        WindLoop(WindFieldClient field) {
            super(RegAddonSounds.WIND_LOOP, SoundCategory.PLAYERS, Random.create());
            this.field = field;
            repeat = true;
            tick();
        }

        @Override public void tick() {
            if (field.left < -2) { setDone(); return; }
            x = field.pos.x;
            y = field.pos.y + 1.3;
            z = field.pos.z;
            volume = (field.wall ? .52f : .72f) * MathHelper.clamp(Math.min(field.age+1, field.left)/6f, .04f, 1f);
            pitch = (field.wall ? .84f : field.boosted ? 1.29f : 1.06f) + .028f * MathHelper.sin(field.age*.2f);
        }
    }
}
