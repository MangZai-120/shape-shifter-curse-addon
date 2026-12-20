package net.jackcooper.shapeShifterCurseAddon.client;

import com.google.common.collect.MapMaker;
import com.google.gson.JsonObject;
import java.util.Map;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.resource.ResourceManagerHelper;
import net.fabricmc.fabric.api.resource.SimpleSynchronousResourceReloadListener;
import net.jackcooper.shapeShifterCurseAddon.forms.OrcafisBabyForm;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.model.ModelPart;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.PlayerEntityRenderer;
import net.minecraft.client.render.entity.model.BipedEntityModel;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.resource.ResourceManager;
import net.minecraft.resource.ResourceType;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;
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
    public static final float SCALE = .5f;
    private static final float PIXEL = SCALE * .9375f / 16f;
    private static BoughClips.Library library;

    private BakedGeoModel model;
    private BoughClips.Library bound;
    private OrcafisBabyRig rig;
    private GeoBone hiddenNeck;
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
        FormRenderUtils.register_MAS(OrcafisBabyForm.ID, OrcafisBabyAnimation::new);
    }

    private static OrcafisBabyMotion motion(PlayerEntity player) {
        return MOTIONS.computeIfAbsent(player, ignored -> new OrcafisBabyMotion(library));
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
        rig.apply(motion, bodyPass);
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
        GeoBone neck = model.getCachedGeoBone("allhead");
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
        if (OrcafisBabyMotion.crawling(player)) return 0;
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
        // 鞍点在前胸甲的后缘，为回弯的长颈与骑乘者的头部留出空间。
        Vec3d seat = worldPoint(mount, delta, back.transformPosition(1, 10, 0, new Vector3f()));
        // 仅校正视觉坐点，服务端骑乘位置与碰撞始终使用原来的物理坐标。
        float hip = .9375f * .75f * ScaleUtils.getModelHeightScale(rider, delta);
        return seat.subtract(rider.getLerpedPos(delta)).add(0, -hip, 0);
    }
}
