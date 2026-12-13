package net.jackcooper.shapeShifterCurseAddon.client.palette;

import net.jackcooper.shapeShifterCurseAddon.client.colorpicker.AdvancedColorBridge;
import net.jackcooper.shapeShifterCurseAddon.palette.PaletteCodec;

public final class PaletteConfigSync {
    private PaletteConfigSync() {}

    public static void apply(PaletteCodec.PaletteData data) {
        var state = AdvancedColorBridge.snapshotFromConfig();
        state.loadPalette(data);
        AdvancedColorBridge.commitSave(state);
    }
}
