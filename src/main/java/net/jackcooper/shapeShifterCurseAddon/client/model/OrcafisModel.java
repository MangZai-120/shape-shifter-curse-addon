package net.jackcooper.shapeShifterCurseAddon.client.model;

import com.eliotlash.mclib.math.Constant;
import com.eliotlash.mclib.math.IValue;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import java.util.List;
import net.jackcooper.shapeShifterCurseAddon.entity.OrcafisEntity;
import net.minecraft.client.MinecraftClient;
import net.minecraft.util.Identifier;
import software.bernie.geckolib.core.animation.Animation;
import software.bernie.geckolib.core.animation.AnimationState;
import software.bernie.geckolib.core.animation.EasingType;
import software.bernie.geckolib.core.keyframe.BoneAnimation;
import software.bernie.geckolib.core.keyframe.Keyframe;
import software.bernie.geckolib.core.keyframe.KeyframeStack;
import software.bernie.geckolib.model.GeoModel;

public final class OrcafisModel extends GeoModel<OrcafisEntity> {
    public static final Identifier GEO = new Identifier("ssc_addon", "geo/orcafis.geo.json");
    private static final Identifier SKIN = new Identifier("ssc_addon", "textures/entity/orcafis/orcafis_boss.png");
    public static final Identifier LAND_SKIN = new Identifier("ssc_addon", "textures/entity/orcafis/orcafis_land.png");
    private static final Identifier MOTHER_WATER = new Identifier("ssc_addon", "textures/entity/orcafis/orcafis_mother_water.png");
    private static final Identifier MOTHER_LAND = new Identifier("ssc_addon", "textures/entity/orcafis/orcafis_mother_land.png");
    private static final Identifier FATHER_WATER = new Identifier("ssc_addon", "textures/entity/orcafis/orcafis_father_water.png");
    public static final Identifier FATHER_LAND = new Identifier("ssc_addon", "textures/entity/orcafis/orcafis_father_land.png");
    private static final Identifier MOTION = new Identifier("ssc_addon", "animations/orcafis.animation.json");
    private final SharedBoneAnimations clips = new SharedBoneAnimations(OrcafisModel::compact);

    @Override public Animation getAnimation(OrcafisEntity entity, String name) {
        return clips.resolve(super.getAnimation(entity, name));
    }

    // GeckoLib searches each axis separately. A fin moving only about X need not
    // walk the same long sequence again for the two axes that never change.
    private static Animation compact(Animation clip) {
        BoneAnimation[] source = clip.boneAnimations();
        BoneAnimation[] tracks = null;
        for (int i = 0; i < source.length; i++) {
            BoneAnimation bone = source[i];
            var rotation = compact(bone.rotationKeyFrames());
            var position = compact(bone.positionKeyFrames());
            var scale = compact(bone.scaleKeyFrames());
            if (rotation == bone.rotationKeyFrames() && position == bone.positionKeyFrames()
                    && scale == bone.scaleKeyFrames()) continue;
            if (tracks == null) tracks = source.clone();
            tracks[i] = new BoneAnimation(bone.boneName(), rotation, position, scale);
        }
        return tracks == null ? clip : new Animation(clip.name(), clip.length(), clip.loopType(), tracks, clip.keyFrames());
    }

    private static KeyframeStack<Keyframe<IValue>> compact(KeyframeStack<Keyframe<IValue>> stack) {
        var x = constantAxis(stack.xKeyframes());
        var y = constantAxis(stack.yKeyframes());
        var z = constantAxis(stack.zKeyframes());
        return x == stack.xKeyframes() && y == stack.yKeyframes() && z == stack.zKeyframes()
                ? stack : new KeyframeStack<>(x, y, z);
    }

    private static List<Keyframe<IValue>> constantAxis(List<Keyframe<IValue>> keys) {
        if (keys.size() < 2 || !(keys.get(0).startValue() instanceof Constant value)) return keys;
        double length = 0;
        for (var key : keys) {
            if (key.easingType() != EasingType.LINEAR || !(key.startValue() instanceof Constant start)
                    || !(key.endValue() instanceof Constant end)
                    || start.get() != value.get() || end.get() != value.get()) return keys;
            length += key.length();
        }
        // Match GeckoLib's baked lists so the per-frame key lookup uses a single iterator type.
        return ObjectArrayList.of(new Keyframe<>(length, value, value));
    }

    @Override public Identifier getModelResource(OrcafisEntity entity) { return GEO; }
    @Override public Identifier getTextureResource(OrcafisEntity entity) {
        boolean onLand = switch (entity.motion()) {
            case WALK, BURROW_ENTER, BURROW_EXIT, BURROW, BREACH, RISE, SWEEP, PLOW, LAND_BITE, ROCK_TOSS, ROLL_LEFT, ROLL_RIGHT -> true;
            case REST, SWALLOW, LAY -> !entity.isTouchingWater();
            default -> false;
        };
        if (entity.isFather()) return onLand ? FATHER_LAND : FATHER_WATER;
        if (entity.isMotherTo(MinecraftClient.getInstance().player)) return onLand ? MOTHER_LAND : MOTHER_WATER;
        return onLand ? LAND_SKIN : SKIN;
    }
    @Override public Identifier getAnimationResource(OrcafisEntity entity) { return MOTION; }

    @Override public void setCustomAnimations(OrcafisEntity entity, long id,
            AnimationState<OrcafisEntity> state) {
        super.setCustomAnimations(entity,id,state);
        // These two unanimated helper bones are common to the render and collision rigs.
        var neck = getAnimationProcessor().getBone("shore_neck_aim");
        var height = getAnimationProcessor().getBone("shore_water_height");
        if (neck != null) neck.setRotX(entity.neckElevation(state.getPartialTick()));
        if (height != null) height.setPosY(16 * entity.undertowOffset());
    }
}
