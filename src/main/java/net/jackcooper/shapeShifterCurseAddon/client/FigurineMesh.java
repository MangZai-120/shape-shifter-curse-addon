package net.jackcooper.shapeShifterCurseAddon.client;

import com.google.common.base.CaseFormat;
import com.google.gson.JsonObject;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import net.jackcooper.shapeShifterCurseAddon.block.Figurine;
import net.jackcooper.shapeShifterCurseAddon.client.model.BoughGeometry;
import net.jackcooper.shapeShifterCurseAddon.util.FormIdMigration;
import net.minecraft.client.model.Dilation;
import net.minecraft.client.render.FixedColorVertexConsumer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.entity.model.PlayerEntityModel;
import net.minecraft.client.render.model.BakedQuad;
import net.minecraft.client.texture.Sprite;
import net.minecraft.client.util.SpriteIdentifier;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.resource.ResourceManager;
import net.minecraft.screen.PlayerScreenHandler;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RotationAxis;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.slf4j.LoggerFactory;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.cache.object.GeoVertex;
import software.bernie.geckolib.loading.FileLoader;
import software.bernie.geckolib.loading.object.BakedModelFactory;
import software.bernie.geckolib.loading.object.GeometryTree;
import software.bernie.geckolib.util.RenderUtils;

final class FigurineMesh {
    private static final List<String> PLAYER_PARTS = List.of("head", "hat", "body", "jacket",
            "leftArm", "rightArm", "leftLeg", "rightLeg", "leftPants", "rightPants", "leftSleeve", "rightSleeve");
    // The stage-two foxes contain duplicate ear cubes. Keep opposite sides of flat parts distinct.
    private final Set<Face> faces = new LinkedHashSet<>();
    private final Figurine form;

    private FigurineMesh(Figurine form) {
        this.form = form;
    }

    static FigurineMesh load(ResourceManager resources, Figurine form) {
        var mesh = new FigurineMesh(form);
        var origin = FormIdMigration.originLayer(form.formId()).getRight();
        var id = new Identifier(origin.getNamespace(), "ssc_form_model/origins.origin." + origin.getNamespace()
                + "." + origin.getPath() + ".json");
        JsonObject config = FileLoader.loadFile(id, resources);
        mesh.addPlayer(config);
        if (form != Figurine.ORIGINAL_BEFORE_ENABLE && form != Figurine.ORIGINAL_SHIFTER) {
            var model = model(resources, new Identifier(config.get("model").getAsString()));
            FigurinePose.apply(resources, form, model, config);
            Identifier texture = new Identifier(config.get("texture").getAsString());
            var sprite = sprite(texture);
            var matrices = new MatrixStack();
            try (var occlusion = FigurineOcclusion.open(resources, texture)) {
                for (GeoBone root : model.topLevelBones()) mesh.addBone(matrices, root, sprite, occlusion);
                mesh.faces.removeIf(face -> occlusion.hidden(face.vertices));
            }
        }
        if (mesh.faces.isEmpty()) throw new IllegalStateException("No geometry for " + form.formId());
        return mesh;
    }

    private static BakedGeoModel model(ResourceManager resources, Identifier id) {
        var tree = GeometryTree.fromModel(FileLoader.loadModelFile(id, resources));
        BakedGeoModel model = BakedModelFactory.getForNamespace(id.getNamespace()).constructGeoModel(tree);
        BoughGeometry.removeFlatSides(model);
        return model;
    }

    private void addBone(MatrixStack matrices, GeoBone bone, SpriteIdentifier sprite, FigurineOcclusion occlusion) {
        // 摆件只烘焙静态睁眼姿态，不能把闭眼盖片烘进头部。
        if (form == Figurine.ORCAFIS_BABY && OrcafisBabyMotion.EYELID.equals(bone.getName())) return;
        matrices.push();
        RenderUtils.prepMatrixForBone(matrices, bone);
        for (var cube : bone.getCubes()) {
            matrices.push();
            RenderUtils.translateToPivotPoint(matrices, cube);
            RenderUtils.rotateMatrixAroundCube(matrices, cube);
            RenderUtils.translateAwayFromPivotPoint(matrices, cube);
            for (var quad : cube.quads()) {
                if (quad == null) continue;
                var vertices = new GeoVertex[4];
                for (int i = 0; i < 4; i++) {
                    var v = quad.vertices()[i];
                    var pos = matrices.peek().getPositionMatrix().transformPosition(new Vector3f(v.position()));
                    vertices[i] = new GeoVertex(pos, v.texU(), v.texV());
                }
                addFace(sprite, vertices);
                occlusion.face(vertices);
            }
            occlusion.endCube();
            matrices.pop();
        }
        for (GeoBone child : bone.getChildBones()) addBone(matrices, child, sprite, occlusion);
        matrices.pop();
    }

    private void addPlayer(JsonObject config) {
        Set<String> hidden = new HashSet<>();
        if (config.has("hidden")) config.getAsJsonArray("hidden").forEach(part -> hidden.add(part.getAsString()));
        if (hidden.containsAll(PLAYER_PARTS)) return;

        var player = PlayerEntityModel.getTexturedModelData(Dilation.NONE, false).getRoot().createPart(64, 64);
        var matrices = new MatrixStack();
        matrices.translate(0, 1.5, 0);
        matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(180));
        Identifier skin = form == Figurine.ORIGINAL_BEFORE_ENABLE
                ? new Identifier("minecraft", "textures/entity/player/wide/steve.png")
                : new Identifier("shape-shifter-curse", "textures/entity/base_player/ssc_base_skin.png");
        var body = new SkinLayer(sprite(skin), 0);
        var overlay = config.has("overlay") ? new SkinLayer(sprite(new Identifier(config.get("overlay").getAsString())), .002f) : null;
        for (String name : PLAYER_PARTS) {
            if (hidden.contains(name)) continue;
            var part = player.getChild(CaseFormat.LOWER_CAMEL.to(CaseFormat.LOWER_UNDERSCORE, name));
            part.render(matrices, body, 0, 0);
            if (overlay != null) part.render(matrices, overlay, 0, 0);
        }
    }

    private static SpriteIdentifier sprite(Identifier texture) {
        String path = texture.getPath();
        return new SpriteIdentifier(PlayerScreenHandler.BLOCK_ATLAS_TEXTURE,
                new Identifier(texture.getNamespace(), path.substring("textures/".length(), path.length() - 4)));
    }

    // Capture vanilla's wide-arm cuboids with the same UVs and outer clothing as the player renderer.
    private final class SkinLayer extends FixedColorVertexConsumer {
        private final SpriteIdentifier sprite;
        private final float offset;
        private final GeoVertex[] vertices = new GeoVertex[4];
        private int index;
        private Vector3f pos;
        private float u, v;

        private SkinLayer(SpriteIdentifier sprite, float offset) {
            this.sprite = sprite;
            this.offset = offset;
        }

        @Override public VertexConsumer vertex(double x, double y, double z) {
            pos = new Vector3f((float)x, (float)y, (float)z);
            return this;
        }
        @Override public VertexConsumer texture(float u, float v) { this.u = u; this.v = v; return this; }
        @Override public VertexConsumer normal(float x, float y, float z) { pos.add(x * offset, y * offset, z * offset); return this; }
        @Override public VertexConsumer color(int r, int g, int b, int a) { return this; }
        @Override public VertexConsumer overlay(int u, int v) { return this; }
        @Override public VertexConsumer light(int u, int v) { return this; }
        @Override public void next() {
            vertices[index++] = new GeoVertex(pos, u, v);
            if (index == 4) {
                addFace(sprite, vertices);
                index = 0;
            }
        }
    }

    private void addFace(SpriteIdentifier sprite, GeoVertex[] vertices) {
        faces.add(new Face(sprite, List.of(vertices)));
    }

    /** A single conversion from full-size models to miniatures per family and resource reload. */
    static final class Family {
        private final List<FigurineMesh> members = new ArrayList<>();
        private final Map<Figurine, List<BakedQuad>> south = new EnumMap<>(Figurine.class);

        void add(FigurineMesh mesh) {
            members.add(mesh);
        }

        synchronized List<BakedQuad> bake(Figurine form, Function<SpriteIdentifier, Sprite> textures) {
            if (members.isEmpty()) return south.get(form);
            var sprites = new HashMap<SpriteIdentifier, Sprite>();
            var layouts = new ArrayList<Layout>(members.size());
            float familyScale = Float.POSITIVE_INFINITY;
            for (FigurineMesh mesh : members) {
                Layout layout = mesh.measure(sprites, textures);
                if (layout == null) continue;
                layouts.add(layout);
                familyScale = Math.min(familyScale, layout.limit / mesh.form.bodyScale());
            }
            for (Layout layout : layouts) {
                south.put(layout.form, layout.bake(familyScale, sprites));
            }
            members.clear();
            return south.get(form);
        }
    }

    private Layout measure(Map<SpriteIdentifier, Sprite> sprites, Function<SpriteIdentifier, Sprite> textures) {
        // Invisible skin layers must not lift the feet. Keep long tails inside the block while
        // leaving the paws on the raised pad instead of centering the full tail-to-nose span.
        var min = new Vector3f(Float.POSITIVE_INFINITY);
        var max = new Vector3f(Float.NEGATIVE_INFINITY);
        var visible = new ArrayList<Face>();
        for (Face face : faces) {
            if (!face.visible(sprites.computeIfAbsent(face.sprite, textures))) continue;
            visible.add(face);
            for (var vertex : face.vertices) {
                min.min(vertex.position());
                max.max(vertex.position());
            }
        }
        if (visible.isEmpty()) {
            LoggerFactory.getLogger("ssc_addon").error("No visible faces for figurine {}", form.formId());
            return null;
        }
        Vector3f size = new Vector3f(max).sub(min);
        float depth = form.isQuadruped() ? 12.75f : 14;
        float limit = Math.min(12 / size.y, Math.min(14 / size.x, depth / size.z)) / 16;
        float centerZ = MathHelper.clamp(0, max.z - 7.75f / (16 * limit), min.z + 7.75f / (16 * limit));
        return new Layout(form, visible, limit, (max.x + min.x) / 2, min.y, centerZ);
    }

    private record Layout(Figurine form, List<Face> visible, float limit, float centerX, float floor, float centerZ) {
        List<BakedQuad> bake(float familyScale, Map<SpriteIdentifier, Sprite> sprites) {
            // Keep the old footprint as the limit and shrink about the point on the plinth below the body.
            var transform = new Matrix4f().translation(.5f, 1f / 16, .5f)
                    .scale(familyScale * form.bodyScale())
                    .translate(-centerX, -floor, -centerZ);
            var quads = new ArrayList<BakedQuad>(visible.size());
            for (Face face : visible) quads.add(face.quad(sprites.get(face.sprite), transform));
            return List.copyOf(quads);
        }
    }

    private record Face(SpriteIdentifier sprite, List<GeoVertex> vertices) {
        boolean visible(Sprite texture) {
            float u0 = 1, v0 = 1, u1 = 0, v1 = 0;
            for (GeoVertex v : vertices) {
                u0 = Math.min(u0, v.texU());
                v0 = Math.min(v0, v.texV());
                u1 = Math.max(u1, v.texU());
                v1 = Math.max(v1, v.texV());
            }
            var image = texture.getContents();
            int width = image.getWidth(), height = image.getHeight();
            int left = MathHelper.clamp(MathHelper.floor(u0 * width), 0, width - 1);
            int top = MathHelper.clamp(MathHelper.floor(v0 * height), 0, height - 1);
            int right = MathHelper.clamp(MathHelper.ceil(u1 * width), left + 1, width);
            int bottom = MathHelper.clamp(MathHelper.ceil(v1 * height), top + 1, height);
            for (int y = top; y < bottom; y++) {
                for (int x = left; x < right; x++) {
                    if (!image.isPixelTransparent(0, x, y)) return true;
                }
            }
            return false;
        }

        private BakedQuad quad(Sprite texture, Matrix4f transform) {
            float centerU = (vertices.get(0).texU() + vertices.get(2).texU()) / 2;
            float centerV = (vertices.get(0).texV() + vertices.get(2).texV()) / 2;
            var a = vertices.get(0).position();
            var normal = new Vector3f(vertices.get(1).position()).sub(a).cross(new Vector3f(vertices.get(2).position()).sub(a));
            transform.transformDirection(normal).normalize();
            Direction side = Direction.getFacing(normal.x, normal.y, normal.z);
            int packedNormal = (Math.round(normal.x * 127) & 255) | (Math.round(normal.y * 127) & 255) << 8
                    | (Math.round(normal.z * 127) & 255) << 16;
            int[] data = new int[32];
            for (int i = 0; i < 4; i++) {
                var v = vertices.get(i);
                var pos = transform.transformPosition(new Vector3f(v.position()));
                int start = i * 8;
                data[start] = Float.floatToRawIntBits(pos.x);
                data[start + 1] = Float.floatToRawIntBits(pos.y);
                data[start + 2] = Float.floatToRawIntBits(pos.z);
                data[start + 3] = -1;
                data[start + 4] = Float.floatToRawIntBits(texture.getFrameU(uv(v.texU(), centerU)));
                data[start + 5] = Float.floatToRawIntBits(texture.getFrameV(uv(v.texV(), centerV)));
                data[start + 7] = packedNormal;
            }
            return new BakedQuad(data, -1, side, texture, true);
        }

        private static float uv(float value, float center) {
            return 16 * MathHelper.clamp(MathHelper.lerp(.001f, value, center), .0001f, .9999f);
        }
    }
}
