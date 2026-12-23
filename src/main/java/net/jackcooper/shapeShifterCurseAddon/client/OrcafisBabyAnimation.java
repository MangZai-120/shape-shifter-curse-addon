package net.jackcooper.shapeShifterCurseAddon.client;

import com.google.common.collect.MapMaker;
import com.google.gson.JsonObject;
import java.util.Map;
import net.fabricmc.fabric.api.event.player.AttackBlockCallback;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.resource.ResourceManagerHelper;
import net.fabricmc.fabric.api.resource.SimpleSynchronousResourceReloadListener;
import net.jackcooper.shapeShifterCurseAddon.ability.OrcafisBabySkills;
import net.jackcooper.shapeShifterCurseAddon.forms.OrcafisBabyForm;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.model.ModelPart;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.PlayerEntityRenderer;
import net.minecraft.client.render.entity.model.BipedEntityModel;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.resource.ResourceManager;
import net.minecraft.resource.ResourceType;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RotationAxis;
import net.minecraft.util.math.RotationAxis;
import net.minecraft.util.math.Vec3d;
import net.onixary.shapeShifterCurseFabric.render.form_render.FormModel;
import net.onixary.shapeShifterCurseFabric.render.form_render.FormRenderer;
import net.onixary.shapeShifterCurseFabric.render.form_render.FormRenderUtils;
import net.onixary.shapeShifterCurseFabric.render.form_render.IModelAnimationSystem;
import net.onixary.shapeShifterCurseFabric.render.form_render.IModifyHead_MAS;
import net.onixary.shapeShifterCurseFabric.render.form_render.LongNeckRenderUtils;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.cache.object.GeoBone;
import virtuoel.pehkui.util.ScaleUtils;

/** 幼年蛇鲸龙。骨骼属模型，动作时钟和过渡属玩家。 */
public final class OrcafisBabyAnimation implements IModelAnimationSystem, IModifyHead_MAS {
    static final Identifier RESOURCE = new Identifier("ssc_addon", "animations/orcafis_baby.animation.json");
    private static final Identifier ORIGIN = new Identifier("origins", "origin");
    private static final Identifier MODEL = new Identifier("ssc_addon", "form_orcafis_baby");
    private static final Map<PlayerEntity, OrcafisBabyMotion> MOTIONS = new MapMaker().weakKeys().makeMap();
    static final float MODEL_SCALE = 15f / 16;
    private static final float PIXEL = MODEL_SCALE / 16;
    private static BoughClips.Library library;

    private BakedGeoModel model;
    private BoughClips.Library bound;
    private OrcafisBabyRig rig;
    private GeoBone hiddenNeck;
    private final OrcafisFirstPersonNeck firstPersonNeck = new OrcafisFirstPersonNeck();
    private final Vector3f headRotation = new Vector3f();

    public static void register() {
        ResourceManagerHelper.get(ResourceType.CLIENT_RESOURCES).registerReloadListener(new SimpleSynchronousResourceReloadListener() {
            @Override public Identifier getFabricId() { return RESOURCE; }

            @Override public void reload(ResourceManager manager) {
                library = BoughClips.load(manager, RESOURCE);
                MOTIONS.clear();
            }
        });
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> MOTIONS.clear());
        ClientPlayNetworking.registerGlobalReceiver(OrcafisBabySkills.PLACE, (client, handler, buf, sender) -> {
            int id = buf.readVarInt();
            Hand hand = buf.readEnumConstant(Hand.class);
            Item item = Item.byRawId(buf.readVarInt());
            BlockPos pos = buf.readBlockPos();
            client.execute(() -> {
                if (client.getNetworkHandler() != handler || client.world == null
                        || !(client.world.getEntityById(id) instanceof PlayerEntity player)
                        || !OrcafisBabyForm.is(player)) return;
                motion(player).place(player, hand, item, pos, client.getTickDelta());
            });
        });
        AttackBlockCallback.EVENT.register((player, world, hand, pos, face) -> {
            if (world.isClient && hand == Hand.MAIN_HAND && !player.isSpectator())
                observeMining(player, true, false);
            return ActionResult.PASS;
        });
        FormRenderUtils.register_MAS(OrcafisBabyForm.ID, OrcafisBabyAnimation::new);
    }

    private static OrcafisBabyMotion motion(PlayerEntity player) {
        return MOTIONS.computeIfAbsent(player, ignored -> new OrcafisBabyMotion(library));
    }

    /** Normal mining has crack packets. A one-hit break only needs a single stroke. */
    public static boolean observeMining(PlayerEntity player, boolean mining, boolean cracks) {
        if (!OrcafisBabyForm.is(player)) return false;
        OrcafisBabyMotion state = motion(player);
        if (cracks) state.remoteMining = mining;
        if (mining) state.dig(player.age);
        return true;
    }

    public static void orientMouthItem(PlayerEntity player, MatrixStack matrices) {
        OrcafisBabyMotion motion = MOTIONS.get(player);
        float grip = motion == null ? 0 : motion.grip;
        float stroke = motion == null ? 0 : motion.stroke;
        // SSC's familiar uses GROUND at 1.25x. Here the origin is already between the
        // jaws, with +Y up and -Z out of the snout. Let the head carry the item throughout placement.
        matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(-90 + 107 * grip - 37 * stroke));
        if (grip > 0) {
            matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(82 * grip));
            matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(-45 * grip));
        }
        float scale = 1.25f + .20f * grip;
        matrices.scale(scale, scale, scale);
        matrices.translate(.145f * grip, -.10f + .1225f * grip, 0);
    }

    public static @Nullable OrcafisPlacement placement(PlayerEntity player, Hand hand) {
        var state = MOTIONS.get(player);
        if (state == null || state.placement == null || state.placement.hand != hand
                || !OrcafisBabyForm.is(player)) return null;
        return state.placement;
    }

    public static @Nullable OrcafisPlacement firstPersonPlacement(PlayerEntity player, Hand hand, float delta) {
        var state = MOTIONS.get(player);
        if (state == null || state.placement == null || state.placement.hand != hand
                || !OrcafisBabyForm.is(player)) return null;
        state.firstPersonWork(player, delta);
        return state.placement;
    }

    private static final String[] RIGHT_FIN = {"right_arm_front", "right_arm_2_front", "right_arm_3_front"};
    private static final String[] LEFT_FIN = {"left_arm_front", "left_arm_2_front", "left_arm_3_front"};

    /** SSC hides human arms on this rig. Show the working fin during empty-handed mining. */
    public static boolean drawWorkingFin(AbstractClientPlayerEntity player, Hand hand, float delta, MatrixStack matrices,
                                        VertexConsumerProvider buffers, int light) {
        var state = MOTIONS.get(player);
        if (state == null || hand != Hand.MAIN_HAND || state.placement != null
                || !OrcafisBabyForm.is(player) || player.isInvisible()
                || LongNeckRenderUtils.isFirstPersonModelActiveForSelf(player)) return false;
        state.firstPersonWork(player, delta);
        if (state.finReach == 0) return false;
        var form = FormRenderUtils.getFormRenderer(ORIGIN, MODEL);
        if (form == null) return false;
        float side = Math.signum(state.finReach);
        float reach = Math.abs(state.finReach);
        matrices.push();
        form.setPlayer(player, "slim".equals(player.getModel()));
        try {
            var texture = form.realModel.getTextureResource(form.realAnimatable);
            var consumer = buffers.getBuffer(RenderLayer.getEntityCutoutNoCull(texture));
            matrices.translate(side * (.61f - reach * .13f), -.74f + .19f * reach, -.21f - .15f * reach);
            matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(side * (153 - 16 * reach)));
            matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(side * (19 + 27 * reach - 11 * state.stroke)));
            matrices.scale(.36f, .36f, .36f);
            matrices.translate(-side * 8.5f / 16, -3f / 16, 3f / 16);
            for (String name : side > 0 ? RIGHT_FIN : LEFT_FIN) {
                var bone = form.realModel.getCachedGeoBone(name);
                if (bone != null) form.renderCubesOfBone(matrices, bone, consumer, light, OverlayTexture.DEFAULT_UV, 1, 1, 1, 1);
            }
        } finally {
            form.clearPlayer();
            matrices.pop();
        }
        return true;
    }

    @Override public void loadConfig(@Nullable JsonObject config) {}

    private void sample(PlayerEntity player, FormModel form, float delta, boolean bodyPass) {
        BakedGeoModel baked = form.getBakedModel(form.getModelResource(false));
        if (model != baked || bound != library) {
            rig = new OrcafisBabyRig(baked, library);
            bound = library;
            model = baked;
        }
        OrcafisBabyMotion motion = motion(player);
        motion.sample(player, delta);
        rig.apply(motion, bodyPass, motion.placement != null && LongNeckRenderUtils.isFirstPersonModelActiveForSelf(player));
    }

    @Override
    public void processAnimation(FormRenderer form, FormModel model, PlayerEntityRenderer renderer,
                                 PlayerEntity player, float limb, float speed, float delta,
                                 float progress, float yaw, float pitch) {
        sample(player, model, delta, true);
    }

    @Override
    public void beforeRender(FormRenderer form, FormModel model, PlayerEntityRenderer renderer, PlayerEntity player,
                             MatrixStack matrices, VertexConsumerProvider buffers, int light, float limb,
                             float speed, float delta, float progress, float yaw, float pitch) {
        if (!LongNeckRenderUtils.isFirstPersonModelActiveForSelf(player)) return;
        // Keep the original broad first segment and its joint with the chest.
        GeoBone neck = model.getCachedGeoBone("neck_2_back");
        if (neck != null && !neck.isHidden()) {
            hiddenNeck = neck;
            neck.setHidden(true);
        }
    }

    @Override
    public void afterRender(FormRenderer form, FormModel model, PlayerEntityRenderer renderer, PlayerEntity player,
                            MatrixStack matrices, VertexConsumerProvider buffers, int light, float limb,
                            float speed, float delta, float progress, float yaw, float pitch) {
        if (hiddenNeck != null) {
            hiddenNeck.setHidden(false);
            hiddenNeck = null;
            firstPersonNeck.draw(form, rig, player, matrices, buffers, light, delta);
        } else {
            OrcafisPlacement place = motion(player).placement;
            if (place != null && !LongNeckRenderUtils.isFirstPersonModelActiveForSelf(player))
                place.draw(rig, player, matrices, buffers, light);
        }
    }

    @Override
    public @Nullable GeoBone processAnimationFirstPerson(@Nullable GeoBone bone, FormRenderer form, FormModel model,
                                                         PlayerEntityRenderer renderer, PlayerEntity player,
                                                         ModelPart arm, ModelPart sleeve) {
        // SSC 的兽形视角负责嘴持物品，不再渲染独立人手。
        return null;
    }

    @Override
    public void modifyHeadPart(PlayerEntity player, BipedEntityModel<?> biped, FormModel form) {
        if (LongNeckRenderUtils.isFirstPersonModelActiveForSelf(player)) return;
        sample(player, form, MinecraftClient.getInstance().getTickDelta(), false);
        Matrix4f head = rig.attachment("Head");
        if (head == null) return;
        head.getEulerAnglesZYX(headRotation);
        biped.getHead().setPivot(head.m30(), 24f - head.m31(), -head.m32());
        biped.getHead().setAngles(headRotation.x, -headRotation.y, -headRotation.z);
    }

    /** 只读借用当前帧的像素矩阵，避免每件盔甲重复采样整个骨架。 */
    public static @Nullable Matrix4f attachment(PlayerEntity player, float delta, String bone) {
        var forms = FormRenderUtils.formRendererRegistry.get(ORIGIN);
        FormRenderer form = forms == null ? null : forms.get(MODEL);
        if (form == null || !(form.realModel.AnimationSystem instanceof OrcafisBabyAnimation animation)) return null;
        animation.sample(player, form.realModel, delta, false);
        return animation.rig.attachment(bone);
    }

    /** FERAL 模型的游动与滑翔已经水平展开，只叠加俯仰。 */
    public static float travelPitch(PlayerEntity player, float delta) {
        if (OrcafisBabyMotion.crawling(player) || player.isTouchingWater()) return 0;
        float fraction;
        if (player.isFallFlying()) {
            float age = player.getRoll() + delta;
            fraction = Math.min(1, age * age / 100f);
        } else fraction = player.getLeaningPitch(delta);
        return fraction * player.getPitch(delta);
    }

    private static Vec3d worldPoint(PlayerEntity player, float delta, Vector3f point) {
        float width = ScaleUtils.getModelWidthScale(player, delta) * PIXEL;
        point.mul(width, ScaleUtils.getModelHeightScale(player, delta) * PIXEL, width);
        point.rotateX(travelPitch(player, delta) * MathHelper.RADIANS_PER_DEGREE);
        point.rotateY(-MathHelper.lerpAngleDegrees(delta, player.prevBodyYaw, player.bodyYaw) * MathHelper.RADIANS_PER_DEGREE);
        // SSC 的 FERAL 渲染器已经取消原版潜行的整体下沉，挂点只随骨骼移动。
        return player.getLerpedPos(delta).add(point.x, point.y, point.z);
    }

    public static Vec3d mouth(PlayerEntity player, float delta) {
        Matrix4f head = attachment(player, delta, "Head");
        Matrix4f jaw = attachment(player, delta, "mouth");
        if (head == null || jaw == null) return player.getEyePos();
        return worldPoint(player, delta, muzzle(head, jaw));
    }

    public static Vector3f muzzle(Matrix4f head, Matrix4f jaw) {
        Vector3f upper = head.transformPosition(0, -4, -12, new Vector3f());
        return upper.lerp(jaw.transformPosition(0, -1, -8, new Vector3f()), .5f);
    }

    /** Lower front edge of the chest, in the same pose as the flipper contacts. */
    static Vec3d bow(PlayerEntity player) {
        Matrix4f chest = attachment(player, 0, "upbody");
        if (chest == null) return player.getLerpedPos(0);
        return worldPoint(player, 0, chest.transformPosition(1, -6.8f, -16, new Vector3f()));
    }

    /** Sample the loaded edge of the front flipper on the same tick as its ground trail. */
    static Vec3d paddle(PlayerEntity player, boolean left) {
        Matrix4f blade = attachment(player, 0, left ? "left_arm_2_front" : "right_arm_2_front");
        if (blade == null) return player.getPos();
        return worldPoint(player, 0, blade.transformPosition(left ? -5 : 5, -2, 4.5f, new Vector3f()));
    }

    public static Vec3d tailTip(PlayerEntity player, float delta) {
        Matrix4f tail = attachment(player, delta, "tail_4");
        if (tail == null) return player.getLerpedPos(delta);
        return worldPoint(player, delta, tail.transformPosition(0, 0, 19, new Vector3f()));
    }

    public static BoughAnimation.CapePose capePose(AbstractClientPlayerEntity player) {
        float delta = MinecraftClient.getInstance().getTickDelta();
        Matrix4f back = attachment(player, delta, "upbody");
        if (back == null) return new BoughAnimation.CapePose(new Vec3d(0, .375, 0), 90);
        Vector3f top = back.transformPosition(1, 9.6f, -13, new Vector3f());
        Vec3d anchor = new Vec3d(0, (24 - top.y) / 16, -top.z / 16);
        float incline = (float)Math.toDegrees(Math.asin(MathHelper.clamp(back.m21(), -1f, 1f)));
        return new BoughAnimation.CapePose(anchor, 90 + incline - (player.isInSneakingPose() ? 25 : 0));
    }

    public static Vec3d riderOffset(PlayerEntity rider, PlayerEntity mount, float delta) {
        Matrix4f back = attachment(mount, delta, "upbody");
        if (back == null) return Vec3d.ZERO;
        OrcafisSeat seat = OrcafisSeat.forRider(rider);
        // The rotated chest cube spans local Z -16..0 and its upper face is at Y 9.2.
        Vec3d contact = worldPoint(mount, delta, back.transformPosition(1, 9.2f, -seat.backPixels, new Vector3f()));
        float yaw = MathHelper.lerpAngleDegrees(delta, mount.prevBodyYaw, mount.bodyYaw) * MathHelper.RADIANS_PER_DEGREE;
        float forward = seat.forward * ScaleUtils.getModelWidthScale(rider, delta);
        float height = seat.height * ScaleUtils.getModelHeightScale(rider, delta);
        return contact.subtract(rider.getLerpedPos(delta))
                .add(MathHelper.sin(yaw) * forward, -height, -MathHelper.cos(yaw) * forward);
    }

    /** Tilt long quadrupeds around the paws. A full tilt would lift their noses on steep strokes. */
    public static void alignRider(PlayerEntity rider, PlayerEntity mount, MatrixStack matrices, float delta) {
        OrcafisSeat seat = OrcafisSeat.forRider(rider);
        if (seat != OrcafisSeat.DEER && seat != OrcafisSeat.WOLF
                && seat != OrcafisSeat.OCELOT && seat != OrcafisSeat.PAWS) return;
        Matrix4f back = attachment(mount, delta, "upbody");
        if (back == null) return;
        float pitch = .55f * (float)Math.asin(MathHelper.clamp(back.m21(), -.5f, .5f));
        float yaw = MathHelper.lerpAngleDegrees(delta, mount.prevBodyYaw, mount.bodyYaw);
        // Pehkui has already scaled this matrix, so the support point is in rider model units.
        matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-yaw));
        matrices.translate(0, seat.height, seat.forward);
        matrices.multiply(RotationAxis.POSITIVE_X.rotation(pitch));
        matrices.translate(0, -seat.height, -seat.forward);
        matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(yaw));
    }
}
