package net.jackcooper.shapeShifterCurseAddon.client.model;

import com.eliotlash.mclib.math.Constant;
import com.eliotlash.mclib.math.IValue;
import com.eliotlash.mclib.utils.Interpolations;
import java.util.Arrays;
import java.util.Map;
import java.util.function.Supplier;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.core.animatable.model.CoreGeoBone;
import software.bernie.geckolib.core.animatable.model.CoreGeoModel;
import software.bernie.geckolib.core.animation.Animation;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.AnimationState;
import software.bernie.geckolib.core.animation.EasingType;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.core.keyframe.AnimationPoint;
import software.bernie.geckolib.core.keyframe.Keyframe;
import software.bernie.geckolib.core.keyframe.KeyframeStack;
import software.bernie.geckolib.core.molang.MolangParser;
import software.bernie.geckolib.core.molang.MolangQueries;
import software.bernie.geckolib.core.state.BoneSnapshot;

/** Both fruit types have a single controller. Geo Render Optimizer hooks this class's process method. */
public class BrainFruitPetals<T extends GeoEntity> extends AnimationController<T> {
    private enum Channel { ROTATION, POSITION, SCALE }

    private final Supplier<RawAnimation> selected;
    private Animation sampledClip;
    private double sampledTick;
    private int[] indices = new int[0];
    private double[] ends = new double[0];
    private KeyframeStack<Keyframe<IValue>> sharedRotation;
    private float rotationX, rotationY, rotationZ;

    public BrainFruitPetals(T fruit, String name, Supplier<RawAnimation> selected) {
        super(fruit, name, state -> state.setAndContinue(selected.get()));
        this.selected = selected;
    }

    @Override
    public void process(CoreGeoModel<T> model, AnimationState<T> state,
                        Map<String, CoreGeoBone> bones, Map<String, BoneSnapshot> snapshots,
                        double time, boolean strict) {
        // Keep GeckoLib in charge of transitions, loops, reloads and resource-pack events.
        if (animationState == State.RUNNING && !shouldResetTick && !needsAnimationReload && lastModel == model
                && triggeredAnimation == null && currentRawAnimation == selected.get()) {
            double tick = adjustTick(time);
            var clip = currentAnimation.animation();
            var events = clip.keyFrames();
            if (tick < clip.length() && events.sounds().length == 0 && events.particles().length == 0
                    && events.customInstructions().length == 0) {
                // The processor drained the previous frame. Avoid rebuilding nine queues per bone.
                boneAnimationQueues.clear();
                MolangParser.INSTANCE.setMemoizedValue(MolangQueries.ANIM_TIME, () -> tick / 20d);
                EasingType easing = overrideEasingTypeFunction.apply(animatable);
                // Advance through each petal track once per loop.
                int channels = clip.boneAnimations().length * 3;
                if (indices.length < channels) {
                    indices = new int[channels];
                    ends = new double[channels];
                } else if (sampledClip != clip || tick < sampledTick) {
                    Arrays.fill(indices, 0, channels, 0);
                }
                sampledClip = clip;
                sampledTick = tick;
                sharedRotation = null;
                int slot = 0;
                for (var track : clip.boneAnimations()) {
                    int base = slot;
                    slot += 3;
                    CoreGeoBone bone = bones.get(track.boneName());
                    if (bone == null) {
                        if (strict) throw new IllegalStateException("Missing bone " + track.boneName() + " in " + clip.name());
                        continue;
                    }
                    BoneSnapshot pose = snapshots.get(track.boneName());
                    if (track.rotationKeyFrames() == sharedRotation) {
                        rotate(bone, pose, rotationX, rotationY, rotationZ);
                    } else if (!track.rotationKeyFrames().xKeyframes().isEmpty()) {
                        apply(track.rotationKeyFrames(), Channel.ROTATION, base, tick, easing, bone, pose);
                    }
                    if (!track.positionKeyFrames().xKeyframes().isEmpty()) {
                        apply(track.positionKeyFrames(), Channel.POSITION, base + 1, tick, easing, bone, pose);
                    }
                    if (!track.scaleKeyFrames().xKeyframes().isEmpty()) {
                        apply(track.scaleKeyFrames(), Channel.SCALE, base + 2, tick, easing, bone, pose);
                    }
                }
                return;
            }
        }
        super.process(model, state, bones, snapshots, time, strict);
    }

    private void apply(KeyframeStack<Keyframe<IValue>> frames, Channel channel, int slot, double tick,
                       EasingType easing, CoreGeoBone bone, BoneSnapshot pose) {
        var times = frames.xKeyframes();
        // GeckoLib bakes the three axes from the same timestamped vector. Locate it once.
        int index = indices[slot];
        double end = index == 0 ? times.get(0).length() : ends[slot];
        while (end <= tick && index + 1 < times.size()) end += times.get(++index).length();
        indices[slot] = index;
        ends[slot] = end;
        double local = end > tick ? tick - (end - times.get(index).length()) : tick;
        boolean rotation = channel == Channel.ROTATION;
        var xFrame = times.get(index);
        var yFrame = frames.yKeyframes().get(index);
        var zFrame = frames.zKeyframes().get(index);
        float x = sample(xFrame, local, easing, rotation, true);
        float y = sample(yFrame, local, easing, rotation, true);
        float z = sample(zFrame, local, easing, rotation, false);
        switch (channel) {
            case ROTATION -> {
                // Grouped petals share only the interpolated offset within this pass.
                // Evaluate MoLang and custom easing separately for every bone.
                if (constantLinear(xFrame, easing) && constantLinear(yFrame, easing) && constantLinear(zFrame, easing)) {
                    sharedRotation = frames;
                    rotationX = x;
                    rotationY = y;
                    rotationZ = z;
                }
                rotate(bone, pose, x, y, z);
            }
            case POSITION -> {
                bone.updatePosition(x, y, z);
                pose.updateOffset(x, y, z);
                pose.startPosAnim();
            }
            case SCALE -> {
                bone.updateScale(x, y, z);
                pose.updateScale(x, y, z);
                pose.startScaleAnim();
            }
        }
    }

    private static boolean constantLinear(Keyframe<IValue> frame, EasingType easing) {
        return (easing == null ? frame.easingType() : easing) == EasingType.LINEAR
                && frame.startValue() instanceof Constant && frame.endValue() instanceof Constant;
    }

    private static void rotate(CoreGeoBone bone, BoneSnapshot pose, float x, float y, float z) {
        var bind = bone.getInitialSnapshot();
        bone.updateRotation(bind.getRotX() + x, bind.getRotY() + y, bind.getRotZ() + z);
        pose.updateRotation(bone.getRotX(), bone.getRotY(), bone.getRotZ());
        pose.startRotAnim();
    }

    private static float sample(Keyframe<IValue> frame, double tick, EasingType easing, boolean rotation, boolean negate) {
        double from = frame.startValue().get();
        double to = frame.endValue().get();
        // Constant rotations already use model-space radians. MoLang expressions return degrees.
        if (rotation) {
            if (!(frame.startValue() instanceof Constant)) from = Math.toRadians(negate ? -from : from);
            if (!(frame.endValue() instanceof Constant)) to = Math.toRadians(negate ? -to : to);
        }
        if ((easing == null ? frame.easingType() : easing) == EasingType.LINEAR) {
            return (float)(tick >= frame.length() ? to : Interpolations.lerp(from, to, tick / frame.length()));
        }
        return (float)EasingType.lerpWithOverride(new AnimationPoint(frame, tick, frame.length(), from, to), easing);
    }
}
