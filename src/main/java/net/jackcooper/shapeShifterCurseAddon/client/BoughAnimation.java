package net.jackcooper.shapeShifterCurseAddon.client;

import com.google.common.collect.MapMaker;
import com.google.gson.JsonObject;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.jackcooper.shapeShifterCurseAddon.ability.BoughStance;
import net.jackcooper.shapeShifterCurseAddon.ability.bough.BoughTransformation;
import net.jackcooper.shapeShifterCurseAddon.forms.FormBodyScales;
import net.jackcooper.shapeShifterCurseAddon.forms.OrcafisBabyForm;
import net.jackcooper.shapeShifterCurseAddon.ability.BoughParryStroke;
import net.jackcooper.shapeShifterCurseAddon.client.model.BoughGeometry;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.model.ModelPart;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.PlayerEntityRenderer;
import net.minecraft.client.render.entity.model.BipedEntityModel;
import net.minecraft.client.render.entity.model.BipedEntityModel.ArmPose;
import net.minecraft.client.render.entity.model.EntityModel;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.vehicle.BoatEntity;
import net.jackcooper.shapeShifterCurseAddon.entity.BrainFruitEntity;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.util.Arm;
import net.minecraft.util.Hand;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RotationAxis;
import net.minecraft.util.math.Vec3d;
import net.jackcooper.shapeShifterCurseAddon.forms.BoughForm;
import net.jackcooper.shapeShifterCurseAddon.item.BoughTailWeaponItem;
import net.jackcooper.shapeShifterCurseAddon.util.FormUtils;
import net.onixary.shapeShifterCurseFabric.client.ShapeShifterCurseFabricClient;
import net.onixary.shapeShifterCurseFabric.data.StaticParams;
import net.onixary.shapeShifterCurseFabric.render.form_render.*;
import net.onixary.shapeShifterCurseFabric.util.ClientUtils;
import net.onixary.shapeShifterCurseFabric.util.FeralRenderUtils;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import software.bernie.geckolib.cache.object.GeoBone;
import virtuoel.pehkui.util.ScaleUtils;

import java.util.IdentityHashMap;
import java.util.Map;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayer;

public final class BoughAnimation implements IModelAnimationSystem, IModifyHead_MAS {
    // Calibrated against SSC's permanent jackal in its four-legged idle pose.
    private static final float VISUAL_SCALE = FormBodyScales.BOUGH_MODEL;
    private static final BoughClips CLIPS = BoughClips.INSTANCE;
    // The replacement player starts at age zero even when Minecraft reuses its entity ID.
    private static final Map<PlayerEntity, Motion> PLAYERS = new MapMaker().weakKeys().makeMap();
    private static long renderPass;
    private static boolean inPlayerRender;
    private long sampledPass = -1;
    private Motion sampledMotion;
    private String sampledBase;
    private float sampledDelta, sampledDistance;
    private int sampledAge, sampledRevision;
    private boolean sampledFeral, sampledVanillaArms, sampledFirstPersonTail, sampledInventory;
    private final Map<GeoBone, Integer> boneOffsets = new IdentityHashMap<>();
    private Object baked;
    private final Vector3f savedArmRotation = new Vector3f();
    private final Vector3f savedArmPosition = new Vector3f();
    private GeoBone[] bones;
    private String[] names;
    private static final float LOCOMOTION_BLEND_TICKS = 4f;
    private static final String TRANSFORM_FROM_HUMAN = "transform_from_human";
    private static final int SIT_DELAY_TICKS = 100;
    private static final float ACTION_BLEND_TICKS = 2f;
    private static final float HAMMER_BLEND_TICKS = 4f;
    private static final int BODY = 0, ARMS = 1, TAIL = 2;
    private int[] boneLayers;
    private float[] basePose;
    private float[] attackPose;
    private BoughTailAim tailAim;
    private BoughHeadLook headLook;
    private BoughJumpPose jumpPose;
    private FormRenderer currentForm;
    private Matrix4f sampledHeadAttachment;
    private CapePose sampledCape;
    private final Vector3f wearableHeadAngles = new Vector3f();
    private GeoBone hiddenHead, hiddenTail, hiddenBlade;

    // Nested player renders invalidate the outer sample. Its remaining features can safely resample.
    public static void beginPlayerRender() { renderPass++; inPlayerRender = true; }
    public static void endPlayerRender() { inPlayerRender = false; }

    // Line up the chest with the player's physical box in both ground stances.
    static float torsoOffset(PlayerEntity player) {
        if (player.getVehicle() instanceof BoatEntity || player.getVehicle() instanceof BrainFruitEntity) return 0f;
        return switch (player.getPose()) {
            case STANDING, CROUCHING -> 8f / 16f;
            default -> 0f;
        };
    }

    private static float boatSeatOffset(PlayerEntity player, float delta) {
        if (!(player.getVehicle() instanceof BoatEntity boat)) return 0f;
        // In the 1.20.1 boat and raft models the walking surface is 3 and 8 pixels above the entity origin.
        float deck = boat.getVariant() == BoatEntity.Type.BAMBOO ? 8f / 16f : 3f / 16f;
        double relativeY = MathHelper.lerp(delta, boat.lastRenderY - player.lastRenderY, boat.getY() - player.getY());
        return (float) relativeY + deck * ScaleUtils.getModelHeightScale(boat, delta);
    }

    public static void scaleModel(MatrixStack matrices, PlayerEntity player, float delta) {
        // SSC's familiar-calibrated first-person item pass is already relative to its
        // own camera. Scaling it about the feet moves the mouth-held item out of view.
        if (!BoughStance.isBough(player)) return;
        if (player.getVehicle() instanceof BrainFruitEntity fruit) {
            float scale = VISUAL_SCALE * fruit.occupantScale(delta);
            matrices.scale(scale, scale, scale);
            return;
        }
        if (!LongNeckRenderUtils.isFirstPersonModelActiveForSelf(player)) {
            float seat = boatSeatOffset(player, delta);
            if (seat != 0f) matrices.translate(0, -seat / (.9375f * ScaleUtils.getModelHeightScale(player, delta)), 0);
            matrices.scale(VISUAL_SCALE, VISUAL_SCALE, VISUAL_SCALE);
            matrices.translate(0, 0, torsoOffset(player));
        }
    }

    static float modelWidth(PlayerEntity player, float delta) {
        return .9375f * VISUAL_SCALE * ScaleUtils.getModelWidthScale(player, delta);
    }

    static float modelHeight(PlayerEntity player, float delta) {
        return .9375f * VISUAL_SCALE * ScaleUtils.getModelHeightScale(player, delta);
    }

    static void modelRoot(Matrix4f out, PlayerEntity player, float delta) {
        // Reconstruct the same feet-space frame for a trail whose player did not render.
        float yaw = MathHelper.lerpAngleDegrees(delta, player.prevBodyYaw, player.bodyYaw);
        float horizontal = modelWidth(player, delta);
        float height = modelHeight(player, delta);
        var camera = MinecraftClient.getInstance().gameRenderer.getCamera();
        boolean ownView = camera.getFocusedEntity() == player && !camera.isThirdPerson();
        out.translation(0, ownView ? 0f : boatSeatOffset(player, delta), 0).rotateY(-yaw * MathHelper.RADIANS_PER_DEGREE)
                .scale(horizontal, height, horizontal).translate(0, .001f, ownView ? 0f : -torsoOffset(player));
    }

    @Override
    public void beforeRender(FormRenderer form, FormModel model, PlayerEntityRenderer renderer, PlayerEntity player,
                             MatrixStack matrices, VertexConsumerProvider buffers, int light, float limb, float distance,
                             float delta, float progress, float headYaw, float headPitch) {
        Motion motion = PLAYERS.get(player);
        if (motion != null && motion.trail != null) motion.trail.captureRoot(matrices, player, delta);
        if (motion != null && motion.parry != null && motion.visibleAction(player.age + delta) != null) {
            motion.parry.capture(player, delta, matrices);
            sampledPass = -1;
        }
        boolean working = carriesBlockItem(player);
        if (!working && !BoughTailWeaponItem.mounted(player).isEmpty()) hiddenBlade = hideVisibleBone(model, "tail_6");
        if (!LongNeckRenderUtils.isFirstPersonModelActiveForSelf(player)) return;
        hiddenHead = hideVisibleBone(model, "BipedHead");
        BoughAction action = motion == null ? null : motion.visibleAction(player.age + delta);
        if (working || action != null && (action.isTailStrike() || action.isBlock()) && BoughStance.isFeral(player)) {
            // The first-person pass draws the tail once, in the same frame as its trail.
            hiddenTail = hideVisibleBone(model, "tail_1");
        }
        // Place the local body behind its eyes while keeping camera, crosshair and server ray coincident.
        offsetFirstPersonBody(matrices, player);
    }

    static void drawParryTail(WorldRenderContext ctx, AbstractClientPlayerEntity player, BoughParryVisual stroke) {
        var form = FormRenderUtils.searchFirstRenderer(player, f -> f.realModel.AnimationSystem instanceof BoughAnimation);
        Motion motion = PLAYERS.get(player);
        if (form == null || motion == null || motion.parry != stroke || motion.visibleAction(player.age + ctx.tickDelta()) != motion.block) return;
        var animation = (BoughAnimation)form.realModel.AnimationSystem;
        var renderer = (PlayerEntityRenderer)MinecraftClient.getInstance().getEntityRenderDispatcher().getRenderer(player);
        float dt = ctx.tickDelta();
        float now = player.age + dt;
        if (stroke.sampledTime != now || stroke.sampledPhase != stroke.phase(now) || animation.tailAim == null) {
            animation.pose(form, form.realModel, renderer, player, player.limbAnimator.getSpeed(dt), dt, null, false);
        }
        if (animation.tailAim == null || stroke.sampledTime != now) return;
        var matrices = ctx.matrixStack();
        // FirstPersonModel temporarily offsets the player while sampling the bones.
        var pos = stroke.sampledFeet.subtract(ctx.camera().getPos());
        matrices.push();
        form.setPlayer(player, "slim".equals(player.getModel()));
        try {
            matrices.translate(pos.x, pos.y, pos.z);
            var texture = form.realModel.getTextureResource(form.realAnimatable);
            int overlay = OverlayTexture.packUv(0, OverlayTexture.getV(player.hurtTime > 0));
            animation.tailAim.drawTail(motion.pose, stroke.root, form, ctx, player, RenderLayer.getEntityTranslucent(texture),
                    renderer.getLight(player, dt), overlay, true, null);
        } finally {
            form.clearPlayer();
            matrices.pop();
        }
    }

    public static void offsetFirstPersonBody(MatrixStack matrices, PlayerEntity player) {
        matrices.translate(0, 0, -firstPersonBodyDistance(player));
    }

    private static void drawWorkTail(WorldRenderContext ctx, AbstractClientPlayerEntity player, Motion motion) {
        var form = FormRenderUtils.searchFirstRenderer(player, f -> f.realModel.AnimationSystem instanceof BoughAnimation);
        if (form == null) return;
        var animation = (BoughAnimation) form.realModel.AnimationSystem;
        var renderer = (PlayerEntityRenderer) MinecraftClient.getInstance().getEntityRenderDispatcher().getRenderer(player);
        float delta = ctx.tickDelta();
        var matrices = ctx.matrixStack();
        matrices.push();
        form.setPlayer(player, "slim".equals(player.getModel()));
        try {
            animation.pose(form, form.realModel, renderer, player, player.limbAnimator.getSpeed(delta), delta, null, false);
            if (animation.tailAim == null) return;
            BoughFirstPersonTail.translateToViewCenter(matrices, 1);
            var root = BoughFirstPersonTail.workRoot(ctx.camera());
            // The flat leaf has opposing faces at the same depth, visible up close in this pass.
            var layer = RenderLayer.getEntityTranslucentCull(form.realModel.getTextureResource(form.realAnimatable));
            animation.tailAim.drawTail(motion.pose, root, form, ctx, player, layer, renderer.getLight(player, delta),
                    OverlayTexture.DEFAULT_UV, false, motion.work);
        } finally {
            form.clearPlayer();
            matrices.pop();
        }
    }

    static void drawLocalTail(WorldRenderContext ctx) {
        var player = MinecraftClient.getInstance().player;
        if (player == null || ctx.consumers() == null) return;
        Motion motion = PLAYERS.get(player);
        if (motion != null && motion.work != null && carriesBlockItem(player)
                && ctx.camera().getFocusedEntity() == player && !ctx.camera().isThirdPerson()) {
            if (!player.isInvisible() && !ClientUtils.isOpenInventoryScreen) drawWorkTail(ctx, player, motion);
            return;
        }
        if (motion == null || motion.trail == null && (motion.attack == null || !motion.attack.isTailStrike())) return;
        float now = player.age + ctx.tickDelta();
        BoughAction action = motion.visibleAction(now);
        if (motion.trail != null) {
            if (action != motion.trail.action) motion.trail.stop(now);
            if (motion.trail.finished(now)) motion.trail = null;
        }
        boolean striking = action != null && action.isTailStrike();
        if (!striking && motion.trail == null || !player.isAlive() || player.isSleeping()
                || player.isSpectator() || !BoughStance.hasTailAttack(player)) return;
        boolean ownView = ctx.camera().getFocusedEntity() == player && !ctx.camera().isThirdPerson();
        var matrices = ctx.matrixStack();
        if (ownView) matrices.push();
        try {
            if (ownView) {
                BoughFirstPersonTail.translateToViewCenter(matrices, 1f);
                BoughFirstPersonTail.setContactView(BoughFirstPersonTail.needsContactView(player, ctx.camera(), ctx.tickDelta()));
                if (striking && !player.isInvisible()) {
                    float pitch = MathHelper.lerp(motion.hammerBlend(now), motion.returningPitch, motion.sweepPitch);
                    BoughFirstPersonTail.draw(ctx, player, action.clipTime((now - motion.attackStarted) / 20f), action, pitch);
                }
            }
            if (motion.trail != null && motion.trail.localBlade != null) motion.trail.localBlade.drawLocal(ctx);
        } finally {
            if (ownView) {
                BoughFirstPersonTail.setContactView(false);
                matrices.pop();
            }
        }
    }

    private static double firstPersonBodyDistance(PlayerEntity player) {
        if (player.getVehicle() instanceof BrainFruitEntity) return 0;
        return BoughStance.isFeral(player) || player.isInSneakingPose() ? 1.05 : 0.68;
    }

    public record CapePose(Vec3d anchor, float pitch) {}

    public static CapePose capePose(AbstractClientPlayerEntity player) {
        var client = MinecraftClient.getInstance();
        var form = FormRenderUtils.searchFirstRenderer(player, f -> f.realModel.AnimationSystem instanceof BoughAnimation);
        if (form != null && client.getEntityRenderDispatcher().getRenderer(player) instanceof PlayerEntityRenderer renderer) {
            var animation = (BoughAnimation)form.realModel.AnimationSystem;
            // SSC asks for the two offsets and pitch separately during the same cape pass.
            if (inPlayerRender && animation.sampledPass == renderPass && animation.sampledCape != null
                    && animation.sampledMotion == PLAYERS.get(player)) return animation.sampledCape;
            float delta = client.getTickDelta();
            var frame = animation.attachmentTransform(form, renderer, player, player.limbAnimator.getSpeed(delta), delta, "UpBody");
            if (frame != null) {
                // Match the elytra hinge on the bark, converting SSC's feet origin to vanilla's shoulder space.
                Vector3f hinge = frame.transformPosition(new Vector3f(0, 9, 7.5f));
                double z = -hinge.z / 16;
                if (LongNeckRenderUtils.isFirstPersonModelActiveForSelf(player)) z += firstPersonBodyDistance(player);
                float dorsal = (float)Math.toDegrees(Math.atan2(frame.m22(), frame.m21()));
                // Leave clearance for the two raised ridges along the back.
                float pitch = dorsal + 82f;
                double y = (24 - hinge.y) / 16;
                if (player.isInSneakingPose()) {
                    // The vanilla crouch shifts the cloak pivot (1.85 down, 1.4 back)
                    // and adds 25 degrees. UpBody already includes the posture change.
                    float rest = (pitch + 6f) * MathHelper.RADIANS_PER_DEGREE;
                    float sin = MathHelper.sin(rest), cos = MathHelper.cos(rest);
                    y -= (1.85f * cos + 1.4f * sin) / 16;
                    z -= (1.85f * sin - 1.4f * cos) / 16;
                    pitch -= 25f;
                }
                animation.sampledCape = new CapePose(new Vec3d(0, y, z), pitch);
                return animation.sampledCape;
            }
        }
        return BoughStance.isFeral(player) ? new CapePose(new Vec3d(0, .45, -.71), 94f)
                : new CapePose(new Vec3d(0, 0, -.4), 55f);
    }

    public static boolean alignStandingGrip(MatrixStack matrices, LivingEntity entity, Arm side) {
        if (!(entity instanceof AbstractClientPlayerEntity player) || !BoughForm.isStanding(player)) return false;
        var client = MinecraftClient.getInstance();
        if (!(client.getEntityRenderDispatcher().getRenderer(player) instanceof PlayerEntityRenderer renderer)) return false;
        var form = FormRenderUtils.searchFirstRenderer(player, f -> f.realModel.AnimationSystem instanceof BoughAnimation);
        if (form == null) return false;
        float delta = client.getTickDelta();
        var animation = (BoughAnimation)form.realModel.AnimationSystem;
        var palm = animation.attachmentTransform(form, renderer, player, player.limbAnimator.getSpeed(delta), delta, gripBone(side));
        if (palm == null) return false;

        // Same origin as SSC's rendered geometry, including the optional first-person body displacement.
        matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(180));
        matrices.translate(0, -1.5, 0);
        if (LongNeckRenderUtils.isFirstPersonModelActiveForSelf(player)) offsetFirstPersonBody(matrices, player);
        matrices.translate(palm.m30() / 16f, palm.m31() / 16f, palm.m32() / 16f);
        matrices.multiply(palm.getUnnormalizedRotation(new Quaternionf()).normalize());
        // Both idle claws turn inward by 45 degrees. The two-handed aiming pose already uses vanilla axes.
        if (!animation.sampledVanillaArms) matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(side == Arm.RIGHT ? -45f : 45f));
        matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(180));
        // The remaining vanilla hand transform expects the shoulder; its grip is nine pixels below it.
        matrices.translate((side == Arm.RIGHT ? 1f : -1f) / 16f, -9f / 16f, 0);
        return true;
    }

    private static String gripBone(Arm side) {
        return side == Arm.RIGHT ? "Leg_Hand_Right_main" : "Leg_Hand_Left_main";
    }

    private static GeoBone hideVisibleBone(FormModel model, String name) {
        GeoBone bone = model.getCachedGeoBone(name);
        if (bone == null || bone.isHidden()) return null;
        bone.setHidden(true);
        return bone;
    }

    @Override
    public void afterRender(FormRenderer form, FormModel model, PlayerEntityRenderer renderer, PlayerEntity player,
                            MatrixStack matrices, VertexConsumerProvider buffers, int light, float limb, float distance,
                            float delta, float progress, float headYaw, float headPitch) {
        Motion motion = PLAYERS.get(player);
        if (motion != null && motion.trail != null && tailAim != null) motion.trail.captureBlade(tailAim, player, delta);
        if (tailAim != null && hiddenTail == null) {
            BoughBlockMotion work = carriesBlockItem(player) ? motion.work : null;
            tailAim.drawMountedItem(form, player, matrices, buffers, light, OverlayTexture.DEFAULT_UV, work, delta);
        }
        if (hiddenBlade != null) {
            hiddenBlade.setHidden(false);
            hiddenBlade = null;
        }
        if (hiddenHead != null) {
            hiddenHead.setHidden(false);
            hiddenHead = null;
        }
        if (hiddenTail != null) {
            hiddenTail.setHidden(false);
            hiddenTail = null;
        }
    }

    // Resolve the gait, jump and tail controllers at client startup. The first player to
    // transform still gets a fresh state, with no preview player retained in PLAYERS.
    static void prepareMotion() {
        new Motion();
    }

    private static final class Motion {
        final BoughHeadLook.State look = new BoughHeadLook.State();
        final BoughJumpMotion jump = new BoughJumpMotion();
        BoughHeadLook.State inventoryLook;

        BoughHeadLook.State currentLook() {
            if (!ClientUtils.isOpenInventoryScreen) return look;
            if (inventoryLook == null) inventoryLook = new BoughHeadLook.State();
            return inventoryLook;
        }
        String[] names;
        final BoughGait gait = new BoughGait();
        int crouchSince = -1;
        BoughTransformView transformation;
        float[] pose, previous;
        float attackStarted;
        BoughParryVisual parry;
        int actionSequence, blockSequence;
        int revision;
        float pounceStarted = -1;
        BoughAction attack, block;
        BoughAction returningHammer;
        float returningStarted, returningPitch;
        float[] returningPose;
        BoughStingerTrail trail;
        float sweepPitch;
        final BoughTailTurn tailTurn = new BoughTailTurn();
        final BoughHammerDrag hammer = new BoughHammerDrag();
        BoughBlockMotion work;
        boolean remoteMining;
        final Transition[] layers = {new Transition(), new Transition(), new Transition()};

        float hammerBlend(float now) {
            return returningHammer != null && attack != null && attack.hammerSlash()
                    ? smooth((now - attackStarted) / HAMMER_BLEND_TICKS) : 1f;
        }

        BoughAction visibleAction(float now) {
            if (attack != null) {
                BoughClips.Clip swing = CLIPS.get(attack.clip);
                if (swing != null && attack.clipTime((now - attackStarted) / 20f) < swing.length) return attack;
                attack = null;
            }
            if (block != null) {
                float elapsed = parry.phase(now);
                if (elapsed >= 0 && elapsed < BoughParryStroke.END_TICK) return block;
                if (elapsed >= BoughParryStroke.END_TICK) {
                    block = null;
                    parry = null;
                }
            }
            return null;
        }
    }

    private static final class Transition {
        BoughClips.Clip target;
        int sequence;
        float start, duration, blend;
        boolean changed, playingAction, previousAction;

        void update(BoughGait gait, BoughClips.Clip action, boolean useAction, int sequence, float now, float gaitBlend, float windupBlend) {
            var clip = CLIPS.get(gait.name);
            // Braking keeps sampling the same step, including any unfinished blend into it.
            if (!playingAction && !useAction && target != null && target == gait.stoppedStride()) target = clip;
            changed = select(useAction ? action : clip, useAction ? sequence : 0,
                    useAction || playingAction ? now : gait.changedAt,
                    useAction ? windupBlend : gaitBlend);
            if (changed) previousAction = playingAction;
            playingAction = useAction;
            blend = weight(now);
        }

        // Return true only when a visible pose needs capturing for this layer.
        boolean select(BoughClips.Clip next, int playback, float now, float ticks) {
            if (target == next && sequence == playback) return false;
            boolean hasPose = target != null;
            target = next;
            sequence = playback;
            start = now;
            duration = hasPose ? ticks : 0;
            return hasPose;
        }

        float weight(float now) {
            return duration == 0 ? 1f : smooth((now - start) / duration);
        }
    }

    static void pounce(PlayerEntity player) {
        Motion motion = PLAYERS.computeIfAbsent(player, ignored -> new Motion());
        motion.work = null;
        motion.remoteMining = false;
        motion.pounceStarted = player.age + MinecraftClient.getInstance().getTickDelta();
        motion.revision++;
        updateLocomotion(player, motion);
    }

    static void attack(PlayerEntity player, int id, float sweepPitch) {
        BoughAction attack = BoughAction.byId(id);
        if (attack == null) return;
        if (attack.isBlock()) {
            BoughParryVisual.legacy(player, id, attack);
            return;
        }
        Motion motion = PLAYERS.computeIfAbsent(player, key -> new Motion());
        motion.work = null;
        motion.remoteMining = false;
        if (attack.isTailStrike()) BoughParryVisual.end(player);
        motion.revision++;
        float now = player.age + MinecraftClient.getInstance().getTickDelta();
        motion.trail = null;
        motion.parry = null;
        motion.block = null;
        float previousAge = now - motion.attackStarted;
        var previous = motion.attack != null && motion.attack.hammerSlash() && attack.hammerSlash()
                ? CLIPS.get(motion.attack.clip) : null;
        motion.returningHammer = previous != null && previousAge >= BoughStance.HAMMER_CONTACT && previousAge < previous.length * 20f
                ? motion.attack : null;
        motion.returningStarted = motion.attackStarted;
        motion.returningPitch = motion.sweepPitch;
        motion.attack = attack;
        motion.attackStarted = now;
        motion.sweepPitch = sweepPitch;
        motion.actionSequence++;
    }

    static void blendHammerReturn(PlayerEntity player, float now, float[] pose) {
        Motion motion = PLAYERS.get(player);
        if (motion == null) return;
        float blend = motion.hammerBlend(now);
        if (blend >= 1f) return;
        var outgoing = CLIPS.get(motion.returningHammer.clip);
        if (outgoing == null) return;
        if (motion.returningPose == null || motion.returningPose.length != pose.length)
            motion.returningPose = new float[pose.length];
        // If animation packets arrive close together, keep the outgoing sweep moving through the blend.
        outgoing.sample((now - motion.returningStarted) / 20f, motion.returningPose);
        for (int offset = 0; offset < pose.length; offset += BoughClips.STRIDE)
            blendBone(motion.returningPose, pose, pose, offset, blend);
    }

    static void parry(PlayerEntity player, BoughAction action, BoughParryVisual stroke) {
        Motion motion = PLAYERS.computeIfAbsent(player, key -> new Motion());
        motion.work = null;
        motion.remoteMining = false;
        if (motion.parry != null) stroke.blendFromTail(motion.pose, player.age + MinecraftClient.getInstance().getTickDelta());
        motion.attack = null;
        motion.trail = null;
        motion.parry = stroke;
        motion.block = action;
        motion.blockSequence++;
        motion.revision++;
    }

    static void startTrail(PlayerEntity player) {
        Motion motion = PLAYERS.get(player);
        if (motion == null || motion.attack == null || !motion.attack.isTailStrike()) return;
        motion.trail = BoughBladeParticle.start(player, motion.attack, motion.attackStarted, motion.sweepPitch);
    }

    static void redirectParry(PlayerEntity player, BoughParryVisual stroke, BoughAction action) {
        Motion motion = PLAYERS.get(player);
        if (motion == null || motion.parry != stroke) return;
        if (motion.block != action) {
            stroke.blendFromTail(motion.pose, player.age + MinecraftClient.getInstance().getTickDelta());
            motion.block = action;
            motion.blockSequence++;
        }
        motion.revision++;
    }

    @Override public void loadConfig(JsonObject config) {}

    private static String specialLocomotion(PlayerEntity p) {
        if (p.getVehicle() instanceof BrainFruitEntity fruit) return fruit.occupant().clip(fruit.occupantAge(0));
        if (p.isSleeping()) return "sleep";
        if (p.hasVehicle()) return p.getVehicle() instanceof BoatEntity ? "sit_ctrl" : "ride";
        if (p.isFallFlying()) return "elytra_glide";
        if (p.getAbilities().flying) return "jump_up";
        if (p.isSwimming()) return "swim";
        if (p.isClimbing()) {
            double heightChange = Math.abs(p.getY() - p.prevY);
            if (heightChange > 0.005) return "climb";
            if (!p.isOnGround()) return "climb_idle";
        }
        if (p.isTouchingWater() && !p.isOnGround()) return "float";
        return null;
    }

    private static String groundGait(PlayerEntity p, boolean feral, float distance) {
        boolean still = distance < 0.035f;
        if (p.isSneaking() && p.isOnGround()) {
            double dx = p.getX() - p.prevX, dz = p.getZ() - p.prevZ;
            if (dx * dx + dz * dz < 1.0e-8) return feral ? "sneak_2_idle" : "sneak_idle";
            return feral ? "sneak_2" : "sneak";
        }
        if (feral && still) return "idle_ctrl";
        if (p.isSneaking()) return feral ? "sneak_2" : "sneak";
        if (still) return "idle";
        if (feral) return p.isSprinting() ? "run_ctrl" : "walk_ctrl";
        return p.isSprinting() ? "run" : "walk";
    }

    static BoughTransformView transformation(PlayerEntity player) {
        Motion motion = PLAYERS.get(player);
        return motion == null ? null : motion.transformation;
    }

    public static boolean carriesBlockItem(PlayerEntity player) {
        Motion motion = PLAYERS.get(player);
        if (motion == null || motion.work == null) return false;
        float now = player.age + MinecraftClient.getInstance().getTickDelta();
        return motion.work.carrying(now) && motion.work.matches(player.getMainHandStack()) && canWork(player, motion);
    }

    public static void observeMining(PlayerEntity player, boolean mining) {
        Motion motion = PLAYERS.get(player);
        if (mining && BoughStance.isFeral(player) && BoughStance.mouthTool(player.getMainHandStack())) {
            motion = PLAYERS.computeIfAbsent(player, key -> new Motion());
            motion.remoteMining = true;
        } else if (motion != null) {
            motion.remoteMining = false;
        }
    }

    private static boolean canWork(PlayerEntity player, Motion motion) {
        return BoughStance.isFeral(player) && player.isAlive() && !player.isSpectator() && !player.isSleeping()
                && !(player.getVehicle() instanceof BrainFruitEntity) && !player.isUsingItem()
                && !TRANSFORM_FROM_HUMAN.equals(motion.gait.name) && !"pounce".equals(motion.gait.name)
                && motion.visibleAction(player.age + MinecraftClient.getInstance().getTickDelta()) == null
                && BoughBlockMotion.available();
    }

    static void blockWork(PlayerEntity player, Item item, boolean mining) {
        if (!BoughStance.isFeral(player)) return;
        var hand = player.getMainHandStack();
        if (!hand.isOf(item) && !(hand.isEmpty() && item instanceof BlockItem)) return;
        if (!(item instanceof BlockItem) && !BoughStance.mouthTool(hand)) return;
        if (FeralRenderUtils.isFeralMouthItemBlackListed(Registries.ITEM.getId(item))) return;
        Motion motion = PLAYERS.computeIfAbsent(player, key -> new Motion());
        if (!canWork(player, motion)) return;
        // Held mining is polled on the world tick. Using that frame's render fraction here
        // would gradually stretch a six-tick loop at variable frame rates.
        float now = mining ? player.age : player.age + MinecraftClient.getInstance().getTickDelta();
        if (motion.work == null || !motion.work.held.isOf(item) || !motion.work.carrying(now)) {
            motion.work = new BoughBlockMotion(hand.isEmpty() ? new ItemStack(item) : hand, now);
        } else {
            motion.work.use(now, mining);
        }
        motion.revision++;
    }

    private static void tickBlockWork(PlayerEntity player, Motion motion) {
        var client = MinecraftClient.getInstance();
        boolean mining = player == client.player ? client.interactionManager != null && client.interactionManager.isBreakingBlock()
                : motion.remoteMining && player.handSwinging;
        if (mining && BoughStance.mouthTool(player.getMainHandStack())) {
            blockWork(player, player.getMainHandStack().getItem(), true);
        }
        if (motion.work != null && (!motion.work.tick(player) || !canWork(player, motion))) {
            motion.work = null;
            motion.remoteMining = false;
            motion.revision++;
        }
    }

    static void tickMotion(ClientWorld world) {
        for (PlayerEntity p : world.getPlayers()) {
            boolean bough = BoughStance.isBough(p);
            var stage = ShapeShifterCurseFabricClient.clientTransformState.get(p.getUuid());
            boolean fromHuman = stage != null && stage.IsTransforming && p.isAlive()
                    && BoughTransformation.matches(stage.TransformFromForm, stage.TransformToForm);
            if (!bough && !fromHuman) {
                if (PLAYERS.get(p) != null) PLAYERS.remove(p);
                continue;
            }
            Motion motion = PLAYERS.computeIfAbsent(p, key -> new Motion());
            if (!fromHuman) motion.transformation = null;
            else if (!bough && motion.transformation == null) motion.transformation = new BoughTransformView(p);
            if (motion.transformation != null) motion.transformation.tick(p, bough);
            if (bough) {
                updateLocomotion(p, motion);
                tickBlockWork(p, motion);
            }
        }
    }

    private static void updateLocomotion(PlayerEntity p, Motion motion) {
        boolean feral = BoughStance.isFeral(p);
        float now = p.age;
        float distance = p.limbAnimator.getSpeed();
        // Keep the old arrival clip for a form change without a fruit. Never restart it after dismount.
        int transformAge = motion.transformation == null ? -1 : motion.transformation.arrivalAge(p);
        boolean transforming = transformAge >= 0 && transformAge < StaticParams.TRANSFORM_FX_DURATION_OUT;
        String base = transforming ? TRANSFORM_FROM_HUMAN : specialLocomotion(p);
        motion.hammer.tick(p, base == null && !p.isInLava() && !p.isTouchingWater());
        if (feral && base == null && p.isSneaking() && p.isOnGround() && p.isAlive() && !p.isSpectator()
                && !p.isTouchingWater() && !p.isInLava() && p.squaredDistanceTo(p.prevX, p.prevY, p.prevZ) < 1.0e-8) {
            if (motion.crouchSince < 0) motion.crouchSince = p.age;
        } else {
            motion.crouchSince = -1;
        }
        float clipAge = transforming ? Math.max(0, transformAge) : -1f;
        if (motion.pounceStarted >= 0) {
            var clip = CLIPS.get("pounce");
            float elapsed = Math.max(0f, now - motion.pounceStarted);
            if (clip == null || elapsed >= clip.length * 20f || !p.isAlive() || p.isSleeping() || p.hasVehicle()) {
                motion.pounceStarted = -1;
            } else if (feral && !transforming) {
                base = "pounce";
                clipAge = elapsed;
            }
        }
        if (base != null || p.isTouchingWater() || p.isInLava()) {
            motion.jump.leave();
            if (base == null) base = groundGait(p, feral, distance);
        } else {
            base = motion.jump.select(p, groundGait(p, feral, distance), feral);
            if (feral && p.isSneaking() && !motion.jump.airborne() && motion.crouchSince >= 0) {
                float elapsed = now - motion.crouchSince - SIT_DELAY_TICKS;
                if (elapsed < 0) {
                    base = "sneak_2_idle";
                } else {
                    BoughClips.Clip lowering = CLIPS.get("sit_down");
                    float duration = lowering == null ? 0f : lowering.length * 20f;
                    base = elapsed < duration ? "sit_down" : "sit_ctrl";
                    clipAge = elapsed < duration ? elapsed : elapsed - duration;
                }
            }
        }
        if (CLIPS.get(base) == null) base = feral ? "idle_ctrl" : "idle";
        if (p.getVehicle() instanceof BrainFruitEntity fruit) clipAge = fruit.occupant().clipTicks(fruit.occupantAge(0));
        motion.gait.select(base, now, motion.jump.clock(now), clipAge);
    }

    @Override
    public void processAnimation(FormRenderer form, FormModel model, PlayerEntityRenderer renderer, PlayerEntity p,
                                 float limbAngle, float distance, float delta, float progress, float headYaw, float headPitch) {
        pose(form, model, renderer, p, distance, delta, null, false);
    }

    public Matrix4f attachmentTransform(FormRenderer form, PlayerEntityRenderer renderer, PlayerEntity player,
                                        float distance, float delta, String socketName) {
        var socket = pose(form, form.realModel, renderer, player, distance, delta, socketName, false);
        return socket == null ? null : FormRenderUtils.computeModelMatrixStack(socket).peek().getPositionMatrix();
    }

    @Override
    public void modifyHeadPart(PlayerEntity player, BipedEntityModel<?> model, FormModel formModel) {
        // The first-person body pass hides its head. Leave that pass's equipment visibility to FPM.
        if (!(player instanceof AbstractClientPlayerEntity clientPlayer)
                || LongNeckRenderUtils.isFirstPersonModelActiveForSelf(player)) return;
        var form = currentForm;
        if (form == null || form.realModel != formModel) {
            form = FormRenderUtils.searchFirstRenderer(player, candidate -> candidate.realModel == formModel);
        }
        if (form == null) return;
        var client = MinecraftClient.getInstance();
        boolean sameRender = inPlayerRender && sampledPass == renderPass && sampledMotion == PLAYERS.get(player)
                && sampledAge == player.age;
        float delta = sameRender ? sampledDelta : client.getTickDelta();
        var renderer = (PlayerEntityRenderer) client.getEntityRenderDispatcher().getRenderer(clientPlayer);
        var socket = pose(form, formModel, renderer, player,
                sameRender ? sampledDistance : player.limbAnimator.getSpeed(delta), delta, "Head", false);
        if (socket == null) return;
        if (sampledHeadAttachment == null) {
            sampledHeadAttachment = FormRenderUtils.computeModelMatrixStack(socket).peek().getPositionMatrix();
            sampledHeadAttachment.getEulerAnglesZYX(wearableHeadAngles);
        }
        // SSC's long-neck head equipment bridge converts model pixels back to vanilla's head part.
        var part = model.getHead();
        part.setPivot(sampledHeadAttachment.m30(), 24f - sampledHeadAttachment.m31(), -sampledHeadAttachment.m32());
        part.setAngles(wearableHeadAngles.x, -wearableHeadAngles.y, -wearableHeadAngles.z);
    }

    private GeoBone pose(FormRenderer form, FormModel model, PlayerEntityRenderer renderer, PlayerEntity p,
                         float distance, float delta, String socketName, boolean firstPersonArm) {
        currentForm = form;
        var current = model.getBakedModel(model.getModelResource(form.realAnimatable));
        if (current != baked || names != CLIPS.bones) {
            baked = current;
            names = CLIPS.bones;
            sampledPass = -1;
            boneOffsets.clear();
            model.geoBoneCache.clear();
            bones = new GeoBone[names.length];
            boneLayers = new int[names.length];
            GeoBone shoulders = model.getCachedGeoBone("BipedArms");
            for (int i = 0; i < names.length; i++) {
                bones[i] = model.getCachedGeoBone(names[i]);
                if (bones[i] != null) boneOffsets.put(bones[i], i * BoughClips.STRIDE);
                if (names[i].length() == 6 && names[i].startsWith("tail_")
                        && names[i].charAt(5) >= '1' && names[i].charAt(5) <= '6') {
                    boneLayers[i] = TAIL;
                } else {
                    for (GeoBone bone = bones[i]; bone != null; bone = bone.getParent()) {
                        if (bone == shoulders) { boneLayers[i] = ARMS; break; }
                    }
                }
            }
            basePose = new float[names.length * BoughClips.STRIDE];
            attackPose = new float[basePose.length];
            tailAim = new BoughTailAim(model.getCachedGeoBone("tail_6"), names);
            BoughGeometry.removeFlatSides(current);
            headLook = new BoughHeadLook(model.getCachedGeoBone("BipedHead"), model.getCachedGeoBone("Head"));
            jumpPose = CLIPS.jumpPose;
        }
        var socket = socketName == null ? null : model.getCachedGeoBone(socketName);
        if (names.length == 0) return socket;
        Motion motion = PLAYERS.computeIfAbsent(p, key -> new Motion());
        if (motion.names != names) {
            motion.names = names;
            motion.pose = new float[names.length * BoughClips.STRIDE];
            motion.previous = motion.pose.clone();
            if (motion.parry != null) motion.parry.previousTail = null;
            for (Transition layer : motion.layers) layer.target = null;
        }
        float now = p.age + delta;
        boolean feral = BoughStance.isFeral(p);
        if (motion.gait.name == null) updateLocomotion(p, motion);
        String base = motion.gait.name;
        boolean transforming = TRANSFORM_FROM_HUMAN.equals(base);
        boolean curled = p.getVehicle() instanceof BrainFruitEntity;
        boolean vanillaWeapon = !curled && usesVanillaWeaponArms(p, renderer.getModel());
        boolean firstPersonTail = motion.attack != null && motion.attack.isTailStrike()
                && LongNeckRenderUtils.isFirstPersonModelActiveForSelf(p);
        boolean cacheable = inPlayerRender && !firstPersonArm;
        if (cacheable && sampledPass == renderPass && sampledMotion == motion && sampledAge == p.age
                && sampledDelta == delta && sampledRevision == motion.revision && sampledBase.equals(base)
                && sampledFeral == feral && sampledVanillaArms == vanillaWeapon && sampledFirstPersonTail == firstPersonTail
                && sampledInventory == ClientUtils.isOpenInventoryScreen) {
            // GeckoLib's baked bones are shared and can be changed by another feature. Restore precisely
            // the chain being read; a body render needs all of its bones and the current vanilla arm pose.
            if (socketName == null) {
                for (int i = 0; i < bones.length; i++)
                    if (bones[i] != null) applyPose(bones[i], motion.pose, i * BoughClips.STRIDE);
            } else {
                for (var bone = socket; bone != null; bone = bone.getParent()) {
                    Integer offset = boneOffsets.get(bone);
                    if (offset != null) applyPose(bone, motion.pose, offset);
                }
            }
            headLook.restore(motion.currentLook());
            if (vanillaWeapon) applyWeaponArms(model, renderer);
            return socket;
        }
        if (curled || transforming || p.isSleeping() || vanillaWeapon || motion.attack != null && (motion.attack.isHand() ? feral || !p.getMainHandStack().isEmpty() : !feral)) {
            motion.attack = null;
        }
        if (curled || transforming || p.isSleeping() || !feral) {
            motion.block = null;
            motion.parry = null;
        }
        BoughAction action = motion.visibleAction(now);
        boolean blocking = action != null && action.isBlock();
        float attackTime = action == null ? 0f : blocking ? motion.parry.phase(now) / 20f
                : action.clipTime(Math.max(0f, now - motion.attackStarted) / 20f);
        BoughClips.Clip strike = action == null ? null : CLIPS.get(action.clip);
        // The authored thrust stretches the trunk across the eyes. Keep the local body in its
        // locomotion pose throughout the stroke, just as it is during a moving attack.
        boolean fullBody = strike != null && !motion.jump.airborne() && (base.equals("idle_ctrl") || base.equals("idle"))
                && !(action.isTailStrike() && firstPersonTail);
        // A moving wielder keeps its stride while loading the shoulders and hips for the hammer.
        boolean hammerOnGait = !fullBody && !firstPersonTail && action != null && action.isHammer() && p.isOnGround();
        int actionLayer = action == null ? -1 : action.isHand() ? ARMS : TAIL;
        float gaitBlend = switch (base) {
            case "pounce" -> 2f;
            case "jump_fall" -> 8f;
            default -> LOCOMOTION_BLEND_TICKS;
        };
        float windupBlend = action != null && action.isHammer() ? HAMMER_BLEND_TICKS : ACTION_BLEND_TICKS;
        if (motion.hammerBlend(now) < 1f) windupBlend = 0f;
        for (int layer = BODY; layer <= TAIL; layer++) {
            motion.layers[layer].update(motion.gait, strike, fullBody || hammerOnGait || layer == actionLayer,
                    blocking ? motion.blockSequence : motion.actionSequence, now, gaitBlend, windupBlend);
            if (blocking && layer == TAIL && motion.parry.previousTail != null) {
                // Blend the previously displayed tail after solving the new sector.
                motion.layers[layer].duration = 0;
                motion.layers[layer].blend = 1;
            }
        }

        if (motion.trail != null) {
            if (action != motion.trail.action) motion.trail.stop(now);
            if (motion.trail.finished(now) || !feral || p.isSleeping() || p.isRemoved()) motion.trail = null;
            else motion.trail.setPose(tailAim, motion.gait, base.equals("idle_ctrl") && !motion.jump.airborne(), motion.jump);
        }
        float dragWeight = motion.hammer.weight(delta);
        // HeldItemRenderer already swings the detached arm. Keep the combo's torso turns and
        // recovery on the full model only, including when both views render during one frame.
        Transition arms = motion.layers[ARMS];
        boolean detachedStrike = firstPersonArm && (arms.playingAction || arms.previousAction && arms.blend < 1);
        if (!fullBody || detachedStrike) {
            float clock = motion.jump.clock(now);
            motion.gait.sample(clock, basePose, 0, basePose.length);
            if (base.equals("ride") && p.getVehicle() instanceof PlayerEntity mount) fitSeat(model, mount);
            if (dragWeight > 0 && !motion.layers[TAIL].playingAction)
                tailAim.sampleHammerGait(motion.gait, clock, dragWeight, basePose);
            motion.jump.overlay(jumpPose, basePose, now, false);
            // HeldItemRenderer already swings the detached first-person arm.
            if (!firstPersonArm && !curled && !feral && !transforming && !p.isSleeping() && !vanillaWeapon && action == null)
                applyHandSwing(model, p, delta);
        }
        switch (base) {
            case "elytra_glide", "jump_up", "jump_fall", "idle", "idle_ctrl", "walk", "walk_ctrl",
                    "run", "run_ctrl", "sneak", "sneak_idle", "sneak_2", "sneak_2_idle" -> {
                motion.tailTurn.sample(p);
                if (!motion.layers[TAIL].playingAction) tailAim.followTurn(motion.tailTurn, motion.hammer, delta, basePose);
            }
            default -> motion.tailTurn.reset();
        }
        if (strike != null) {
            strike.sample(attackTime, attackPose);
            if (action.hammerSlash()) blendHammerReturn(p, now, attackPose);
        }
        if (hammerOnGait) {
            for (int i = 0; i < bones.length; i++) {
                if (boneLayers[i] == TAIL) continue;
                int offset = i * BoughClips.STRIDE;
                strike.overlayOnGait(basePose, attackPose, offset);
                System.arraycopy(basePose, offset, attackPose, offset, BoughClips.STRIDE);
            }
        }
        if (dragWeight > 0 && (action == null || action.isHand())) {
            // Upright punches can animate the whole body while the equipped hammer still drags behind it.
            tailAim.dragHammer(motion.hammer, delta, fullBody ? attackPose : basePose);
        }
        if (blocking && strike != null && !fullBody) {
            // Apply the planted V3 brace relative to the running, swimming or airborne gait.
            float hold = 1f - smooth((attackTime - .78f) / .22f);
            for (int i = 0; i < bones.length; i++) {
                int offset = i * BoughClips.STRIDE;
                if (boneLayers[i] == TAIL) blendBone(basePose, attackPose, attackPose, offset, hold);
                else strike.overlayOnGait(basePose, attackPose, offset);
            }
        }
        if (action != null && action.isTailStrike()) {
            tailAim.apply(p, delta, attackTime, action, motion.sweepPitch, fullBody ? attackPose : basePose, attackPose);
        }
        if (action == null && motion.work != null && feral && !curled && !transforming && !p.isSleeping()) {
            motion.work.apply(now, base.equals("idle_ctrl") && !motion.jump.airborne(), names, basePose, attackPose);
        }
        for (int i = 0; i < bones.length; i++) {
            int offset = i * BoughClips.STRIDE;
            Transition layer = motion.layers[boneLayers[i]];
            if (layer.changed) {
                // Snapshot the displayed result, including any interrupted transition.
                System.arraycopy(motion.pose, offset, motion.previous, offset, BoughClips.STRIDE);
            }
            float[] target = layer.playingAction ? attackPose : basePose;
            blendBone(motion.previous, target, motion.pose, offset, layer.blend);
            if (bones[i] != null) applyPose(bones[i], detachedStrike ? basePose : motion.pose, offset);
        }
        if (blocking && motion.parry != null) {
            motion.parry.prepare(p, delta);
            motion.parry.sampledTime = now;
            motion.parry.sampledPhase = motion.parry.phase(now);
            tailAim.fitParry(motion.pose, strike, motion.parry, motion.parry.sampledPhase);
            float blend = motion.parry.redirectBlend(now);
            for (int i = 0; i < bones.length; i++) {
                if (boneLayers[i] != TAIL || bones[i] == null) continue;
                int offset = i * BoughClips.STRIDE;
                if (motion.parry.previousTail != null && blend < 1)
                    blendBone(motion.parry.previousTail, motion.pose, motion.pose, offset, blend);
                applyPose(bones[i], motion.pose, offset);
            }
            if (blend >= 1) motion.parry.previousTail = null;
            motion.parry.recordBlade(tailAim, motion.parry.sampledPhase);
        }
        // These are render-only offsets. Keep both transition snapshots in their authored pose
        // so a stance change cannot apply the last frame's neck rotation twice.
        Transition bodyLayer = motion.layers[BODY];
        float lookWeight = bodyLayer.playingAction ? (bodyLayer.previousAction ? 0f : 1f - bodyLayer.blend)
                : bodyLayer.previousAction ? bodyLayer.blend : 1f;
        if (transforming) {
            float remaining = StaticParams.TRANSFORM_FX_DURATION_OUT - motion.transformation.arrivalAge(p) - delta;
            lookWeight *= smooth(1f - remaining / 10f);
        }
        if (curled) lookWeight = 0;
        float pitchFraction = 1f;
        if (p.isFallFlying()) {
            float roll = p.getRoll() + delta;
            pitchFraction -= MathHelper.clamp(roll * roll / 100f, 0f, 1f);
        } else if (p.isSwimming()) {
            pitchFraction -= p.getLeaningPitch(delta);
        }
        headLook.apply(motion.currentLook(), p, delta, base, feral,
                pitchFraction, p.isSleeping() ? 0f : lookWeight);
        if (vanillaWeapon) applyWeaponArms(model, renderer);
        sampledPass = cacheable ? renderPass : -1;
        sampledMotion = motion;
        sampledAge = p.age;
        sampledDelta = delta;
        sampledDistance = distance;
        sampledHeadAttachment = null;
        sampledCape = null;
        sampledRevision = motion.revision;
        sampledBase = base;
        sampledFeral = feral;
        sampledVanillaArms = vanillaWeapon;
        sampledFirstPersonTail = firstPersonTail;
        sampledInventory = ClientUtils.isOpenInventoryScreen;
        return socket;
    }

    private void applyHandSwing(FormModel model, PlayerEntity player, float delta) {
        float progress = player.getHandSwingProgress(delta);
        if (progress <= 0) return;
        Hand hand = player.preferredHand == Hand.OFF_HAND ? Hand.OFF_HAND : Hand.MAIN_HAND;
        if (hand == Hand.OFF_HAND && player.getOffHandStack().isEmpty()) return;
        Arm side = hand == Hand.MAIN_HAND ? player.getMainArm() : player.getMainArm().getOpposite();
        // Mining can restart halfway through a vanilla swing. The combo clips rely on full-body turns.
        var swing = CLIPS.get("hand_swing");
        if (swing == null) return;
        // Apply the striking claw's motion relative to its gait; the other claw keeps carrying its item.
        GeoBone shoulders = model.getCachedGeoBone("BipedArms");
        for (GeoBone bone = model.getCachedGeoBone(gripBone(side)); bone != null && bone != shoulders; bone = bone.getParent()) {
            Integer offset = boneOffsets.get(bone);
            if (offset != null) swing.sample(progress * swing.length, basePose, offset, BoughClips.STRIDE, true);
        }
    }

    private void fitSeat(FormModel model, PlayerEntity mount) {
        if (OrcafisBabyForm.is(mount)) {
            // Spread the knees around the broad back while both hands stay planted.
            Integer left = boneOffsets.get(model.getCachedGeoBone("BipedLeftLeg"));
            Integer right = boneOffsets.get(model.getCachedGeoBone("BipedRightLeg"));
            if (left != null && right != null) {
                basePose[left + 2] -= 22f;
                basePose[right + 2] += 22f;
            }
        } else if (FormUtils.isAdultDeer(FormUtils.getCurrentFormId(mount))) {
            // Sit upright behind the antlers. The neck and tail root use inverted binding frames.
            // Offset their pitch so the ride clip keeps its breathing, gaze and tail motion.
            straighten(model, "BipedBody");
            straighten(model, "BipedHead");
            straighten(model, "tail_1");
            // Fold the elbows back to keep the palms on the withers.
            braceArm(model, "BipedLeftArm", -25, -13, -10);
            braceArm(model, "BipedRightArm", -25, 13, 10);
            // The left shoulder owns Arm_Right in the source rig.
            braceArm(model, "Arm_Right", 55, 13, 3);
            braceArm(model, "Arm_Left", 55, -13, -3);
            braceArm(model, "Leg_Hand_Left_main", 20, 24, 16);
            braceArm(model, "Leg_Hand_Right_main", 20, -24, -16);
            fitDeerLeg(model, "BipedLeftLeg", "Leg_Left", 1);
            fitDeerLeg(model, "BipedRightLeg", "Leg_Right", -1);
        }
    }

    private void fitDeerLeg(FormModel model, String thigh, String shin, int side) {
        Integer hip = boneOffsets.get(model.getCachedGeoBone(thigh));
        Integer knee = boneOffsets.get(model.getCachedGeoBone(shin));
        if (hip == null || knee == null) return;
        // Clear the flanks at the hip and keep the lower legs tucked under the knees.
        basePose[hip + 3] += side * 1.5f;
        basePose[hip + 4] += 1.7f;
        basePose[hip] += 20f;
        basePose[hip + 1] -= side * 12f;
        basePose[knee + 1] -= side * 21f;
    }

    private void straighten(FormModel model, String bone) {
        Integer offset = boneOffsets.get(model.getCachedGeoBone(bone));
        if (offset != null) basePose[offset] -= 56f;
    }

    private void braceArm(FormModel model, String bone, float pitch, float yaw, float roll) {
        Integer offset = boneOffsets.get(model.getCachedGeoBone(bone));
        if (offset == null) return;
        basePose[offset] = pitch;
        basePose[offset + 1] = yaw;
        basePose[offset + 2] = roll;
    }

    private static void applyWeaponArms(FormModel model, PlayerEntityRenderer renderer) {
        GeoBone shoulders = model.getCachedGeoBone("BipedArms");
        if (shoulders != null) {
            var parentInverse = FormRenderUtils.computeModelMatrixStack(shoulders).peek().getPositionMatrix().invert(new Matrix4f());
            followVanillaArm(model, renderer, Arm.RIGHT, parentInverse);
            followVanillaArm(model, renderer, Arm.LEFT, parentInverse);
        }
    }

    static void prepareUnrenderedTrail(PlayerEntity player, BoughStingerTrail trail, float delta) {
        Motion motion = PLAYERS.get(player);
        if (motion == null || motion.trail != trail) return;
        float now = player.age + delta;
        if (motion.visibleAction(now) != trail.action) trail.stop(now);
        if (motion.gait.name == null) updateLocomotion(player, motion);
        trail.setPose(null, motion.gait, motion.gait.name.equals("idle_ctrl") && !motion.jump.airborne(), motion.jump);
    }

    public static boolean usesVanillaWeaponArms(LivingEntity entity, EntityModel<?> model) {
        if (!(entity instanceof PlayerEntity player) || !(model instanceof BipedEntityModel<?> biped)
                || player.isSleeping() || !BoughForm.isStanding(player)) return false;
        Motion motion = PLAYERS.get(player);
        if (motion != null && TRANSFORM_FROM_HUMAN.equals(motion.gait.name)) return false;
        return usesVanillaWeaponArm(biped.rightArmPose, player) || usesVanillaWeaponArm(biped.leftArmPose, player);
    }

    private static boolean usesVanillaWeaponArm(ArmPose pose, PlayerEntity player) {
        return switch (pose) {
            case BOW_AND_ARROW -> player.isOnGround() && !player.hasVehicle() && !player.isSwimming() && !player.getAbilities().flying;
            case CROSSBOW_CHARGE, CROSSBOW_HOLD, THROW_SPEAR -> true;
            default -> false;
        };
    }

    public static void alignWeaponShoulders(MatrixStack matrices) {
        // The upright rig's shoulders sit half a pixel lower and 8.5 pixels ahead of the player model.
        matrices.translate(0, 0.5 / 16, -8.5 / 16);
    }

    private static void followVanillaArm(FormModel model, PlayerEntityRenderer renderer, Arm side, Matrix4f parentInverse) {
        boolean right = side == Arm.RIGHT;
        GeoBone arm = model.getCachedGeoBone(right ? "BipedRightArm" : "BipedLeftArm");
        if (arm == null) return;
        // Use the very same player-model transform that vanilla passes to its held-item renderer.
        MatrixStack stack = new MatrixStack();
        alignWeaponShoulders(stack);
        renderer.getModel().setArmAngle(side, stack);
        Matrix4f nativeArm = stack.peek().getPositionMatrix();
        Vector3f pivot = parentInverse.transformPosition(new Vector3f(nativeArm.m30() * 16f,
                24f - nativeArm.m31() * 16f, -nativeArm.m32() * 16f));
        GeoBone parent = arm.getParent();
        arm.updatePosition(arm.getPivotX() - parent.getPivotX() - pivot.x,
                pivot.y - arm.getPivotY() + parent.getPivotY(), pivot.z - arm.getPivotZ() + parent.getPivotZ());
        // Conjugate the vanilla rotation into GeckoLib's Y-up, Z-forward frame, then undo the shoulder parent.
        Matrix4f local = new Matrix4f(parentInverse).scale(1, -1, -1).mul(nativeArm).scale(1, -1, -1);
        float horizontal = (float)Math.hypot(local.m00(), local.m01());
        boolean vertical = horizontal < 1.0e-6f;
        arm.updateRotation((float)(vertical ? Math.atan2(-local.m21(), local.m11()) : Math.atan2(local.m12(), local.m22())),
                (float)Math.atan2(-local.m02(), horizontal), vertical ? 0f : (float)Math.atan2(local.m01(), local.m00()));
        GeoBone elbow = model.getCachedGeoBone(right ? "Arm_Left_Act" : "Arm_Right_Act");
        GeoBone forearm = model.getCachedGeoBone(right ? "Arm_Left" : "Arm_Right");
        if (elbow != null) elbow.updateRotation(0, 0, 0);
        if (forearm != null) forearm.updateRotation(0, 0, 0);
        GeoBone trim = model.getCachedGeoBone(right ? "Leg_Hand_Right_main" : "Leg_Hand_Left_main");
        if (trim != null) {
            var bind = trim.getInitialSnapshot();
            trim.updateRotation(bind.getRotX(), bind.getRotY(), bind.getRotZ());
        }
    }

    private static float smooth(float t) {
        t = MathHelper.clamp(t, 0, 1);
        return t * t * (3f - 2f * t);
    }

    static void blendBone(float[] from, float[] target, float[] out, int offset, float weight) {
        if (weight >= 1f) {
            System.arraycopy(target, offset, out, offset, BoughClips.STRIDE);
            return;
        }
        for (int channel = 0; channel < BoughClips.STRIDE; channel++) {
            int i = offset + channel;
            float difference = target[i] - from[i];
            out[i] = from[i] + weight * (channel < 3 ? MathHelper.wrapDegrees(difference) : difference);
        }
    }

    static void readJointAngles(Quaternionf local, Matrix3f rotation, Vector3f out) {
        // Matrix decomposition retains the inverted binding frames in the JOML shipped by 1.20.1.
        local.normalize().get(rotation);
        double horizontal = Math.hypot(rotation.m00(), rotation.m01());
        double cosZ = horizontal > 1e-6 ? rotation.m00() / horizontal : 1;
        double sinZ = horizontal > 1e-6 ? rotation.m01() / horizontal : 0;
        // Undo Z first so extracting X still has unit-length inputs when Y approaches +/-90°.
        out.set((float) Math.atan2(sinZ * rotation.m20() - cosZ * rotation.m21(),
                        cosZ * rotation.m11() - sinZ * rotation.m10()),
                (float) Math.atan2(-rotation.m02(), horizontal), (float) Math.atan2(sinZ, cosZ));
    }

    static void applyPose(GeoBone bone, float[] values, int offset) {
        var bind = bone.getInitialSnapshot();
        bone.updateRotation(bind.getRotX() - values[offset] * MathHelper.RADIANS_PER_DEGREE,
                bind.getRotY() - values[offset + 1] * MathHelper.RADIANS_PER_DEGREE,
                bind.getRotZ() + values[offset + 2] * MathHelper.RADIANS_PER_DEGREE);
        bone.updatePosition(values[offset + 3], values[offset + 4], values[offset + 5]);
        bone.updateScale(values[offset + 6], values[offset + 7], values[offset + 8]);
    }

    @Override
    public GeoBone processAnimationFirstPerson(GeoBone bone, FormRenderer form, FormModel model,
                                                PlayerEntityRenderer renderer, PlayerEntity player, ModelPart arm, ModelPart sleeve) {
        if (BoughStance.isFeral(player)) return null;
        float delta = MinecraftClient.getInstance().getTickDelta();
        pose(form, model, renderer, player, player.limbAnimator.getSpeed(delta), delta, null, true);
        boolean right = arm == renderer.getModel().rightArm;
        GeoBone hand = model.getCachedGeoBone(right ? "BipedRightArm" : "BipedLeftArm");
        if (hand == null) return null;
        savedArmRotation.set(hand.getRotX(), hand.getRotY(), hand.getRotZ());
        savedArmPosition.set(hand.getPosX(), hand.getPosY(), hand.getPosZ());
        // SSC renders the first-person arm without its parents. Retain the BB shoulder's
        // orientation and move that subtree to the corresponding vanilla shoulder pivot.
        Quaternionf rotation = FormRenderUtils.computeModelMatrixStack(hand).peek().getPositionMatrix()
                .getUnnormalizedRotation(new Quaternionf()).normalize();
        Vector3f angles = rotation.getEulerAnglesZYX(new Vector3f());
        hand.updateRotation(angles.x, angles.y, angles.z);
        hand.updatePosition(hand.getPivotX() - (right ? -5 : 5), 22 - hand.getPivotY(), -hand.getPivotZ());
        return hand;
    }

    @Override
    public GeoBone afterRenderFirstPerson(GeoBone bone, FormRenderer form, FormModel model,
                                          PlayerEntityRenderer renderer, PlayerEntity player, ModelPart arm, ModelPart sleeve) {
        if (bone != null) {
            bone.updateRotation(savedArmRotation.x, savedArmRotation.y, savedArmRotation.z);
            bone.updatePosition(savedArmPosition.x, savedArmPosition.y, savedArmPosition.z);
        }
        return bone;
    }
}
