package net.jackcooper.shapeShifterCurseAddon.client.renderer;

import com.mojang.blaze3d.systems.RenderSystem;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.minecraft.client.gl.VertexBuffer;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.render.BufferRenderer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexFormat;
import net.minecraft.client.render.VertexFormats;
import org.joml.Matrix4f;

/** Fixed position/color quads. Only their model matrix changes between frames. */
final class SpellMesh {
    private static final BufferBuilder UPLOAD = new BufferBuilder(131072);
    private final Consumer<VertexConsumer> build;
    private VertexBuffer buffer;

    SpellMesh(Consumer<VertexConsumer> build) {
        this.build = build;
        ClientLifecycleEvents.CLIENT_STOPPING.register(client -> {
            if (buffer != null) buffer.close();
        });
    }

    void draw(Matrix4f transform) {
        BufferRenderer.resetCurrentVertexBuffer();
        try {
            if (buffer == null) {
                UPLOAD.begin(VertexFormat.DrawMode.QUADS, VertexFormats.POSITION_COLOR);
                build.accept(UPLOAD);
                buffer = new VertexBuffer(VertexBuffer.Usage.STATIC);
                buffer.bind();
                buffer.upload(UPLOAD.end());
            } else {
                buffer.bind();
            }
            Matrix4f view = new Matrix4f(RenderSystem.getModelViewMatrix()).mul(transform);
            buffer.draw(view, RenderSystem.getProjectionMatrix(), RenderSystem.getShader());
        } finally {
            VertexBuffer.unbind();
        }
    }
}
