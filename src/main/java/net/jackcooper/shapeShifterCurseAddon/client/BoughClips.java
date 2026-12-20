package net.jackcooper.shapeShifterCurseAddon.client;

import com.eliotlash.mclib.math.IValue;
import com.eliotlash.mclib.math.MathBuilder;
import com.eliotlash.mclib.math.Variable;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.fabricmc.fabric.api.resource.SimpleSynchronousResourceReloadListener;
import net.minecraft.resource.ResourceManager;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;
import software.bernie.geckolib.core.molang.functions.CosDegrees;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.Map;

final class BoughClips implements SimpleSynchronousResourceReloadListener {
    private static final Identifier FILE = new Identifier("ssc_addon", "animations/form_bough.animation.json");
    static final BoughClips INSTANCE = new BoughClips();
    static final int STRIDE = 9;
    static final String[] CHANNELS = {"rotation", "position", "scale"};
    private Map<String, Clip> clips = Map.of();
    String[] bones = {};
    BoughJumpPose jumpPose = new BoughJumpPose(bones);

    public Identifier getFabricId() { return FILE; }

    public void reload(ResourceManager manager) {
        Library library = load(manager, FILE);
        bones = library.bones();
        jumpPose = new BoughJumpPose(bones);
        clips = library.clips();
    }

    record Library(String[] bones, Map<String, Clip> clips) {}

    static Library load(ResourceManager manager, Identifier file) {
        JsonObject animations;
        try (var reader = manager.getResourceOrThrow(file).getReader()) {
            animations = JsonParser.parseReader(reader).getAsJsonObject().getAsJsonObject("animations");
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        var names = new LinkedHashSet<String>();
        animations.entrySet().forEach(e -> names.addAll(e.getValue().getAsJsonObject().getAsJsonObject("bones").keySet()));
        String[] bones = names.toArray(String[]::new);
        var loaded = new HashMap<String, Clip>();
        animations.entrySet().forEach(e -> loaded.put(e.getKey(), new Clip(e.getValue().getAsJsonObject(), bones)));
        return new Library(bones, loaded);
    }

    Clip get(String name) { return clips.get(name); }

    static final class Clip {
        final float length;
        final boolean loop;
        final Track[] tracks;
        // Each clip is sampled on its own clock, including when rendering a trail or a figurine.
        // Never set GeckoLib's global query.anim_time during these passes.
        private final Variable time = new Variable("query.anim_time", 0);
        private final Variable pressure = new Variable("variable.press", 0);

        Clip(JsonObject clip, String[] names) {
            length = clip.get("animation_length").getAsFloat();
            loop = clip.get("loop").getAsBoolean();
            JsonObject channels = clip.getAsJsonObject("bones");
            tracks = new Track[names.length * 3];
            MathBuilder expressions = new MathBuilder();
            expressions.register(time);
            expressions.register(pressure);
            expressions.functions.put("math.cos", CosDegrees.class);
            for (int i = 0; i < names.length; i++) {
                JsonObject bone = channels.getAsJsonObject(names[i]);
                if (bone == null) continue;
                for (int c = 0; c < CHANNELS.length; c++) {
                    if (!bone.has(CHANNELS[c])) continue;
                    tracks[i * 3 + c] = new Track(bone.get(CHANNELS[c]), expressions, names[i], CHANNELS[c]);
                }
            }
        }

        void sample(float seconds, float[] pose) {
            sample(seconds, pose, 0, pose.length, false);
        }

        void sampleBrace(float seconds, float lean, float[] pose) {
            pressure.set(lean);
            sample(seconds, pose);
        }

        void sampleBone(int offset, float seconds, float[] pose) {
            sample(seconds, pose, offset, STRIDE, false);
        }

        void offsetFromStart(float[] gait, float[] sample, int offset, float weight) {
            Track rotation = tracks[offset / 3];
            if (rotation == null) return;
            for (int axis = 0; axis < 3; axis++) {
                sample[offset + axis] += weight * MathHelper.wrapDegrees(gait[offset + axis] - rotation.values[axis]);
            }
        }

        void sample(float seconds, float[] pose, int offset, int channels, boolean relative) {
            float t = loop ? Math.max(0, seconds) % length : MathHelper.clamp(seconds, 0, length);
            time.set(t);
            for (int channel = offset; channel < offset + channels; channel += 3) {
                Track track = tracks[channel / 3];
                boolean scale = channel % STRIDE == 6;
                if (track == null) {
                    if (!relative) Arrays.fill(pose, channel, channel + 3, scale ? 1f : 0f);
                } else if (!relative || track.times.length > 1 || track.motion != null) {
                    track.sample(t, pose, channel, relative, scale, loop);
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
        private final IValue[] motion;
        private final boolean[] catmull;
        private final float[] ease;

        Track(JsonElement data, MathBuilder expressions, String bone, String channel) {
            if (data.isJsonArray()) {
                times = new float[1];
                values = new float[3];
                catmull = null;
                ease = null;
                IValue[] axes = null;
                for (int a = 0; a < 3; a++) {
                    var axis = data.getAsJsonArray().get(a).getAsJsonPrimitive();
                    if (axis.isNumber()) {
                        values[a] = axis.getAsFloat();
                        continue;
                    }
                    if (axes == null) axes = new IValue[3];
                    try {
                        axes[a] = expressions.parse(axis.getAsString());
                    } catch (Exception e) {
                        throw new IllegalArgumentException("Invalid animation expression for " + bone + "." + channel + ": " + axis, e);
                    }
                    values[a] = (float)axes[a].get();
                }
                motion = axes;
                return;
            }

            motion = null;
            var entries = data.getAsJsonObject().entrySet().stream()
                    .sorted(Comparator.comparingDouble(e -> Double.parseDouble(e.getKey()))).toList();
            times = new float[entries.size()];
            values = new float[times.length * 3];
            boolean[] curved = null;
            float[] handles = null;
            for (int i = 0; i < entries.size(); i++) {
                times[i] = Float.parseFloat(entries.get(i).getKey());
                JsonElement key = entries.get(i).getValue();
                if (key.isJsonObject()) {
                    var frame = key.getAsJsonObject();
                    if (frame.has("ease")) {
                        if (handles == null) handles = new float[2 * times.length];
                        var pair = frame.getAsJsonArray("ease");
                        handles[2 * i] = pair.get(0).getAsFloat();
                        handles[2 * i + 1] = pair.get(1).getAsFloat();
                    }
                    if (frame.has("lerp_mode") && frame.get("lerp_mode").getAsString().equals("catmullrom")) {
                        if (curved == null) curved = new boolean[times.length];
                        curved[i] = true;
                    }
                    key = frame.get("post");
                }
                for (int a = 0; a < 3; a++) values[i * 3 + a] = key.getAsJsonArray().get(a).getAsFloat();
            }
            catmull = curved;
            ease = handles;
        }

        // Blockbench's flat Bezier handles share a time coordinate on all three axes.
        // Solve the time curve once, then use its parameter for the value curve.
        private float eased(int lo, int hi, float mix) {
            float span = times[hi] - times[lo];
            float a = MathHelper.clamp(ease[lo * 2 + 1] / span, 0, 1);
            float b = 1 - MathHelper.clamp(ease[hi * 2] / span, 0, 1);
            float u = mix;
            for (int i = 0; i < 5; i++) {
                float v = 1 - u;
                float x = u * (3 * v * (a * v + b * u) + u * u);
                float dx = 3 * (a * v * v + 2 * (b - a) * u * v + (1 - b) * u * u);
                if (dx < 1e-6f || Math.abs(x - mix) < 1e-6f) break;
                u = MathHelper.clamp(u - (x - mix) / dx, 0, 1);
            }
            return u * u * (3 - 2 * u);
        }

        void sample(float t, float[] out, int offset, boolean relative, boolean scale, boolean loop) {
            int hi = times.length == 1 ? 0 : Arrays.binarySearch(times, t);
            int lo = hi;
            if (hi < 0) {
                hi = -hi - 1;
                lo = Math.max(0, hi - 1);
                hi = Math.min(hi, times.length - 1);
            }
            float mix = lo == hi ? 0 : (t - times[lo]) / (times[hi] - times[lo]);
            if (lo != hi && ease != null) mix = eased(lo, hi, mix);
            boolean spline = lo != hi && catmull != null && (catmull[lo] || catmull[hi]);
            // Blockbench uses the keys inside the repeated endpoints for a looping spline.
            boolean wrap = loop && times.length >= 3;
            int before = lo > 0 ? lo - 1 : wrap ? times.length - 2 : lo;
            int after = hi + 1 < times.length ? hi + 1 : wrap ? 1 : hi;
            for (int a = 0; a < 3; a++) {
                float value = values[lo * 3 + a];
                if (motion != null && motion[a] != null) value = (float)motion[a].get();
                else if (spline) value = MathHelper.catmullRom(mix, values[before * 3 + a], value,
                        values[hi * 3 + a], values[after * 3 + a]);
                else if (lo != hi) value = MathHelper.lerp(mix, value, values[hi * 3 + a]);
                if (!relative) out[offset + a] = value;
                else if (!scale) out[offset + a] += value - values[a];
                else if (values[a] != 0f) out[offset + a] *= value / values[a];
            }
        }
    }
}
