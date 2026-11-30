package net.jackcooper.shapeShifterCurseAddon.client;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.fabricmc.fabric.api.resource.SimpleSynchronousResourceReloadListener;
import net.jackcooper.shapeShifterCurseAddon.ability.BoughStance;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.*;
import net.minecraft.registry.Registries;
import net.minecraft.resource.ResourceManager;
import net.minecraft.util.Arm;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.RotationAxis;
import org.slf4j.LoggerFactory;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;

public final class BoughAttachments implements SimpleSynchronousResourceReloadListener {
    public static final BoughAttachments INSTANCE = new BoughAttachments();
    private static final Identifier FILE = new Identifier("ssc_addon", "bough_attachments.json");
    private static final Set<String> SLOTS = Set.of("mainhand", "offhand", "head", "chest", "legs", "feet");
    private Map<String, Map<String, Map<String, Transform>>> poses = Map.of();
    public Identifier getFabricId() { return FILE; }

    public record Transform(float x, float y, float z, float rx, float ry, float rz, float scale) {
        public void apply(MatrixStack m) {
            m.translate(x / 16f, y / 16f, z / 16f);
            m.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(rz));
            m.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(ry));
            m.multiply(RotationAxis.POSITIVE_X.rotationDegrees(rx));
            m.scale(scale, scale, scale);
        }

        public void applyToWearable(MatrixStack m, EquipmentSlot slot) {
            float pivot = slot == EquipmentSlot.LEGS || slot == EquipmentSlot.FEET ? 12 / 16f : 0;
            m.translate(0, pivot, 0);
            m.multiply(RotationAxis.POSITIVE_X.rotationDegrees(180));
            apply(m);
            m.multiply(RotationAxis.POSITIVE_X.rotationDegrees(180));
            m.translate(0, -pivot, 0);
        }
    }

    public void reload(ResourceManager manager) {
        var resource = manager.getResource(FILE);
        if (resource.isEmpty()) { poses = Map.of(); return; }
        try (var reader = resource.get().getReader()) {
            JsonObject root = JsonParser.parseReader(reader).getAsJsonObject();
            if (root.get("version").getAsInt() != 1) throw new IllegalArgumentException("Unknown attachment format");
            var loaded = new HashMap<String, Map<String, Map<String, Transform>>>();
            for (var pose : root.getAsJsonObject("poses").entrySet()) {
                if (!pose.getKey().equals("upright") && !pose.getKey().equals("feral")) continue;
                var slots = new HashMap<String, Map<String, Transform>>();
                for (var slot : pose.getValue().getAsJsonObject().entrySet()) {
                    if (!SLOTS.contains(slot.getKey())) continue;
                    var items = new HashMap<String, Transform>();
                    for (var entry : slot.getValue().getAsJsonObject().entrySet()) {
                        var data = entry.getValue().getAsJsonObject();
                        float[] p = vector(data.get("position"), 128), r = vector(data.get("rotation"), 360);
                        float size = bounded(data.get("scale"), 0.05f, 8);
                        items.put(entry.getKey(), new Transform(p[0], p[1], p[2], r[0], r[1], r[2], size));
                    }
                    slots.put(slot.getKey(), items);
                }
                loaded.put(pose.getKey(), slots);
            }
            poses = loaded;
        } catch (Exception e) {
            LoggerFactory.getLogger("ssc_addon").warn("Could not load {} from {}; keeping the previous attachment settings",
                    FILE, resource.get().getResourcePackName(), e);
        }
    }

    private static float[] vector(JsonElement value, float limit) {
        var array = value.getAsJsonArray();
        if (array.size() != 3) throw new IllegalArgumentException("Expected three coordinates");
        return new float[]{bounded(array.get(0), -limit, limit), bounded(array.get(1), -limit, limit),
                bounded(array.get(2), -limit, limit)};
    }

    private static float bounded(JsonElement value, float low, float high) {
        float n = value.getAsFloat();
        if (!Float.isFinite(n) || n < low || n > high) throw new IllegalArgumentException("Coordinate outside range");
        return n;
    }

    public static Transform find(LivingEntity entity, String slot, ItemStack stack) {
        if (INSTANCE.poses.isEmpty() || stack.isEmpty() || !(entity instanceof PlayerEntity p) || !BoughStance.isBough(p)) return null;
        boolean feral = BoughStance.isFeral(p);
        var slots = INSTANCE.poses.get(feral ? "feral" : "upright");
        if (slots == null) return null;
        var items = slots.get(slot);
        if (items == null) return null;
        Item item = stack.getItem();
        var offset = items.get(Registries.ITEM.getId(item).toString());
        if (offset == null) offset = items.getOrDefault(group(item), items.get("*"));
        // The upright offhand sword is calibrated in the left claw. A left-handed player holds it on the right.
        if (offset != null && !feral && "offhand".equals(slot) && item instanceof SwordItem && p.getMainArm() == Arm.LEFT) {
            return new Transform(-offset.x(), offset.y(), offset.z(), offset.rx(), offset.ry(), offset.rz(), offset.scale());
        }
        return offset;
    }

    public static void applyWearable(MatrixStack matrices, LivingEntity entity, EquipmentSlot slot) {
        var stack = entity.getEquippedStack(slot);
        if (stack.getItem() instanceof ArmorItem armor && armor.getSlotType() == slot) return;
        var offset = find(entity, slot.getName(), stack);
        if (offset != null) offset.applyToWearable(matrices, slot);
    }

    private static String group(Item item) {
        if (item instanceof SwordItem) return "#sword";
        if (item instanceof AxeItem) return "#axe";
        if (item instanceof BowItem) return "#bow";
        if (item instanceof CrossbowItem) return "#crossbow";
        if (item instanceof TridentItem) return "#trident";
        if (item instanceof ShieldItem) return "#shield";
        if (item instanceof ArmorItem) return "#armor";
        if (item instanceof BlockItem) return "#block";
        if (item instanceof ToolItem) return "#tool";
        return "#item";
    }
}
