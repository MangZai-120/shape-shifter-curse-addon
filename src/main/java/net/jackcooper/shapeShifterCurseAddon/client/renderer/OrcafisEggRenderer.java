package net.jackcooper.shapeShifterCurseAddon.client.renderer;

import com.mojang.blaze3d.systems.RenderSystem;
import net.jackcooper.shapeShifterCurseAddon.ability.OrcafisIncubation;
import net.jackcooper.shapeShifterCurseAddon.mixin.client.BossBarHudAccessor;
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
import net.minecraft.entity.boss.BossBar;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RotationAxis;
import net.onixary.shapeShifterCurseFabric.render.form_render.LongNeckRenderUtils;

/** The three supplied egg models share one roll axis. Box UVs are in the original texture atlases. */
public final class OrcafisEggRenderer {
    private static final Identifier BARS = new Identifier("minecraft", "textures/gui/bars.png");
    private static final int BAR_WIDTH = 182, BAR_HEIGHT = 5;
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
        drawShell(egg, matrices, buffers, light, delta, tilt, false);
    }

    static void drawShell(OrcafisIncubation egg, MatrixStack matrices, VertexConsumerProvider buffers,
                          int light, float delta, float tilt, boolean carried) {
        int stage = egg.stage();
        Shell shell = STAGES[stage];
        float growth = MathHelper.clamp(egg.growth(delta) * 3 - stage, 0, 1);
        float radius = MathHelper.lerp(growth, stage == 0 ? .5f : STAGES[stage - 1].radius, shell.radius);
        float scale = radius / shell.radius;
        matrices.push();
        float roll = egg.roll(delta);
        if (!carried) {
            float height = radius * (Math.abs(MathHelper.cos(roll)) + Math.abs(MathHelper.sin(roll)));
            matrices.translate(0, height + .015f, 0);
        }
        matrices.scale(scale, scale, scale);
        matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-egg.shellYaw(delta)));
        matrices.multiply(RotationAxis.POSITIVE_X.rotation(roll));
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
        // Follow BossBarHud's row spacing and its one-third-screen cutoff.
        int x = w / 2, y = 12;
        int bars = ((BossBarHudAccessor)client.inGameHud.getBossBarHud()).ssca$bossBars().size();
        for (int i = 0; i < bars && y < h / 3; i++) y += client.textRenderer.fontHeight + 10;

        Hint hint = egg.progress() == OrcafisIncubation.HATCH ? Hint.HATCHING
                : egg.carried() ? Hint.RETURNING : egg.pursued() ? Hint.PURSUED
                : egg.blocked() ? Hint.BLOCKED : !egg.warm() ? Hint.OUTSIDE
                : egg.listening() ? Hint.QUIET : Hint.SLEEP;
        float growth = egg.growth(delta);
        Text title = Text.translatable("hud.ssc_addon.egg.progress",
                Text.translatable("hud.ssc_addon.egg.stage." + egg.stage()), egg.shell(), OrcafisIncubation.SHELL, (int)(growth * 100));
        drawGrowth(ctx, x - BAR_WIDTH / 2, y, growth, hint.bar);
        ctx.drawCenteredTextWithShadow(client.textRenderer, title, x, y - client.textRenderer.fontHeight, 0xffffff);
        ctx.drawCenteredTextWithShadow(client.textRenderer, hint.text, x, y + BAR_HEIGHT + 3, hint.color);
    }

    private static void drawGrowth(DrawContext ctx, int x, int y, float growth, BossBar.Color color) {
        int v = color.ordinal() * BAR_HEIGHT * 2;
        int filled = Math.min(BAR_WIDTH, (int)(growth * (BAR_WIDTH + 1)));
        ctx.drawTexture(BARS, x, y, 0, v, BAR_WIDTH, BAR_HEIGHT);
        if (filled > 0) ctx.drawTexture(BARS, x, y, 0, v + BAR_HEIGHT, filled, BAR_HEIGHT);
        // The vanilla six-notch overlay has separators at both growth thresholds.
        // Draw just those two, keeping the three actual shell stages legible.
        RenderSystem.enableBlend();
        for (int i = 1; i < STAGES.length; i++) {
            int u = i * BAR_WIDTH / STAGES.length - 2;
            ctx.drawTexture(BARS, x + u, y, u, filled > u + 2 ? 85 : 80, 5, BAR_HEIGHT);
        }
        RenderSystem.disableBlend();
    }

    private enum Hint {
        SLEEP("sleep", BossBar.Color.GREEN, 0x55ffff),
        QUIET("quiet", BossBar.Color.YELLOW, 0xffaa00),
        PURSUED("pursued", BossBar.Color.RED, 0xffff55),
        RETURNING("return", BossBar.Color.RED, 0xff5555),
        OUTSIDE("outside", BossBar.Color.RED, 0xffff55),
        BLOCKED("space", BossBar.Color.YELLOW, 0xffff55),
        HATCHING("hatching", BossBar.Color.GREEN, 0x55ff55);

        final Text text;
        final BossBar.Color bar;
        final int color;

        Hint(String key, BossBar.Color bar, int color) {
            this.text = Text.translatable("message.ssc_addon.egg." + key);
            this.bar = bar;
            this.color = color;
        }
    }
}
