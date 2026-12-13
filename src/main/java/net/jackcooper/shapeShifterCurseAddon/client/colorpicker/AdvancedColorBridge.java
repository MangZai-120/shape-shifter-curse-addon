package net.jackcooper.shapeShifterCurseAddon.client.colorpicker;

import me.shedaniel.autoconfig.AutoConfig;
import net.jackcooper.shapeShifterCurseAddon.config.SSCAddonClientConfig;
import net.jackcooper.shapeShifterCurseAddon.palette.EyeWhites;
import net.jackcooper.shapeShifterCurseAddon.palette.PaletteCodec;
import net.jackcooper.shapeShifterCurseAddon.state.EyeWhiteComponent;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.onixary.shapeShifterCurseFabric.ShapeShifterCurseFabric;
import net.onixary.shapeShifterCurseFabric.config.PlayerCustomConfig;
import net.onixary.shapeShifterCurseFabric.networking.ModPacketsS2C;
import net.onixary.shapeShifterCurseFabric.player_form.skin.PlayerSkinComponent;
import net.onixary.shapeShifterCurseFabric.player_form.skin.RegPlayerSkinComponent;
import net.onixary.shapeShifterCurseFabric.util.FormTextureUtils;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.minecraft.network.PacketByteBuf;

/** The editor previews locally. Only a save or join sends the palette to the server. */
public final class AdvancedColorBridge {
    private AdvancedColorBridge() {}

    /** 颜色字段索引常量，便于 Screen 内统一寻址。 */
    public static final int IDX_PRIMARY  = 0;
    public static final int IDX_ACCENT1  = 1;
    public static final int IDX_ACCENT2  = 2;
    public static final int IDX_EYE_A    = 3;
    public static final int IDX_EYE_B    = 4;
    public static final int IDX_WHITE_LEFT  = 5;
    public static final int IDX_WHITE_RIGHT = 6;
    public static final int COLOR_COUNT = 7;

    public static final int GR_IDX_PRIMARY = 0;
    public static final int GR_IDX_ACCENT1 = 1;
    public static final int GR_IDX_ACCENT2 = 2;
    public static final int GR_COUNT       = 3;

    /** Screen 当前工作态（ARGB 格式，与 cloth-config 字段保持一致）。 */
    public static final class WorkingState {
        public final int[] colorsARGB = new int[COLOR_COUNT];
        public final boolean[] greyReverse = new boolean[GR_COUNT];
        private final int[] lastAlpha = new int[COLOR_COUNT];
        public boolean enabled;

        // SSC ignores the RGB of a disabled channel but keeps it in the config, packet and sharing code.
        public boolean isSlotEnabled(int slot) {
            return colorsARGB[slot] >>> 24 != 0;
        }

        public void setSlotEnabled(int slot, boolean on) {
            if (isSlotEnabled(slot) == on) return;
            int alpha = lastAlpha[slot];
            if (alpha <= 0 || alpha > 255) alpha = 255;
            setColor(slot, (colorsARGB[slot] & 0xffffff) | (on ? alpha << 24 : 0));
        }

        public void setColor(int slot, int argb) {
            if (argb >>> 24 == 0 && isSlotEnabled(slot)) lastAlpha[slot] = colorsARGB[slot] >>> 24;
            colorsARGB[slot] = argb;
        }

        public EyeWhites eyeWhites() {
            return new EyeWhites(colorsARGB[IDX_WHITE_LEFT], colorsARGB[IDX_WHITE_RIGHT]);
        }

        public void loadPalette(PaletteCodec.PaletteData data) {
            enabled = true;
            setColor(IDX_PRIMARY, Integer.rotateRight(data.primaryRGBA(), 8));
            setColor(IDX_ACCENT1, Integer.rotateRight(data.accent1RGBA(), 8));
            setColor(IDX_ACCENT2, Integer.rotateRight(data.accent2RGBA(), 8));
            setColor(IDX_EYE_A, Integer.rotateRight(data.eyeARGBA(), 8));
            setColor(IDX_EYE_B, Integer.rotateRight(data.eyeBRGBA(), 8));
            setColor(IDX_WHITE_LEFT, data.eyeWhites().left());
            setColor(IDX_WHITE_RIGHT, data.eyeWhites().right());
            greyReverse[GR_IDX_PRIMARY] = data.primaryGreyReverse();
            greyReverse[GR_IDX_ACCENT1] = data.accent1GreyReverse();
            greyReverse[GR_IDX_ACCENT2] = data.accent2GreyReverse();
        }

        public String paletteCode() {
            return PaletteCodec.encode(Integer.rotateLeft(colorsARGB[IDX_PRIMARY], 8),
                    Integer.rotateLeft(colorsARGB[IDX_ACCENT1], 8), Integer.rotateLeft(colorsARGB[IDX_ACCENT2], 8),
                    Integer.rotateLeft(colorsARGB[IDX_EYE_A], 8), Integer.rotateLeft(colorsARGB[IDX_EYE_B], 8),
                    greyReverse[GR_IDX_PRIMARY], greyReverse[GR_IDX_ACCENT1], greyReverse[GR_IDX_ACCENT2], eyeWhites());
        }

        public WorkingState copy() {
            WorkingState s = new WorkingState();
            System.arraycopy(this.colorsARGB, 0, s.colorsARGB, 0, COLOR_COUNT);
            System.arraycopy(this.greyReverse, 0, s.greyReverse, 0, GR_COUNT);
            System.arraycopy(lastAlpha, 0, s.lastAlpha, 0, COLOR_COUNT);
            s.enabled = this.enabled;
            return s;
        }
    }

    /** 从当前 cloth-config 字段读出工作态。 */
    public static WorkingState snapshotFromConfig() {
        PlayerCustomConfig cfg = ShapeShifterCurseFabric.playerCustomConfig;
        WorkingState s = new WorkingState();
        var addon = AutoConfig.getConfigHolder(SSCAddonClientConfig.class).getConfig();
        s.colorsARGB[IDX_WHITE_LEFT] = addon.leftEyeWhite;
        s.colorsARGB[IDX_WHITE_RIGHT] = addon.rightEyeWhite;
        if (addon.colorSlotAlphas != null && addon.colorSlotAlphas.length == COLOR_COUNT) {
            System.arraycopy(addon.colorSlotAlphas, 0, s.lastAlpha, 0, COLOR_COUNT);
        }
        s.enabled = cfg.enable_form_color;
        s.colorsARGB[IDX_PRIMARY] = cfg.primaryColor;
        s.colorsARGB[IDX_ACCENT1] = cfg.accentColor1Color;
        s.colorsARGB[IDX_ACCENT2] = cfg.accentColor2Color;
        s.colorsARGB[IDX_EYE_A]   = cfg.eyeColorA;
        s.colorsARGB[IDX_EYE_B]   = cfg.eyeColorB;
        s.greyReverse[GR_IDX_PRIMARY] = cfg.primaryGreyReverse;
        s.greyReverse[GR_IDX_ACCENT1] = cfg.accent1GreyReverse;
        s.greyReverse[GR_IDX_ACCENT2] = cfg.accent2GreyReverse;
        return s;
    }

    /** 备份打开 Screen 时的客户端 PlayerSkinComponent 状态（颜色 + enable），用于取消时回滚预览。 */
    public static final class PreviewBackup {
        ClientPlayerEntity player;
        FormTextureUtils.ColorSetting colorABGR;
        boolean enabled;
    }

    /** 备份本地预览状态。 */
    public static PreviewBackup backupPreview() {
        ClientPlayerEntity p = MinecraftClient.getInstance().player;
        if (p == null) return null;
        PlayerSkinComponent skin = RegPlayerSkinComponent.SKIN_SETTINGS.get(p);
        PreviewBackup b = new PreviewBackup();
        b.player = p;
        b.colorABGR = skin.getFormColor();
        b.enabled = skin.isEnableFormColor();
        return b;
    }

    /** 把工作态推到客户端 PlayerSkinComponent 实现本地预览（不发包）。 */
    public static void applyPreview(WorkingState s) {
        if (s == null) return;
        ClientPlayerEntity p = MinecraftClient.getInstance().player;
        if (p == null) return;
        PlayerSkinComponent skin = RegPlayerSkinComponent.SKIN_SETTINGS.get(p);
        var preview = ColorPreviewTextures.active();
        if (preview != null) preview.setEyeWhites(s.eyeWhites());
        skin.setEnableFormColor(s.enabled);
        skin.setFormColor(new FormTextureUtils.ColorSetting(
                FormTextureUtils.ARGB2ABGR(s.colorsARGB[IDX_PRIMARY]),
                FormTextureUtils.ARGB2ABGR(s.colorsARGB[IDX_ACCENT1]),
                FormTextureUtils.ARGB2ABGR(s.colorsARGB[IDX_ACCENT2]),
                FormTextureUtils.ARGB2ABGR(s.colorsARGB[IDX_EYE_A]),
                FormTextureUtils.ARGB2ABGR(s.colorsARGB[IDX_EYE_B]),
                s.greyReverse[GR_IDX_PRIMARY],
                s.greyReverse[GR_IDX_ACCENT1],
                s.greyReverse[GR_IDX_ACCENT2]));
    }

    /** 取消：把备份的客户端组件状态还原回去（仅本地，不发包）。 */
    public static void restoreFromBackup(PreviewBackup b) {
        if (b == null) return;
        ClientPlayerEntity p = MinecraftClient.getInstance().player;
        if (p != b.player) return;
        PlayerSkinComponent skin = RegPlayerSkinComponent.SKIN_SETTINGS.get(p);
        skin.setFormColor(b.colorABGR);
        skin.setEnableFormColor(b.enabled);
    }

    /**
     * 提交保存：写回 cloth-config + 持久化 + 发同步包。
     * 注意：必须强制同步（auto_sync_config 可能为 false 时也要发）。
     */
    public static void commitSave(WorkingState s) {
        if (s == null) return;
        PlayerCustomConfig cfg = ShapeShifterCurseFabric.playerCustomConfig;
        cfg.enable_form_color = s.enabled;
        cfg.primaryColor      = s.colorsARGB[IDX_PRIMARY];
        cfg.accentColor1Color = s.colorsARGB[IDX_ACCENT1];
        cfg.accentColor2Color = s.colorsARGB[IDX_ACCENT2];
        cfg.eyeColorA         = s.colorsARGB[IDX_EYE_A];
        cfg.eyeColorB         = s.colorsARGB[IDX_EYE_B];
        cfg.primaryGreyReverse = s.greyReverse[GR_IDX_PRIMARY];
        cfg.accent1GreyReverse = s.greyReverse[GR_IDX_ACCENT1];
        cfg.accent2GreyReverse = s.greyReverse[GR_IDX_ACCENT2];
        var holder = AutoConfig.getConfigHolder(SSCAddonClientConfig.class);
        var addon = holder.getConfig();
        addon.leftEyeWhite = s.colorsARGB[IDX_WHITE_LEFT];
        addon.rightEyeWhite = s.colorsARGB[IDX_WHITE_RIGHT];
        addon.colorSlotAlphas = s.lastAlpha.clone();
        holder.save();
        AutoConfig.getConfigHolder(PlayerCustomConfig.class).save();
        if (MinecraftClient.getInstance().player == null) return;
        applyPreview(s);
        syncAppearance();
    }

    /** Shared by explicit saves and the authenticated JOIN resynchronization. */
    public static void syncAppearance() {
        // SSC 1.10 sends both update_custom_setting and the five-color update_custom_color here.
        ModPacketsS2C.sendUpdateCustomSetting(true);
        var addon = AutoConfig.getConfigHolder(SSCAddonClientConfig.class).getConfig();
        var whites = new EyeWhites(addon.leftEyeWhite, addon.rightEyeWhite);
        EyeWhiteComponent.set(MinecraftClient.getInstance().player, whites);
        if (ClientPlayNetworking.canSend(EyeWhiteComponent.ID)) {
            PacketByteBuf buf = PacketByteBufs.create();
            buf.writeInt(whites.left());
            buf.writeInt(whites.right());
            ClientPlayNetworking.send(EyeWhiteComponent.ID, buf);
        }
    }
}
