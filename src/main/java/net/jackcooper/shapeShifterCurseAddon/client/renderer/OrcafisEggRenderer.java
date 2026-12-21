package net.jackcooper.shapeShifterCurseAddon.client.renderer;

import net.jackcooper.shapeShifterCurseAddon.ability.OrcafisIncubation;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.model.ModelData;
import net.minecraft.client.model.ModelPart;
import net.minecraft.client.model.ModelPartBuilder;
import net.minecraft.client.model.ModelTransform;
import net.minecraft.client.model.TexturedModelData;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RotationAxis;
import net.onixary.shapeShifterCurseFabric.render.form_render.LongNeckRenderUtils;

/** The three supplied egg models share one roll axis. Box UVs are in the original texture atlases. */
public final class OrcafisEggRenderer {
    private record Shell(ModelPart part, RenderLayer skin, float radius, float tremor, float shakeAt) {}

    private static final Shell[] STAGES = {
            shell("small", 128, 9, 6, 55, ModelPartBuilder.create()
                    .uv(0, 0).cuboid(-9, -17, -9, 18, 34, 18)),
            shell("medium", 256, 14, 2.5f, 55, ModelPartBuilder.create()
                    .uv(0, 0).cuboid(-14, -20.83f, -14, 28, 44, 28)
                    .uv(0, 72).cuboid(-11, -32.73f, -11, 22, 12, 22)
                    .uv(88, 72).cuboid(-11, 23.07f, -11, 22, 5, 22)),
            shell("large", 256, 16, 1, 46, ModelPartBuilder.create()
                    .uv(0, 0).cuboid(-16, -22.5f, -16, 32, 48, 32)
                    .uv(0, 80).cuboid(-13, -35.5f, -13, 26, 14, 26)
                    .uv(104, 80).cuboid(-13, 24.5f, -13, 26, 5, 26))
    };

    private OrcafisEggRenderer() {}

    private static Shell shell(String name, int size, int radius, float tilt, float beat, ModelPartBuilder cubes) {
        ModelData data = new ModelData();
        data.getRoot().addChild("shell", cubes, ModelTransform.NONE);
        Identifier texture = new Identifier("ssc_addon", "textures/entity/orcafis/egg_" + name + ".png");
        return new Shell(TexturedModelData.of(data, size, size).createModel(),
                RenderLayer.getEntityCutoutNoCull(texture), radius / 16f, tilt, beat);
    }

    public static void draw(PlayerEntity player, OrcafisIncubation egg, MatrixStack matrices,
                            VertexConsumerProvider buffers, int light, float delta) {
        if (LongNeckRenderUtils.isFirstPersonModelActiveForSelf(player)) return;
        Shell shell = STAGES[egg.stage()];
        float time = player.age + delta;
        float tilt = shell.tremor * Math.max(0, 1 - Math.abs(time % 60 - shell.shakeAt) / 2);
        if (!player.isOnGround()) tilt = 3 * MathHelper.cos(time * (egg.stage() == 0 ? .628f : .314f));
        matrices.push();
        float growth = egg.growth(delta) * 3;
        float radius = switch (egg.stage()) {
            case 0 -> MathHelper.lerp(Math.min(1, growth), .5f, shell.radius);
            case 1 -> MathHelper.lerp(MathHelper.clamp(growth - 1, 0, 1), STAGES[0].radius, shell.radius);
            default -> MathHelper.lerp(MathHelper.clamp(growth - 2, 0, 1), STAGES[1].radius, shell.radius);
        };
        float scale = radius / shell.radius;
        matrices.translate(0, radius + .015f, 0);
        matrices.scale(scale, scale, scale);
        matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-MathHelper.lerpAngleDegrees(delta, player.prevBodyYaw, player.bodyYaw)));
        matrices.multiply(RotationAxis.POSITIVE_X.rotation(egg.roll(delta)));
        matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(90 + tilt));
        shell.part.render(matrices, buffers.getBuffer(shell.skin), light, OverlayTexture.DEFAULT_UV);
        matrices.pop();
    }

    public static void hud(DrawContext ctx, float delta) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player == null || !OrcafisIncubation.active(client.player)) return;
        OrcafisIncubation egg = OrcafisIncubation.KEY.get(client.player);
        int w = ctx.getScaledWindowWidth(), h = ctx.getScaledWindowHeight();
        if (egg.swallowing()) {
            float left = egg.transitionLeft(delta);
            float fade = MathHelper.clamp(Math.min((OrcafisIncubation.BLACKOUT - left) / 4, left / 9), 0, 1);
            ctx.fill(0, 0, w, h, ((int)(255 * fade)) << 24);
            return;
        }
        if (client.options.hudHidden || egg.held()) return;
        int x = w / 2, y = Math.max(34, h / 6);
        String state = egg.progress() == OrcafisIncubation.HATCH ? "hatching"
                : egg.locked() ? "return" : egg.blocked() ? "space" : !egg.warm() ? "outside"
                : egg.listening() ? "quiet" : "sleep";
        int color = egg.locked() || egg.listening() || egg.blocked() ? 0xffffad66 : egg.warm() ? 0xff9eeaff : 0xffe8d2ac;
        int percent = (int)(egg.growth(delta) * 100);
        Text title = Text.translatable("hud.ssc_addon.egg.progress",
                Text.translatable("hud.ssc_addon.egg.stage." + egg.stage()), egg.shell(), OrcafisIncubation.SHELL, percent);
        Text tip = Text.translatable("message.ssc_addon.egg." + state);
        int half = Math.min(w / 2 - 4, Math.max(90, Math.max(client.textRenderer.getWidth(title), client.textRenderer.getWidth(tip)) / 2 + 6));
        ctx.fill(x-half, y-4, x+half, y+29, 0xb0111b26);
        ctx.drawCenteredTextWithShadow(client.textRenderer, title, x, y, 0xfff8f3df);
        ctx.fill(x-80, y+11, x+80, y+14, 0xff39495c);
        ctx.fill(x-80, y+11, x-80 + (int)(160 * egg.growth(delta)), y+14, color);
        ctx.fill(x-27, y+10, x-26, y+15, 0xffeee6cb);
        ctx.fill(x+26, y+10, x+27, y+15, 0xffeee6cb);
        ctx.drawCenteredTextWithShadow(client.textRenderer, tip, x, y+17, color);
    }
}
