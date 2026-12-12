package net.jackcooper.shapeShifterCurseAddon.client.renderer;

import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.util.math.MatrixStack;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.joml.Vector4f;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.util.RenderUtils;

/** Draw the baked cubes of one bone, leaving its stack and the shared GeckoLib model untouched. */
final class OrcafisGeometry {
    private final Matrix4f local = new Matrix4f();
    private final Matrix3f localNormals = new Matrix3f();
    private final Quaternionf rotation = new Quaternionf();
    private final Vector3f normal = new Vector3f();
    private final Vector4f vertex = new Vector4f();

    void draw(MatrixStack matrices, GeoBone bone, VertexConsumer buffer, int light, int overlay,
              float red, float green, float blue, float alpha) {
        var entry = matrices.peek();
        var cubes = bone.getCubes();
        for (int i = 0; i < cubes.size(); i++) {
            var cube = cubes.get(i);
            Matrix4f position = entry.getPositionMatrix();
            Matrix3f normals = entry.getNormalMatrix();
            var angles = cube.rotation();
            if (angles.lengthSquared() != 0) {
                var pivot = cube.pivot();
                float x = (float)pivot.x / 16, y = (float)pivot.y / 16, z = (float)pivot.z / 16;
                position = local.set(position).translate(x, y, z);
                normals = localNormals.set(normals);
                // Match GeckoLib's Z, Y, X order for the cube's local rotation.
                if (angles.z != 0) rotate(rotation.rotationZ((float)angles.z));
                if (angles.y != 0) rotate(rotation.rotationY((float)angles.y));
                if (angles.x != 0) rotate(rotation.rotationX((float)angles.x));
                position.translate(-x, -y, -z);
            }
            for (var face : cube.quads()) {
                if (face == null) continue;
                normals.transform(face.normal(), normal);
                RenderUtils.fixInvertedFlatCube(cube, normal);
                for (var point : face.vertices()) {
                    position.transform(vertex.set(point.position(), 1));
                    buffer.vertex(vertex.x, vertex.y, vertex.z, red, green, blue, alpha,
                            point.texU(), point.texV(), overlay, light, normal.x, normal.y, normal.z);
                }
            }
        }
    }

    private void rotate(Quaternionf axis) {
        local.rotate(axis);
        localNormals.rotate(axis);
    }
}
