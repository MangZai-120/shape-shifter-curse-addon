package net.jackcooper.shapeShifterCurseAddon.client;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.jackcooper.shapeShifterCurseAddon.entity.BrainFruitOccupant;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.jackcooper.shapeShifterCurseAddon.ability.bough.BrainFruitInteraction;
import net.jackcooper.shapeShifterCurseAddon.ability.bough.BrainFruitPath;
import net.jackcooper.shapeShifterCurseAddon.ability.bough.BrainFruitProjection;
import net.jackcooper.shapeShifterCurseAddon.client.screen.BrainFruitScreen;
import net.jackcooper.shapeShifterCurseAddon.entity.BrainFruitEntity;
import net.minecraft.client.MinecraftClient;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.WorldRenderer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.Box;
import net.minecraft.client.input.Input;
import net.minecraft.client.option.Perspective;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.MovementType;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.text.Text;
import net.minecraft.util.math.Vec3d;

public final class BrainFruitCamera extends Entity {
    private static BrainFruitCamera active;
    private final BrainFruitEntity fruit;
    private final Perspective previous;
    private BrainFruitPath.Selection selection;
    private Vec3d lastHit, previewEye;
    private float previewYaw, previewPitch;
    private Text hint = Text.translatable("brain_fruit.ssc_addon.camera_search");
    private int flightTicks;
    private int sampledTick = -1;

    private BrainFruitCamera(MinecraftClient client, BrainFruitEntity fruit) {
        super(EntityType.SNOWBALL, fruit.getWorld());
        this.fruit = fruit;
        previous = client.options.getPerspective();
        refreshPositionAndAngles(fruit.getX(), fruit.getY()+2, fruit.getZ(), client.player.getYaw(), 24);
        setNoGravity(true);
    }

    public static void register() {
        ClientPlayNetworking.registerGlobalReceiver(BrainFruitInteraction.MENU, (client, handler, buf, sender) -> {
            int id = buf.readVarInt();
            client.execute(() -> { if (client.getNetworkHandler() == handler) client.setScreen(new BrainFruitScreen(id)); });
        });
        ClientPlayNetworking.registerGlobalReceiver(BrainFruitProjection.VIEW, (client, handler, buf, sender) -> {
            int id = buf.readVarInt();
            client.execute(() -> {
                if (client.getNetworkHandler() != handler) return;
                stop(client);
                if (client.world == null || client.player == null || !(client.world.getEntityById(id) instanceof BrainFruitEntity fruit)) return;
                active = new BrainFruitCamera(client, fruit);
                client.options.setPerspective(Perspective.FIRST_PERSON);
                client.setCameraEntity(active);
            });
        });
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> {
            stop(client);
            BrainFruitView.clear(client);
        });
        ClientTickEvents.START_CLIENT_TICK.register(client -> {
            if (active != null) active.fly(client);
            else BrainFruitView.holdBody(client);
        });
        WorldRenderEvents.AFTER_ENTITIES.register(context -> {
            if (active == null) return;
            active.preview(context.camera());
            if (active.selection.landing() == null || context.consumers() == null) return;
            Vec3d camera = context.camera().getPos();
            Vec3d point = active.selection.landing().subtract(camera).add(0,.015,0);
            Box footprint = new Box(point.x-.7, point.y, point.z-.7, point.x+.7, point.y+.035, point.z+.7);
            var path = active.selection.path();
            var lines = context.consumers().getBuffer(RenderLayer.getLines());
            WorldRenderer.drawBox(context.matrixStack(), lines, footprint, path == null ? 1f : .48f,
                    path == null ? .35f : 1f, .36f, .95f);
            if (path == null) return;
            var entry = context.matrixStack().peek();
            var steps = path.steps();
            for (int i = 1; i < steps.size(); i++) {
                if (steps.get(i).throughWall()) continue;
                Vec3d a = steps.get(i - 1).pos().subtract(camera).add(0, .075, 0);
                Vec3d b = steps.get(i).pos().subtract(camera).add(0, .075, 0);
                line(lines, entry, a, b, false);
                Vec3d dir = b.subtract(a).normalize();
                if (dir.horizontalLengthSquared() < .01) continue;
                for (double d = 1.3; d < a.distanceTo(b); d += 2.5) {
                    Vec3d tip = a.add(dir.multiply(d));
                    Vec3d base = tip.subtract(dir.multiply(.25));
                    line(lines, entry, base.add(dir.z*.14, 0, -dir.x*.14), tip, false);
                    line(lines, entry, base.add(-dir.z*.14, 0, dir.x*.14), tip, false);
                }
            }
            for (int i = 1; i < steps.size(); i++) {
                if (!steps.get(i).throughWall()) continue;
                var tunnel = context.consumers().getBuffer(BoughContactLayers.TUNNEL);
                Vec3d a = steps.get(i - 1).pos().subtract(camera).add(0, .075, 0);
                Vec3d b = steps.get(i).pos().subtract(camera).add(0, .075, 0);
                double length = a.distanceTo(b);
                for (double d = 0; d < length; d += .32)
                    line(tunnel, entry, a.lerp(b, d / length), a.lerp(b, Math.min(1, (d + .2) / length)), true);
            }
        });
        HudRenderCallback.EVENT.register((context, delta) -> {
            if (active == null) return;
            MinecraftClient client = MinecraftClient.getInstance();
            int cx = client.getWindow().getScaledWidth()/2, cy = client.getWindow().getScaledHeight()/2;
            int color = active.selection != null && active.selection.path() != null ? 0xffa8e29c : 0xffff8978;
            context.fill(cx-2, cy-2, cx+2, cy+2, color);
            context.drawCenteredTextWithShadow(client.textRenderer, active.hint,
                    cx, client.getWindow().getScaledHeight()-55, color);
        });
    }

    private static void line(VertexConsumer buffer, MatrixStack.Entry entry, Vec3d a, Vec3d b, boolean tunnel) {
        Vec3d axis = b.subtract(a).normalize();
        int red = tunnel ? 255 : 102, green = tunnel ? 194 : 255, blue = tunnel ? 42 : 115;
        buffer.vertex(entry.getPositionMatrix(), (float)a.x, (float)a.y, (float)a.z).color(red, green, blue, 255)
                .normal(entry.getNormalMatrix(), (float)axis.x, (float)axis.y, (float)axis.z).next();
        buffer.vertex(entry.getPositionMatrix(), (float)b.x, (float)b.y, (float)b.z).color(red, green, blue, 255)
                .normal(entry.getNormalMatrix(), (float)axis.x, (float)axis.y, (float)axis.z).next();
    }

    public static boolean controlling() { return active != null; }
    public static boolean look(double dx, double dy) {
        if (active == null) return false;
        active.changeLookDirection(dx, dy);
        return true;
    }

    public static void suppressBodyInput(Input input) {
        var player = MinecraftClient.getInstance().player;
        if (active == null && !BrainFruitView.watching() && !BrainFruitEntity.locksControls(player)) return;
        input.movementForward = input.movementSideways = 0;
        input.pressingForward = input.pressingBack = input.pressingLeft = input.pressingRight = false;
        input.jumping = false;
        if (active != null || player == null || !(player.getVehicle() instanceof BrainFruitEntity ridden)
                || ridden.occupant() != BrainFruitOccupant.RESTING) input.sneaking = false;
    }

    public static boolean choose() {
        if (active == null) return false;
        if (active.previewEye != null) active.send(true);
        return true;
    }

    private void send(boolean confirm) {
        var buf = PacketByteBufs.create();
        buf.writeVarInt(fruit.getId());
        buf.writeBoolean(confirm);
        if (confirm) {
            // Confirm the ray that produced the visible marker, even during a fast camera turn.
            buf.writeDouble(previewEye.x); buf.writeDouble(previewEye.y); buf.writeDouble(previewEye.z);
            buf.writeFloat(previewYaw); buf.writeFloat(previewPitch);
        }
        ClientPlayNetworking.send(BrainFruitProjection.SELECT, buf);
    }

    private static void stop(MinecraftClient client) {
        if (active == null) return;
        if (client.getCameraEntity() == active && client.player != null) client.setCameraEntity(client.player);
        client.options.setPerspective(active.previous);
        active = null;
    }

    private void fly(MinecraftClient client) {
        if (client.player == null || client.world != getWorld() || fruit.isRemoved() || !client.player.isAlive()
                || client.currentScreen != null || client.getCameraEntity() != this) {
            if (client.getNetworkHandler() != null) send(false);
            stop(client);
            return;
        }
        prevX = getX(); prevY = getY(); prevZ = getZ();
        prevYaw = getYaw(); prevPitch = getPitch();
        var keys = client.options;
        double forward = (keys.forwardKey.isPressed() ? 1 : 0) - (keys.backKey.isPressed() ? 1 : 0);
        double left = (keys.leftKey.isPressed() ? 1 : 0) - (keys.rightKey.isPressed() ? 1 : 0);
        double up = (keys.jumpKey.isPressed() ? 1 : 0) - (keys.sneakKey.isPressed() ? 1 : 0);
        Vec3d motion = Vec3d.fromPolar(0, getYaw()).multiply(forward)
                .add(Vec3d.fromPolar(0, getYaw()-90).multiply(left)).add(0,up,0)
                .normalize().multiply(keys.sprintKey.isPressed() ? .65 : .35);
        if (getPos().add(motion).distanceTo(fruit.getPos()) <= BrainFruitProjection.RANGE)
            move(MovementType.SELF, motion);
        flightTicks++;
    }

    private void preview(Camera camera) {
        // The render camera interpolates both position and eye height. Its focus is the player
        // for body rendering, so the projection entity's own eye is not the crosshair origin.
        if (sampledTick == flightTicks) return;
        sampledTick = flightTicks;
        previewEye = camera.getPos();
        previewYaw = camera.getYaw();
        previewPitch = camera.getPitch();
        Vec3d hit = BrainFruitProjection.landing(BrainFruitProjection.ray(fruit, previewEye, previewYaw, previewPitch));
        if (flightTicks % 4 != 0 && selection != null && (hit == null ? lastHit == null : hit.equals(lastHit))) return;
        lastHit = hit;
        selection = BrainFruitPath.select(fruit, hit);
        hint = selection.path() == null ? Text.translatable("brain_fruit.ssc_addon." + selection.failure())
                : Text.translatable("brain_fruit.ssc_addon.camera_ready", Math.round(selection.path().length() * 10) / 10d);
    }

    @Override protected void initDataTracker() {}
    @Override protected void readCustomDataFromNbt(NbtCompound nbt) {}
    @Override protected void writeCustomDataToNbt(NbtCompound nbt) {}
}
