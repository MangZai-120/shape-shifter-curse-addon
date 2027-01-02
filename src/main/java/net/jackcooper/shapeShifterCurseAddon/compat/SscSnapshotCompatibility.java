package net.jackcooper.shapeShifterCurseAddon.compat;

import java.io.IOException;
import java.nio.file.Files;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.ModContainer;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassVisitor;
import org.objectweb.asm.FieldVisitor;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;

/** Snapshot API check without loading Minecraft or any SSC gameplay class during pre-launch. */
public final class SscSnapshotCompatibility {
    private static final String ROOT = "net/onixary/shapeShifterCurseFabric/";
    private static final String CONTROLLER = ROOT + "render/form_render/sub_controller/FormEyeBlinkController.class";

    private SscSnapshotCompatibility() {}

    // 1.10.4 和移除 Origins 的快照版本号相同，两者甚至都有 PlayerAbilityUtils。
    // 首次选择 Mixin 时只读取 SSC 自身的类文件，不在变换器初始化期间加载游戏类。
    private static final class Snapshot {
        static final boolean POWER_ENGINE = inspect(FabricLoader.getInstance().getModContainer("shape-shifter-curse")
                .orElseThrow(() -> new IllegalStateException("[SSCA] Missing Shape Shifter's Curse")));
    }

    public static boolean usesPowerEngine() {
        return Snapshot.POWER_ENGINE;
    }

    private static boolean inspect(ModContainer ssc) {
        try {
            boolean origins = ssc.findPath(ROOT + "integration/origins/origin/Origin.class").isPresent()
                    && hasMethod(ssc, "player_form/IForm", "getFormLayer", 0)
                    && hasMethod(ssc, "perk/NormalPerk", "addPower", 1);
            boolean engine = ssc.findPath(ROOT + "player_form/ability/RegModifyLayers.class").isPresent()
                    && hasMethod(ssc, "player_form/IForm", "getModifyLayerID", 1)
                    && hasMethod(ssc, "player_form/ability/PlayerAbilityUtils", "reApplyPower", 1);
            if (origins != engine) return engine;
            throw new IllegalStateException("[SSCA] 无法确定 SSC 的能力加载方式 / Unsupported SSC power layout: "
                    + ssc.getMetadata().getVersion().getFriendlyString() + " (Origins=" + origins + ", engine=" + engine + ")");
        } catch (IOException | IllegalArgumentException e) {
            throw new IllegalStateException("[SSCA] Cannot inspect SSC power layout", e);
        }
    }

    private static boolean hasMethod(ModContainer ssc, String owner, String name, int arguments) throws IOException {
        var path = ssc.findPath(ROOT + owner + ".class");
        if (path.isEmpty()) return false;
        boolean[] found = {false};
        new ClassReader(Files.readAllBytes(path.get())).accept(new ClassVisitor(Opcodes.ASM9) {
            @Override public MethodVisitor visitMethod(int access, String method, String descriptor,
                                                       String signature, String[] exceptions) {
                if ((access & Opcodes.ACC_PUBLIC) != 0 && name.equals(method)
                        && Type.getArgumentTypes(descriptor).length == arguments) found[0] = true;
                return null;
            }
        }, ClassReader.SKIP_CODE | ClassReader.SKIP_DEBUG | ClassReader.SKIP_FRAMES);
        return found[0];
    }

    public static boolean supportsMultiEye(byte[] bytecode) {
        boolean[] found = {false};
        new ClassReader(bytecode).accept(new ClassVisitor(Opcodes.ASM9) {
            @Override public FieldVisitor visitField(int access, String name, String descriptor,
                                                     String signature, Object value) {
                if (name.equals("EYE_ROOT_BONES") && descriptor.equals("Ljava/util/List;")
                        && (access & Opcodes.ACC_PUBLIC) != 0) found[0] = true;
                return null;
            }
        }, ClassReader.SKIP_CODE | ClassReader.SKIP_DEBUG | ClassReader.SKIP_FRAMES);
        return found[0];
    }

    public static void requireSupportedSnapshot(ModContainer ssc) {
        boolean supported;
        try {
            var path = ssc.findPath(CONTROLLER);
            supported = path.isPresent() && supportsMultiEye(Files.readAllBytes(path.get()));
        } catch (IOException | IllegalArgumentException exception) {
            throw new IllegalStateException("[SSCA] 无法检查 SSC 快照接口 / Cannot inspect SSC snapshot API", exception);
        }
        if (!supported) throw new IllegalStateException(
                "[SSCA] 当前 SSC 1.10.0 快照缺少多眼骨接口。请使用本次 SSCA 构建附带的 SSC 主包"
                + "（2026-11-04 多眼骨更新或兼容更新版本）；仅相同版本号不足以判断兼容。\n"
                + "[SSCA] This SSC snapshot lacks the multi-eye API. Install the SSC JAR supplied with this SSCA build"
                + " (the 2026-11-04 multi-eye update or a compatible newer build).");
    }
}
