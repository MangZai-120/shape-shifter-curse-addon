package net.jackcooper.shapeShifterCurseAddon.client.colorpicker;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.tooltip.Tooltip;
import net.minecraft.client.gui.widget.CheckboxWidget;
import net.minecraft.client.gui.widget.SliderWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.text.OrderedText;
import net.minecraft.text.Text;
import java.util.ArrayList;
import java.util.List;
import java.util.function.IntConsumer;
import me.shedaniel.autoconfig.AutoConfig;
import net.jackcooper.shapeShifterCurseAddon.client.palette.PalettePresetsScreen;
import net.jackcooper.shapeShifterCurseAddon.client.palette.PalettePreviewRenderer;
import net.jackcooper.shapeShifterCurseAddon.client.ui.UiText;
import net.jackcooper.shapeShifterCurseAddon.config.SSCAddonClientConfig;
import net.jackcooper.shapeShifterCurseAddon.palette.PaletteCodec;
import net.jackcooper.shapeShifterCurseAddon.util.ClientSaveUtils;
import net.jackcooper.shapeShifterCurseAddon.util.FormIdentifiers;
import net.jackcooper.shapeShifterCurseAddon.util.FormUtils;
import net.minecraft.client.gui.screen.ConfirmScreen;
import net.minecraft.client.gui.widget.ClickableWidget;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Each swatch edits one channel. Its checkbox controls whether the mask uses that color. */
public class AdvancedColorScreen extends Screen {
    private static final Logger LOGGER = LoggerFactory.getLogger("ssc_addon/color_picker");
    private final Screen parent;

    private AdvancedColorBridge.WorkingState working;
    private AdvancedColorBridge.WorkingState initialSnapshot;
    private final ColorPreviewTextures previewTextures;
    private boolean eyeShadow;

    private int editingIdx = AdvancedColorBridge.IDX_PRIMARY;

    // UI 控件引用
    private final ButtonWidget[] colorTabs = new ButtonWidget[AdvancedColorBridge.COLOR_COUNT];
    private final SlotCheck[] slotChecks = new SlotCheck[AdvancedColorBridge.COLOR_COUNT];
    private static final int COL_TOP = 66;
    private int cellW;
    private int sliderTopY;
    private ButtonWidget presetButton, saveButton;
    private TextFieldWidget rField, gField, bField, aField, hexField;
    private RgbSlider sliderR, sliderG, sliderB, sliderA;
    private HsvPickerWidget hsvPicker;
    private CheckboxWidget[] grChecks = new CheckboxWidget[AdvancedColorBridge.GR_COUNT];
    private CheckboxWidget enableCheck;

    // 防止反向回填时触发 changed 回调形成循环
    private boolean suppressCallbacks = false;

    /** 状态提示行（复制成功 / 失败 / 保存成功 等）。 */
    private Text statusLine = Text.empty();
    /** 状态行设置时间（ms），用于渐隐。 */
    private long statusSetTimeMs = 0L;
    /** 渐隐参数：5s 后开始 fade，2s 完成。 */
    private static final long STATUS_HOLD_MS = 5000L;
    private static final long STATUS_FADE_MS = 2000L;

    @SuppressWarnings("unused") // 预留给后续需要在编辑器中推送状态提示的使用场景
    private void setStatus(Text t) {
        this.statusLine = t;
        this.statusSetTimeMs = System.currentTimeMillis();
    }

    public AdvancedColorScreen(Screen parent) {
        super(Text.translatable("text.ssc_addon.adv_color.title"));
        this.parent = parent;
        this.previewTextures = ColorPreviewTextures.attach(this, null);
    }

    @Override
    protected void init() {
        previewTextures.beginEdit();
        // 首次进入时备份 + 取 snapshot
        if (working == null) {
            this.initialSnapshot = AdvancedColorBridge.snapshotFromConfig();
            this.working = initialSnapshot.copy();
            AdvancedColorBridge.applyPreview(working); // 进入时立即把工作态推到本地预览
        }

        Text masterLabel = Text.translatable("text.ssc_addon.adv_color.enable");
        enableCheck = new CheckboxWidget(8, 3, 24 + textRenderer.getWidth(masterLabel), 20,
                masterLabel, working.enabled) {
            @Override
            public void onPress() {
                super.onPress();
                working.enabled = isChecked();
                AdvancedColorBridge.applyPreview(working);
            }
        };
        addDrawableChild(enableCheck);

        eyeShadow = FormUtils.isAnyForm(client.player, FormIdentifiers.BOUGH, FormIdentifiers.ORCAFIS_BABY);
        cellW = Math.min(68, (width - 8) / colorTabs.length);
        int firstX = (width - cellW * colorTabs.length) / 2;
        int swatchW = Math.min(32, cellW - 26);
        for (int i = 0; i < colorTabs.length; i++) {
            final int idx = i;
            int x = firstX + i * cellW + (cellW - swatchW - 22) / 2;
            var tab = new SwatchButton(x, 26, swatchW, 20, b -> {
                editingIdx = idx;
                refreshAllFromWorking();
            });
            tab.setMessage(slotNameText(i));
            colorTabs[i] = addDrawableChild(tab);
            slotChecks[i] = addDrawableChild(new SlotCheck(x + swatchW + 2, 26, i));
        }

        int colTop = COL_TOP;
        // 列宽估算：保留左右各 12px 边距 + 中间两个 14px gap
        int totalAvail = width - 24;
        int gapBetween = 14;
        int colW = (totalAvail - 2 * gapBetween) / 3;

        int leftX  = 12;
        int midX   = leftX + colW + gapBetween;
        int rightX = midX + colW + gapBetween;

        // ---- 左栏：RGBA 文本框 + Hex ----
        int lineY = colTop + 14;
        int labelW = 18;
        int fieldW = Math.min(60, colW - labelW - 4);
        rField = makeNumField(leftX + labelW, lineY, fieldW, 0, 255, c -> updateColorChannel(0, c));
        gField = makeNumField(leftX + labelW, lineY + 22, fieldW, 0, 255, c -> updateColorChannel(1, c));
        bField = makeNumField(leftX + labelW, lineY + 44, fieldW, 0, 255, c -> updateColorChannel(2, c));
        aField = makeNumField(leftX + labelW, lineY + 66, fieldW, 0, 255, c -> updateColorChannel(3, c));
        addDrawableChild(rField); addDrawableChild(gField); addDrawableChild(bField); addDrawableChild(aField);

        // Hex 输入 (RRGGBB 或 AARRGGBB)
        hexField = new TextFieldWidget(this.textRenderer, leftX, lineY + 92,
                Math.min(110, colW), 18, Text.literal("#"));
        // 9 = 「#」 + 8 位 AARRGGBB，避免带 # 的 8 位 hex 被截到 7 位
        hexField.setMaxLength(9);
        hexField.setChangedListener(s -> { if (!suppressCallbacks) applyHexInput(s); });
        addDrawableChild(hexField);

        // ---- 中栏：顶部预留预览框 76x90，下方四条滑条（缩小高度+行距） ----
        int sliderW = colW;
        int sliderH = 14;
        int sliderGap = 18;
        // 预览顶部从 colTop 开始高 90，需要为“滑条”标题预留 12 px
        sliderTopY = Math.min(colTop + 102, height - 102);
        sliderR = new RgbSlider(midX, sliderTopY,                  sliderW, sliderH, "R", 0,   c -> updateColorChannel(0, c));
        sliderG = new RgbSlider(midX, sliderTopY + sliderGap,      sliderW, sliderH, "G", 0,   c -> updateColorChannel(1, c));
        sliderB = new RgbSlider(midX, sliderTopY + sliderGap * 2,  sliderW, sliderH, "B", 0,   c -> updateColorChannel(2, c));
        sliderA = new RgbSlider(midX, sliderTopY + sliderGap * 3,  sliderW, sliderH, "A", 255, c -> updateColorChannel(3, c));
        addDrawableChild(sliderR); addDrawableChild(sliderG); addDrawableChild(sliderB); addDrawableChild(sliderA);

        // ---- 右栏：HSV 拾色 ----
        int svSize = Math.min(96, Math.min(colW - 16, height - lineY - 106));
        int hueW   = 12;
        // 右栏整体居中
        int hsvX = rightX + Math.max(0, (colW - (svSize + 4 + hueW)) / 2);
        if (hsvPicker != null) hsvPicker.releaseTexture();
        hsvPicker = new HsvPickerWidget(hsvX, lineY, svSize, hueW, rgb -> {
            if (suppressCallbacks) return;
            // HSV 只改 RGB，不改 Alpha
            int curAlpha = (working.colorsARGB[editingIdx] >>> 24) & 0xFF;
            int newARGB = (curAlpha << 24) | (rgb & 0x00FFFFFF);
            working.setColor(editingIdx, newARGB);
            refreshLeftMidFromWorking();
            AdvancedColorBridge.applyPreview(working);
        });

        // ====== 右栏 HSV 下方：GreyReverse 三 checkbox 垂直堆叠 ======
        int grStartY = lineY + svSize + 10; // HSV 拾色器下方 10 px
        int grRowH = 22;
        for (int i = 0; i < AdvancedColorBridge.GR_COUNT; i++) {
            final int idx = i;
            String key = switch (i) {
                case 0 -> "text.ssc_addon.adv_color.grey_reverse.primary";
                case 1 -> "text.ssc_addon.adv_color.grey_reverse.accent1";
                default -> "text.ssc_addon.adv_color.grey_reverse.accent2";
            };
            // Vanilla draws the checkbox label at x + 24 without a width limit.
            grChecks[i] = new CheckboxWidget(rightX, grStartY + i * grRowH, colW, 20,
                    Text.translatable(key), working.greyReverse[idx], false) {
                @Override
                public void onPress() {
                    super.onPress();
                    working.greyReverse[idx] = this.isChecked();
                    AdvancedColorBridge.applyPreview(working);
                }
            };
            grChecks[i].setTooltip(Tooltip.of(Text.translatable("text.ssc_addon.adv_color.grey_reverse.tooltip")));
            addDrawableChild(grChecks[i]);
        }

        // ====== 底部：→预设 / 取消 / 保存（3 个按钮居中一行对齐）======
        final int botBtnH = 20;
        final int botBtnW = Math.min(100, (width - 32) / 3);
        final int botGap  = 10;
        int btnY = height - 28;
        int botTotalW = botBtnW * 3 + botGap * 2;
        int botStartX = (width - botTotalW) / 2;
        // → 预设管理：传 this 而不是 this.parent，让预设屏关闭后能返回本屏实例，保留 working 状态
        presetButton = addDrawableChild(ButtonWidget.builder(Text.translatable("text.ssc_addon.adv_color.btn.to_presets"),
                b -> MinecraftClient.getInstance().setScreen(
                        new PalettePresetsScreen(this)
                )).size(botBtnW, botBtnH).position(botStartX, btnY).build());
        // 取消
        addDrawableChild(ButtonWidget.builder(Text.translatable("text.ssc_addon.adv_color.btn.cancel"),
                b -> requestCancel()).size(botBtnW, botBtnH).position(botStartX + botBtnW + botGap, btnY).build());
        // 保存
        saveButton = addDrawableChild(ButtonWidget.builder(Text.translatable("text.ssc_addon.adv_color.btn.save"),
                b -> doSave()).size(botBtnW, botBtnH).position(botStartX + (botBtnW + botGap) * 2, btnY).build());

        // 右上角：重新观看教程
        addDrawableChild(ButtonWidget.builder(Text.translatable("text.ssc_addon.adv_color.tutorial.replay"),
                b -> {
                    tutorialPrompted = true;   // 跳过确认框，直接重放
                    this.client.setScreen(new ColorTutorialOverlay(this, () -> {}, buildTutorialSteps()));
                }).size(88, 16).position(width - 96, 5).build());

        refreshAllFromWorking();

        maybeShowTutorial();
    }

    /** 本次界面会话是否已询问过教程（防止 init 重复触发 / 教程结束返回时再弹）。 */
    private boolean tutorialPrompted = false;

    /** 首次（当前存档未看过）进入颜色编辑器时，先弹「是否查看教程」确认框。 */
    private void maybeShowTutorial() {
        if (this.client == null) return;
        if (tutorialPrompted) return;   // 同一界面实例只问一次，避免 init 重入递归
        String saveId = ClientSaveUtils.getCurrentSaveId();
        SSCAddonClientConfig cfg =
                AutoConfig.getConfigHolder(
                        SSCAddonClientConfig.class).getConfig();
        if (cfg.colorTutorialSeenSaves.contains(saveId)) return;
        tutorialPrompted = true;

        Runnable markSeen = () -> {
            if (!cfg.colorTutorialSeenSaves.contains(saveId)) {
                cfg.colorTutorialSeenSaves.add(saveId);
                AutoConfig.getConfigHolder(
                        SSCAddonClientConfig.class).save();
            }
        };

        // 先弹「是否查看教程」确认框：确认 → 播放教程；取消 → 标记已看过、直接进入编辑界面
        ConfirmScreen confirm = new ConfirmScreen(
                yes -> {
                    if (yes) {
                        this.client.setScreen(new ColorTutorialOverlay(this, markSeen, buildTutorialSteps()));
                    } else {
                        markSeen.run();
                        this.client.setScreen(this);
                    }
                },
                Text.translatable("text.ssc_addon.adv_color.tutorial.prompt.title"),
                Text.translatable("text.ssc_addon.adv_color.tutorial.prompt.body"),
                Text.translatable("text.ssc_addon.adv_color.tutorial.prompt.yes"),
                Text.translatable("text.ssc_addon.adv_color.tutorial.prompt.no"));
        ColorPreviewTextures.attach(confirm, this);
        this.client.setScreen(confirm);
    }

    /** 构造教程步骤列表（高亮区域用屏幕相对坐标实时计算）。 */
    private List<ColorTutorialOverlay.TutorialStep> buildTutorialSteps() {
        List<ColorTutorialOverlay.TutorialStep> steps = new ArrayList<>();
        // 1. 颜色项切换色块（顶部居中）
        steps.add(new ColorTutorialOverlay.TutorialStep(
                () -> {
                    int[] rect = rectOf(colorTabs[0], slotChecks[slotChecks.length - 1]);
                    rect[3] += 14;
                    return rect;
                },
                "text.ssc_addon.adv_color.tutorial.step.swatches"));
        // 2. 颜色修改区域（左 RGBA/Hex + 中滑条 + 右 HSV）
        steps.add(new ColorTutorialOverlay.TutorialStep(
                () -> new int[]{8, COL_TOP - 2, width - 16, height - COL_TOP - 30},
                "text.ssc_addon.adv_color.tutorial.step.edit_area"));
        // 3. 保存 / 导出（底部按钮行：→预设/取消/保存）
        steps.add(new ColorTutorialOverlay.TutorialStep(
                () -> rectOf(presetButton, saveButton),
                "text.ssc_addon.adv_color.tutorial.step.save_export"));
        // 4. 引导点击「→预设管理」按钮，进入预设管理界面并续讲预设教程（必须点该按钮）
        steps.add(new ColorTutorialOverlay.TutorialStep(
                () -> rectOf(presetButton, presetButton),
                "text.ssc_addon.adv_color.tutorial.step.goto_presets",
                () -> {
                    PENDING_PRESET_TUTORIAL = true;
                    MinecraftClient.getInstance().setScreen(
                            new PalettePresetsScreen(this));
                }));
        return steps;
    }

    /** 由调色屏跳到预设屏时置位：预设屏 init 后自动续讲预设教程。 */
    public static boolean PENDING_PRESET_TUTORIAL = false;

    /** 由两个控件计算包围矩形（含小边距）。 */
    private static int[] rectOf(ClickableWidget a,
                                ClickableWidget b) {
        int x1 = Math.min(a.getX(), b.getX());
        int y1 = Math.min(a.getY(), b.getY());
        int x2 = Math.max(a.getX() + a.getWidth(), b.getX() + b.getWidth());
        int y2 = Math.max(a.getY() + a.getHeight(), b.getY() + b.getHeight());
        return new int[]{x1 - 2, y1 - 2, x2 - x1 + 4, y2 - y1 + 4};
    }

    private TextFieldWidget makeNumField(int x, int y, int w, int min, int max, IntConsumer onValid) {
        TextFieldWidget f = new TextFieldWidget(this.textRenderer, x, y, w, 18, Text.literal(""));
        f.setMaxLength(3);
        f.setChangedListener(s -> {
            if (suppressCallbacks) return;
            try {
                int v = Integer.parseInt(s.trim());
                if (v >= min && v <= max) onValid.accept(v);
            } catch (NumberFormatException ignored) {
                LOGGER.debug("Ignoring invalid color input " + s, ignored);
            }
        });
        return f;
    }

    /** 文本/滑条改了某一通道 → 写回 working → 联动其余控件 + 推预览。 */
    private void updateColorChannel(int channel, int v) {
        int argb = working.colorsARGB[editingIdx];
        int a = (argb >>> 24) & 0xFF;
        int r = (argb >>> 16) & 0xFF;
        int g = (argb >>> 8) & 0xFF;
        int b = argb & 0xFF;
        switch (channel) {
            case 0: r = v; break;
            case 1: g = v; break;
            case 2: b = v; break;
            case 3: a = v; break;
        }
        working.setColor(editingIdx, (a << 24) | (r << 16) | (g << 8) | b);
        slotChecks[editingIdx].sync();
        refreshAllFromWorking();
        AdvancedColorBridge.applyPreview(working);
    }

    private void refreshLeftMidFromWorking() {
        suppressCallbacks = true;
        try {
            int argb = working.colorsARGB[editingIdx];
            int a = (argb >>> 24) & 0xFF;
            int r = (argb >>> 16) & 0xFF;
            int g = (argb >>> 8) & 0xFF;
            int b = argb & 0xFF;
            rField.setText(String.valueOf(r)); sliderR.setIntValue(r);
            gField.setText(String.valueOf(g)); sliderG.setIntValue(g);
            bField.setText(String.valueOf(b)); sliderB.setIntValue(b);
            aField.setText(String.valueOf(a)); sliderA.setIntValue(a);
            hexField.setText(toHexString(argb));
        } finally {
            suppressCallbacks = false;
        }
    }

    /** 切换 editingIdx 或外部全量变化时，三栏全部同步。 */
    private void refreshAllFromWorking() {
        refreshLeftMidFromWorking();
        suppressCallbacks = true;
        try {
            hsvPicker.setFromRgb(working.colorsARGB[editingIdx] & 0x00FFFFFF);
        } finally {
            suppressCallbacks = false;
        }
    }

    private void applyHexInput(String s) {
        String t = s.trim();
        if (t.startsWith("#")) t = t.substring(1);
        if (!t.matches("[0-9A-Fa-f]{6}|[0-9A-Fa-f]{8}")) return;
        long parsed;
        try { parsed = Long.parseLong(t, 16); } catch (NumberFormatException e) { return; }
        int argb;
        if (t.length() == 6) {
            int curA = (working.colorsARGB[editingIdx] >>> 24) & 0xFF;
            argb = (curA << 24) | ((int) parsed & 0x00FFFFFF);
        } else {
            argb = (int) parsed;
        }
        working.setColor(editingIdx, argb);
        slotChecks[editingIdx].sync();
        suppressCallbacks = true;
        try {
            int a = (argb >>> 24) & 0xFF;
            int r = (argb >>> 16) & 0xFF;
            int g = (argb >>> 8) & 0xFF;
            int b = argb & 0xFF;
            rField.setText(String.valueOf(r)); sliderR.setIntValue(r);
            gField.setText(String.valueOf(g)); sliderG.setIntValue(g);
            bField.setText(String.valueOf(b)); sliderB.setIntValue(b);
            aField.setText(String.valueOf(a)); sliderA.setIntValue(a);
            hsvPicker.setFromRgb(argb & 0x00FFFFFF);
        } finally {
            suppressCallbacks = false;
        }
        AdvancedColorBridge.applyPreview(working);
    }

    private static String toHexString(int argb) {
        return String.format("%08X", argb);
    }

    // ====== 渲染 ======

    private void drawEditorTitle(DrawContext ctx) {
        int titleLeft = enableCheck.getX() + enableCheck.getWidth() + 4;
        int titleRight = width - 100;
        int titleWidth = Math.min(textRenderer.getWidth(title) + 1, titleRight - titleLeft);
        if (titleWidth <= 0) return;
        int titleCenter = Math.max(titleLeft + titleWidth / 2, Math.min(width / 2, titleRight - (titleWidth + 1) / 2));
        if (textRenderer.getWidth(title) + 1 <= titleWidth * 1.25f) {
            UiText.drawCentered(ctx, textRenderer, title, titleCenter, 8, titleWidth, 0xffffff, true);
            return;
        }
        // Two lines fit between the color toggle and tutorial button even at 320px.
        List<OrderedText> lines = textRenderer.wrapLines(title, titleWidth * 5 / 4 - 1);
        float scale = Math.min(.8f, 2f / Math.max(1, lines.size()));
        ctx.getMatrices().push();
        ctx.getMatrices().translate(titleCenter, 13 - lines.size() * 5 * scale, 0);
        ctx.getMatrices().scale(scale, scale, 1);
        for (int i = 0; i < lines.size(); i++) {
            ctx.drawCenteredTextWithShadow(textRenderer, lines.get(i), 0, i * 10, 0xffffff);
        }
        ctx.getMatrices().pop();
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        this.renderBackground(ctx);
        super.render(ctx, mouseX, mouseY, delta);
        drawEditorTitle(ctx);
        for (int i = 0; i < colorTabs.length; i++) {
            var tab = colorTabs[i];
            int x = tab.getX(), y = tab.getY(), w = tab.getWidth(), h = tab.getHeight();
            boolean selected = i == editingIdx;
            int border = selected ? 0xffffff55 : tab.isSelected() ? 0xffffffff : 0xff151515;
            ctx.fill(x, y, x + w, y + h, 0xff101010);
            ctx.fill(x + 2, y + 2, x + w - 2, y + h - 2, working.colorsARGB[i] | 0xff000000);
            ctx.drawBorder(x, y, w, h, border);
            int center = (x + slotChecks[i].getX() + 20) / 2;
            UiText.drawCentered(ctx, textRenderer, tab.getMessage(), center, y + h + 4, cellW - 3,
                    selected ? 0xffff55 : working.isSlotEnabled(i) ? 0xffffff : 0xaaaaaa, true);
        }

        // 三栏标题 + 通道 label（中栏“滑条”标题改为贴近第一条滑条左上方）
        int colTop = COL_TOP;
        int totalAvail = width - 24;
        int gapBetween = 14;
        int colW = (totalAvail - 2 * gapBetween) / 3;
        int leftX  = 12;
        int midX   = leftX + colW + gapBetween;
        int rightX = midX + colW + gapBetween;
        int lineY = colTop + 14;
        ctx.drawTextWithShadow(this.textRenderer, Text.translatable("text.ssc_addon.adv_color.col.rgba"), leftX, colTop, 0xFFFFAA);
        ctx.drawTextWithShadow(this.textRenderer, Text.translatable("text.ssc_addon.adv_color.col.wheel"), rightX, colTop, 0xFFFFAA);
        // “滑条”标题：贴近第一条滑条左上方（与 init() 里 sliderTopY 取同一公式）
        ctx.drawTextWithShadow(this.textRenderer, Text.translatable("text.ssc_addon.adv_color.col.slider"), midX, sliderTopY - 11, 0xFFFFAA);

        // 左栏 R/G/B/A label
        ctx.drawTextWithShadow(this.textRenderer, Text.literal("R"), leftX + 4, lineY + 5,  0xFF6666);
        ctx.drawTextWithShadow(this.textRenderer, Text.literal("G"), leftX + 4, lineY + 27, 0x66FF66);
        ctx.drawTextWithShadow(this.textRenderer, Text.literal("B"), leftX + 4, lineY + 49, 0x6666FF);
        ctx.drawTextWithShadow(this.textRenderer, Text.literal("A"), leftX + 4, lineY + 71, 0xCCCCCC);

        // 右栏拾色器渲染
        hsvPicker.render(ctx, mouseX, mouseY);
        for (CheckboxWidget check : grChecks) {
            UiText.draw(ctx, textRenderer, check.getMessage(), check.getX() + 24, check.getY() + 6,
                    check.getWidth() - 24, 0xE0E0E0, true);
        }

        // 小窗口缩短预览区，为滑条与底部按钮留出空间。
        int previewW = eyeShadow ? Math.min(108, colW - 4) : 76;
        int previewH = sliderTopY - colTop - 12;
        int previewX = midX + (colW - previewW) / 2;
        int previewY = colTop; // 顶到列顶，最大化可用空间
        ctx.fill(previewX, previewY, previewX + previewW, previewY + previewH, 0x88000000);
        ctx.drawBorder(previewX, previewY, previewW, previewH, 0xFFAAAAAA);
        ClientPlayerEntity player = MinecraftClient.getInstance().player;
        if (player != null) {
            // 预览已由 applyPreview 把 working 推到 PlayerSkinComponent，这里直接渲染玩家即可
            int cx = previewX + previewW / 2;
            PalettePreviewRenderer.drawEntityFollowMouse(ctx, cx, previewY + previewH - 4,
                    Math.min(40, (previewH - 4) / 2), Math.min(previewW - 4, previewH),
                    mouseX - cx, mouseY - (previewY + previewH / 2), player);
        }

        // 状态行：底部按钮上方居中；设置后 5s 内全亮，然后 2s 渐隐至不可见
        if (statusLine != null && !statusLine.getString().isEmpty() && statusSetTimeMs > 0L) {
            long elapsed = System.currentTimeMillis() - statusSetTimeMs;
            int alpha;
            if (elapsed < STATUS_HOLD_MS) {
                alpha = 0xFF;
            } else if (elapsed < STATUS_HOLD_MS + STATUS_FADE_MS) {
                long fadeIn = elapsed - STATUS_HOLD_MS;
                alpha = (int) (0xFF * (1.0 - (double) fadeIn / STATUS_FADE_MS));
                if (alpha < 0) alpha = 0;
                if (alpha > 0xFF) alpha = 0xFF;
            } else {
                alpha = 0;
            }
            if (alpha > 4) {
                int color = (alpha << 24) | 0xAAFFAA;
                UiText.drawCentered(ctx, textRenderer, statusLine, width / 2, height - 42,
                        width - 24, color, true);
            }
        }
    }

    // ====== 每 tick 持续推送预览 ======
    // 必要性：客机 SSC 主包 tick 会用服务端 ColorComponent 覆盖 PlayerSkinComponent，
    // 若不在每 tick 把 working 重新 applyPreview 一次，
    // 从 UnsavedConfirmScreen 返回主屏后下 1 tick 就会被覆盖回"编辑前"颜色。
    @Override
    public void tick() {
        super.tick();
        if (working != null) {
            AdvancedColorBridge.applyPreview(working);
        }
    }

    /** 给 PalettePresetsScreen 等子屏在驻留时持续 push 预览用。 */
    public AdvancedColorBridge.WorkingState getWorkingForPreview() {
        return working;
    }

    /** Presets only update the draft until the player saves the editor. */
    public void applyPaletteData(PaletteCodec.PaletteData data) {
        if (working == null) {
            this.initialSnapshot = AdvancedColorBridge.snapshotFromConfig();
            this.working = initialSnapshot.copy();
            previewTextures.beginEdit();
        }
        working.loadPalette(data);
        AdvancedColorBridge.applyPreview(working);
        if (client != null && client.currentScreen == this) clearAndInit();
    }

    // ====== 鼠标事件转发给 HSV 拾色器 ======

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (hsvPicker != null && hsvPicker.mouseClicked(mx, my, button)) return true;
        return super.mouseClicked(mx, my, button);
    }

    @Override
    public boolean mouseDragged(double mx, double my, int button, double dx, double dy) {
        if (hsvPicker != null && hsvPicker.mouseDragged(mx, my, button, dx, dy)) return true;
        return super.mouseDragged(mx, my, button, dx, dy);
    }

    @Override
    public boolean mouseReleased(double mx, double my, int button) {
        if (hsvPicker != null && hsvPicker.mouseReleased(mx, my, button)) return true;
        return super.mouseReleased(mx, my, button);
    }

    // ====== 关闭 / 保存 / 取消 ======
    @Override
    public void removed() {
        if (hsvPicker != null) hsvPicker.releaseTexture();
        super.removed();
    }


    @Override
    public void close() {
        // ESC 触发——视为请求取消
        requestCancel();
    }

    private void requestCancel() {
        if (isDirty()) {
            // 3 选项未保存确认：保存并退出 / 直接退出 / 返回
            MinecraftClient.getInstance().setScreen(new UnsavedConfirmScreen(this));
        } else {
            performCancel();
        }
    }

    private boolean isDirty() {
        if (initialSnapshot == null) return false;
        if (working.enabled != initialSnapshot.enabled) return true;
        for (int i = 0; i < AdvancedColorBridge.COLOR_COUNT; i++) {
            if (working.colorsARGB[i] != initialSnapshot.colorsARGB[i]) return true;
        }
        for (int i = 0; i < AdvancedColorBridge.GR_COUNT; i++) {
            if (working.greyReverse[i] != initialSnapshot.greyReverse[i]) return true;
        }
        return false;
    }

    private void performCancel() {
        previewTextures.endEdit(false);
        MinecraftClient.getInstance().setScreen(parent);
    }

    private void doSave() {
        AdvancedColorBridge.commitSave(working);
        previewTextures.endEdit(true);
        // 提交后 PlayerSkinComponent 会被服务端同步覆写，无需手动 restoreFromBackup
        MinecraftClient.getInstance().setScreen(parent);
    }

    private final class SlotCheck extends CheckboxWidget {
        private final int slot;

        SlotCheck(int x, int y, int slot) {
            super(x, y, 20, 20, slotNameText(slot), working.isSlotEnabled(slot), false);
            this.slot = slot;
            boolean shadow = eyeShadow && (slot == AdvancedColorBridge.IDX_WHITE_LEFT || slot == AdvancedColorBridge.IDX_WHITE_RIGHT);
            setTooltip(Tooltip.of(Text.translatable(shadow ? "text.ssc_addon.adv_color.slot.shadow_toggle"
                    : "text.ssc_addon.adv_color.slot.toggle", getMessage())));
        }

        @Override
        public void onPress() {
            super.onPress();
            working.setSlotEnabled(slot, isChecked());
            if (slot == editingIdx) refreshAllFromWorking();
            AdvancedColorBridge.applyPreview(working);
        }

        void sync() {
            if (isChecked() != working.isSlotEnabled(slot)) super.onPress();
        }
    }

    private Text slotNameText(int idx) {
        return switch (idx) {
            case AdvancedColorBridge.IDX_PRIMARY -> Text.translatable("text.ssc_addon.adv_color.slot.primary");
            case AdvancedColorBridge.IDX_ACCENT1 -> Text.translatable("text.ssc_addon.adv_color.slot.accent1");
            case AdvancedColorBridge.IDX_ACCENT2 -> Text.translatable("text.ssc_addon.adv_color.slot.accent2");
            case AdvancedColorBridge.IDX_EYE_A   -> Text.translatable("text.ssc_addon.adv_color.slot.eye_a");
            case AdvancedColorBridge.IDX_EYE_B   -> Text.translatable("text.ssc_addon.adv_color.slot.eye_b");
            case AdvancedColorBridge.IDX_WHITE_LEFT -> Text.translatable(eyeShadow
                    ? "text.ssc_addon.adv_color.slot.shadow_left" : "text.ssc_addon.adv_color.slot.white_left");
            case AdvancedColorBridge.IDX_WHITE_RIGHT -> Text.translatable(eyeShadow
                    ? "text.ssc_addon.adv_color.slot.shadow_right" : "text.ssc_addon.adv_color.slot.white_right");
            default -> Text.literal("?");
        };
    }

    // ====== 自定义滑条 ======

    /**
     * R/G/B/A 通道滑条。
     * 显示文本 "X: 123"，0~255 离散。
     */
    private static class RgbSlider extends SliderWidget {
        private final String channelLabel;
        private final IntConsumer onValueChanged;

        RgbSlider(int x, int y, int w, int h, String channelLabel, int initial, IntConsumer onValueChanged) {
            super(x, y, w, h, Text.literal(channelLabel + ": " + initial), initial / 255.0);
            this.channelLabel = channelLabel;
            this.onValueChanged = onValueChanged;
            updateMessage();
        }

        public void setIntValue(int v) {
            this.value = Math.max(0, Math.min(255, v)) / 255.0;
            updateMessage();
        }

        @Override
        protected void updateMessage() {
            int v = (int) Math.round(this.value * 255.0);
            this.setMessage(Text.literal(channelLabel + ": " + v));
        }

        @Override
        protected void applyValue() {
            if (onValueChanged != null) {
                int v = (int) Math.round(this.value * 255.0);
                onValueChanged.accept(v);
            }
        }
    }

    /** 色块按钮：仅作为可点击 + 可叙述区域，vanilla 背景全部抑制；色块本身由 Screen.render() 自行绘制。 */
    private static class SwatchButton extends ButtonWidget {
        SwatchButton(int x, int y, int w, int h, PressAction onPress) {
            super(x, y, w, h, Text.literal(""), onPress, ButtonWidget.DEFAULT_NARRATION_SUPPLIER);
        }
        @Override
        protected void renderButton(DrawContext ctx, int mouseX, int mouseY, float delta) {
            // 不画任何 vanilla 背景，避免 hover 灰色覆盖外部色块绘制
        }
    }

    /** 未保存退出确认：3 选项（保存并退出 / 直接退出 / 返回）。 */
    private static class UnsavedConfirmScreen extends Screen {
        private final AdvancedColorScreen owner;

        protected UnsavedConfirmScreen(AdvancedColorScreen owner) {
            super(Text.translatable("text.ssc_addon.adv_color.confirm.unsaved_title"));
            this.owner = owner;
            ColorPreviewTextures.attach(this, owner);
        }

        @Override
        protected void init() {
            int btnW = 160;
            int btnH = 20;
            int gap  = 6;
            int x = (width - btnW) / 2;
            // 按钮起始 y 放到画面中央 +20，腾出上方空间给标题与说明文字
            int y = height / 2 + 20;

            addDrawableChild(ButtonWidget.builder(
                    Text.translatable("text.ssc_addon.adv_color.confirm.save_and_exit"),
                    b -> owner.doSave()
            ).size(btnW, btnH).position(x, y).build());

            addDrawableChild(ButtonWidget.builder(
                    Text.translatable("text.ssc_addon.adv_color.confirm.discard_and_exit"),
                    b -> owner.performCancel()
            ).size(btnW, btnH).position(x, y + (btnH + gap)).build());

            addDrawableChild(ButtonWidget.builder(
                    Text.translatable("text.ssc_addon.adv_color.confirm.back"),
                    b -> MinecraftClient.getInstance().setScreen(owner)
            ).size(btnW, btnH).position(x, y + (btnH + gap) * 2).build());
        }

        @Override
        public void render(DrawContext ctx, int mx, int my, float delta) {
            this.renderBackground(ctx);
            // 标题与说明文字往上挪，与按钮区分开
            ctx.drawCenteredTextWithShadow(this.textRenderer, this.title, width / 2, height / 2 - 40, 0xFFFFFF);
            ctx.drawCenteredTextWithShadow(this.textRenderer,
                    Text.translatable("text.ssc_addon.adv_color.confirm.unsaved_msg"),
                    width / 2, height / 2 - 20, 0xC0C0C0);
            super.render(ctx, mx, my, delta);
        }

        @Override
        public void tick() {
            // 在确认期间持续把 working 颜色推回预览，
            // 防止客机 tick 用服务端旧 ColorComponent 覆盖回"编辑前"颜色，
            // 这样玩家点"返回继续编辑"时看到的颜色与编辑前的 RGBA 数值一致。
            AdvancedColorBridge
                    .applyPreview(owner.working);
        }

        @Override
        public void close() {
            MinecraftClient.getInstance().setScreen(owner);
        }
    }
}
