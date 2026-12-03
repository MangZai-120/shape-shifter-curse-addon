package net.jackcooper.shapeShifterCurseAddon.client;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.fabricmc.fabric.api.resource.SimpleSynchronousResourceReloadListener;
import net.minecraft.resource.ResourceManager;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Comparator;

final class BoughClips implements SimpleSynchronousResourceReloadListener {
    private static final Identifier FILE = new Identifier("ssc_addon", "animations/form_bough.animation.json");
    static final BoughClips INSTANCE = new BoughClips();
    static final int STRIDE = 9;
    static final String[] CHANNELS = {"rotation", "position", "scale"};
    private Map<String, Clip> clips = Map.of();
    String[] bones = {};

    public Identifier getFabricId() { return FILE; }

    public void reload(ResourceManager manager) {
        JsonObject animations;
        try (var reader = manager.getResourceOrThrow(FILE).getReader()) {
            animations = JsonParser.parseReader(reader).getAsJsonObject().getAsJsonObject("animations");
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        var names = new LinkedHashSet<String>();
        for (JsonElement value : animations.entrySet().stream().map(Map.Entry::getValue).toList()) {
            names.addAll(value.getAsJsonObject().getAsJsonObject("bones").keySet());
        }
        bones = names.toArray(String[]::new);
        var loaded = new HashMap<String, Clip>();
        animations.entrySet().forEach(e -> loaded.put(e.getKey(), new Clip(e.getValue().getAsJsonObject(), bones)));
        clips = loaded;
    }

    Clip get(String name) { return clips.get(name); }

    static final class Clip {
        final float length;
        final boolean loop;
        final Track[] tracks;

        Clip(JsonObject clip, String[] names) {
            length = clip.get("animation_length").getAsFloat();
            loop = clip.get("loop").getAsBoolean();
            JsonObject channels = clip.getAsJsonObject("bones");
            tracks = new Track[names.length * 3];
            for (int i = 0; i < names.length; i++) {
                JsonObject bone = channels.getAsJsonObject(names[i]);
                if (bone == null) continue;
                for (int c = 0; c < CHANNELS.length; c++) {
                    if (bone.has(CHANNELS[c])) tracks[i * 3 + c] = new Track(bone.get(CHANNELS[c]));
                }
            }
        }

        void sample(float seconds, float[] pose) {
            sample(seconds, pose, 0, pose.length, false);
        }

        void sampleBone(int offset, float seconds, float[] pose) {
            sample(seconds, pose, offset, STRIDE, false);
        }

        void sample(float seconds, float[] pose, int offset, int channels, boolean relative) {
            float t = loop ? Math.max(0, seconds) % length : MathHelper.clamp(seconds, 0, length);
            for (int channel = offset; channel < offset + channels; channel += 3) {
                Track track = tracks[channel / 3];
                boolean scale = channel % STRIDE == 6;
                if (track == null) {
                    if (!relative) Arrays.fill(pose, channel, channel + 3, scale ? 1f : 0f);
                } else if (!relative || track.times.length > 1) {
                    track.sample(t, pose, channel, relative, scale);
                }
            }
        }

        void overlayOnGait(float[] gait, float[] action, int offset) {
            for (int c = 0; c < 3; c++) {
                Track track = tracks[offset / 3 + c];
                if (track == null) continue;
                for (int axis = 0; axis < 3; axis++) {
                    int i = offset + c * 3 + axis;
                    float initial = track.values[axis];
                    if (c == 2) {
                        if (initial != 0f) gait[i] *= action[i] / initial;
                    } else gait[i] += action[i] - initial;
                }
            }
        }

    }

    private static final class Track {
        final float[] times, values;

        Track(JsonElement data) {
            boolean constant = data.isJsonArray();
            times = constant ? new float[1] : new float[data.getAsJsonObject().size()];
            values = new float[times.length * 3];
            if (constant) read(data, 0);
            else {
                var entries = data.getAsJsonObject().entrySet().stream()
                        .sorted(Comparator.comparingDouble(e -> Double.parseDouble(e.getKey()))).toList();
                for (int i = 0; i < entries.size(); i++) {
                    times[i] = Float.parseFloat(entries.get(i).getKey());
                    read(entries.get(i).getValue(), i);
                }
            }
        }

        void read(JsonElement data, int index) {
            for (int a = 0; a < 3; a++) values[index * 3 + a] = data.getAsJsonArray().get(a).getAsFloat();
        }

        void sample(float t, float[] out, int offset, boolean relative, boolean scale) {
            int hi = Arrays.binarySearch(times, t);
            if (hi < 0) hi = Math.min(-hi - 1, times.length - 1);
            int lo = Math.max(0, hi - 1);
            float mix = lo == hi ? 0 : MathHelper.clamp((t - times[lo]) / (times[hi] - times[lo]), 0f, 1f);
            for (int a = 0; a < 3; a++) {
                float value = MathHelper.lerp(mix, values[lo * 3 + a], values[hi * 3 + a]);
                if (!relative) out[offset + a] = value;
                else if (!scale) out[offset + a] += value - values[a];
                else if (values[a] != 0f) out[offset + a] *= value / values[a];
            }
        }
    }
}
