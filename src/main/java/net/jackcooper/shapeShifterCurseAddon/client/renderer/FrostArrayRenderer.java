package net.jackcooper.shapeShifterCurseAddon.client.renderer;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.jackcooper.shapeShifterCurseAddon.entity.FrostArrayEntity;
import net.jackcooper.shapeShifterCurseAddon.entity.FrostThornEntity;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.EntityRenderer;
import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.client.render.item.ItemRenderer;
import net.minecraft.client.render.model.json.ModelTransformationMode;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RotationAxis;
import net.minecraft.util.math.Vec3d;
import net.jackcooper.shapeShifterCurseAddon.SscAddon;

/**
 * 寒棘狐「凝棘」的像素雪花阵位于头顶。法阵与瞄准方向垂直，中央冰锥指向同一个瞄准点。
 */
@Environment(EnvType.CLIENT)
public class FrostArrayRenderer extends EntityRenderer<FrostArrayEntity> {

	private final ItemRenderer itemRenderer;
	/** 只读渲染栈在注册完成后的渲染器构造期创建，不触发物品的提前静态初始化。 */
	private final ItemStack previewThorn;

	public FrostArrayRenderer(EntityRendererFactory.Context ctx) {
		super(ctx);
		this.itemRenderer = ctx.getItemRenderer();
		this.previewThorn = new ItemStack(SscAddon.FROST_THORN);
		this.previewThorn.getOrCreateNbt().putInt("CustomModelData", 1);
	}

	@Override
	public void render(FrostArrayEntity entity, float yaw, float tickDelta, MatrixStack matrices,
			VertexConsumerProvider vcp, int light) {
		Entity owner = entity.getWorld().getEntityById(entity.getTrackedOwnerId());
		if (!(owner instanceof LivingEntity living)) return;

		Vec3d offset = entity.aimOffset(tickDelta);
		if (offset.lengthSquared() == 0) return;
		float oyaw = (float) Math.toDegrees(Math.atan2(-offset.x, offset.z));
		float opitch = (float) Math.toDegrees(Math.atan2(-offset.y, offset.horizontalLength()));
		double ex = MathHelper.lerp(tickDelta, entity.prevX, entity.getX());
		double ey = MathHelper.lerp(tickDelta, entity.prevY, entity.getY());
		double ez = MathHelper.lerp(tickDelta, entity.prevZ, entity.getZ());
		// 法阵位置 = 头顶正上方环绕位（与服务端 FrostSpikeManager.forgeFocus 严格同点：
		// 粒子汇聚中心/冰锥发射点都在这里，保证「合成位置 == 实际出生位置」）
		Vec3d hp = FrostThornEntity.hoverTarget(living, 0);

		matrices.push();
		matrices.translate(hp.x - ex, hp.y - ey, hp.z - ez);
		// 法阵沿服务端同步的射线转向。
		matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-oyaw));
		matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(opitch));

		float age = entity.age + tickDelta;
		// 青蓝雪花法阵（发光双面无光照层，任意角度可见）
		float visibility = SpellSprites.fade(age / 5);
		SpellSprites.upright(SpellSprites.circles(vcp), matrices, hp, SpellSprites.SNOW, .5f, age * .02f, visibility);
		ArrayAfterglow.remember(entity, 0, hp, -oyaw, opitch, .5f, age, visibility, tickDelta);
		matrices.pop(); // 撤掉法阵的 translate+旋转：中央冰锥要在未旋转空间里独立定向（否则朝向被叠加两次）

		// 中央冰锥：姿态与 FrostThornEntityRenderer 完全同公式（所见即所得）。
		// 朝向 = 未来飞行方向（头顶→方框瞄准点的直线，发射时实体的初始速度方向），
		// 发射瞬间实体出现的位置/朝向/缩放与此处预览完全一致——消除「先旋转再飞」的姿态跳变。
		Vec3d eye = living.getEyePos();
		Vec3d aim = eye.add(offset);
		Vec3d fly = aim.subtract(hp).normalize();
		double horiz = Math.sqrt(fly.x * fly.x + fly.z * fly.z);
		float flyYaw = (float) (Math.atan2(-fly.x, fly.z) * (180.0 / Math.PI));
		float flyPitch = (float) (Math.atan2(-fly.y, horiz) * (180.0 / Math.PI));
		matrices.push();
		matrices.translate(hp.x - ex, hp.y - ey, hp.z - ez); // 重新平移到头顶（上面 pop 已撤掉法阵的 translate）
		float ts = 0.25f * (1.0f + 1.0f * entity.getLevel()); // 每合成一个冰锥 +100% 大小（同实体渲染器）
		matrices.scale(ts, ts, ts);
		matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-flyYaw + 180.0F)); // 模型尖朝 -Z → 转到飞行方向（同实体公式）
		matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(-flyPitch));
		// 模型中心补偿（同 FrostThornEntityRenderer：模型中心在网格 (1.5,0.5,3)）
		matrices.translate((8.0 - 1.5) / 16.0, (8.0 - 0.5) / 16.0, (8.0 - 3.0) / 16.0);
		this.itemRenderer.renderItem(this.previewThorn, ModelTransformationMode.GROUND, 0xF000F0, OverlayTexture.DEFAULT_UV,
				matrices, vcp, entity.getWorld(), entity.getId());
		matrices.pop();

		super.render(entity, yaw, tickDelta, matrices, vcp, light);
	}

	@Override
	public Identifier getTexture(FrostArrayEntity entity) {
		return SpellSprites.CIRCLES;
	}
}
