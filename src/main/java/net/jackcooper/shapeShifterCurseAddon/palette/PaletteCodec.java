package net.jackcooper.shapeShifterCurseAddon.palette;

/** Five RGBA colors, optionally two eye whites, followed by the three grayscale flags. */
public final class PaletteCodec {
    private PaletteCodec() {}

    public static final String PREFIX = "SSCA-";
    public static final int EXPECTED_LENGTH = PREFIX.length() + 5 * 9 + 1;
    public static final int MAX_LENGTH = EXPECTED_LENGTH + 2 * 9;

    /** 解析异常：携带本地化 lang key + 参数，由命令层负责翻译展示。 */
    public static class DecodeException extends RuntimeException {
        public final String langKey;
        public final Object[] args;
        public DecodeException(String langKey, Object... args) {
            super(langKey);
            this.langKey = langKey;
            this.args = args;
        }
    }

    public static String encode(int primaryRGBA, int accent1RGBA, int accent2RGBA, int eyeARGBA, int eyeBRGBA,
                                boolean primaryGreyReverse, boolean accent1GreyReverse, boolean accent2GreyReverse) {
        return encode(primaryRGBA, accent1RGBA, accent2RGBA, eyeARGBA, eyeBRGBA,
                primaryGreyReverse, accent1GreyReverse, accent2GreyReverse, EyeWhites.ORIGINAL);
    }

    /** Keep the original code format when neither eye white has been customized. */
    public static String encode(int primaryRGBA, int accent1RGBA, int accent2RGBA, int eyeARGBA, int eyeBRGBA,
                                boolean primaryGreyReverse, boolean accent1GreyReverse, boolean accent2GreyReverse, EyeWhites eyeWhites) {
        int flags = (primaryGreyReverse ? 1 : 0) | (accent1GreyReverse ? 2 : 0) | (accent2GreyReverse ? 4 : 0);
        return PREFIX
                + hex8(primaryRGBA) + "-"
                + hex8(accent1RGBA) + "-"
                + hex8(accent2RGBA) + "-"
                + hex8(eyeARGBA) + "-"
                + hex8(eyeBRGBA) + "-"
                + (eyeWhites.equals(EyeWhites.ORIGINAL) ? "" : hex8(Integer.rotateLeft(eyeWhites.left(), 8))
                    + "-" + hex8(Integer.rotateLeft(eyeWhites.right(), 8)) + "-")
                + Integer.toHexString(flags).toUpperCase();
    }

    /** 解码字符串到数据对象。失败抛 DecodeException（含 lang key 与参数）。 */
    public static PaletteData decode(String raw) {
        if (raw == null || raw.trim().isEmpty()) throw new DecodeException("ssc_addon.palette.error.empty");
        String code = raw.trim().toUpperCase();
        if (!code.startsWith(PREFIX)) throw new DecodeException("ssc_addon.palette.error.bad_prefix");
        String[] parts = code.substring(PREFIX.length()).split("-", -1);
        if (parts.length != 6 && parts.length != 8) throw new DecodeException("ssc_addon.palette.error.bad_segments");
        for (int i = 0; i < parts.length - 1; i++) {
            if (parts[i].length() != 8) {
                throw new DecodeException("ssc_addon.palette.error.bad_color_length", i + 1);
            }
        }
        if (parts[parts.length - 1].length() != 1) throw new DecodeException("ssc_addon.palette.error.bad_flag_length");
        try {
            int primary = parseHex8(parts[0]);
            int accent1 = parseHex8(parts[1]);
            int accent2 = parseHex8(parts[2]);
            int eyeA = parseHex8(parts[3]);
            int eyeB = parseHex8(parts[4]);
            EyeWhites whites = parts.length == 6 ? EyeWhites.ORIGINAL
                    : new EyeWhites(Integer.rotateRight(parseHex8(parts[5]), 8), Integer.rotateRight(parseHex8(parts[6]), 8));
            int flags = Integer.parseInt(parts[parts.length - 1], 16);
            if (flags < 0 || flags > 7) throw new DecodeException("ssc_addon.palette.error.bad_flag_range");
            return new PaletteData(primary, accent1, accent2, eyeA, eyeB,
                    (flags & 1) != 0, (flags & 2) != 0, (flags & 4) != 0, whites);
        } catch (NumberFormatException e) {
            throw new DecodeException("ssc_addon.palette.error.hex_parse", e.getMessage());
        }
    }

    private static String hex8(int v) {
        return String.format("%08X", v);
    }

    private static int parseHex8(String s) {
        return Integer.parseUnsignedInt(s, 16);
    }

    public record PaletteData(int primaryRGBA, int accent1RGBA, int accent2RGBA, int eyeARGBA, int eyeBRGBA,
                              boolean primaryGreyReverse, boolean accent1GreyReverse, boolean accent2GreyReverse, EyeWhites eyeWhites) {
        public PaletteData(int primaryRGBA, int accent1RGBA, int accent2RGBA, int eyeARGBA, int eyeBRGBA,
                           boolean primaryGreyReverse, boolean accent1GreyReverse, boolean accent2GreyReverse) {
            this(primaryRGBA, accent1RGBA, accent2RGBA, eyeARGBA, eyeBRGBA,
                    primaryGreyReverse, accent1GreyReverse, accent2GreyReverse, EyeWhites.ORIGINAL);
        }
    }
}
