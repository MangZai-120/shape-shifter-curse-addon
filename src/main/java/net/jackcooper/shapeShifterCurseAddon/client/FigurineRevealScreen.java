package net.jackcooper.shapeShifterCurseAddon.client;

import java.util.UUID;
import net.jackcooper.shapeShifterCurseAddon.block.Figurine;
import net.jackcooper.shapeShifterCurseAddon.block.FormFigurineBlock;
import net.jackcooper.shapeShifterCurseAddon.block.RegAddonBlocks;
import net.jackcooper.shapeShifterCurseAddon.network.FigurineRevealPacket;
import net.minecraft.block.BlockState;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.render.LightmapTextureManager;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.TexturedRenderLayers;
import net.minecraft.client.render.model.BakedModel;
import net.minecraft.client.util.InputUtil;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Arm;
import net.minecraft.util.Hand;
import net.minecraft.util.Util;
import net.minecraft.util.math.Direction;
import org.lwjgl.glfw.GLFW;

import static net.jackcooper.shapeShifterCurseAddon.client.FigurineReveal.BURST;
import static net.jackcooper.shapeShifterCurseAddon.client.FigurineReveal.DISPLAY;
import static net.jackcooper.shapeShifterCurseAddon.client.FigurineReveal.END;
import static net.jackcooper.shapeShifterCurseAddon.client.FigurineReveal.EXIT;
import static net.jackcooper.shapeShifterCurseAddon.client.FigurineReveal.progress;
import static net.jackcooper.shapeShifterCurseAddon.client.FigurineReveal.smooth;

/** Only presents the server's result. Closing or replacing this screen never touches the inventory. */
public final class FigurineRevealScreen extends Screen {
    private enum Part { BODY, LID, FIGURINE }

    private final ClientPlayerEntity owner;
    private final ClientWorld world;
    private final UUID openingId;
    private final Runnable onClosed;
    private boolean closed;
    private final BlockState figurine;
    private final FigurineRevealEffects effects;
    private final Text skip = Text.translatable("screen.ssc_addon.figurine_reveal.skip");
    private final Text series;
    private final Text result;
    private final boolean wasHidden;
    private final FigurineReveal.HandPose origin;
    private final long start = Util.getMeasuringTimeMs();
    private float lastSoundTime = -1;
    private int skipKey = GLFW.GLFW_KEY_UNKNOWN;

    static void show(FigurineRevealPacket packet, Runnable onClosed) {
        var client = MinecraftClient.getInstance();
        if (client.currentScreen instanceof FigurineRevealScreen screen && screen.openingId.equals(packet.openingId())) return;
        var result = Text.translatable("message.ssc_addon.figurine_blind_box.opened",
                RegAddonBlocks.FORM_FIGURINE.stackFor(packet.form()).getName());
        if (client.player == null || !client.player.isAlive() || client.world == null
                || client.currentScreen != null || client.getOverlay() != null || client.player.isSleeping()) {
            client.inGameHud.setOverlayMessage(result, false);
            onClosed.run();
            return;
        }
        client.setScreen(new FigurineRevealScreen(client, packet, result, onClosed));
    }

    private FigurineRevealScreen(MinecraftClient mc, FigurineRevealPacket packet, Text result, Runnable onClosed) {
        super(Text.translatable(packet.form().formId().toTranslationKey("codex.form", "name")));
        Figurine form = packet.form();
        openingId = packet.openingId();
        this.onClosed = onClosed;
        this.result = result;
        owner = mc.player;
        world = mc.world;
        float side = (packet.hand() == Hand.MAIN_HAND) == (owner.getMainArm() == Arm.RIGHT) ? 1 : -1;
        origin = FigurineBoxModels.release(owner.getId(), side);
        wasHidden = mc.options.hudHidden;
        figurine = RegAddonBlocks.FORM_FIGURINE.getDefaultState().with(FormFigurineBlock.FORM, form)
                .with(FormFigurineBlock.FACING, Direction.SOUTH);
        boolean addon = form.formId().getNamespace().equals("ssc_addon");
        series = Text.literal(addon ? "S S C A" : "S S C");
        int count = switch (mc.options.getParticles().getValue()) {
            case ALL -> 72;
            case DECREASED -> 42;
            case MINIMAL -> 15;
        };
        effects = new FigurineRevealEffects(addon, count);
    }

    @Override public void onDisplayed() {
        FigurineRevealFocus.begin(start);
    }

    @Override protected void init() {
        // Hide the first-person hand and hotbar during the reveal.
        client.options.hudHidden = true;
    }

    @Override public void removed() {
        if (closed) return;
        closed = true;
        client.options.hudHidden = wasHidden;
        FigurineRevealFocus.release();
        onClosed.run();
    }

    @Override public boolean shouldPause() {
        return false;
    }

    private float seconds() {
        return (Util.getMeasuringTimeMs() - start) * .001f;
    }

    @Override public boolean keyPressed(int key, int scanCode, int modifiers) {
        if (key == GLFW.GLFW_KEY_ESCAPE || key == GLFW.GLFW_KEY_SPACE) {
            if (skipKey == GLFW.GLFW_KEY_UNKNOWN) {
                skipKey = key;
                FigurineRevealFocus.release();
                client.options.hudHidden = wasHidden;
                owner.sendMessage(result, true);
            }
            return true;
        }
        return super.keyPressed(key, scanCode, modifiers);
    }

    @Override public boolean keyReleased(int key, int scanCode, int modifiers) {
        // Relocking the mouse samples held keys. Consume the release so Space cannot jump.
        if (key == skipKey && skipKey != GLFW.GLFW_KEY_UNKNOWN) {
            close();
            return true;
        }
        return super.keyReleased(key, scanCode, modifiers);
    }

    @Override public void tick() {
        if (owner != client.player || world != client.world || !owner.isAlive() || owner.isSleeping()) {
            close();
            return;
        }
        if (skipKey != GLFW.GLFW_KEY_UNKNOWN) {
            if (!InputUtil.isKeyPressed(client.getWindow().getHandle(), skipKey)) close();
            return;
        }
        float t = seconds();
        if (t >= END) {
            close();
            return;
        }
        if (lastSoundTime < 0) FigurineRevealAudio.play(SoundEvents.ITEM_BUNDLE_REMOVE_ONE, .5f, 1.12f);
        int beat = (int)(FigurineReveal.shakes(t) * 2);
        if (t < BURST && beat > (int)(FigurineReveal.shakes(lastSoundTime) * 2)) {
            FigurineRevealAudio.play(SoundEvents.BLOCK_BAMBOO_WOOD_BUTTON_CLICK_ON, .22f, .75f + .075f * beat);
        }
        if (lastSoundTime < BURST && t >= BURST) {
            FigurineRevealAudio.play(SoundEvents.ENTITY_FIREWORK_ROCKET_BLAST, .28f, 1.28f);
            FigurineRevealAudio.play(SoundEvents.ITEM_BUNDLE_DROP_CONTENTS, .8f, .97f);
        }
        if (lastSoundTime < BURST + .13f && t >= BURST + .13f)
            FigurineRevealAudio.play(SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME, .8f, 1.3f);
        if (lastSoundTime < BURST + .22f && t >= BURST + .22f)
            FigurineRevealAudio.play(SoundEvents.ENTITY_FIREWORK_ROCKET_TWINKLE, .5f, 1.05f);
        if (lastSoundTime < DISPLAY && t >= DISPLAY)
            FigurineRevealAudio.play(SoundEvents.BLOCK_NOTE_BLOCK_BELL.value(), .46f, 1.5f);
        lastSoundTime = t;
    }

    @Override public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        float t = seconds();
        if (skipKey != GLFW.GLFW_KEY_UNKNOWN || t >= END) return;
        // Leave the live world frame untouched behind the reveal.
        float opacity = smooth(t, 0, .42f) * (1 - smooth(t, EXIT, END));

        var matrices = context.getMatrices();
        float scale = FigurineReveal.stageScale(width, height);
        matrices.push();
        try {
            matrices.translate(width * .5f, height * .415f, 0);
            matrices.scale(scale, scale, scale);
            var buffers = context.getVertexConsumers();
            var matrix = matrices.peek().getPositionMatrix();
            effects.behind(buffers.getBuffer(RenderLayer.getGui()), matrix, t, origin);
            context.draw();
            if (t < BURST + .58f) {
                drawPart(context, FigurineBoxModels.body(), t, Part.BODY);
                drawPart(context, FigurineBoxModels.lid(), t, Part.LID);
            }
            if (t > BURST + .035f) {
                // Use the full block model. A rotating prize also exposes the back of the model.
                drawPart(context, client.getBlockRenderManager().getModel(figurine), t, Part.FIGURINE);
            }
            context.draw();
            effects.inFront(buffers.getBuffer(RenderLayer.getGui()), matrix, t, origin,
                    client.options.getHideLightningFlashes().getValue());
            context.draw();
            matrices.translate(0, 0, 500);
            if (t >= BURST + .35f) drawCaption(context, t, opacity);
            if (opacity > .04f) context.drawCenteredTextWithShadow(textRenderer, skip, 0, 162, color(0xdedbf2, .83f * opacity));
        } finally {
            matrices.pop();
        }
    }

    private void drawPart(DrawContext context, BakedModel model, float time, Part part) {
        var matrices = context.getMatrices();
        matrices.push();
        try {
            if (part == Part.FIGURINE) FigurineReveal.figurine(matrices, time);
            else FigurineReveal.box(matrices, time, origin, part == Part.LID);
            client.getBlockRenderManager().getModelRenderer().render(matrices.peek(),
                    context.getVertexConsumers().getBuffer(TexturedRenderLayers.getEntityCutout()),
                    null, model, 1, 1, 1, LightmapTextureManager.MAX_LIGHT_COORDINATE, OverlayTexture.DEFAULT_UV);
        } finally {
            matrices.pop();
        }
    }

    private void drawCaption(DrawContext context, float time, float opacity) {
        float appear = smooth(time, BURST + .35f, DISPLAY + .08f);
        float alpha = appear * opacity;
        if (alpha < .04f) return;
        int gold = color(0xffdc92, alpha);
        var matrices = context.getMatrices();
        matrices.push();
        matrices.translate(0, 6 * (1 - appear), 0);
        int edge = textRenderer.getWidth(series) / 2 + 6;
        context.fill(-edge - 20, 111, -edge, 112, gold);
        context.fill(edge, 111, edge + 20, 112, gold);
        context.drawCenteredTextWithShadow(textRenderer, series, 0, 108, gold);
        float size = Math.min(1.55f, 288f / Math.max(1, textRenderer.getWidth(title)));
        matrices.translate(0, 122, 0);
        matrices.scale(size, size, size);
        context.drawCenteredTextWithShadow(textRenderer, title, 0, 0, color(0xfff8e6, alpha));
        matrices.pop();

        int remaining = Math.round(50 * (1 - progress(time, DISPLAY, EXIT)));
        context.fill(-50, 146, 50, 147, color(0xffffff, alpha * .18f));
        if (remaining > 0) context.fill(-remaining, 146, remaining, 147, gold);
    }

    private static int color(int rgb, float alpha) {
        return rgb | (int)(255 * alpha) << 24;
    }
}
