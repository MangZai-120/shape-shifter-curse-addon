package net.jackcooper.shapeShifterCurseAddon.client.palette;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.text.OrderedText;
import net.minecraft.text.Text;
import net.onixary.shapeShifterCurseFabric.player_form.skin.PlayerSkinComponent;
import net.onixary.shapeShifterCurseFabric.player_form.skin.RegPlayerSkinComponent;
import net.onixary.shapeShifterCurseFabric.util.FormTextureUtils;
import net.jackcooper.shapeShifterCurseAddon.palette.PaletteCodec;
import net.jackcooper.shapeShifterCurseAddon.state.EyeWhiteComponent;

import java.util.ArrayList;
import java.util.List;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import net.fabricmc.loader.api.FabricLoader;
import net.jackcooper.shapeShifterCurseAddon.client.colorpicker.AdvancedColorBridge;
import net.jackcooper.shapeShifterCurseAddon.client.colorpicker.AdvancedColorScreen;
import net.jackcooper.shapeShifterCurseAddon.client.colorpicker.ColorPreviewTextures;
import net.jackcooper.shapeShifterCurseAddon.client.colorpicker.ColorTutorialOverlay;
import net.jackcooper.shapeShifterCurseAddon.client.ui.UiText;
import net.minecraft.util.Util;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** 配色预设管理界面。根据可用空间调整预览、列表列宽和可见行数。 */
public class PalettePresetsScreen extends Screen {
    private static final Logger LOGGER = LoggerFactory.getLogger("ssca-palette");
    private final Screen parent;

    /** 每行的 widget 引用，便于滚动时统一更新 y/visible。 */
    private static final class SlotRow {
        TextFieldWidget nameField;
        TextFieldWidget codeField;
        ButtonWidget applyBtn;
        ButtonWidget exportBtn;
    }

    private final List<SlotRow> slotRows = new ArrayList<>();

    private Text statusLine = Text.empty();
    private int previewSlotIdx = -1;

    // 槽位输入 debounce 保存：每次编辑只打标记，tick/关屏时再写盘
    private boolean slotsDirty = false;
    private boolean dataLoaded;
    private long lastDirtyMs = 0L;
    private static final long SAVE_DEBOUNCE_MS = 500L;

    // === 布局常量 ===
    private static final int ROW_H        = 22;
    private static final int NAME_W       = 80;
    private static final int CODE_W       = 180;
    private static final int BTN_W        = 44;
    private static final int GAP          = 4;
    private static final int ROW_TOTAL_W  = NAME_W + GAP + CODE_W + GAP + BTN_W + GAP + BTN_W;

    // 左侧预览
    private static final int PREVIEW_X       = 12;
    private int previewY, previewWidth, previewHeight;
    private int nameWidth, codeWidth;
    private ButtonWidget syncButton, exportCurrentButton, editorButton, exportAllButton;

    // 滚动列表视口
    private static final int VIEW_TOP_OFFSET = 60;
    private static final int VISIBLE_ROWS    = 8;

    private int viewportY;
    private int viewportH;
    private int viewportLeft;
    private int viewportRight;
    private int contentTotalH;
    private int maxScroll;
    private int scrollOffset = 0;
    private double scrollRemainder;

    public PalettePresetsScreen(Screen parent) {
        super(Text.translatable("text.ssc_addon.palette.title"));
        this.parent = parent;
        ColorPreviewTextures.attach(this, parent);
    }

    @Override
    protected void init() {
        // A resize rebuilds widgets, while the current scope's draft remains authoritative.
        if (!dataLoaded) {
            PalettePresetStore.get().reloadForCurrentScope();
            dataLoaded = true;
        }
        slotRows.clear();

        int topButtonWidth = Math.min(160, (width - 16) / 2);
        int topStart = width - 2 * topButtonWidth - 10;
        previewWidth = Math.min(110, width / 4);
        previewY = topStart < PREVIEW_X + previewWidth + GAP ? 46 : 24;
        viewportLeft = PREVIEW_X + previewWidth + 14;
        viewportRight = Math.min(width - 14, viewportLeft + ROW_TOTAL_W);
        int fieldSpace = viewportRight - viewportLeft - 2 * BTN_W - 3 * GAP;
        nameWidth = Math.max(38, fieldSpace * NAME_W / (NAME_W + CODE_W));
        codeWidth = fieldSpace - nameWidth;
        viewportY = VIEW_TOP_OFFSET;
        // 仅显示整行，给两行状态文字、底部按钮和下边距预留空间。
        int visibleRows = Math.max(1, Math.min(VISIBLE_ROWS, (height - viewportY - 52) / ROW_H));
        viewportH = visibleRows * ROW_H;
        previewHeight = Math.min(140, viewportY + viewportH - previewY - 36);
        contentTotalH = PalettePresetStore.SLOT_COUNT * ROW_H;
        maxScroll = Math.max(0, contentTotalH - viewportH);
        scrollOffset = Math.min(scrollOffset, maxScroll);

        // 顶部右侧：同步开关 + 复制当前
        syncButton = addDrawableChild(ButtonWidget.builder(getSyncBtnText(), btn -> {
            PalettePresetStore store = PalettePresetStore.get();
            if (!flushSlotsIfDirty()) return;
            if (!store.setGlobalSync(!store.isGlobalSync())) {
                setStatus("text.ssc_addon.palette.status.save_failed");
                return;
            }
            MinecraftClient.getInstance().setScreen(new PalettePresetsScreen(parent));
        }).size(topButtonWidth, 20).position(topStart, 22).build());

        exportCurrentButton = addDrawableChild(ButtonWidget.builder(Text.translatable("text.ssc_addon.palette.btn.export_current"),
                btn -> exportCurrent()).size(topButtonWidth, 20).position(width - topButtonWidth - 5, 22).build());

        // 「打开配色文件夹」：放在左侧预览框「当前颜色」标签下方，居中于预览框
        int openFolderBtnW = Math.min(100, previewWidth);
        int openFolderBtnX = PREVIEW_X + (previewWidth - openFolderBtnW) / 2;
        int openFolderBtnY = previewY + previewHeight + 16;
        addDrawableChild(ButtonWidget.builder(Text.translatable("text.ssc_addon.palette.btn.open_folder"),
                btn -> openConfigFolder()).size(openFolderBtnW, 20).position(openFolderBtnX, openFolderBtnY).build());

        // 槽位行
        List<PalettePresetStore.Slot> slots = PalettePresetStore.get().getSlots();
        int baseY = viewportY;
        for (int i = 0; i < PalettePresetStore.SLOT_COUNT; i++) {
            final int idx = i;
            int x = viewportLeft;
            int y = baseY + i * ROW_H;
            SlotRow row = new SlotRow();

            row.nameField = new TextFieldWidget(this.textRenderer, x, y, nameWidth, 18,
                    Text.translatable("text.ssc_addon.palette.slot_name_placeholder"));
            row.nameField.setMaxLength(24);
            row.nameField.setText(slots.get(idx).name);
            row.nameField.setChangedListener(s -> {
                PalettePresetStore.get().getSlots().get(idx).name = s;
                markSlotsDirty();
            });
            addDrawableChild(row.nameField);
            x += nameWidth + GAP;

            row.codeField = new TextFieldWidget(this.textRenderer, x, y, codeWidth, 18,
                    Text.translatable("text.ssc_addon.palette.code_placeholder"));
            row.codeField.setMaxLength(PaletteCodec.MAX_LENGTH);
            row.codeField.setText(slots.get(idx).code);
            row.codeField.setChangedListener(s -> onCodeFieldChanged(idx, s, row.codeField));
            addDrawableChild(row.codeField);
            x += codeWidth + GAP;

            row.applyBtn = ButtonWidget.builder(Text.translatable("text.ssc_addon.palette.btn.apply"),
                    b -> doApply(idx)).size(BTN_W, 20).position(x, y - 1).build();
            addDrawableChild(row.applyBtn);
            x += BTN_W + GAP;

            row.exportBtn = ButtonWidget.builder(Text.translatable("text.ssc_addon.palette.btn.export"),
                    b -> doExport(idx)).size(BTN_W, 20).position(x, y - 1).build();
            addDrawableChild(row.exportBtn);

            slotRows.add(row);
        }

        // ====== 底部：→ 颜色编辑器 / 关闭 / 全部导出（3 按钮居中一行对齐） ======
        final int botBtnH = 20;
        final int botBtnW = Math.min(120, (width - 32) / 3);
        final int botGap  = 10;
        int closeY = viewportY + viewportH + 28;
        int botTotalW = botBtnW * 3 + botGap * 2;
        int botStartX = (width - botTotalW) / 2;

        // 「→ 颜色编辑器」：如果是从 AdvancedColorScreen 跳进来的（parent 是它），直接复用原实例，
        // 保留 working 状态不丢。否则 fallback 新建一个。
        editorButton = addDrawableChild(ButtonWidget.builder(Text.translatable("text.ssc_addon.palette.btn.to_editor"),
            b -> {
                if (this.parent instanceof AdvancedColorScreen) {
                    MinecraftClient.getInstance().setScreen(this.parent);
                } else {
                    MinecraftClient.getInstance().setScreen(
                            new AdvancedColorScreen(this.parent));
                }
            }).size(botBtnW, botBtnH).position(botStartX, closeY).build());

        // 关闭
        addDrawableChild(ButtonWidget.builder(Text.translatable("text.ssc_addon.config.close"),
            b -> close()).size(botBtnW, botBtnH).position(botStartX + botBtnW + botGap, closeY).build());

        // 全部导出
        exportAllButton = addDrawableChild(ButtonWidget.builder(Text.translatable("text.ssc_addon.palette.btn.export_all"),
            btn -> exportAllToFile()).size(botBtnW, botBtnH).position(botStartX + (botBtnW + botGap) * 2, closeY).build());

        updateRowPositions();

        maybeContinuePresetTutorial();
    }

    private static int[] buttonBounds(ButtonWidget button) {
        return new int[]{button.getX() - 2, button.getY() - 2, button.getWidth() + 4, button.getHeight() + 4};
    }

    /** 由调色屏教程跳转而来时，自动续讲「预设管理」教程。 */
    private void maybeContinuePresetTutorial() {
        if (this.client == null) return;
        if (!AdvancedColorScreen.PENDING_PRESET_TUTORIAL) return;
        AdvancedColorScreen.PENDING_PRESET_TUTORIAL = false;

        List<ColorTutorialOverlay.TutorialStep> steps =
                new ArrayList<>();
        // 1. 同步范围（按世界 / 全局存储）
        steps.add(new ColorTutorialOverlay.TutorialStep(
                () -> buttonBounds(syncButton),
                "text.ssc_addon.palette.tutorial.step.sync_scope"));
        // 2. 复制当前配色到剪贴板
        steps.add(new ColorTutorialOverlay.TutorialStep(
                () -> buttonBounds(exportCurrentButton),
                "text.ssc_addon.palette.tutorial.step.export_current"));
        // 3. 槽位：命名 + 粘贴配色码 + 应用/导出（保存颜色流程）
        steps.add(new ColorTutorialOverlay.TutorialStep(
                () -> new int[]{viewportLeft - 2, viewportY - 2, (viewportRight - viewportLeft) + 4, ROW_H * 2 + 4},
                "text.ssc_addon.palette.tutorial.step.slot_save"));
        // 4. 全部导出到文件
        steps.add(new ColorTutorialOverlay.TutorialStep(
                () -> buttonBounds(exportAllButton),
                "text.ssc_addon.palette.tutorial.step.export_all", true));
        // 5. 返回颜色编辑器
        steps.add(new ColorTutorialOverlay.TutorialStep(
                () -> buttonBounds(editorButton),
                "text.ssc_addon.palette.tutorial.step.back_editor", true));

        this.client.setScreen(new ColorTutorialOverlay(
                this, () -> {}, steps));
    }

    /** 根据 scrollOffset 同步槽位 widget 的 y 与 visible。 */
    private void updateRowPositions() {
        int baseY = viewportY;
        int top = viewportY;
        int bottom = viewportY + viewportH;
        for (int i = 0; i < slotRows.size(); i++) {
            int y = baseY + i * ROW_H - scrollOffset;
            SlotRow row = slotRows.get(i);
            row.nameField.setY(y);
            row.codeField.setY(y);
            row.applyBtn.setY(y - 1);
            row.exportBtn.setY(y - 1);
            boolean visible = y + 18 > top && y < bottom;
            setRowVisible(row, visible);
        }
    }

    private static void setRowVisible(SlotRow row, boolean visible) {
        row.nameField.visible = visible;
        row.nameField.active = visible;
        row.codeField.visible = visible;
        row.codeField.active = visible;
        row.applyBtn.visible = visible;
        row.applyBtn.active = visible;
        row.exportBtn.visible = visible;
        row.exportBtn.active = visible;
    }

    // === 业务逻辑 ===

    private void onCodeFieldChanged(int idx, String text, TextFieldWidget field) {
        String trimmed = text == null ? "" : text.trim();
        PalettePresetStore.Slot slot = PalettePresetStore.get().getSlots().get(idx);
        if (trimmed.isEmpty()) {
            slot.code = "";
            markSlotsDirty();
            field.setEditableColor(0xFFFFFF);
            return;
        }
        try {
            PaletteCodec.decode(trimmed);
            slot.code = trimmed.toUpperCase();
            if (slot.name == null || slot.name.isEmpty()) {
                slot.name = "Preset " + (idx + 1);
                if (idx < slotRows.size()) slotRows.get(idx).nameField.setText(slot.name);
            }
            markSlotsDirty();
            field.setEditableColor(0xFFFFFF);
            setStatus("text.ssc_addon.palette.status.auto_saved", idx + 1);
        } catch (PaletteCodec.DecodeException e) {
            field.setEditableColor(0xFF5555);
        }
    }

    /** 槽位列表打脏：tick 内 debounce 时间到 / 关屏时统一 flush，避免每按一键就全量写盘。 */
    private void markSlotsDirty() {
        slotsDirty = true;
        PalettePresetStore.get().markDirty();
        lastDirtyMs = System.currentTimeMillis();
    }

    private boolean flushSlotsIfDirty() {
        if (!slotsDirty) return true;
        if (PalettePresetStore.get().save()) {
            slotsDirty = false;
            return true;
        }
        lastDirtyMs = System.currentTimeMillis();
        setStatus("text.ssc_addon.palette.status.save_failed");
        return false;
    }

    @Override
    public void tick() {
        super.tick();
        if (slotsDirty && System.currentTimeMillis() - lastDirtyMs >= SAVE_DEBOUNCE_MS) {
            flushSlotsIfDirty();
        }
        // 预设屏驻留期间，如果是从 AdvancedColorScreen 跳进来的，持续把 owner.working 推回预览，
        // 避免 SSC 主包 tick 用服务端旧 ColorComponent 覆盖玩家颜色。
        if (this.parent instanceof AdvancedColorScreen owner) {
            var working = owner.getWorkingForPreview();
            if (working != null) {
                AdvancedColorBridge.applyPreview(working);
            }
        }
    }

    @Override
    public void removed() {
        flushSlotsIfDirty();
        super.removed();
    }

    private void doApply(int idx) {
        ClientPlayerEntity p = MinecraftClient.getInstance().player;
        if (p == null || p.networkHandler == null) { setStatus("text.ssc_addon.palette.status.no_player"); return; }
        PalettePresetStore.Slot slot = PalettePresetStore.get().getSlots().get(idx);
        if (slot.isEmpty()) { setStatus("text.ssc_addon.palette.status.empty_slot"); return; }
        PaletteCodec.PaletteData data;
        try { data = PaletteCodec.decode(slot.code); }
        catch (PaletteCodec.DecodeException e) { setStatus("text.ssc_addon.palette.status.invalid_code"); return; }
        // 若从颜色编辑器跳进来：仅推预览到编辑器 working，由编辑器「保存」最终提交；
        // 否则用户在编辑器里点「取消」时无法回滚已写盘的配置 + 已广播的服务端状态。
        if (this.parent instanceof AdvancedColorScreen owner) {
            owner.applyPaletteData(data);
            setStatus("text.ssc_addon.palette.status.apply_preview", idx + 1);
            return;
        }
        // 独立打开（无编辑器父屏）：保持原有「直接落盘 + 广播」语义
        PaletteConfigSync.apply(data);
        setStatus("text.ssc_addon.palette.status.apply_sent", idx + 1);
    }

    private void doExport(int idx) {
        PalettePresetStore.Slot slot = PalettePresetStore.get().getSlots().get(idx);
        if (slot.isEmpty()) { setStatus("text.ssc_addon.palette.status.empty_slot"); return; }
        MinecraftClient.getInstance().keyboard.setClipboard(slot.code);
        setStatus("text.ssc_addon.palette.status.exported", idx + 1);
    }

    /** 一键导出 UI 中所有槽位到 config/ssca/palette_presets_export.json，并复制路径到剪贴板。 */
    private void exportAllToFile() {
        Path p = PalettePresetStore.get().exportAllToSharedFile();
        if (p == null) { setStatus("text.ssc_addon.palette.status.export_all_failed"); return; }
        MinecraftClient.getInstance().keyboard.setClipboard(p.toString());
        setStatus("text.ssc_addon.palette.status.export_all_ok", p.toString());
    }

    private void exportCurrent() {
        ClientPlayerEntity p = MinecraftClient.getInstance().player;
        if (p == null) { setStatus("text.ssc_addon.palette.status.no_player"); return; }
        try {
            if (parent instanceof AdvancedColorScreen owner) {
                MinecraftClient.getInstance().keyboard.setClipboard(owner.getWorkingForPreview().paletteCode());
                setStatus("text.ssc_addon.palette.status.current_exported");
                return;
            }
            PlayerSkinComponent skin = RegPlayerSkinComponent.SKIN_SETTINGS.get(p);
            FormTextureUtils.ColorSetting cs = skin.getFormColor();
            String code = PaletteCodec.encode(
                    FormTextureUtils.ABGR2RGBA(cs.getPrimaryColor()),
                    FormTextureUtils.ABGR2RGBA(cs.getAccentColor1()),
                    FormTextureUtils.ABGR2RGBA(cs.getAccentColor2()),
                    FormTextureUtils.ABGR2RGBA(cs.getEyeColorA()),
                    FormTextureUtils.ABGR2RGBA(cs.getEyeColorB()),
                    cs.getPrimaryGreyReverse(), cs.getAccent1GreyReverse(), cs.getAccent2GreyReverse(), EyeWhiteComponent.get(p));
            MinecraftClient.getInstance().keyboard.setClipboard(code);
            setStatus("text.ssc_addon.palette.status.current_exported");
        } catch (RuntimeException e) {
            setStatus("text.ssc_addon.palette.status.record_failed");
        }
    }

    private void setStatus(String key, Object... args) { this.statusLine = Text.translatable(key, args); }

    /** 在系统文件管理器打开 config/ssca/（配色预设存储目录）。 */
    private void openConfigFolder() {
        Path dir = FabricLoader.getInstance().getConfigDir().resolve("ssca");
        try { Files.createDirectories(dir); } catch (IOException ignored) {
            LOGGER.warn("Failed to create palette config directory " + dir, ignored);
        }
        Util.getOperatingSystem().open(dir.toFile());
        setStatus("text.ssc_addon.palette.status.folder_opened");
    }

    private Text getSyncBtnText() {
        PalettePresetStore store = PalettePresetStore.get();
        Text state = Text.translatable(store.isGlobalSync()
                ? "text.ssc_addon.palette.sync.global"
                : "text.ssc_addon.palette.sync.per_scope");
        return Text.translatable("text.ssc_addon.palette.sync.label", state);
    }

    /** 焦点行的 code（无焦点或为空 → null = 玩家当前真实配色）。 */
    private String getPreviewCode() {
        if (previewSlotIdx < 0) return null;
        return PalettePresetStore.get().getSlots().get(previewSlotIdx).code;
    }

    private void updatePreviewSelection() {
        int newIdx = -1;
        for (int i = 0; i < slotRows.size(); i++) {
            SlotRow r = slotRows.get(i);
            if (!r.nameField.visible) continue;
            if (r.nameField.isFocused() || r.codeField.isFocused()) { newIdx = i; break; }
        }
        if (newIdx >= 0) {
            String code = PalettePresetStore.get().getSlots().get(newIdx).code;
            if (code == null || code.isEmpty()) newIdx = -1;
        }
        this.previewSlotIdx = newIdx;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double amount) {
        if (mouseX >= viewportLeft && mouseX <= viewportRight
                && mouseY >= viewportY && mouseY <= viewportY + viewportH
                && maxScroll > 0) {
            // Fractional wheel input accumulates until a complete row can move.
            scrollRemainder -= amount;
            int rows = (int) scrollRemainder;
            scrollRemainder -= rows;
            int delta = rows * ROW_H;
            scrollOffset = Math.max(0, Math.min(maxScroll, scrollOffset + delta));
            updateRowPositions();
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, amount);
    }

    @Override
    public void close() {
        if (flushSlotsIfDirty()) MinecraftClient.getInstance().setScreen(parent);
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        this.renderBackground(context);
        updateRowPositions();
        updatePreviewSelection();
        super.render(context, mouseX, mouseY, delta);

        // 标题
        context.drawCenteredTextWithShadow(this.textRenderer, this.title, this.width / 2, 8, 0xFFFFFF);

        // 左上角预览框（始终显示当前形态，焦点行决定预览的是哪个 code）
        context.fill(PREVIEW_X, previewY, PREVIEW_X + previewWidth, previewY + previewHeight, 0x88000000);
        context.drawBorder(PREVIEW_X, previewY, previewWidth, previewHeight, 0xFFAAAAAA);

        ClientPlayerEntity p = MinecraftClient.getInstance().player;
        if (p != null) {
            int cx = PREVIEW_X + previewWidth / 2;
            int cy = previewY + previewHeight - 12;
            int size = Math.min(38, (previewHeight - 16) / 2);
            PalettePreviewRenderer.render(context, cx, cy, size, Math.min(previewWidth - 4, previewHeight),
                    cx - mouseX, cy - 50 - mouseY, p, getPreviewCode());
        }

        // 预览标签
        Text previewLabel = previewSlotIdx >= 0
                ? Text.translatable("text.ssc_addon.palette.preview.slot", previewSlotIdx + 1)
                : Text.translatable("text.ssc_addon.palette.preview.current");
        UiText.drawCentered(context, textRenderer, previewLabel, PREVIEW_X + previewWidth / 2,
                previewY + previewHeight + 4, previewWidth, 0xCCCCCC, true);

        // 列标题
        UiText.draw(context, textRenderer, Text.translatable("text.ssc_addon.palette.header.name"),
                viewportLeft + 4, viewportY - 12, nameWidth - 4, 0xFFFFAA, true);
        UiText.draw(context, textRenderer, Text.translatable("text.ssc_addon.palette.header.code"),
                viewportLeft + nameWidth + GAP + 4, viewportY - 12, codeWidth - 4, 0xFFFFAA, true);

        // 滚动条
        if (maxScroll > 0) {
            int trackX = viewportRight + 4;
            int trackW = 4;
            context.fill(trackX, viewportY, trackX + trackW, viewportY + viewportH, 0x44FFFFFF);
            int thumbH = Math.max(20, viewportH * viewportH / contentTotalH);
            int thumbY = viewportY + (viewportH - thumbH) * scrollOffset / maxScroll;
            context.fill(trackX, thumbY, trackX + trackW, thumbY + thumbH, 0xFFAAAAAA);
        }

        // 状态行
        if (!statusLine.getString().isEmpty()) {
            List<OrderedText> lines = textRenderer.wrapLines(statusLine, width - 24);
            int y = viewportY + viewportH + 8;
            if (lines.size() > 2) {
                String head = textRenderer.trimToWidth(statusLine.getString(), width - 24 - textRenderer.getWidth("…"));
                context.drawCenteredTextWithShadow(textRenderer, head + "…", width / 2, y, 0xAAFFAA);
                if (mouseY >= y && mouseY < y + 10) {
                    context.drawOrderedTooltip(textRenderer, textRenderer.wrapLines(statusLine, Math.min(width - 32, 240)),
                            mouseX, mouseY);
                }
            } else {
                if (lines.size() == 2) y -= 4;
                for (OrderedText line : lines) {
                    context.drawCenteredTextWithShadow(textRenderer, line, width / 2, y, 0xAAFFAA);
                    y += 10;
                }
            }
        }
    }
}
