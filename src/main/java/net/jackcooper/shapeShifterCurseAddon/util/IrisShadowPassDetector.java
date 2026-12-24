package net.jackcooper.shapeShifterCurseAddon.util;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;

/**
 * 通过 Iris 的可选 API 检测阴影渲染阶段。
 *
 * 用于修复 Apoli 的 LivingEntityRendererMixin.preventFeatureRendering
 * 在 Iris 阴影渲染重入路径下触发 sourceStage==null 的 NPE 崩溃。
 */
public final class IrisShadowPassDetector {

    /** 当前线程是否处于「需要跳过 Apoli feature 判断」的渲染上下文。 */
    private static final ThreadLocal<SuppressionScope> SUPPRESS_POWER_QUERY = new ThreadLocal<>();

    private IrisShadowPassDetector() {}

    /** 首次查询时才解析可选 API。每次调用都读取当前实例和当前渲染阶段。 */
    private static final class Iris {
        static final MethodHandle SHADOW_PASS = resolve("isRenderingShadowPass");
        static final MethodHandle SHADER_PACK = resolve("isShaderPackInUse");

        private static MethodHandle resolve(String method) {
            try {
                Class<?> api = Class.forName("net.irisshaders.iris.api.v0.IrisApi");
                var lookup = MethodHandles.publicLookup();
                MethodHandle instance = lookup.findStatic(api, "getInstance", MethodType.methodType(api));
                MethodHandle query = lookup.findVirtual(api, method, MethodType.methodType(boolean.class));
                return MethodHandles.filterReturnValue(instance, query);
            } catch (ReflectiveOperationException | LinkageError | SecurityException unavailable) {
                return null;
            }
        }
    }

    /** 是否真正处于 Iris 阴影 pass（Iris 未安装时恒为 false）。 */
    public static boolean isRenderingShadowPass() {
        return query(Iris.SHADOW_PASS);
    }

    public static boolean isShaderPackInUse() {
        return query(Iris.SHADER_PACK);
    }

    private static boolean query(MethodHandle method) {
        if (method == null) return false;
        try {
            return (boolean) method.invokeExact();
        } catch (Throwable t) {
            return false;
        }
    }

    // ---- ThreadLocal 标志：供 mixin 在 LivingEntityRenderer.render 内设置 ----

    public static SuppressionScope suppressFor(Object owner) {
        var scope = new SuppressionScope(owner, SUPPRESS_POWER_QUERY.get());
        SUPPRESS_POWER_QUERY.set(scope);
        return scope;
    }

    public static boolean hasSuppressScope() {
        return SUPPRESS_POWER_QUERY.get() != null;
    }

    /** 供 PowerHolderComponent 查询 mixin 使用：当前是否应返回空 power 列表以绕开崩溃路径。 */
    public static boolean shouldSuppressPowerQuery(Object owner) {
        var scope = SUPPRESS_POWER_QUERY.get();
        return owner != null && scope != null && scope.owner == owner;
    }

    public static final class SuppressionScope implements AutoCloseable {
        private final Object owner;
        private final SuppressionScope previous;
        private boolean closed;

        private SuppressionScope(Object owner, SuppressionScope previous) {
            this.owner = owner;
            this.previous = previous;
        }

        @Override
        public void close() {
            if (closed) return;
            if (previous == null) SUPPRESS_POWER_QUERY.remove();
            else SUPPRESS_POWER_QUERY.set(previous);
            closed = true;
        }
    }
}
