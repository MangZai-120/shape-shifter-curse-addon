package net.jackcooper.shapeShifterCurseAddon.client.model;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Function;
import java.util.function.UnaryOperator;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.core.animation.Animation;
import software.bernie.geckolib.core.keyframe.BoneAnimation;

/** Cache a derived animation until GeckoLib replaces its source. Fruit clips can also use "|" and "@clip". */
public final class SharedBoneAnimations {
    private record Cached(Animation source, Animation resolved) {}

    private final Map<String, Cached> clips = new HashMap<>();
    private final UnaryOperator<Animation> compose;

    public SharedBoneAnimations() {
        this(UnaryOperator.identity());
    }

    public SharedBoneAnimations(UnaryOperator<Animation> compose) {
        this.compose = compose;
    }

    /** Plain clips need no expansion or cross-clip lookup. */
    public Animation resolve(Animation source) {
        return resolve(source, null);
    }

    public Animation resolve(Animation source, @Nullable Function<String, Animation> lookup) {
        if (source == null) return null;
        // GeckoLib replaces the baked clips on resource reload. The same name can then have new tracks.
        Cached cached = clips.get(source.name());
        if (cached != null && cached.source == source) return cached.resolved;
        Animation resolved = lookup == null ? compose.apply(source) : expand(source, lookup);
        clips.put(source.name(), new Cached(source, resolved));
        return resolved;
    }

    private Animation expand(Animation source, Function<String, Animation> lookup) {
        Animation base = null;
        boolean grouped = false;
        for (var track : source.boneAnimations()) {
            String name = track.boneName();
            if (name.startsWith("@")) {
                if (base != null) throw new IllegalArgumentException("Multiple base animations for " + source.name());
                base = lookup.apply(name.substring(1));
                if (base == null) throw new IllegalArgumentException("Missing " + name + " for " + source.name());
            }
            grouped |= name.contains("|");
        }
        if (base == null && !grouped) return source;
        var tracks = new LinkedHashMap<String, BoneAnimation>();
        if (base != null) addTracks(tracks, base, false);
        addTracks(tracks, source, true);
        return compose.apply(new Animation(source.name(), source.length(), source.loopType(),
                tracks.values().toArray(BoneAnimation[]::new), source.keyFrames()));
    }

    private static void addTracks(Map<String, BoneAnimation> tracks, Animation clip, boolean allowBase) {
        for (var track : clip.boneAnimations()) {
            String name = track.boneName();
            if (name.startsWith("@")) {
                if (!allowBase) throw new IllegalArgumentException("Nested base animation in " + clip.name());
                continue;
            }
            if (!name.contains("|")) {
                tracks.put(name, track);
                continue;
            }
            // Each bone has its own controller cursor and snapshot. Only the baked keyframes are shared.
            for (String bone : name.split("\\|")) {
                tracks.put(bone, new BoneAnimation(bone, track.rotationKeyFrames(),
                        track.positionKeyFrames(), track.scaleKeyFrames()));
            }
        }
    }
}
