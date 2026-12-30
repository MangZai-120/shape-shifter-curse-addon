package net.jackcooper.shapeShifterCurseAddon.client.colorpicker;

import net.jackcooper.shapeShifterCurseAddon.palette.EyeWhites;
import net.jackcooper.shapeShifterCurseAddon.state.EyeWhiteComponent;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.util.Identifier;
import net.onixary.shapeShifterCurseFabric.render.form_render.FormModel;
import net.onixary.shapeShifterCurseFabric.util.FormTextureUtils;
import net.onixary.shapeShifterCurseFabric.util.FormTextureUtils.ColorSetting;
import org.jetbrains.annotations.Nullable;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;

/** Extra eye regions on SSC's masked layers. The original five channels still use SSC's pixel math. */
public final class EyeWhiteTextures {
    private record Region(int x, int y, int width, int height) {}
    private enum Mode { WHITE, SHARED_WHITE, SHADOW }
    private record Layout(int width, int height, Region[] left, Region[] right, Mode mode) {}
    private record Key(Identifier source, Identifier mask, boolean multiply, ColorSetting colors, EyeWhites eyes) {}

    private static final int CACHE_LIMIT = 64;
    private static final Map<Identifier, Layout> LAYOUTS = new HashMap<>();
    private static final Map<Key, Identifier> CACHE = new LinkedHashMap<>(CACHE_LIMIT, .75f, true);

    // Coordinates on the original sheets. Negative X on the eyeRoot cubes is the character's left.
    // The two spiders also have eyes on the sides of the head and on eyeRoot2.
    static {
        // These two forms have no separate sclera. Leave the pupils to SSC and tint just the rim.
        LAYOUTS.put(new Identifier("ssc_addon", "textures/form_bough/form_bough.png"), new Layout(256, 256,
                new Region[]{row(85, 128, 2), dot(84, 129), dot(86, 129), dot(85, 130)},
                new Region[]{row(33, 128, 2), dot(33, 129), dot(35, 129), dot(34, 130)}, Mode.SHADOW));
        LAYOUTS.put(new Identifier("ssc_addon", "textures/entity/orcafis_baby.png"), new Layout(256, 256,
                new Region[]{dot(133, 70), row(130, 71, 4), dot(128, 71), dot(129, 72)},
                new Region[]{dot(106, 70), row(106, 71, 4), dot(111, 71), dot(110, 72)}, Mode.SHADOW));

        register(pair(38, 33, 6), "allay_sp", "allay_sp_emission", "fallen_allay_sp", "fallen_allay_sp_emission");
        register(pair(38, 33, 6), "allay_dream_spirit", "allay_dream_spirit_emission");
        register(pair(40, 35, 56), "anubis_wolf_3", "anubis_wolf_sp", "golden_sandstorm_sp");
        register(pair(32, 27, 54), "axolotl_3", "axolotl_sp", "axolotl_fluorescent", "upgrade_axolotl");
        register(pair(33, 28, 45), "familiar_fox_3", "familiar_fox_sp", "upgrade_familiar_fox", "familiar_fox_mancianima");
        register(pair(32, 27, 53), "ocelot_3", "ocelot_nova", "ocelot_wind_spirit");
        register(pair(40, 35, 34), "snow_fox_3", "snow_fox_sp", "snow_fox_frostspine");
        register(pair(32, 27, 52), "feral_cat_sp", "wild_cat_sp", "wild_cat_nightmare");
        register(cornerEyes(57, 53, 61), "bat_3", "bat_desmodus", "bat_parasitic_fruit");
        register(new Layout(64, 64,
                new Region[]{row(28, 22, 2), dot(29, 23), dot(26, 25), dot(29, 25), dot(27, 27)},
                new Region[]{row(32, 22, 2), dot(33, 23), dot(32, 25), dot(33, 25), dot(32, 27)}, Mode.SHARED_WHITE),
                "spider_3", "spider_moon_weaver", "spider_salticidae");

        register(pair(14, 9, 12), "familiar_fox_1_overlay");
        register(pair(37, 32, 2), "familiar_fox_2");
        register(pair(34, 29, 2), "anubis_wolf_2_overlay");
        register(sharedPair(14, 9, 60), "anubis_wolf_0", "anubis_wolf_1");
        register(sharedPair(34, 29, 2), "anubis_wolf_2");
        register(cornerEyes(31, 27, 5), "spider_2");
        register(new Layout(256, 128,
                new Region[]{row(16, 94, 4), row(16, 95, 4), new Region(16, 96, 2, 2)},
                new Region[]{row(24, 94, 4), row(24, 95, 4), new Region(26, 96, 2, 2)}, Mode.WHITE),
                "snow_fox_3_sub_marbled_polecat");
        register(new Layout(256, 128,
                new Region[]{row(153, 96, 4), new Region(152, 97, 1, 2), new Region(155, 97, 2, 2), dot(155, 99)},
                new Region[]{row(139, 96, 4), new Region(143, 97, 1, 2), new Region(139, 97, 2, 2), dot(140, 99)}, Mode.WHITE),
                "bat_3_sub_avali");
    }

    private EyeWhiteTextures() {}

    private static Region row(int x, int y, int length) { return new Region(x, y, length, 1); }
    private static Region dot(int x, int y) { return row(x, y, 1); }

    private static Layout pair(int left, int right, int y) {
        return new Layout(64, 64, new Region[]{new Region(left, y, 1, 2)}, new Region[]{new Region(right, y, 1, 2)}, Mode.WHITE);
    }

    private static Layout sharedPair(int left, int right, int y) {
        var layout = pair(left, right, y);
        return new Layout(64, 64, layout.left, layout.right, Mode.SHARED_WHITE);
    }

    private static Layout cornerEyes(int left, int right, int y) {
        return new Layout(64, 64, new Region[]{row(left, y, 2), dot(left + 1, y + 1)},
                new Region[]{row(right, y, 2), dot(right, y + 1)}, Mode.WHITE);
    }

    private static void register(Layout layout, String... layers) {
        for (String layer : layers) {
            String file = "form_" + layer;
            String folder = file.replace("_emission", "").replace("_overlay", "");
            String path = folder + "/" + file + ".png";
            LAYOUTS.put(new Identifier("ssc_addon", "textures/" + path), layout);
            LAYOUTS.put(new Identifier("shape-shifter-curse", "textures/form/" + path), layout);
        }
    }

    /** Called after SSC has resolved custom skins, enabled colors and the slim/wide texture pair. */
    public static Identifier texture(FormModel model, Identifier source, Identifier mask, ColorSetting colors) {
        Layout layout = LAYOUTS.get(source);
        if (layout == null || model.entity == null) return null;
        EyeWhites eyes = EyeWhiteComponent.get(model.entity);
        if (!eyes.enabled() && layout.mode != Mode.SHARED_WHITE) return null;
        var key = new Key(source, mask, model.UseMultiplyMask, colors, eyes);
        var id = CACHE.get(key);
        if (id != null) return id;
        return cache(key, bake(source, mask, colors, model.UseMultiplyMask, eyes));
    }

    // SSC returns a registered player skin before it reaches the usual mask or preview callbacks.
    public static Identifier shadowOnSkin(FormModel model, Identifier skin) {
        Layout layout = LAYOUTS.get(model.TextureResource);
        if (layout == null || layout.mode != Mode.SHADOW || model.entity == null) return skin;
        var colors = FormTextureUtils.getPlayerColorSetting(model.entity);
        if (colors == null) return skin;
        var client = MinecraftClient.getInstance();
        var preview = client.player == model.entity ? ColorPreviewTextures.active() : null;
        var eyes = preview == null ? EyeWhiteComponent.get(model.entity) : preview.eyes();
        if (!eyes.enabled()) return skin;
        if (!(client.getTextureManager().getTexture(skin) instanceof NativeImageBackedTexture texture)) return skin;
        NativeImage original = texture.getImage();
        if (original == null) return skin;
        if (preview != null) {
            return preview.texture(colors, skin, model.TextureMaskResource, false, () -> copyWithShadow(original, layout, eyes));
        }
        var key = new Key(skin, model.TextureMaskResource, false, colors, eyes);
        var id = CACHE.get(key);
        return id != null ? id : cache(key, copyWithShadow(original, layout, eyes));
    }

    private static NativeImageBackedTexture copyWithShadow(NativeImage original, Layout layout, EyeWhites eyes) {
        NativeImage copy = new NativeImage(original.getWidth(), original.getHeight(), false);
        try {
            copy.copyFrom(original);
            paint(copy, null, layout, layout.left, eyes.left());
            paint(copy, null, layout, layout.right, eyes.right());
            var result = new NativeImageBackedTexture(copy);
            copy = null;
            return result;
        } finally {
            if (copy != null) copy.close();
        }
    }

    private static Identifier cache(Key key, NativeImageBackedTexture image) {
        var manager = MinecraftClient.getInstance().getTextureManager();
        Identifier id;
        if (CACHE.size() == CACHE_LIMIT) {
            var oldest = CACHE.entrySet().iterator();
            id = oldest.next().getValue();
            oldest.remove();
            manager.destroyTexture(id);
        } else {
            id = new Identifier("ssc_addon", "eye_whites/" + CACHE.size());
        }
        manager.registerTexture(id, image);
        CACHE.put(key, id);
        return id;
    }

    static void clear() {
        var manager = MinecraftClient.getInstance().getTextureManager();
        CACHE.values().forEach(manager::destroyTexture);
        CACHE.clear();
    }

    static NativeImageBackedTexture bake(Identifier source, Identifier mask, ColorSetting colors,
                                         boolean multiply, EyeWhites eyes) {
        Layout layout = LAYOUTS.get(source);
        if (layout == null || (!eyes.enabled() && layout.mode != Mode.SHARED_WHITE)) {
            return FormTextureUtils.BakeTextureNoMemLeak(source, mask, colors, multiply);
        }
        NativeImage pixels = read(source);
        try (NativeImage channels = read(mask)) {
            if (pixels.getWidth() != channels.getWidth() || pixels.getHeight() != channels.getHeight()) {
                throw new IllegalArgumentException("Texture and mask dimensions differ: " + source + " / " + mask);
            }
            var average = FormTextureUtils.getAverageGreyScale(pixels, channels);
            // Keep the same grayscale averages for the other channels, even on shared body masks.
            paint(pixels, channels, layout, layout.left, eyes.left());
            paint(pixels, channels, layout, layout.right, eyes.right());
            for (int y = 0; y < pixels.getHeight(); y++) {
                for (int x = 0; x < pixels.getWidth(); x++) {
                    int channel = channels.getColor(x, y);
                    if (channel != 0) pixels.setColor(x, y, FormTextureUtils.ProcessPixel(
                            pixels.getColor(x, y), channel, colors, average, multiply));
                }
            }
            var result = new NativeImageBackedTexture(pixels);
            pixels = null;
            return result;
        } finally {
            if (pixels != null) pixels.close();
        }
    }

    private static NativeImage read(Identifier id) {
        try (InputStream input = MinecraftClient.getInstance().getResourceManager().open(id)) {
            return NativeImage.read(input);
        } catch (IOException e) {
            throw new UncheckedIOException("Cannot read form texture " + id, e);
        }
    }

    private static void paint(NativeImage pixels, @Nullable NativeImage channels, Layout layout, Region[] regions, int argb) {
        // A disabled shadow must still participate in SSC's normal skin recoloring, even if the other eye is on.
        if (layout.mode == Mode.SHADOW && argb >>> 24 == 0) return;
        int abgr = FormTextureUtils.ARGB2ABGR(argb);
        int w = pixels.getWidth(), h = pixels.getHeight();
        for (Region r : regions) {
            for (int y = r.y * h / layout.height; y < (r.y + r.height) * h / layout.height; y++) {
                for (int x = r.x * w / layout.width; x < (r.x + r.width) * w / layout.width; x++) {
                    if (channels != null) {
                        int marker = channels.getColor(x, y) >>> 24;
                        if (marker == 1 || marker == 2) continue;
                        channels.setColor(x, y, 0);
                    }
                    int alpha = pixels.getColor(x, y) & 0xff000000;
                    if (alpha != 0 && abgr >>> 24 != 0) pixels.setColor(x, y, alpha | (abgr & 0xffffff));
                }
            }
        }
    }
}
