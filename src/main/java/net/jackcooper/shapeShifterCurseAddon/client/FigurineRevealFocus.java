package net.jackcooper.shapeShifterCurseAddon.client;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.resource.ResourceManagerHelper;
import net.minecraft.client.MinecraftClient;
import net.minecraft.resource.ResourceType;
import net.minecraft.util.Util;
import net.minecraft.util.math.MathHelper;

import static net.jackcooper.shapeShifterCurseAddon.client.FigurineReveal.BURST;
import static net.jackcooper.shapeShifterCurseAddon.client.FigurineReveal.EXIT;
import static net.jackcooper.shapeShifterCurseAddon.client.FigurineReveal.smooth;

/** The world keeps rendering for the last second of the mix, even after the screen has closed. */
public final class FigurineRevealFocus {
    private static final float QUIET = .25f;
    private static final float SHOWCASE = .45f;
    private static final long RESTORE_MS = 1000;
    private static final FigurineWorldBlur BLUR = new FigurineWorldBlur();
    private static FigurineRevealFocus current;

    private final long start;
    private final float initialGain;
    private long released = -1;
    private float releaseGain;

    private FigurineRevealFocus(long start, float initialGain) {
        this.start = start;
        this.initialGain = initialGain;
    }

    static void register() {
        ResourceManagerHelper.get(ResourceType.CLIENT_RESOURCES).registerReloadListener(BLUR);
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> reset());
        ClientLifecycleEvents.CLIENT_STOPPING.register(client -> reset());
        // A minimized window can skip world renders while the sound engine continues to play.
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (current != null) update(Util.getMeasuringTimeMs());
        });
    }

    static void begin(long now) {
        float gain = current == null ? 1 : current.gain(now);
        current = new FigurineRevealFocus(now, gain);
    }

    static void release() {
        if (current == null || current.released != -1) return;
        long now = Util.getMeasuringTimeMs();
        current.releaseGain = current.gain(now);
        current.released = now;
    }

    private float gain(long now) {
        if (released != -1) {
            return MathHelper.lerp(smooth(now - released, 0, RESTORE_MS), releaseGain, 1);
        }
        float elapsed = (now - start) * .001f;
        if (elapsed < BURST) return MathHelper.lerp(smooth(elapsed, 0, .18f), initialGain, QUIET);
        return MathHelper.lerp(smooth(elapsed, BURST, EXIT), QUIET, SHOWCASE);
    }

    private static float update(long now) {
        if (current.released != -1 && now - current.released >= RESTORE_MS) {
            reset();
            return 0;
        }
        float gain = current.gain(now);
        FigurineRevealAudio.setGain(gain);
        return (1 - gain) / (1 - QUIET);
    }

    public static void afterWorld(float tickDelta) {
        if (current == null) return;
        float strength = update(Util.getMeasuringTimeMs());
        if (strength > .001f) BLUR.render(MinecraftClient.getInstance(), strength, tickDelta);
    }

    private static void reset() {
        current = null;
        FigurineRevealAudio.setGain(1);
        BLUR.close();
    }
}
