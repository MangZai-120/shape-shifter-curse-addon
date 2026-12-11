package net.jackcooper.shapeShifterCurseAddon.client;

import net.jackcooper.shapeShifterCurseAddon.entity.BrainFruitEntity;
import net.jackcooper.shapeShifterCurseAddon.entity.BrainFruitOccupant;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.Perspective;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.render.Camera;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

public final class BrainFruitView {
    private static BrainFruitEntity fruit;
    private static float yaw, pitch;
    private static float playerYaw, playerPitch, bodyYaw, headYaw;
    private static Vec3d lastPosition, exitStart;
    private static float exitYaw, exitPitch, lastYaw, lastPitch;
    private static long lastSpectatorTick;
    private static ClientWorld settlingWorld;
    private static long settlingTick;

    private BrainFruitView() {}

    private static BrainFruitEntity subject(MinecraftClient client) {
        var player = client.player;
        if (player == null || !player.isAlive() || BrainFruitCamera.controlling()) return null;
        if (player.getVehicle() instanceof BrainFruitEntity ridden
                && (ridden.occupant().locked() || ridden.occupant() == BrainFruitOccupant.RESTING)) return ridden;
        if (player.isSpectator() && client.getCameraEntity() instanceof BrainFruitEntity watched
                && watched.regrowing() && player.getUuid().equals(watched.owner())) return watched;
        // Game mode, camera and passenger updates arrive in separate packets when regrowth ends.
        if (fruit != null && fruit.getWorld() == client.world && fruit.isAlive()
                && client.world.getTime() - lastSpectatorTick <= 5 && (fruit.regrowing() || fruit.occupant().birthing())) return fruit;
        return null;
    }

    public static boolean watching() {
        return subject(MinecraftClient.getInstance()) != null;
    }

    public static boolean update(MinecraftClient client, Camera camera) {
        BrainFruitEntity next = subject(client);
        if (next != fruit) {
            settlingWorld = null;
            if (fruit != null && next == null) {
                client.options.setPerspective(Perspective.FIRST_PERSON);
                if (fruit.getWorld() == client.world && client.player != null && client.player.isAlive() && lastPosition != null
                        && lastPosition.squaredDistanceTo(client.player.getEyePos()) < 36) {
                    settlingWorld = client.world;
                    settlingTick = client.world.getTime();
                }
            }
            fruit = next;
            lastSpectatorTick = -100;
            exitStart = null;
            if (next != null) {
                lastPosition = null;
                yaw = camera.getYaw();
                pitch = camera.getPitch();
                ClientPlayerEntity player = client.player;
                playerYaw = player.getYaw();
                playerPitch = player.getPitch();
                bodyYaw = player.bodyYaw;
                headYaw = player.headYaw;
            }
        }
        if (fruit == null) return false;
        if (client.player.isSpectator() && client.getCameraEntity() == fruit && fruit.regrowing())
            lastSpectatorTick = client.world.getTime();
        client.options.setPerspective(fruit.occupant().birthing() ? Perspective.FIRST_PERSON : Perspective.THIRD_PERSON_BACK);
        holdBody(client);
        return true;
    }

    public static void holdBody(MinecraftClient client) {
        if (fruit == null || subject(client) != fruit) return;
        ClientPlayerEntity player = client.player;
        player.setYaw(playerYaw);
        player.setPitch(playerPitch);
        player.prevYaw = playerYaw;
        player.prevPitch = playerPitch;
        player.prevBodyYaw = player.bodyYaw = bodyYaw;
        player.prevHeadYaw = player.headYaw = headYaw;
    }

    public static void clear(MinecraftClient client) {
        if (fruit != null) client.options.setPerspective(Perspective.FIRST_PERSON);
        fruit = null;
        settlingWorld = null;
        lastPosition = null;
        exitStart = null;
    }

    public static boolean look(double dx, double dy) {
        if (fruit == null || !watching()) return false;
        if (!fruit.occupant().birthing()) {
            yaw += (float)(dx * .15);
            pitch = MathHelper.clamp(pitch + (float)(dy * .15), -89.9f, 89.9f);
        }
        return true;
    }

    public static float orbitYaw() { return yaw; }
    public static float orbitPitch() { return pitch; }
    public static Vec3d center(float delta) { return fruit.getLerpedPos(delta).add(0, 1.12, 0); }

    public static float exitProgress(float delta) {
        if (!fruit.occupant().birthing()) return 0;
        if (exitStart == null) {
            exitStart = lastPosition;
            exitYaw = yaw;
            exitPitch = pitch;
        }
        float t = MathHelper.clamp(fruit.occupantAge(delta) / BrainFruitOccupant.BIRTH, 0, 1);
        return t * t * (3 - 2 * t);
    }

    public static Vec3d position(Vec3d orbit, Vec3d eye, ClientPlayerEntity player, float delta, float progress) {
        if (fruit.occupant().birthing()) {
            if (exitStart == null) exitStart = orbit;
            // The dismount teleport can reach the client before the passenger update, especially in the scaled prone stance.
            float t = BrainFruitOccupant.unfoldProgress(fruit.occupantAge(delta));
            eye = eye.add(0, (fruit.flowerBedY() - player.getLerpedPos(delta).y) * t, 0);
        }
        lastPosition = exitStart == null ? orbit : exitStart.lerp(eye, progress);
        return lastPosition;
    }

    public static float viewYaw(float progress) {
        lastYaw = exitStart == null ? yaw : MathHelper.lerpAngleDegrees(progress, exitYaw, playerYaw);
        return lastYaw;
    }

    public static float viewPitch(float progress) {
        lastPitch = exitStart == null ? pitch : MathHelper.lerp(progress, exitPitch, playerPitch);
        return lastPitch;
    }

    public static float settleProgress(MinecraftClient client, float delta) {
        if (settlingWorld == null) return 1;
        if (settlingWorld != client.world || client.player == null || client.getCameraEntity() != client.player
                || lastPosition.squaredDistanceTo(client.player.getEyePos()) >= 36) {
            settlingWorld = null;
            return 1;
        }
        float t = MathHelper.clamp((client.world.getTime() - settlingTick + delta) / 6, 0, 1);
        if (t == 1) settlingWorld = null;
        return t * t * (3 - 2 * t);
    }

    public static Vec3d settlePosition(Camera camera, float t) { return lastPosition.lerp(camera.getPos(), t); }
    public static float settleYaw(Camera camera, float t) { return MathHelper.lerpAngleDegrees(t, lastYaw, camera.getYaw()); }
    public static float settlePitch(Camera camera, float t) { return MathHelper.lerp(t, lastPitch, camera.getPitch()); }
}
