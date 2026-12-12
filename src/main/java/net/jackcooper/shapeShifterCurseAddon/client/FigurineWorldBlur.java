package net.jackcooper.shapeShifterCurseAddon.client;

import com.mojang.blaze3d.platform.GlConst;
import com.mojang.blaze3d.systems.RenderSystem;
import java.io.IOException;
import net.fabricmc.fabric.api.resource.SimpleSynchronousResourceReloadListener;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.Framebuffer;
import net.minecraft.client.gl.GlUniform;
import net.minecraft.client.gl.PostEffectPass;
import net.minecraft.client.gl.SimpleFramebuffer;
import net.minecraft.resource.ResourceManager;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;
import org.joml.Matrix4f;
import org.slf4j.LoggerFactory;

/** Filter the current world frame before the HUD. Never replace GameRenderer's active post processor. */
final class FigurineWorldBlur implements SimpleSynchronousResourceReloadListener, AutoCloseable {
    private SimpleFramebuffer swap;
    private PostEffectPass horizontal, vertical;
    private GlUniform xDirection, yDirection;
    private boolean unavailable;

    @Override public Identifier getFabricId() {
        return new Identifier("ssc_addon", "figurine_world_blur");
    }

    @Override public void reload(ResourceManager manager) {
        close();
        unavailable = false;
    }

    void render(MinecraftClient client, float strength, float delta) {
        if (unavailable) return;
        var main = client.getFramebuffer();
        int width = main.textureWidth, height = main.textureHeight;
        if (width <= 0 || height <= 0) return;
        // WindowFramebuffer starts with nearest sampling even before it initializes the texFilter field.
        boolean linear = main.texFilter == GlConst.GL_LINEAR;
        try {
            if (swap == null || horizontal.input != main || swap.textureWidth != width || swap.textureHeight != height) {
                setup(main, client.getResourceManager());
            }
            // Keep the vanilla blur's sample count integral. Scaling its spacing gives a continuous fade.
            if (!linear) main.setTexFilter(GlConst.GL_LINEAR);
            xDirection.set(strength, 0f);
            yDirection.set(0f, strength);
            RenderSystem.disableBlend();
            RenderSystem.disableDepthTest();
            horizontal.render(delta);
            vertical.render(delta);
        } catch (IOException | RuntimeException e) {
            close();
            unavailable = true;
            LoggerFactory.getLogger("ssc_addon").warn("Figurine blur unavailable until resource reload", e);
        } finally {
            if (!linear) main.setTexFilter(GlConst.GL_NEAREST);
            main.beginWrite(true);
            RenderSystem.enableDepthTest();
        }
    }

    private void setup(Framebuffer main, ResourceManager resources) throws IOException {
        close();
        int width = main.textureWidth, height = main.textureHeight;
        swap = new SimpleFramebuffer(width, height, false, MinecraftClient.IS_SYSTEM_MAC);
        swap.setTexFilter(GlConst.GL_LINEAR);
        horizontal = new PostEffectPass(resources, "blur", main, swap);
        vertical = new PostEffectPass(resources, "blur", swap, main);
        var projection = new Matrix4f().setOrtho(0, width, 0, height, .1f, 1000);
        float radius = MathHelper.clamp(Math.round(height / 360f), 2, 5);
        xDirection = configure(horizontal, projection, radius);
        yDirection = configure(vertical, projection, radius);
    }

    private static GlUniform configure(PostEffectPass pass, Matrix4f projection, float radius) throws IOException {
        pass.setProjectionMatrix(projection);
        var direction = pass.getProgram().getUniformByName("BlurDir");
        var size = pass.getProgram().getUniformByName("Radius");
        if (direction == null || size == null) throw new IOException("Vanilla blur requires BlurDir and Radius");
        size.set(radius);
        return direction;
    }

    @Override public void close() {
        if (horizontal != null) horizontal.close();
        if (vertical != null) vertical.close();
        horizontal = vertical = null;
        xDirection = yDirection = null;
        if (swap != null) {
            swap.delete();
            swap = null;
            MinecraftClient.getInstance().getFramebuffer().beginWrite(true);
        }
    }
}
