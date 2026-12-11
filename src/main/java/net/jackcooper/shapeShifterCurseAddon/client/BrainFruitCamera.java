package net.jackcooper.shapeShifterCurseAddon.client;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.jackcooper.shapeShifterCurseAddon.entity.BrainFruitOccupant;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.jackcooper.shapeShifterCurseAddon.ability.bough.BrainFruitInteraction;
import net.jackcooper.shapeShifterCurseAddon.ability.bough.BrainFruitProjection;
import net.jackcooper.shapeShifterCurseAddon.client.screen.BrainFruitScreen;
import net.jackcooper.shapeShifterCurseAddon.entity.BrainFruitEntity;
import net.minecraft.client.MinecraftClient;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.WorldRenderer;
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
    private Vec3d lastLanding;
    private int flightTicks;
    private boolean validLanding;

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
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> BrainFruitView.clear(client));
        ClientTickEvents.START_CLIENT_TICK.register(client -> {
            if (active != null) active.fly(client);
            else BrainFruitView.holdBody(client);
        });
        WorldRenderEvents.AFTER_ENTITIES.register(context -> {
            if (active == null || active.lastLanding == null || context.consumers() == null) return;
            Vec3d point = active.lastLanding.subtract(context.camera().getPos()).add(0,.015,0);
            Box footprint = new Box(point.x-.7, point.y, point.z-.7, point.x+.7, point.y+.035, point.z+.7);
            WorldRenderer.drawBox(context.matrixStack(), context.consumers().getBuffer(RenderLayer.getLines()), footprint,
                    active.validLanding ? .48f : 1f, active.validLanding ? 1f : .35f, .36f, .95f);
        });
        HudRenderCallback.EVENT.register((context, delta) -> {
            if (active == null) return;
            MinecraftClient client = MinecraftClient.getInstance();
            int cx = client.getWindow().getScaledWidth()/2, cy = client.getWindow().getScaledHeight()/2;
            int color = active.validLanding ? 0xffa8e29c : 0xffdfab83;
            context.fill(cx-2, cy-2, cx+2, cy+2, color);
            context.drawCenteredTextWithShadow(client.textRenderer, Text.translatable(active.validLanding
                    ? "brain_fruit.ssc_addon.camera_ready" : "brain_fruit.ssc_addon.camera_search"),
                    cx, client.getWindow().getScaledHeight()-55, color);
        });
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
        active.send(true);
        return true;
    }

    private void send(boolean confirm) {
        var buf = PacketByteBufs.create();
        buf.writeVarInt(fruit.getId());
        buf.writeBoolean(confirm);
        if (confirm) {
            Vec3d eye = getEyePos();
            buf.writeDouble(eye.x); buf.writeDouble(eye.y); buf.writeDouble(eye.z);
            buf.writeFloat(getYaw()); buf.writeFloat(getPitch());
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
        Vec3d landing = BrainFruitProjection.landing(BrainFruitProjection.ray(fruit, getEyePos(), getYaw(), getPitch()));
        if (landing == null) validLanding = false;
        else if (lastLanding == null || lastLanding.squaredDistanceTo(landing) > .0025 || flightTicks % 4 == 0)
            validLanding = fruit.canMigrateTo(landing);
        lastLanding = landing;
        flightTicks++;
    }

    @Override protected void initDataTracker() {}
    @Override protected void readCustomDataFromNbt(NbtCompound nbt) {}
    @Override protected void writeCustomDataToNbt(NbtCompound nbt) {}
}
