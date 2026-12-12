package net.jackcooper.shapeShifterCurseAddon.client;

import com.google.gson.JsonParseException;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.resource.ResourceManager;
import net.minecraft.resource.metadata.ResourceMetadata;
import net.minecraft.util.Identifier;
import org.joml.Vector3f;
import org.slf4j.LoggerFactory;
import software.bernie.geckolib.cache.object.GeoVertex;

/** Only fully opaque, closed GeckoLib cuboids can hide other faces of a figurine. */
final class FigurineOcclusion implements AutoCloseable {
    private final NativeImage image;
    private final List<Plane[]> solids = new ArrayList<>();
    private final Plane[] sides = new Plane[6];
    private final Vector3f center = new Vector3f();
    private int count;

    private FigurineOcclusion(NativeImage image) {
        this.image = image;
    }

    static FigurineOcclusion open(ResourceManager resources, Identifier texture) {
        try {
            var resource = resources.getResourceOrThrow(texture);
            // A pack can animate the texture or change its frame bounds.
            if (resource.getMetadata() != ResourceMetadata.NONE) return new FigurineOcclusion(null);
            return new FigurineOcclusion(NativeImage.read(resource.getInputStream()));
        } catch (IOException | JsonParseException e) {
            LoggerFactory.getLogger("ssc_addon").warn("Keeping all figurine faces, cannot inspect {}", texture, e);
            return new FigurineOcclusion(null);
        }
    }

    void face(GeoVertex[] vertices) {
        if (image == null || count < 0) return;
        if (!opaque(vertices)) {
            count = -1;
            return;
        }
        var a = vertices[0].position();
        var c = vertices[2].position();
        var normal = new Vector3f(vertices[1].position()).sub(a).cross(new Vector3f(c).sub(a)).normalize();
        sides[count++] = new Plane(normal, normal.dot(a));
        center.add(a).add(c);
    }

    void endCube() {
        if (count == 6 && contains(sides, center.div(12))) solids.add(sides.clone());
        center.zero();
        count = 0;
    }

    boolean hidden(List<GeoVertex> vertices) {
        // The cuboid is convex, so all four corners inside one solid imply the entire quad is inside.
        for (Plane[] solid : solids) {
            if (contains(solid, vertices.get(0).position()) && contains(solid, vertices.get(1).position())
                    && contains(solid, vertices.get(2).position()) && contains(solid, vertices.get(3).position())) return true;
        }
        return false;
    }

    private record Plane(Vector3f normal, float distance) {}

    private static boolean contains(Plane[] solid, Vector3f point) {
        // Leave an inset of one eighth of a model pixel for packed terrain vertices and coplanar shells.
        for (Plane side : solid) {
            if (!(side.normal.dot(point) < side.distance - 1f / 128)) return false;
        }
        return true;
    }

    private boolean opaque(GeoVertex[] vertices) {
        // GeckoLib quads have rectangular UVs. Degenerate or wrapped regions are not occluders.
        float u0 = vertices[0].texU(), u1 = vertices[2].texU();
        float v0 = vertices[0].texV(), v1 = vertices[2].texV();
        if (u0 == u1 || v0 == v1) return false;
        int width = image.getWidth(), height = image.getHeight();
        int left = (int)Math.floor(Math.min(u0, u1) * width);
        int top = (int)Math.floor(Math.min(v0, v1) * height);
        int right = (int)Math.ceil(Math.max(u0, u1) * width);
        int bottom = (int)Math.ceil(Math.max(v0, v1) * height);
        if (left < 0 || top < 0 || right > width || bottom > height) return false;
        for (int y = top; y < bottom; y++) {
            for (int x = left; x < right; x++) {
                if (image.getColor(x, y) >>> 24 != 255) return false;
            }
        }
        return true;
    }

    @Override public void close() {
        if (image != null) image.close();
    }
}
