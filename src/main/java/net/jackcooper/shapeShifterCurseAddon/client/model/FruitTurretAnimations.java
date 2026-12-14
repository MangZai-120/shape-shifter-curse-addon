package net.jackcooper.shapeShifterCurseAddon.client.model;

import com.eliotlash.mclib.math.IValue;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.DoubleUnaryOperator;
import software.bernie.geckolib.core.animation.Animation;
import software.bernie.geckolib.core.keyframe.BoneAnimation;
import software.bernie.geckolib.core.keyframe.Keyframe;
import software.bernie.geckolib.core.keyframe.KeyframeStack;
import software.bernie.geckolib.core.molang.MolangParser;
import software.bernie.geckolib.core.molang.MolangQueries;

/** Secondary motion for the five plants, evaluated on the same local clock as their GeckoLib clips. */
public final class FruitTurretAnimations {
    private static final IValue TIME = MolangParser.INSTANCE.getVariable(MolangQueries.ANIM_TIME);
    private static final IValue ZERO = () -> 0;
    private static final KeyframeStack<Keyframe<IValue>> EMPTY = new KeyframeStack<>(List.of(), List.of(), List.of());

    private FruitTurretAnimations() {}

    public static Animation withFoliage(Animation clip) {
        int split = clip.name().lastIndexOf('.');
        if (split < 0) return clip;
        String stage = clip.name().substring(split + 1);
        boolean idle = stage.equals("idle");
        if (!idle && !stage.equals("grow") && !stage.equals("fire") && !stage.equals("aim") && !stage.equals("wilt")) return clip;
        String plant = clip.name().substring(0, split);
        var tracks = new LinkedHashMap<String, BoneAnimation>();
        for (var track : clip.boneAnimations()) tracks.put(track.boneName(), track);
        var foliage = new Foliage(tracks, stage, clip.length() / 20, plant.equals("animation.fruit_twin_pod"));
        for (int i = 0; i < 7; i++) foliage.leaf("rosette_" + i, 1.05 + .063 * i, 6 + 2 * i, 14 + i * 360.0 / 7);
        foliage.leaf("sprout_l", 1.92, 4, 84);
        foliage.leaf("sprout_r", 2.12, 6, -85);
        if (stage.equals("aim") || stage.equals("fire")) foliage.add("neck", 0, 2, 2.3);
        if (stage.equals("fire")) {
            foliage.add("stalk", 0, 1, 2.3);
            foliage.add("crown", 0, 7, 2.3);
        }
        switch (plant) {
            case "animation.fruit_twin_pod" -> {
                foliage.leaf("fin_left", 3.7, 2, 148);
                foliage.leaf("fin_right", 3.7, 5, 216);
                foliage.leaf("flag_l", 3.32, 7, 66);
                foliage.leaf("flag_r", 3.5, 0, -63);
                if (idle) {
                    foliage.breathe("pod_left", -1.3, -1.6, 0, -2.3);
                    foliage.breathe("pod_right", 1.3, -1.6, 0, 2.3);
                }
            }
            case "animation.fruit_nut_lobber" -> {
                foliage.leaf("autumn_a", 3.52, 1, -116);
                foliage.leaf("autumn_b", 3.52, 3, 116);
                if (idle) foliage.breathe("sling", 1, -3, 0, 0);
            }
            case "animation.fruit_burst_berry" -> {
                for (int i = 0; i < 6; i++) foliage.leaf("thorn_" + i, 3.18 + .12 * i, 1 + 2 * i, 30 + i * 60);
                for (int i = 0; i < 5; i++) foliage.add("fuse_" + i, 0, 5 + i, 7.2);
            }
            case "animation.fruit_dew_bloom" -> {
                for (int i = 0; i < 8; i++) {
                    if (idle) foliage.breathe("lotus_" + i, .74 * i, -5.2, 0, 0);
                    else foliage.add("lotus_" + i, 3.4 + .065 * i, 1 + 2 * i, 2.3);
                }
            }
            case "animation.fruit_honey_drop" -> {
                foliage.leaf("plume_1", 3.09, 1, 145);
                foliage.leaf("plume_2", 3.22, 3, -145);
                for (int i = 0; i < 2; i++) {
                    foliage.add("petal_left" + i, 3.35 + .23 * i, 5 + i, 7.2);
                    foliage.add("petal_right" + i, 3.35 + .23 * i, i, 7.2);
                }
                if (idle) {
                    foliage.breathe("tiny_left", -1, -1, 3, -5);
                    foliage.breathe("tiny_right", 1, -1, 3, -5);
                    foliage.breathe("pendant", .4, -4.4, 0, -5);
                    foliage.breathe("branch", 0, -1, 0, -2);
                } else {
                    foliage.add("tiny_left", 0, 7, 7.2);
                    foliage.add("tiny_right", 0, 2, 7.2);
                }
            }
            default -> { return clip; }
        }
        return new Animation(clip.name(), clip.length(), clip.loopType(), tracks.values().toArray(BoneAnimation[]::new), clip.keyFrames());
    }

    private record Foliage(Map<String, BoneAnimation> tracks, String stage, double seconds, boolean twin) {
        void leaf(String name, double start, int offset, double yaw) {
            if (stage.equals("idle")) breathe(name + "_blade", yaw * .027, -3.7, 0, -1.2);
            else add(name + "_blade", start, offset, name.startsWith("rosette_") ? 3.2 : 6.5);
        }

        void breathe(String name, double delay, double x, double y, double z) {
            if (tracks.containsKey(name)) return;
            IValue wave = sampled(seconds, 8, t -> Math.sin(2 * Math.PI * t + delay));
            var rotation = vector(() -> x * wave.get(), () -> y * wave.get(), () -> z * wave.get());
            tracks.put(name, new BoneAnimation(name, rotation, EMPTY, EMPTY));
        }

        void add(String name, double start, int offset, double amplitude) {
            // A dedicated track (e.g. the healing bloom's opening petals) takes precedence.
            BoneAnimation previous = tracks.get(name);
            if (previous != null && (stage.equals("grow") || !previous.rotationKeyFrames().xKeyframes().isEmpty())) return;
            if (stage.equals("grow")) {
                if (start == 0) return;
                IValue scale = () -> size(TIME.get() - start);
                var uniform = List.of(new Keyframe<>(0, scale, scale));
                tracks.put(name, new BoneAnimation(name, vector(() -> unfurl(TIME.get() - start), ZERO, ZERO),
                        EMPTY, new KeyframeStack<>(uniform, uniform, uniform)));
                return;
            }

            double phase = offset % 9 * .76;
            double rest = Math.sin(phase);
            IValue wave = sampled(seconds, stage.equals("wilt") ? 4 : 12,
                    t -> .66 * amplitude * (Math.sin(2 * Math.PI * t + phase) - rest));
            KeyframeStack<Keyframe<IValue>> rotation;
            if (stage.equals("wilt")) {
                double length = seconds;
                IValue bend = name.endsWith("_blade") ? () -> droop(TIME.get() / length) : () -> 8 * TIME.get() / length;
                rotation = vector(bend, () -> .32 * wave.get(), ZERO);
            } else {
                double frequency = (twin ? 4 : 2) * Math.PI;
                IValue kick = stage.equals("fire") ? sampled(seconds, 12,
                        t -> amplitude * Math.sin(frequency * t + phase * .16) * Math.sin(Math.PI * t)) : ZERO;
                rotation = vector(() -> -wave.get() - .9 * kick.get(), () -> .32 * wave.get(), () -> .36 * kick.get());
            }
            tracks.put(name, new BoneAnimation(name, rotation, previous == null ? EMPTY : previous.positionKeyFrames(),
                    previous == null ? EMPTY : previous.scaleKeyFrames()));
        }

        // Preserve the original linear arcs between phase samples. All three axes read the same two values.
        private static IValue sampled(double seconds, int steps, DoubleUnaryOperator curve) {
            return new IValue() {
                private int segment = -1;
                private double from, to;

                @Override public double get() {
                    double t = TIME.get() * steps / seconds;
                    int i = (int)t;
                    if (segment != i) {
                        from = curve.applyAsDouble((double)i / steps);
                        to = curve.applyAsDouble((double)(i + 1) / steps);
                        segment = i;
                    }
                    return from + (to - from) * (t - i);
                }
            };
        }
    }

    private static double size(double t) {
        if (t < 0) return .001;
        if (t < .27) return .001 + .519 * t / .27;
        if (t < .65) return .52 + .56 * (t - .27) / .38;
        if (t < .89) return 1.08 - .08 * (t - .65) / .24;
        return 1;
    }

    private static double unfurl(double t) {
        if (t < 0) return -36;
        if (t < .38) return -36 + 11 * t / .38;
        if (t < .68) return -25 + 34 * (t - .38) / .30;
        if (t < .89) return 9 - 9 * (t - .68) / .21;
        return 0;
    }

    private static double droop(double t) {
        if (t < .25) return -1.687 * (4 * t);
        if (t < .5) return -1.687 - .063 * (4 * t - 1);
        if (t < .75) return -1.75 + 2.063 * (4 * t - 2);
        return .313 + 5.687 * (4 * t - 3);
    }

    private static KeyframeStack<Keyframe<IValue>> vector(IValue x, IValue y, IValue z) {
        return new KeyframeStack<>(List.of(new Keyframe<>(0, x, x)), List.of(new Keyframe<>(0, y, y)),
                List.of(new Keyframe<>(0, z, z)));
    }
}
