package net.jackcooper.shapeShifterCurseAddon.client.evolution;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.text.Text;
import net.jackcooper.shapeShifterCurseAddon.network.SscAddonNetworking;

/**
 * SSCA 进化路线 - 开局形态选择界面（类似书籍的可翻页界面）。
 *
 * <p>玩家在 {@link net.onixary.shapeShifterCurseFabric.custom_ui.StartBookScreenV2 翻开幻形者之书界面} 选择
 * 「SSCA 进化路线」并确认后进入本界面。每一页展示一个可选的 SSCA 进化形态（图标 + 名称 + 描述），
 * 点击「选择此形态」即发包让服务端走 SSCA 进化路线并播放进化动画。</p>
 *
 * <p>使用进化树共用的羊皮纸与手绘头像，翻页和开局选择仍由已同步的路线数据驱动。</p>
 */
public class SscaFormSelectScreen extends EvolutionFormSelectionScreen {

    private final Screen parent;

    public SscaFormSelectScreen(Screen parent) {
        super(Text.translatable("evolution.ssc_addon.start.select.title"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        super.init();
        int py = panelY();

        // 选择此形态
        ButtonWidget choose = paperButton(this.width / 2 - 80, py + PANEL_H - 54, 160, 20,
                Text.translatable("evolution.ssc_addon.start.select.choose"), b -> chooseCurrentForm(), 0);
        choose.active = currentFormPage() != null;
        this.addDrawableChild(choose);

        // 返回
        this.addDrawableChild(paperButton(this.width / 2 - 60, py + PANEL_H - 30, 120, 20,
                Text.translatable("gui.back"), b -> close(), 0));
    }

    private void chooseCurrentForm() {
        FormPage form = currentFormPage();
        if (form == null) {
            return;
        }
        PacketByteBuf buf = PacketByteBufs.create();
        buf.writeString(form.formId().toString());
        ClientPlayNetworking.send(SscAddonNetworking.PACKET_SSCA_START_ROUTE, buf);
        // 关闭所有界面，让玩家看到进化动画
        MinecraftClient.getInstance().setScreen(null);
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        renderFormPage(ctx, mouseX, mouseY, delta, null);
    }

    @Override
    public void close() {
        MinecraftClient.getInstance().setScreen(this.parent);
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
