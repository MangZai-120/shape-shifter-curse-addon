package net.jackcooper.shapeShifterCurseAddon.client;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.jackcooper.shapeShifterCurseAddon.ability.bough.BoughTransformation;
import net.jackcooper.shapeShifterCurseAddon.entity.BrainFruitEntity;
import net.jackcooper.shapeShifterCurseAddon.entity.BrainFruitOccupant;
import net.jackcooper.shapeShifterCurseAddon.sound.RegAddonSounds;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.Perspective;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.particle.BlockStateParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvent;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.onixary.shapeShifterCurseFabric.client.ShapeShifterCurseFabricClient;
import net.onixary.shapeShifterCurseFabric.data.StaticParams;
import net.onixary.shapeShifterCurseFabric.screen_effect.TransformOverlay;

public final class BoughTransformView {
    private static Perspective previous;
    private static BoughTransformView local;
    private final long started;
    private float dragAge = -1;
    final float yaw;
    private int arrival = -1;
    private boolean born;

    BoughTransformView(PlayerEntity player) {
        started = player.getWorld().getTime();
        yaw = player.bodyYaw;
    }

    static void register() {
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> {
            release(client);
            ShapeShifterCurseFabricClient.clientTransformState.values().removeIf(stage ->
                    BoughTransformation.matches(stage.TransformFromForm, stage.TransformToForm));
        });
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (local == null) return;
            if (client.player == null || client.getCameraEntity() != client.player
                    || BoughAnimation.transformation(client.player) != local || !client.player.isAlive()) {
                release(client);
            } else {
                client.options.setPerspective(Perspective.THIRD_PERSON_BACK);
            }
        });
    }

    private static void release(MinecraftClient client) {
        if (local == null) return;
        local = null;
        client.options.setPerspective(previous);
        previous = null;
        var stage = client.player == null ? null : ShapeShifterCurseFabricClient.getClientTransformState(client.player.getUuid());
        if (stage == null || !stage.IsTransforming || BoughTransformation.matches(stage.TransformFromForm, stage.TransformToForm))
            TransformOverlay.INSTANCE.init();
    }

    void tick(PlayerEntity player, boolean bough) {
        if (bough && arrival < 0) arrival = player.age;
        if (player.getVehicle() instanceof BrainFruitEntity) born = true;
        MinecraftClient client = MinecraftClient.getInstance();
        if (player == client.player && client.getCameraEntity() == player && local != this) {
            if (local == null) previous = client.options.getPerspective();
            local = this;
        }
        if (arrival >= 0) return;
        // A stalled client can lose player ticks. Ease back onto the synchronized world clock
        // before SSC switches the model, without skipping the yank on a time correction.
        float before = dragAge;
        float target = player.getWorld().getTime() - started;
        dragAge += 1 + MathHelper.clamp((target - (dragAge + 1)) * .1f, -.25f, .25f);
        if (client.player == null || player.isInvisibleTo(client.player)
                || client.player.squaredDistanceTo(player) > 32 * 32) return;
        ClientWorld world = (ClientWorld)player.getWorld();
        if (crossed(before, 2) || crossed(before, 33)) BoughRootParticles.emerge(world, player);
        playVines(world, player, before);
        if (dragAge >= 125 && dragAge < 137 || dragAge >= 281 && dragAge < 290) {
            var ground = world.getBlockState(player.getSteppingPos());
            if (ground.isAir()) return;
            var debris = new BlockStateParticleEffect(ParticleTypes.BLOCK, ground);
            for (int i = 0; i < 4; i++) {
                double dx = world.random.nextDouble() - .5, dz = world.random.nextDouble() - .5;
                world.addParticle(debris, player.getX() + dx, player.getY() + .06, player.getZ() + dz,
                        dx * .18, .09 + world.random.nextDouble() * .12, dz * .18);
            }
        }
    }

    // Offsets follow the animated body even when the player's hitbox stays upright.
    private record Cue(int tick, SoundEvent sound, float right, float height, float forward, float volume) {}
    private static final Cue[] VINES = {
            new Cue(2, RegAddonSounds.VINE_COIL, .32f, .15f, 0, .87f),
            new Cue(26, RegAddonSounds.VINE_TIGHTEN, -.32f, .21f, 0, .84f),
            new Cue(50, RegAddonSounds.VINE_BIND, 0, .9f, 0, .86f),
            new Cue(86, RegAddonSounds.VINE_FALL, 0, .12f, 1.08f, .9f),
            new Cue(100, RegAddonSounds.VINE_WRISTS, -.22f, .21f, 1.32f, .76f),
            new Cue(120, RegAddonSounds.VINE_DRAG, 0, .16f, .69f, .89f),
            new Cue(154, RegAddonSounds.VINE_STRAIN, .22f, .38f, .24f, .82f),
            new Cue(192, RegAddonSounds.VINE_SINK, 0, .09f, 0, .84f),
            new Cue(230, RegAddonSounds.VINE_TAUT, -.17f, .55f, 0, .86f),
            // The impact lands 340 ms after the first scrape, at the final downward pull.
            new Cue(278, RegAddonSounds.VINE_YANK, 0, .08f, 0, 1)
    };
    private int nextCue;

    private void playVines(ClientWorld world, PlayerEntity player, float before) {
        while (nextCue < VINES.length && dragAge >= VINES[nextCue].tick) {
            Cue cue = VINES[nextCue++];
            if (cue.tick <= before) continue;
            float angle = yaw * MathHelper.RADIANS_PER_DEGREE;
            float sin = MathHelper.sin(angle), cos = MathHelper.cos(angle);
            world.playSound(player.getX() - cue.right * cos - cue.forward * sin, player.getY() + cue.height,
                    player.getZ() - cue.right * sin + cue.forward * cos, cue.sound, SoundCategory.PLAYERS,
                    cue.volume, 1f, false);
        }
    }

    private boolean crossed(float before, int tick) { return before < tick && dragAge >= tick; }
    int arrivalAge(PlayerEntity player) { return arrival < 0 || born ? -1 : player.age - arrival; }
    boolean dragging() { return arrival < 0; }
    float elapsed(float delta) { return dragAge + delta; }
    public static boolean watching() { return local != null; }

    public record Shot(Vec3d center, float yaw, float pitch, float distance) {}

    public static float ease(float value, float from, float to) {
        float t = MathHelper.clamp((value - from) / (to - from), 0f, 1f);
        return t*t*(3 - 2*t);
    }

    public static Shot camera(PlayerEntity player, float delta) {
        float age = local.elapsed(delta);
        float yaw = local.yaw;
        Vec3d pos = player.getLerpedPos(delta);
        Shot shot;
        float black;
        if (local.dragging()) {
            // Track the fall across the ground, then close in as the roots pull the body upright.
            float fall = ease(age, 82, 105), pull = ease(age, 113, 142), sink = ease(age, 155, 279);
            float forward = .92f * (fall - pull);
            float height = .94f - .61f * fall + .31f * pull - .24f * sink;
            var center = pos.add(Vec3d.fromPolar(0, yaw).multiply(forward)).add(0, height, 0);
            shot = new Shot(center, yaw + 207 + 33 * fall - 37 * pull - 18 * sink,
                    11 + 24 * fall - 17 * pull - 7 * sink, 3.04f - .5f * fall - .42f * sink);
            black = ease(age, BoughTransformation.DRAG_TICKS - 13, BoughTransformation.DRAG_TICKS - 4);
        } else {
            float elapsed = player.age - local.arrival + delta;
            float ticks = local.born ? Math.max(0, elapsed - BrainFruitOccupant.SPROUT) : elapsed;
            float growth = 1;
            if (player.getVehicle() instanceof BrainFruitEntity fruit) {
                pos = fruit.getLerpedPos(delta);
                if (fruit.occupant().birthing()) ticks = fruit.occupantAge(delta);
                if (fruit.sprouting()) growth = ease(fruit.sproutAge(delta), 0, BrainFruitOccupant.SPROUT);
            } else if (local.born) pos = pos.add(0, -.6, 0);
            float open = ease(ticks, 0, 60), stand = ease(ticks, 54, StaticParams.TRANSFORM_FX_DURATION_OUT);
            float spread = ease(ticks, 6, 37);
            shot = new Shot(pos.add(0, .38 + .88 * growth - .62 * open + .74 * stand, 0),
                    yaw + 144 + 30 * open + 17 * stand, 16 + 17 * open - 21 * stand,
                    2.90f + 1.07f * growth + 2.08f * spread - 2.52f * stand);
            // The closed bud grows before the passenger clock advances.
            black = 1 - ease(elapsed, 0, 7);
        }
        // SSC draws this layer after the HUD. Override its 60-tick fade only for the transforming player.
        TransformOverlay.INSTANCE.setNauesaStrength(0);
        TransformOverlay.INSTANCE.setBlackStrength(black);
        return shot;
    }
}
