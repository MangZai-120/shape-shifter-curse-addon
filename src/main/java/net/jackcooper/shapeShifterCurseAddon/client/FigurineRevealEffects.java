package net.jackcooper.shapeShifterCurseAddon.client;

import java.util.SplittableRandom;
import net.minecraft.client.render.VertexConsumer;
import org.joml.Matrix4f;

import static java.lang.Math.cos;
import static java.lang.Math.sin;
import static net.jackcooper.shapeShifterCurseAddon.client.FigurineReveal.ARRIVAL;
import static net.jackcooper.shapeShifterCurseAddon.client.FigurineReveal.BURST;
import static net.jackcooper.shapeShifterCurseAddon.client.FigurineReveal.DISPLAY;
import static net.jackcooper.shapeShifterCurseAddon.client.FigurineReveal.END;
import static net.jackcooper.shapeShifterCurseAddon.client.FigurineReveal.EXIT;
import static net.jackcooper.shapeShifterCurseAddon.client.FigurineReveal.progress;
import static net.jackcooper.shapeShifterCurseAddon.client.FigurineReveal.smooth;

/** Screen-local particles. The same clock drives the trails, fragments, rings and moving models. */
final class FigurineRevealEffects {
    private static final int GOLD = 0xffcb69, IVORY = 0xfff6ca, MINT = 0x61fff0, LILAC = 0xd5a0ff;
    private static final double TAU = 2 * Math.PI;
    private final int aura, accent;
    private final Spark[] sparks;

    private record Spark(double angle, double speed, double phase, int color) {}

    FigurineRevealEffects(boolean addon, int count) {
        aura = addon ? 0x9051f5 : 0x16b5bc;
        accent = addon ? LILAC : MINT;
        var random = new SplittableRandom(42357);
        sparks = new Spark[count];
        for (int i = 0; i < count; i++) {
            int color = switch (i % 5) {
                case 0 -> GOLD;
                case 1 -> IVORY;
                case 2 -> MINT;
                case 3 -> LILAC;
                default -> accent;
            };
            sparks[i] = new Spark(i * 2.399963 + random.nextDouble(-.15, .15),
                    random.nextDouble(.55, 1.25), random.nextDouble(), color);
        }
    }

    void behind(VertexConsumer buffer, Matrix4f matrix, float t, FigurineReveal.HandPose origin) {
        var b = new Brush(buffer, matrix, 0);
        float opacity = smooth(t, 0, .45f) * (1 - smooth(t, EXIT, END));
        if (t < BURST) {
            float charge = smooth(t, ARRIVAL, BURST);
            float x = FigurineReveal.boxX(t, origin);
            float y = FigurineReveal.boxY(t, origin);
            // Spiral into the seam of the rising lid, tightening as the rattle speeds up.
            for (int i = 0; i < sparks.length / 2; i++) {
                Spark s = sparks[i];
                double p = (s.phase + t * .68 + charge * .55) % 1;
                double r = 126 - p * 104;
                double a = s.angle + .8 * t + p * 1.3 + charge * 1.9;
                b.star(x + r * cos(a), y + r * sin(a) * .77 - 17, 1.5 + s.speed, s.color, sin(p * Math.PI) * opacity);
            }
            return;
        }

        float since = t - BURST;
        float reveal = smooth(t, BURST, DISPLAY);
        double strength = reveal * opacity;
        // Two fine orbits with four bright cardinal marks frame the prize.
        double radius = 97 + 10 * (1 - reveal);
        b.ring(0, 0, radius, radius, .55, accent, .34 * strength);
        b.ring(0, 0, radius + 4, radius + 4, .4, GOLD, .25 * strength);
        for (int i = 0; i < 32; i++) {
            double a = i * TAU / 32 + since * .105;
            double dx = cos(a), dy = sin(a);
            if (i % 8 == 0) {
                b.star(dx * (radius + 2), dy * (radius + 2), 5, IVORY, strength);
            } else {
                double end = radius + (i % 4 == 0 ? 8 : 5);
                b.streak(dx * radius, dy * radius, dx * end, dy * end, .78, GOLD, .6 * strength);
            }
        }
        b.glow(0, 70, 84, 12, aura, strength * .7);
        b.ring(0, 70, 65, 7, .85, accent, .7 * strength);
        b.ring(0, 70, 73, 9, .45, IVORY, .43 * strength);
        for (int i = 0; i < sparks.length / 2; i++) {
            Spark s = sparks[i];
            double life = (s.phase + since * .32 * s.speed) % 1;
            double dx = 112 * cos(s.angle) + 8 * sin(7 * life + s.angle);
            double dy = 91 - 190 * life;
            b.star(dx, dy, 1 + 2 * s.speed, s.color, strength * sin(life * Math.PI) * .88);
        }
        if (since < .55f) {
            double wave = 1 - Math.pow(1 - since / .55, 3);
            double fade = Math.max(0, 1 - wave);
            for (int i = 0; i < 18; i++) {
                double a = i * TAU / 18;
                double reach = (i % 2 == 0 ? 224 : 164) * (.3 + .7 * wave);
                b.ray(a, reach, 11, i % 2 == 0 ? IVORY : GOLD, fade * .85);
            }
            b.ring(0, 0, 15 + 153 * wave, 15 + 153 * wave, 1 + 6 * fade, IVORY, fade);
        }
    }

    void inFront(VertexConsumer buffer, Matrix4f matrix, float t, FigurineReveal.HandPose origin, boolean reducedFlash) {
        var b = new Brush(buffer, matrix, 450);
        float age = t - BURST;
        if (age < 0) {
            double heat = smooth(t, BURST - .6f, BURST);
            if (heat > 0) {
                double x = FigurineReveal.boxX(t, origin);
                double y = FigurineReveal.boxY(t, origin) - 18;
                b.glow(x, y, 76, 21, GOLD, .6 * heat);
                b.star(x, y, 4 + 9 * heat, IVORY, heat);
            }
            return;
        }
        if (age > 1.65f) return;
        double flash = 1 - smooth(age, 0, .32f);
        if (!reducedFlash && flash > 0) {
            b.glow(0, -8, 167, 148, GOLD, flash * .85);
            b.glow(0, -8, 100, 100, IVORY, flash);
        }
        for (int i = 0; i < sparks.length; i++) {
            Spark s = sparks[i];
            double u = age - s.phase * .055;
            if (u < 0) continue;
            if (i % 3 != 0) {
                double p = u / (.54 + s.phase * .43);
                if (p >= 1) continue;
                double distance = 22 + 192 * s.speed * (1 - Math.pow(1 - p, 3));
                double x = distance * cos(s.angle);
                double y = distance * sin(s.angle) * .77 + 38 * p * p;
                double tail = 27 * (1 - p) * (1 - p);
                b.streak(x, y, x - tail * cos(s.angle), y - tail * sin(s.angle), 1.7 * (1 - p), s.color, 1 - p);
                b.star(x, y, (2 + s.speed * 3) * (1 - p * p), s.color, 1 - p * p);
            } else {
                // Tumbling pieces of foil leave the center fast, slow horizontally and fall under gravity.
                double fade = 1 - smooth((float)u, .67f, 1.55f);
                double x = (i % 2 == 0 ? 1 : -1) * (135 + 94 * s.phase) * (1 - Math.exp(-3.2 * u)) * s.speed;
                double y = -8 - (50 + s.phase * 264) * u + 254 * u * u;
                double angle = s.angle + (6 + s.speed * 7) * u;
                b.streak(x, y, x + 6 * cos(angle), y + 6 * sin(angle),
                        .5 + 2.5 * Math.abs(cos(1.6 * angle)), s.color, fade);
            }
        }
    }

    // Each pass uses one GUI buffer. In screen coordinates the front winding is counter-clockwise.
    private record Brush(VertexConsumer buffer, Matrix4f matrix, float z) {
        private void vertex(double x, double y, int rgb, double alpha) {
            buffer.vertex(matrix, (float)x, (float)y, z).color(rgb | ((int)(255 * alpha) << 24)).next();
        }

        private void star(double x, double y, double size, int color, double alpha) {
            if (alpha < .02) return;
            diamond(x, y, size * .31, size * 1.26, color, alpha);
            diamond(x, y, size, size * .3, color, alpha);
            diamond(x, y, size * .32, size * .4, 0xffffff, alpha);
        }

        private void diamond(double x, double y, double w, double h, int color, double alpha) {
            vertex(x, y - h, color, alpha);
            vertex(x - w, y, color, alpha);
            vertex(x, y + h, color, alpha);
            vertex(x + w, y, color, alpha);
        }

        private void streak(double x, double y, double endX, double endY, double width, int color, double alpha) {
            if (alpha < .02) return;
            double dx = endX - x, dy = endY - y;
            double scale = width * .5 / Math.max(.001, Math.sqrt(dx * dx + dy * dy));
            double nx = -dy * scale, ny = dx * scale;
            vertex(x - nx, y - ny, color, alpha);
            vertex(x + nx, y + ny, color, alpha);
            vertex(endX + nx, endY + ny, color, alpha);
            vertex(endX - nx, endY - ny, color, alpha);
        }

        private void ray(double a, double length, double width, int color, double alpha) {
            double dx = cos(a), dy = sin(a);
            vertex(-dy * width, dx * width, color, alpha);
            vertex(dx * length, dy * length, color, 0);
            vertex(dy * width, -dx * width, color, alpha);
            vertex(dy * width, -dx * width, color, alpha);
        }

        private void glow(double x, double y, double rx, double ry, int color, double alpha) {
            ellipse(x, y, rx, ry, 0, color, alpha);
        }

        private void ring(double x, double y, double rx, double ry, double line, int color, double alpha) {
            ellipse(x, y, rx, ry, line, color, alpha);
        }

        private void ellipse(double x, double y, double rx, double ry, double line, int color, double alpha) {
            if (alpha < .005) return;
            int segments = line > 0 ? 96 : 40;
            double prevX = 1, prevY = 0;
            for (int i = 1; i <= segments; i++) {
                double a = i * TAU / segments;
                double dx = cos(a), dy = sin(a);
                double innerX = line > 0 ? rx - line : 0;
                double innerY = line > 0 ? ry - line : 0;
                vertex(x + innerX * prevX, y + innerY * prevY, color, alpha);
                vertex(x + innerX * dx, y + innerY * dy, color, alpha);
                vertex(x + rx * dx, y + ry * dy, color, line > 0 ? alpha : 0);
                vertex(x + rx * prevX, y + ry * prevY, color, line > 0 ? alpha : 0);
                prevX = dx;
                prevY = dy;
            }
        }
    }
}
