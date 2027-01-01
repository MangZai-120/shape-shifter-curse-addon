package net.jackcooper.shapeShifterCurseAddon.client.renderer;

import net.minecraft.client.render.VertexConsumer;
import org.lwjgl.system.MemoryStack;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;

/** Optional public Sodium/Embeddium API. A wrapping consumer may decline bulk writes. */
final class SodiumVertexWriter {
    private static final MethodHandle TRY, PUSH;

    static {
        MethodHandle find = null, push = null;
        try {
            Class<?> writer = Class.forName("net.caffeinemc.mods.sodium.api.vertex.buffer.VertexBufferWriter");
            Class<?> format = Class.forName("net.caffeinemc.mods.sodium.api.vertex.format.VertexFormatDescription");
            var lookup = MethodHandles.publicLookup();
            find = lookup.unreflect(writer.getMethod("tryOf", VertexConsumer.class))
                    .asType(MethodType.methodType(Object.class, VertexConsumer.class));
            push = lookup.unreflect(writer.getMethod("push", MemoryStack.class, long.class, int.class, format))
                    .asType(MethodType.methodType(void.class, Object.class, MemoryStack.class, long.class, int.class, Object.class));
        } catch (ReflectiveOperationException | LinkageError | SecurityException unavailable) {
            find = null;
            push = null;
        }
        TRY = find;
        PUSH = push;
    }

    private SodiumVertexWriter() {}

    static Object format(String name, int stride) {
        if (TRY == null) return null;
        try {
            Class<?> type = Class.forName("net.caffeinemc.mods.sodium.api.vertex.format.common." + name);
            return type.getField("STRIDE").getInt(null) == stride ? type.getField("FORMAT").get(null) : null;
        } catch (ReflectiveOperationException | LinkageError | SecurityException unavailable) {
            return null;
        }
    }

    static Object tryOf(VertexConsumer consumer) {
        if (TRY == null) return null;
        try {
            return (Object) TRY.invokeExact(consumer);
        } catch (RuntimeException | Error e) {
            throw e;
        } catch (Throwable error) {
            throw new IllegalStateException("Cannot query vertex writer", error);
        }
    }

    static void push(Object writer, long address, int count, Object format) {
        try (MemoryStack stack = MemoryStack.stackPush()) {
            PUSH.invokeExact(writer, stack, address, count, format);
        } catch (RuntimeException | Error e) {
            throw e;
        } catch (Throwable error) {
            throw new IllegalStateException("Cannot submit vertices", error);
        }
    }
}
