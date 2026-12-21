package net.jackcooper.shapeShifterCurseAddon.client;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.model.json.ModelTransformationMode;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Arm;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.onixary.shapeShifterCurseFabric.util.FeralRenderUtils;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import virtuoel.pehkui.util.ScaleUtils;

/** One confirmed placement. The world and inventory already contain the server's result. */
public final class OrcafisPlacement {
    private static final float CONTACT = 3.25f, RELEASED = 4.75f, END = 10f;
    final Hand hand;
    final boolean mouth;
    private final ItemStack block;
    private final double start;
    private final Vec3d target;
    private final float top;
    private final Vector3f landing = new Vector3f();
    private final float from, oldYaw, oldDistance, oldHeight, oldOpen;
    private float age;
    float reach, yaw, distance, height, release, open;

    OrcafisPlacement(PlayerEntity player, Hand hand, Item item, BlockPos pos, double now, OrcafisPlacement previous) {
        this.hand = hand;
        mouth = hand == Hand.MAIN_HAND || player.getMainHandStack().isEmpty();
        ItemStack held = player.getStackInHand(hand);
        block = held.isOf(item) ? held.copyWithCount(1) : item.getDefaultStack();
        start = now;
        var shape = player.getWorld().getBlockState(pos).getOutlineShape(player.getWorld(), pos);
        if (shape.isEmpty()) {
            target = Vec3d.ofCenter(pos);
            top = .5f;
        } else {
            var bounds = shape.getBoundingBox();
            target = bounds.getCenter().add(Vec3d.of(pos));
            top = (float)bounds.getYLength() * .5f;
        }
        from = previous == null ? 0 : previous.reach;
        oldYaw = previous == null ? 0 : previous.yaw;
        oldDistance = previous == null ? 0 : previous.distance;
        oldHeight = previous == null ? 0 : previous.height;
        oldOpen = previous == null ? 0 : previous.open;
        sample(player, now);
    }

    boolean active(PlayerEntity player, double now) {
        ItemStack held = player.getStackInHand(hand);
        return now < start + END && (held.isEmpty() || held.isOf(block.getItem()))
                && (!mouth || hand == Hand.MAIN_HAND || player.getMainHandStack().isEmpty());
    }

    void sample(PlayerEntity player, double now) {
        age = (float)Math.max(0, now - start);
        // A second block can be placed before the first return. Lift a little to take
        // the next block, then reach for its own position without snapping upright.
        float reset = from * .64f;
        float lift = from > 0 ? 1 : 0;
        float approach = ease((age - lift) / (CONTACT - lift));
        reach = age < lift ? MathHelper.lerp(ease(age), from, reset)
                : MathHelper.lerp(approach, reset, 1) * (1 - ease((age - RELEASED) / (END - RELEASED)));
        release = ease((age - 2.35f) / 1.65f);
        open = age < 1 ? oldOpen * (1 - ease(age))
                : ease((age - 2.1f) / 1.3f) * (1 - ease((age - 4.15f) / 1.8f));

        float delta = (float)(now - player.age);
        Vec3d feet = player.getLerpedPos(delta);
        landing.set((float)(target.x - feet.x), (float)(target.y - feet.y), (float)(target.z - feet.z));
        landing.rotateY(MathHelper.lerpAngleDegrees(delta, player.prevBodyYaw, player.bodyYaw) * MathHelper.RADIANS_PER_DEGREE);
        landing.rotateX(-OrcafisBabyAnimation.travelPitch(player, delta) * MathHelper.RADIANS_PER_DEGREE);
        float width = ScaleUtils.getModelWidthScale(player, delta);
        float modelHeight = ScaleUtils.getModelHeightScale(player, delta);
        landing.div(width, modelHeight, width);
        float horizontal = MathHelper.sqrt(landing.x * landing.x + landing.z * landing.z);
        float direction = horizontal < .15f ? 0 : (float)Math.toDegrees(Math.atan2(-landing.x, landing.z));
        float blend = from > 0 ? ease(age / CONTACT) : 1;
        yaw = MathHelper.lerp(blend, oldYaw, MathHelper.clamp(direction, -65, 65));
        distance = MathHelper.lerp(blend, oldDistance, MathHelper.clamp((horizontal - 1.55f) / 2.05f, 0, 1));
        height = MathHelper.lerp(blend, oldHeight, MathHelper.clamp((landing.y - .5f) / 2.25f, 0, 1));
        // Let the carried model come to rest on the top surface before it disappears.
        if (landing.y < 1.6f) landing.y += top / modelHeight;
        landing.div(OrcafisBabyAnimation.MODEL_SCALE);
    }

    private static float ease(float t) {
        t = MathHelper.clamp(t, 0, 1);
        return t * t * (3 - 2 * t);
    }

    public ItemStack display(ItemStack held) {
        if (age < RELEASED) return block;
        return age >= 6.25f && held.isOf(block.getItem()) ? held : ItemStack.EMPTY;
    }

    public float itemScale() {
        if (age >= RELEASED) return ease((age - 6.25f) / 2.5f);
        float pickup = hand == Hand.OFF_HAND && mouth ? ease(age / 1.1f) : 1 - from * (1 - ease(age / 1.1f));
        return pickup * (1 - ease((age - 3.7f) / (RELEASED - 3.7f)));
    }

    public float extension() {
        return reach;
    }

    void draw(OrcafisBabyRig rig, PlayerEntity player, MatrixStack matrices, VertexConsumerProvider buffers, int light) {
        ItemStack stack = display(player.getStackInHand(hand));
        float size = itemScale();
        if (stack.isEmpty() || size < .01f || FeralRenderUtils.isFeralMouthItemBlackListed(stack)) return;
        if (hand == Hand.OFF_HAND && !delivering()) return;
        Matrix4f anchor = rig.attachment(mouth ? "Head" : "upbody");
        Matrix4f jaw = rig.attachment("mouth");
        if (anchor == null || jaw == null) return;
        Vector3f point = mouth ? OrcafisBabyAnimation.muzzle(anchor, jaw)
                : anchor.transformPosition(-9.75f, 3, -6, new Vector3f());
        point.mul(1f / 16);
        Quaternionf rotation = anchor.getUnnormalizedRotation(new Quaternionf()).normalize();
        if (!mouth) rotation.rotateY(-MathHelper.HALF_PI);
        float travel = age < RELEASED ? release : 0;
        if (!mouth && age < RELEASED) {
            boolean left = player.getMainArm() == Arm.RIGHT;
            Matrix4f fin = rig.attachment(left ? "left_arm_2_front" : "right_arm_2_front");
            if (fin != null) {
                Vector3f pad = fin.transformPosition(left ? -5 : 5, 1, 4.5f, new Vector3f()).mul(1f / 16);
                point.lerp(pad, ease(age / 2.6f));
            }
        }
        // Land inside the actual block, not at a fixed distance from a moving player.
        if (travel > 0) point.lerp(landing, travel);
        matrices.push();
        try {
            matrices.translate(.5f + point.x, .51f + point.y, .5f + point.z);
            matrices.multiply(rotation);
            matrices.scale(size, size, size);
            if (mouth) {
                OrcafisBabyAnimation.orientMouthItem(player, matrices);
            } else {
                matrices.scale(1.5f, 1.5f, 1.5f);
                matrices.translate(0, -.1875f, 0);
            }
            MinecraftClient.getInstance().getEntityRenderDispatcher().getHeldItemRenderer()
                    .renderItem(player, stack, ModelTransformationMode.GROUND, false, matrices, buffers, light);
        } finally {
            matrices.pop();
        }
    }

    public boolean delivering() {
        return age < RELEASED;
    }
}
