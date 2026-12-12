package net.jackcooper.shapeShifterCurseAddon.client;

import java.util.List;
import net.minecraft.client.render.model.BakedModel;
import net.minecraft.client.render.model.BakedQuad;
import net.minecraft.client.render.model.BasicBakedModel;
import net.minecraft.client.render.model.json.ModelOverrideList;
import net.minecraft.client.render.model.json.ModelTransformationMode;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.random.Random;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/** Reuse the actual textured quads, including their depth, without submitting the back faces of every slot. */
public final class FigurineIcon {
    private FigurineIcon() {}

    public static boolean supports(MatrixStack matrices) {
        Matrix4f m = matrices.peek().getPositionMatrix();
        // Translation, positive scaling and rotations in the screen plane preserve front faces.
        return m.m20() == 0 && m.m21() == 0 && m.m00() * m.m11() > m.m01() * m.m10();
    }

    static BakedModel bake(BakedModel item) {
        var matrices = new MatrixStack();
        item.getTransformation().getTransformation(ModelTransformationMode.GUI).apply(false, matrices);
        var gui = matrices.peek().getPositionMatrix();
        List<BakedQuad> front = item.getQuads(null, null, Random.create(0)).stream()
                .filter(quad -> facesViewer(quad, gui)).toList();
        return new BasicBakedModel(front, FigurineBlockModel.emptySides(), item.useAmbientOcclusion(), item.isSideLit(), item.hasDepth(),
                item.getParticleSprite(), item.getTransformation(), ModelOverrideList.EMPTY);
    }

    private static boolean facesViewer(BakedQuad quad, Matrix4f gui) {
        // Use the actual edges. The six block lighting directions lose the angle of slanted parts.
        int[] data = quad.getVertexData();
        var a = position(data, 0);
        var ab = gui.transformDirection(position(data, 8).sub(a));
        var ac = gui.transformDirection(position(data, 16).sub(a));
        return ab.x * ac.y - ab.y * ac.x >= -1e-8f;
    }

    private static Vector3f position(int[] data, int i) {
        return new Vector3f(Float.intBitsToFloat(data[i]), Float.intBitsToFloat(data[i + 1]),
                Float.intBitsToFloat(data[i + 2]));
    }
}
