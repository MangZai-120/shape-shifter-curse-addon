package net.jackcooper.shapeShifterCurseAddon.client;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.onixary.shapeShifterCurseFabric.player_form.IForm;
import net.onixary.shapeShifterCurseFabric.player_form.utils.RegPlayerFormComponent;
import net.jackcooper.shapeShifterCurseAddon.client.evolution.EvolutionFormSelectionScreen;
import net.jackcooper.shapeShifterCurseAddon.network.SscAddonNetworking;

/**
 * 灵能宝珠「转职选择形态」界面（jackcooper 署名新类）。
 *
 * <p>一页一形态翻页展示所有进化形态（图标+名+描述）。玩家当前所处形态那页的「选择此形态」按钮灰显不可点、
 * 并提示「当前形态，不可选」；选定其它进化形态确认后发 {@link SscAddonNetworking#PACKET_JOB_CHANGE_CONFIRM}
 * 到服务端，由 EvolutionManager.startJobChange 校验（≥3 点 + 消耗宝珠）后带动画转职、倒退 3 个里程碑。</p>
 *
 * <p>渲染布局与开局用的 SscaFormSelectScreen 一致（一页一形态、路线数据驱动），但语义是「转职」而非
 * 「开局进入路线」，故独立成类、发不同的确认包，且不改动 onixary 侧原界面。</p>
 */
public class JobChangeSelectScreen extends EvolutionFormSelectionScreen {

    /** 「选择此形态」按钮引用，翻到当前所处形态那页时置灰。 */
    private ButtonWidget chooseButton;

    public JobChangeSelectScreen() {
        super(Text.translatable("evolution.ssc_addon.job_change.select.title"));
    }

    @Override
    protected void init() {
        super.init();
        int py = panelY();

        this.chooseButton = paperButton(this.width / 2 - 80, py + PANEL_H - 54, 160, 20,
                Text.translatable("evolution.ssc_addon.start.select.choose"), b -> chooseCurrentForm(), 0);
        this.addDrawableChild(this.chooseButton);
        updateChooseButtonState();

        this.addDrawableChild(paperButton(this.width / 2 - 60, py + PANEL_H - 30, 120, 20,
                Text.translatable("gui.back"), b -> close(), 0));
    }

    /** 翻到玩家当前所处形态那页时，置灰「选择此形态」按钮（可见但不可点）。 */
    private void updateChooseButtonState() {
        if (chooseButton != null) {
            chooseButton.active = currentFormPage() != null && !isCurrentPageOwnForm();
        }
    }

    /** 当前页形态是否为玩家当前所处形态（不可转职到自身）。 */
    private boolean isCurrentPageOwnForm() {
        FormPage form = currentFormPage();
        if (form == null) {
            return false;
        }
        ClientPlayerEntity p = MinecraftClient.getInstance().player;
        if (p == null) {
            return false;
        }
        IForm nowForm = RegPlayerFormComponent.PLAYER_FORM.get(p).nowForm;
        Identifier nowFormId = (nowForm == null) ? null : nowForm.getFormID();
        return form.formId().equals(nowFormId);
    }

    private void chooseCurrentForm() {
        FormPage form = currentFormPage();
        if (form == null) {
            return;
        }
        if (isCurrentPageOwnForm()) {
            return; // 当前所处形态不可选（双保险，按钮本已置灰）
        }
        PacketByteBuf buf = PacketByteBufs.create();
        buf.writeString(form.formId().toString());
        ClientPlayNetworking.send(SscAddonNetworking.PACKET_JOB_CHANGE_CONFIRM, buf);
        MinecraftClient.getInstance().setScreen(null); // 关界面看变身动画
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        updateChooseButtonState();
        Text status = isCurrentPageOwnForm() ? Text.translatable("evolution.ssc_addon.job_change.current") : null;
        renderFormPage(ctx, mouseX, mouseY, delta, status);
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
