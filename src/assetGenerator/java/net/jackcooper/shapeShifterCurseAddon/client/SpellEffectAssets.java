package net.jackcooper.shapeShifterCurseAddon.client;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Path;
import javax.imageio.ImageIO;

/** Pixel art sources. Regenerate explicitly with generateSpellEffects, never during a game or normal build. */
public final class SpellEffectAssets {
    private static final int[] EMBER = {0x7B2041, 0xFA4459, 0xFF9D84, 0xFFF5CA, 0xA45EE5, 0xECD4FF};
    private static final int[] GOLD = {0x73402A, 0xCD752E, 0xFFBF48, 0xFFF6B9, 0x22BDAC, 0xA6FFE6};
    private static final int[] TIDE = {0x204483, 0x189FDB, 0x74F8FF, 0xE8FFFD, 0x9561EB, 0xEFD9FF};
    private static final double TAU = Math.PI * 2;

    private SpellEffectAssets() {}

    public static void main(String[] args) throws IOException {
        Path dir = Path.of(args[0]);
        BufferedImage reference = ImageIO.read(dir.resolve("ocelot_return.png").toFile());
        if (reference.getWidth() != 32 || reference.getHeight() != 32) throw new IOException("Expected 32px return mark");
        BufferedImage atlas = new BufferedImage(256, 256, BufferedImage.TYPE_INT_ARGB);
        for (int tile = 0; tile < 16; tile++) {
            int size = tile < 2 || tile == 7 || tile == 15 ? 32 : 64;
            BufferedImage image = circle(reference, tile, size);
            checkSymmetry(image, tile);
            for (int y = 0; y < 64; y++) for (int x = 0; x < 64; x++) {
                atlas.setRGB(tile % 4 * 64 + x, tile / 4 * 64 + y, image.getRGB(x * size / 64, y * size / 64));
            }
        }
        ImageIO.write(atlas, "png", dir.resolve("spell_circles.png").toFile());
        ImageIO.write(beam(), "png", dir.resolve("spell_beam.png").toFile());
        ImageIO.write(blast(), "png", dir.resolve("spell_blast.png").toFile());
    }

    // The hourglass, nested triangles and pentagram have one vertical mirror axis.
    // Compare all channels, including the darker outline and the translucent rim.
    private static void checkSymmetry(BufferedImage tile, int index) {
        int last = tile.getWidth() - 1;
        boolean verticalOnly = index == 2 || index == 8 || index == 10;
        boolean quarterTurn = switch (index) {
            case 0, 1, 3, 4, 5, 9, 12, 14, 15 -> true;
            default -> false;
        };
        for (int y = 0; y <= last; y++) for (int x = 0; x <= last; x++) {
            int pixel = tile.getRGB(x, y);
            if (pixel != tile.getRGB(last-x, y)
                    || !verticalOnly && pixel != tile.getRGB(x, last-y)
                    || quarterTurn && pixel != tile.getRGB(last-y, x)) {
                throw new IllegalStateException("Asymmetric circle tile " + index + " at " + x + ", " + y);
            }
        }
    }

    // Coordinates are measured in pixels from the centre. Each stroke has a flat highlight and a one-pixel keyline.
    private static final class Stamp {
        final int[] ink;
        final int size;
        final BufferedImage image;

        Stamp(int size, int[] ink) {
            this.size = size;
            this.ink = ink;
            image = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        }

        void line(double x, double y, double u, double v, double width, int color) {
            double dx = u-x, dy = v-y;
            for (int j = 0; j < size; j++) for (int i = 0; i < size; i++) {
                double a = i + .5 - size/2.0 - x, b = j + .5 - size/2.0 - y;
                double t = Math.max(0, Math.min(1, (a*dx+b*dy) / (dx*dx+dy*dy)));
                if (Math.hypot(a-dx*t, b-dy*t) <= width) image.setRGB(i, j, 0xFF000000 | color);
            }
        }

        void ring(double radius, double width, int color) {
            for (int j = 0; j < size; j++) for (int i = 0; i < size; i++) {
                double r = Math.hypot(i + .5 - size/2.0, j + .5 - size/2.0);
                if (Math.abs(r-radius) < width) image.setRGB(i, j, 0xFF000000 | color);
            }
        }

        void star(int sides, int step, double radius, double angle, int color) {
            for (int k = 0; k < sides; k++) {
                double a = angle+TAU*k/sides, b = angle+TAU*(k+step)/sides;
                line(radius*Math.cos(a), radius*Math.sin(a), radius*Math.cos(b), radius*Math.sin(b), .79, color);
            }
        }

        void jewel(double x, double y, double r, int color) {
            for (int j = 0; j < size; j++) for (int i = 0; i < size; i++) {
                double d = Math.abs(i+.5-size/2.0-x) + Math.abs(j+.5-size/2.0-y);
                if (d <= r) image.setRGB(i,j,0xFF000000 | (d <= r-1.2 ? ink[3] : color));
            }
        }

        void spokes(int n, double from, double to, int color) {
            for (int k = 0; k < n; k++) {
                double x = Math.sin(k*TAU/n), y = -Math.cos(k*TAU/n);
                line(x*from, y*from, x*to, y*to, .7, color);
            }
        }

        void outline() {
            int[] pixels = image.getRGB(0,0,size,size,null,0,size);
            for (int y = 1; y < size-1; y++) for (int x = 1; x < size-1; x++) {
                int i = y*size+x;
                if (pixels[i] == 0 && (pixels[i-1] | pixels[i+1] | pixels[i-size] | pixels[i+size]) != 0)
                    image.setRGB(x,y,0xC5000000 | ink[0]);
            }
        }
    }

    private static BufferedImage circle(BufferedImage ref, int tile, int size) {
        int[] ink = tile == 2 ? GOLD : tile >= 5 && tile <= 7 ? TIDE : EMBER;
        Stamp s = new Stamp(size, ink);
        int light = ink[3], hot = ink[2], cool = ink[5];
        switch (tile) {
            case 0, 1, 15 -> {
                s.star(4, 1, 8, Math.PI/4, 0xA179DB);
                s.star(4, 1, 9, 0, 0xE0C7FF);
                s.jewel(0, 0, 3, 0xA179DB);
                // Integer centres keep the Manhattan-distance boundary identical on all four points.
                for (int offset : new int[]{-8, 8}) {
                    s.jewel(offset, 0, 2, light);
                    s.jewel(0, offset, 2, light);
                }
            }
            case 2 -> {
                s.ring(17, .72, ink[2]);
                s.spokes(13, 17, 20, ink[4]);
                s.line(-8, -10, 8, -10, 1, hot);
                s.line(-8, 10, 8, 10, 1, hot);
                s.line(-7, 9, 7, -9, .9, light);
                s.line(-7, -9, 7, 9, .9, light);
                for (int y = 4; y <= 7; y++) s.line(3-y,y,y-3,y,.6,hot);
                s.line(-2,-5,2,-5,1,hot);
            }
            case 3 -> {
                s.ring(18,.8,ink[1]);
                s.star(12,5,16,0,hot);
                s.ring(6,.8,light);
            }
            case 4 -> s.spokes(12, 19.5, 22.5, light);
            case 5 -> {
                s.ring(17,.7,ink[4]);
                s.ring(11,.76,hot);
                s.spokes(24,20,23,light);
            }
            case 6 -> s.star(6,2,21,Math.PI/2,0xFFDA70);
            case 7 -> {
                s.ring(7,.6,ink[1]);
                s.spokes(6,0,11,light);
                for (int k = 0; k < 6; k++) for (int sign : new int[]{-1,1}) {
                    double a = k*TAU/6, b = a + sign*Math.PI/4;
                    double x = 6*Math.cos(a), y = 6*Math.sin(a);
                    s.line(x,y,x+3.7*Math.cos(b),y+3.7*Math.sin(b),.66,hot);
                }
            }
            case 8 -> {
                s.star(3,1,20,-TAU/4,light);
                s.star(3,1,14,-TAU/4,cool);
                s.jewel(0,0,4,hot);
            }
            case 9 -> {
                s.star(4,1,20,0,light);
                s.star(4,1,20,TAU/8,hot);
                s.ring(10,.8,ink[4]);
                s.star(4,1,6,0,cool);
            }
            case 10 -> {
                s.star(10,3,20,-TAU/4,hot);
                s.ring(11,.7,cool);
                s.star(5,2,9,-TAU/4,light);
                for (int k = 0; k < 5; k++)
                    s.jewel(17*Math.sin(k*TAU/5),-17*Math.cos(k*TAU/5),3,ink[4]);
            }
            case 11 -> {
                s.star(6,1,20,0,cool);
                s.star(6,2,18,0,light);
                s.ring(8,.7,hot);
                s.star(6,1,5,0,cool);
            }
            case 12 -> {
                s.star(8,1,20,TAU/16,hot);
                s.star(8,3,18,TAU/16,light);
                s.star(8,1,10,TAU/16,cool);
                s.jewel(0,0,4,hot);
            }
            case 13 -> {
                for (int k = 0; k < 6; k++) {
                    double x = 9*Math.cos(k*TAU/6), y = 9*Math.sin(k*TAU/6);
                    for (int j = 0; j < 64; j++) for (int i = 0; i < 64; i++)
                        if (Math.abs(Math.hypot(i-31.5-x,j-31.5-y)-8)<.7) s.image.setRGB(i,j,0xFF000000 | light);
                }
                s.ring(20,.8,hot);
                s.jewel(0,0,4,ink[4]);
            }
            case 14 -> {
                s.spokes(12,8,20,light);
                s.ring(20,.7,hot);
                s.ring(15,.65,cool);
                s.ring(8,.8,hot);
                s.star(4,1,5,0,light);
            }
            default -> throw new IllegalArgumentException("Unknown seal " + tile);
        }
        // Only the outer jewels and stepped rim are shared with the ocelot. The centre is spell-specific.
        if (tile != 4 && tile != 6) {
            for (int j = 0; j < size; j++) for (int i = 0; i < size; i++) {
                int x = i*32/size, y = j*32/size;
                if (Math.hypot(x-15.5,y-15.5) < 10.5) continue;
                int p = ref.getRGB(x,y);
                int color = switch (p & 0xFFFFFF) {
                    case 0x0D5A4F -> ink[0];
                    case 0x24D2A1 -> ink[1];
                    case 0x9AFFD7 -> ink[2];
                    case 0xFFBF48 -> tile == 7 || tile == 5 ? 0xFFCB57 : ink[4];
                    case 0xFFF6B9 -> light;
                    default -> 0;
                };
                if (color != 0) s.image.setRGB(i,j,(p & 0xFF000000) | color);
            }
        }
        if (tile == 2 || tile == 5) s.outline();
        if (tile == 0 || tile == 1 || tile == 15) {
            for (int j = 0; j < size; j++) for (int i = 0; i < size; i++) {
                int rgb = s.image.getRGB(i,j) & 0xFFFFFF;
                if (rgb == 0) continue;
                int tone = rgb == ink[2] ? 255 : rgb == ink[1] ? 190 : rgb == ink[0] ? 84 : 0;
                if (tile == 1 && tone > 0 || tile == 0 && tone == 0) s.image.setRGB(i,j,0);
                else if (tile == 0) s.image.setRGB(i,j, (tone == 84 ? 0xC5000000 : 0xFF000000) | tone * 0x010101);
                else if (tile == 15 && tone == 255) s.image.setRGB(i,j,0xFFFF5555);
            }
        }
        // Ground ink is binary. Fading is handled only by the entrance and exit animations.
        boolean ground = tile <= 2 || tile == 15;
        for (int y = 0; y < size; y++) for (int x = 0; x < size; x++) {
            int pixel = s.image.getRGB(x,y);
            if (pixel == 0) continue;
            if (ground) {
                s.image.setRGB(x, y, pixel | 0xFF000000);
            } else if (Math.hypot(x+.5-size/2.0, y+.5-size/2.0) >= size*.36) {
                s.image.setRGB(x,y, (pixel & 0xFFFFFF) | ((pixel >>> 24) * 4 / 5 << 24));
            }
        }
        return s.image;
    }

    // Horizontal halves are the white-hot core and the broken outer veil. V repeats along the beam.
    private static BufferedImage beam() {
        BufferedImage strip = new BufferedImage(32,32,BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < 32; y++) for (int x = 0; x < 16; x++) {
            int edge = Math.min(x,15-x);
            // Stepped ribbons cross the V seam at the same height on neighbouring faces.
            int phase = (y + edge*2 + (edge/3)*5) & 31;
            int value = edge == 0 ? 147 : phase < 4 || edge == 3 ? 255
                    : phase < 12 ? 223 : edge < 3 ? 176 : 201;
            strip.setRGB(x,y,0xFF000000 | value*0x010101);
            int opacity = edge == 0 ? 253 : edge == 1 ? 160 : phase < 3 ? 185 : edge == 5 ? 132 : 103;
            strip.setRGB(x+16,y,opacity << 24 | 0xFFFFFF);
        }
        return strip;
    }

    /** Eight frames each of ignition, boiling fire, rising ash and the broken pressure front. */
    private static BufferedImage blast() {
        BufferedImage sheet = new BufferedImage(256,128,BufferedImage.TYPE_INT_ARGB);
        int[] fire = {0xA92345,0xF94B31,0xFF932C,0xFFDD60,0xFFF1A2,0xFFFFE5};
        int[] ash = {0x2E213A,0x4A394D,0x665664,0x98808A,0xCF9D85,0xFFC274};
        for (int frame = 0; frame < 8; frame++) {
            double t = frame / 7.0;
            for (int j = 0; j < 32; j++) for (int i = 0; i < 32; i++) {
                int x = frame*32+i;
                double u = i-15.5, v = j-15.5, a = Math.atan2(v,u), r = Math.hypot(u,v);
                double rays = Math.pow(Math.abs(Math.cos(4*a)),10);
                double flare = (7+8*rays)*(1-.55*t);
                if (r < flare && r >= 8*t*t) sheet.setRGB(x,j,r < flare*.75 ? 0xFFFFFFE7 : 0xFFFFBB4E);
                for (int layer = 1; layer <= 2; layer++) {
                    boolean smoke = layer == 2;
                    double best = -100, shade = 0;
                    for (int k = 0; k < 10; k++) {
                        double angle = k*TAU/9 + .15*t + .13*layer;
                        double orbit = k == 9 ? 0 : 5.5 + 3.5*t + Math.sin(3*k);
                        double radius = k == 9 ? 9-3*t : 5.2 - t + 1.3*Math.cos(4*k+t*4);
                        double dx = u - Math.cos(angle)*orbit;
                        double dy = v - Math.sin(angle)*orbit;
                        double depth = radius-Math.hypot(dx,dy);
                        if (depth > best) {
                            best = depth;
                            shade = (.6 - (.45*dy+.25*dx)/radius + .16*Math.cos(5*k)) * 4;
                        }
                    }
                    if (best < 0 || r > 15.4) continue;
                    double cavity = r + 1.8*Math.sin(5*a+t*4) + 1.4*Math.cos(3*a-t*3);
                    double curl = Math.sin(.56*u + 4*t) + Math.cos(.47*v + .24*u - 4*t);
                    if (!smoke && best < 1.5 + curl && cavity > 7) continue;
                    if (t > .45 && cavity < (smoke ? 11 : 13)*t*t - 2.5) continue;
                    int tone = (int)(smoke ? shade + 2.6*(1-t) - .12*best : 4.6-3.6*t-.17*r+.26*best+.96*curl+.42*shade);
                    if (best < .9 || !smoke && best < 2.5 + curl && cavity > 7) tone = 0;
                    int color = (smoke ? ash : fire)[Math.max(0,Math.min(5,tone))];
                    sheet.setRGB(x, j+32*layer, 0xFF000000 | color);
                }
                double edge = 14.7-r + Math.sin(a*8+t*4)*.4;
                if (edge >= 0 && edge < 3.2-2*t && Math.cos(a*13)+Math.sin(a*7+t*2) > t*2-1.6)
                    sheet.setRGB(x,j+96,edge < 1 ? 0xFFFFF6CF : 0xFFFFA650);
            }
        }
        return sheet;
    }
}
