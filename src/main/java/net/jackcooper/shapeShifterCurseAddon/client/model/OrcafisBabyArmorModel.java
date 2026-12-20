package net.jackcooper.shapeShifterCurseAddon.client.model;

import java.util.EnumSet;
import net.jackcooper.shapeShifterCurseAddon.client.OrcafisBabyAnimation;
import net.minecraft.client.model.Dilation;
import net.minecraft.client.model.ModelPart;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.entity.model.BipedEntityModel;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RotationAxis;
import net.onixary.shapeShifterCurseFabric.render.form_render.LongNeckRenderUtils;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** 幼鲸的甲片使用原版盔甲图集。几何只负责贴合，染色、镶饰和附魔仍走原版绘制。 */
public final class OrcafisBabyArmorModel extends BipedEntityModel<LivingEntity> {
    private static final Plate[] EMPTY = {};
    private final Plate[] helmet = {
            // 留出眼睛、下颌和头鳍，让张口与吐舌不受头盔动作影响。
            new Plate(head, "Head", Skin.HELMET, 0, .4f, -5.9f, 9.15f, 4.3f, 12.7f, 0, 180)
    };
    private final Plate[] chest = {
            new Plate(body, "upbody", Skin.TORSO, 1, 1.2f, -8, 20, 17, 17, 90, 0),
            fin(rightArm, "right_arm_front", Skin.ARM, 1, 4.5f, .5f, 5.5f, 11.8f, 9.4f, 6.8f),
            fin(leftArm, "left_arm_front", Skin.ARM, -1, 4.5f, .5f, 5.5f, 11.8f, 9.4f, 6.8f)
    };
    private final Plate[] leggings = {
            new Plate(body, "tail_1", Skin.TORSO, -1, -.5f, 5, 15.8f, 16.8f, 13.8f, 90, 0),
            fin(rightLeg, "right_leg_1_front", Skin.LEG, 1, 6, 0, 4, 8.65f, 12.65f, 5.65f),
            fin(leftLeg, "left_leg_1_front", Skin.LEG, -1, 6, 0, 4, 8.65f, 12.65f, 5.65f)
    };
    private final Plate[] boots = {
            fin(rightLeg, "right_leg_2_front", Skin.LEG, 1, 1.8f, 0, 3, 6.7f, 10, 4.7f),
            fin(leftLeg, "left_leg_2_front", Skin.LEG, -1, 1.8f, 0, 3, 6.7f, 10, 4.7f)
    };
    private Plate[] visible = EMPTY;

    public OrcafisBabyArmorModel() {
        super(BipedEntityModel.getModelData(Dilation.NONE, 0).getRoot().createPart(64, 32));
    }

    public void fit(PlayerEntity player, EquipmentSlot slot, float delta) {
        visible = switch (slot) {
            case HEAD -> LongNeckRenderUtils.isFirstPersonModelActiveForSelf(player) ? EMPTY : helmet;
            case CHEST -> chest;
            case LEGS -> leggings;
            case FEET -> boots;
            default -> EMPTY;
        };
        for (Plate plate : visible) plate.follow(player, delta);
    }

    @Override
    public void render(MatrixStack matrices, VertexConsumer out, int light, int overlay,
                       float red, float green, float blue, float alpha) {
        if (visible.length == 0) return;
        matrices.push();
        matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(180));
        matrices.translate(0, -1.5, 0);
        for (Plate plate : visible) {
            // 保留原版按部件隐藏装备的结果，包含其他渲染层设置的可见性。
            if (!plate.attached || !plate.part.visible || plate.part.hidden) continue;
            matrices.push();
            matrices.translate(plate.center.x / 16f, plate.center.y / 16f, plate.center.z / 16f);
            matrices.multiply(plate.pose);
            plate.cube.renderCuboid(matrices.peek(), out, light, overlay, red, green, blue, alpha);
            matrices.pop();
        }
        matrices.pop();
    }

    // 标准 64×32 盔甲 UV。护腿使用第二层，靴子则使用第一层的下段。
    private enum Skin {
        HELMET(0, 0, 8, 8, 8),
        TORSO(16, 16, 8, 12, 4),
        ARM(40, 16, 4, 5, 4),  // 只取肩甲的五行，前鳍外侧保留原来的折叠关节。
        LEG(0, 16, 4, 12, 4);

        private final int u, v, width, height, depth;

        Skin(int u, int v, int width, int height, int depth) {
            this.u = u;
            this.v = v;
            this.width = width;
            this.height = height;
            this.depth = depth;
        }

        ModelPart.Cuboid plate(float width, float height, float depth, boolean mirror) {
            // 扩展甲片的实际顶点，保持图集上的原始像素范围。
            return new ModelPart.Cuboid(u, v, -this.width / 2f, -this.height / 2f, -this.depth / 2f,
                    this.width, this.height, this.depth, (width - this.width) / 2f,
                    (height - this.height) / 2f, (depth - this.depth) / 2f, mirror, 64, 32,
                    EnumSet.allOf(Direction.class));
        }
    }

    private static Plate fin(ModelPart part, String bone, Skin skin, int side, float x, float y, float z,
                             float span, float length, float thickness) {
        // 甲片的长边沿鳍的局部 X 轴。脚部贴图只在下半段不透明，让脚掌从末节向内包覆。
        return new Plate(part, bone, skin, side * x, y, z, span, length, thickness, 90, -side * 90);
    }

    private static final class Plate {
        final ModelPart part;
        final String bone;
        final ModelPart.Cuboid cube;
        final Vector3f offset, center = new Vector3f();
        final Quaternionf orientation, pose = new Quaternionf();
        boolean attached;

        Plate(ModelPart part, String bone, Skin skin, float x, float y, float z, float width, float height, float depth,
              float pitch, float roll) {
            this.part = part;
            this.bone = bone;
            this.offset = new Vector3f(x, y, z);
            this.orientation = new Quaternionf().rotationX(pitch * MathHelper.RADIANS_PER_DEGREE)
                    .rotateZ(roll * MathHelper.RADIANS_PER_DEGREE);
            this.cube = skin.plate(width, height, depth, roll == 90);
        }

        void follow(PlayerEntity player, float delta) {
            var frame = OrcafisBabyAnimation.attachment(player, delta, bone);
            attached = frame != null;
            if (!attached) return;
            frame.transformPosition(offset, center);
            frame.getUnnormalizedRotation(pose).normalize().mul(orientation);
        }
    }
}
