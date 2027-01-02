package net.jackcooper.shapeShifterCurseAddon.client;

import java.util.LinkedHashMap;
import java.util.Map;
import net.jackcooper.shapeShifterCurseAddon.compat.SscSnapshotCompatibility;
import net.jackcooper.shapeShifterCurseAddon.util.FormIdMigration;
import net.minecraft.resource.Resource;
import net.minecraft.resource.ResourceManager;
import net.minecraft.util.Identifier;
import net.minecraft.util.Pair;
import net.onixary.shapeShifterCurseFabric.render.form_render.FormRenderUtils;
import net.onixary.shapeShifterCurseFabric.render.form_render.FormRenderer;
import org.jetbrains.annotations.Nullable;

/** Keep the form keys across client reloads, never the renderer or the selected resource pack. */
public final class FormModelLookup {
    private static final String MODELS = "ssc_form_model/";
    private static final String LEGACY = MODELS + "origins.origin.";
    private static final String ADDON_MODEL = LEGACY + "ssc_addon.form_";
    private final Identifier form;
    private final Pair<Identifier, Identifier> origin;

    FormModelLookup(Identifier form) {
        this.form = FormIdMigration.canonical(form);
        this.origin = FormIdMigration.originLayer(form);
    }

    @Nullable FormRenderer renderer() {
        // SSC retains the public HashMap field but changed getFormRenderer's signature and removed one map level.
        Map<Identifier, ?> registry = FormRenderUtils.formRendererRegistry;
        if (SscSnapshotCompatibility.usesPowerEngine()) return (FormRenderer) registry.get(form);
        Map<?, ?> layer = (Map<?, ?>) registry.get(origin.getLeft());
        return layer == null ? null : (FormRenderer) layer.get(origin.getRight());
    }

    Identifier descriptor(ResourceManager resources) {
        if (SscSnapshotCompatibility.usesPowerEngine()) {
            Identifier current = currentDescriptor(form.getNamespace(), form);
            if (resources.getResource(current).isPresent()) return current;
        }
        Identifier model = origin.getRight();
        return new Identifier(model.getNamespace(), LEGACY + model.getNamespace() + "." + model.getPath() + ".json");
    }

    private static Identifier currentDescriptor(String packNamespace, Identifier form) {
        return new Identifier(packNamespace, MODELS + form.getNamespace() + "." + form.getPath() + ".json");
    }

    /** Translate only SSCA's old default-layer keys after Minecraft has applied resource-pack precedence. */
    public static Map<Identifier, Resource> forPowerEngine(Map<Identifier, Resource> models) {
        Map<Identifier, Resource> result = new LinkedHashMap<>();
        models.forEach((id, resource) -> {
            String path = id.getPath();
            if (path.startsWith(ADDON_MODEL)) {
                String legacy = path.substring(ADDON_MODEL.length(), path.length() - ".json".length());
                Identifier form = FormIdMigration.canonical(new Identifier("ssc_addon", legacy));
                // An explicit current-format replacement in the same namespace wins over the legacy fallback.
                result.putIfAbsent(currentDescriptor(id.getNamespace(), form), resource);
            } else {
                result.put(id, resource);
            }
        });
        return result;
    }
}
