package net.jackcooper.shapeShifterCurseAddon.util;

/**
 * 跟踪水矛与形态摆件的 GUI 绘制上下文（地面/展示框/手持不经过 DrawContext）。
 * 在统一 drawItem 调用期间设置并在 finally 恢复，供水矛谓词和摆件图标选择使用。
 * 使用 ThreadLocal 保证渲染线程隔离，避免嵌套渲染串扰。
 */
public class RenderContextTracker {
	private static final ThreadLocal<Boolean> GUI_CONTEXT = ThreadLocal.withInitial(() -> false);

	public static boolean isGuiContext() {
		return GUI_CONTEXT.get();
	}

	public static void setGuiContext(boolean value) {
		GUI_CONTEXT.set(value);
	}

	public static void clear() {
		GUI_CONTEXT.set(false);
	}
}
