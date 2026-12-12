package net.jackcooper.shapeShifterCurseAddon.client.model;

import java.io.IOException;
import net.fabricmc.fabric.api.resource.SimpleSynchronousResourceReloadListener;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.resource.ResourceManager;
import net.minecraft.util.Identifier;
import org.slf4j.LoggerFactory;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.cache.object.GeoBone;

public final class BoughGeometry implements SimpleSynchronousResourceReloadListener {
    public static final BoughGeometry INSTANCE = new BoughGeometry();
    private static final Identifier EMPTY = new Identifier("ssc_addon", "textures/form_bough/empty.png");
    private RenderLayer emptyBody, emptyArm;

    private BoughGeometry() {}

    @Override public Identifier getFabricId() { return EMPTY; }

    @Override public void reload(ResourceManager manager) {
        emptyBody = emptyArm = null;
        // A resource pack may replace the placeholder, and a player skin may select a different texture.
        var resource = manager.getResource(EMPTY);
        if (resource.isEmpty()) return;
        try (var stream = resource.get().getInputStream(); var image = NativeImage.read(stream)) {
            if (image.getWidth() == 1 && image.getHeight() == 1 && image.getColor(0, 0) >>> 24 == 0) {
                emptyBody = RenderLayer.getEntityTranslucentEmissive(EMPTY);
                emptyArm = RenderLayer.getEntityTranslucent(EMPTY);
            }
        } catch (IOException e) {
            LoggerFactory.getLogger("ssc_addon").warn("Cannot inspect {}, rendering the full Bough layer", EMPTY, e);
        }
    }

    public boolean isEmptyLayer(RenderLayer layer) {
        return layer != null && (layer == emptyBody || layer == emptyArm);
    }

    public static void removeFlatSides(BakedGeoModel model) {
        for (GeoBone root : model.topLevelBones()) removeFlatSides(root);
    }

    private static void removeFlatSides(GeoBone bone) {
        // Box UVs give a flat leaf six faces. GeckoLib already skips null faces for per-face UVs.
        // Check the baked edges so inflated petals keep their actual thickness and both visible sides.
        for (var cube : bone.getCubes()) {
            var faces = cube.quads();
            for (int i = 0; i < faces.length; i++) {
                if (faces[i] == null) continue;
                var v = faces[i].vertices();
                if (v[0].position().equals(v[1].position(), 0f) && v[2].position().equals(v[3].position(), 0f)
                        || v[0].position().equals(v[3].position(), 0f) && v[1].position().equals(v[2].position(), 0f)) {
                    faces[i] = null;
                }
            }
        }
        for (GeoBone child : bone.getChildBones()) removeFlatSides(child);
    }
}
