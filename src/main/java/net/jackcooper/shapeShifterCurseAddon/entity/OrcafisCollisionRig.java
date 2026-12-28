package net.jackcooper.shapeShifterCurseAddon.entity;

import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.MathHelper;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import software.bernie.geckolib.core.animation.EasingType;
import software.bernie.geckolib.core.keyframe.AnimationPoint;
import software.bernie.geckolib.core.keyframe.BoneAnimation;
import software.bernie.geckolib.core.keyframe.Keyframe;
import software.bernie.geckolib.core.keyframe.KeyframeStack;
import software.bernie.geckolib.loading.json.typeadapter.BakedAnimationsAdapter;
import software.bernie.geckolib.loading.object.BakedAnimations;
import java.io.IOException;
import java.io.UncheckedIOException;

/** Rebuilds section bounds using the authored geometry and the same clips sampled by the renderer. */
final class OrcafisCollisionRig {
    enum Section { TORSO, HEAD, LOWER_NECK, UPPER_NECK, TAIL_BASE, TAIL_MIDDLE, TAIL_TIP, FLUKE }

    private record Bone(int parent, String name, Vector3f pivot, Vector3f rotation, Section section, List<Vector3f> corners) {}
    private static final String ASSETS = "/assets/ssc_addon/";
    private static final String CLIP_PREFIX = "animation.orcafis.";
    private static final List<Bone> BONES = bones();
    private static final Map<String,BoneAnimation[]> CLIPS = clips();
    private static final ThreadLocal<OrcafisCollisionRig> SAMPLER = ThreadLocal.withInitial(OrcafisCollisionRig::new);

    // Share only scratch space across samples. A returned pose can outlive the next sample.
    private final Matrix4f[] matrices = new Matrix4f[BONES.size()];
    private final Bounds[] bounds = new Bounds[Section.values().length];
    private final Transform pose = new Transform();
    private final Vector3f corner = new Vector3f();

    private OrcafisCollisionRig() {
        for (int i = 0; i < matrices.length; i++) matrices[i] = new Matrix4f();
        for (int i = 0; i < bounds.length; i++) bounds[i] = new Bounds();
    }

    // Build the shared bone/clip tables and the server thread's sampler before the first mob tick.
    static void prepare() {
        SAMPLER.get();
    }

    record Pose(Box[] boxes, Vec3d mouth) {
        Box torso() { return boxes[Section.TORSO.ordinal()]; }
    }

    static Pose sample(OrcafisEntity boss) {
        return sample(boss, 0);
    }

    static Pose sample(OrcafisEntity boss, float delta) {
        float tick = boss.motionTick(delta);
        float yaw = boss.getWorld().isClient ? MathHelper.lerpAngleDegrees(delta, boss.prevBodyYaw, boss.bodyYaw) : boss.bodyYaw;
        OrcafisEntity.Motion clip = boss.isDowned() ? OrcafisEntity.Motion.RISE : boss.motion();
        return SAMPLER.get().sample(clip, boss.getPos(), yaw, boss.bodyScale(),
                boss.animationTick(tick, false), boss.animationTick(tick, true),
                boss.neckElevation(delta), boss.undertowOffset(),boss.surfaceJet());
    }

    static Pose local(OrcafisEntity.Motion motion, int tick) {
        return local(motion, tick, 0);
    }

    static Pose local(OrcafisEntity.Motion motion, int tick, float neckPitch) {
        return SAMPLER.get().sample(motion,Vec3d.ZERO,0,1,OrcafisEntity.animationTick(motion,tick,false,motion.ticks),
                OrcafisEntity.animationTick(motion,tick,true,motion.ticks),neckPitch,0,false);
    }

    private Pose sample(OrcafisEntity.Motion motion, Vec3d origin, float yaw, float bodyScale,
                               double bodyTick, double turnTick, float neckPitch, float waterOffset, boolean surfaceJet) {
        var turn = switch (motion) {
            case WATER_LUNGE, DASH -> OrcafisEntity.Motion.DASH;
            case RETURN -> OrcafisEntity.Motion.RETURN;
            default -> null;
        };
        BoneAnimation[] body = CLIPS.get(surfaceJet ? OrcafisEntity.SURFACE_JET_CLIP : turn == null ? motion.clip : "swim");
        BoneAnimation[] overlay = turn == null ? null : CLIPS.get(turn.clip);
        for (Bounds bound : bounds) bound.reset();
        Vec3d mouth = origin;
        for (int index = 0; index < BONES.size(); index++) {
            Bone bone = BONES.get(index);
            pose.reset(bone.rotation);
            pose.apply(body[index],bodyTick);
            if (overlay != null) pose.apply(overlay[index],turnTick);
            if (bone.name.equals("shore_neck_aim")) pose.rotation.x += neckPitch;
            if (bone.name.equals("shore_water_height")) pose.position.y += waterOffset;
            Matrix4f transform = matrices[index];
            if (bone.parent < 0) {
                transform.rotationY((180 - yaw)*MathHelper.RADIANS_PER_DEGREE);
                if (bodyScale != 1) transform.scale(bodyScale);
            } else transform.set(matrices[bone.parent]);
            transform.translate(pose.position).translate(bone.pivot)
                    .rotateZYX(pose.rotation.z,pose.rotation.y,pose.rotation.x)
                    .scale(pose.scale).translate(-bone.pivot.x,-bone.pivot.y,-bone.pivot.z);
            if (bone.name.equals("Head") || bone.name.equals("mouth")) {
                corner.set(0, OrcafisEntity.LIP_Y, OrcafisEntity.LIP_Z);
                Vec3d lip = origin.add(new Vec3d(transform.transformPosition(corner)));
                mouth = bone.name.equals("Head") ? lip : mouth.lerp(lip,.5);
            }
            if (bone.section == null || bone.corners.isEmpty()) continue;
            int section = bone.section.ordinal();
            for (int i = 0; i < bone.corners.size(); i++)
                bounds[section].include(transform.transformPosition(bone.corners.get(i),corner));
        }
        Box[] boxes = new Box[bounds.length];
        for (int i = 0; i < boxes.length; i++) boxes[i] = bounds[i].box(origin);
        return new Pose(boxes,mouth);
    }

    private static final class Transform {
        final Vector3f rotation = new Vector3f(), position = new Vector3f(), scale = new Vector3f();
        Vector3f restRotation;

        void reset(Vector3f restRotation) {
            this.restRotation = restRotation;
            rotation.set(restRotation);
            position.zero();
            scale.set(1);
        }

        void apply(BoneAnimation animation, double tick) {
            if (animation == null) return;
            if (sample(animation.rotationKeyFrames(), tick, rotation)) rotation.add(restRotation);
            if (sample(animation.positionKeyFrames(), tick, position)) position.mul(-1f/16, 1f/16, 1f/16);
            sample(animation.scaleKeyFrames(), tick, scale);
        }

        // GeckoLib bakes the three axes of each channel on a single timeline.
        private static boolean sample(KeyframeStack<?> frames, double tick, Vector3f out) {
            var x = frames.xKeyframes();
            if (x.isEmpty()) return false;
            int i = 0;
            while (i < x.size() - 1 && tick >= x.get(i).length()) {
                tick -= x.get(i++).length();
            }
            out.set(at(x.get(i), tick), at(frames.yKeyframes().get(i), tick), at(frames.zKeyframes().get(i), tick));
            return true;
        }

        private static float at(Keyframe<?> frame, double tick) {
            if (tick >= frame.length()) return (float)frame.endValue().get();
            return (float)EasingType.lerpWithOverride(new AnimationPoint(frame,tick,frame.length(),
                    frame.startValue().get(),frame.endValue().get()),null);
        }
    }

    private static List<Bone> bones() {
        JsonArray nodes = read("geo/orcafis.geo.json").getAsJsonArray("minecraft:geometry")
                .get(0).getAsJsonObject().getAsJsonArray("bones");
        // Parents precede children. Keep just the collision sections and their ancestors.
        Set<String> required = new HashSet<>();
        for (int i = nodes.size() - 1; i >= 0; i--) {
            JsonObject bone = nodes.get(i).getAsJsonObject();
            String name = bone.get("name").getAsString();
            if (section(name) != null) required.add(name);
            if (required.contains(name) && bone.has("parent")) required.add(bone.get("parent").getAsString());
        }
        Map<String,Integer> indexes = new HashMap<>();
        List<Bone> result = new ArrayList<>();
        for (var node : nodes) {
            JsonObject json = node.getAsJsonObject();
            String name = json.get("name").getAsString();
            if (!required.contains(name)) continue;
            int parent = json.has("parent") ? indexes.get(json.get("parent").getAsString()) : -1;
            Section section = section(name);
            List<Vector3f> corners = section == null ? List.of() : corners(json.getAsJsonArray("cubes"));
            indexes.put(name,result.size());
            result.add(new Bone(parent,name,point(json,"pivot"),rotation(json),section,corners));
        }
        return List.copyOf(result);
    }

    private static Section section(String bone) {
        return switch (bone) {
            case "body6", "upbody_1", "upbody_2", "upbody_3" -> Section.TORSO;
            case "Head", "mouth" -> Section.HEAD;
            case "neck_behind", "neck2_behind", "neck3_behind" -> Section.LOWER_NECK;
            case "neck4_behind", "neck5_behind", "Head6_behind" -> Section.UPPER_NECK;
            case "tail", "tail2" -> Section.TAIL_BASE;
            case "tail3_l_or_r", "tail6" -> Section.TAIL_MIDDLE;
            case "tail9", "tail8" -> Section.TAIL_TIP;
            case "tail_left", "tail_right" -> Section.FLUKE;
            default -> null;
        };
    }

    private static List<Vector3f> corners(JsonArray cubes) {
        if (cubes == null) return List.of();
        List<Vector3f> corners = new ArrayList<>();
        for (var element : cubes) {
            JsonObject cube = element.getAsJsonObject();
            Vector3f origin = point(cube,"origin");
            Vector3f size = point(cube,"size");
            Vector3f pivot = point(cube,"pivot");
            Vector3f angle = rotation(cube);
            Matrix4f transform = new Matrix4f().translate(pivot).rotateZYX(angle.z,angle.y,angle.x)
                    .translate(-pivot.x,-pivot.y,-pivot.z);
            for (int corner = 0; corner < 8; corner++) {
                corners.add(transform.transformPosition(new Vector3f(
                        origin.x + ((corner&1) == 0 ? 0 : size.x),
                        origin.y + ((corner&2) == 0 ? 0 : size.y),
                        origin.z + ((corner&4) == 0 ? 0 : size.z))));
            }
        }
        return List.copyOf(corners);
    }

    private static Vector3f point(JsonObject object, String key) {
        return vector(object,key).mul(-1f/16,1f/16,1f/16);
    }

    private static Vector3f rotation(JsonObject object) {
        float radians = MathHelper.RADIANS_PER_DEGREE;
        return vector(object,"rotation").mul(-radians,-radians,radians);
    }

    private static Vector3f vector(JsonObject object, String key) {
        JsonArray vector = object.getAsJsonArray(key);
        return vector == null ? new Vector3f() : new Vector3f(vector.get(0).getAsFloat(),vector.get(1).getAsFloat(),vector.get(2).getAsFloat());
    }

    private static Map<String,BoneAnimation[]> clips() {
        var gson = new GsonBuilder().registerTypeAdapter(BakedAnimations.class,new BakedAnimationsAdapter()).create();
        BakedAnimations baked = gson.fromJson(read("animations/orcafis.animation.json").get("animations"),BakedAnimations.class);
        Map<String,BoneAnimation[]> clips = new HashMap<>();
        Map<String,Integer> indexes = new HashMap<>();
        for (int i = 0; i < BONES.size(); i++) indexes.put(BONES.get(i).name, i);
        baked.animations().forEach((name,animation) -> {
            BoneAnimation[] tracks = new BoneAnimation[BONES.size()];
            for (BoneAnimation track : animation.boneAnimations()) {
                Integer index = indexes.get(track.boneName());
                if (index != null) tracks[index] = track;
            }
            if (name.startsWith(CLIP_PREFIX)) clips.put(name.substring(CLIP_PREFIX.length()),tracks);
        });
        return Map.copyOf(clips);
    }

    private static JsonObject read(String relativePath) {
        try (var stream = OrcafisCollisionRig.class.getResourceAsStream(ASSETS + relativePath)) {
            if (stream == null) throw new IllegalStateException("Missing Orcafis asset " + relativePath);
            return JsonParser.parseReader(new InputStreamReader(stream,StandardCharsets.UTF_8)).getAsJsonObject();
        } catch (IOException failure) {
            throw new UncheckedIOException(failure);
        }
    }

    private static final class Bounds {
        final Vector3f min = new Vector3f(), max = new Vector3f();
        void reset() {
            min.set(Float.POSITIVE_INFINITY);
            max.set(Float.NEGATIVE_INFINITY);
        }
        void include(Vector3f corner) { min.min(corner); max.max(corner); }
        Box box(Vec3d origin) {
            if (min.x > max.x) return null;
            return new Box(min.x+origin.x, min.y+origin.y, min.z+origin.z,
                    max.x+origin.x, max.y+origin.y, max.z+origin.z);
        }
    }
}
