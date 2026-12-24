package net.jackcooper.shapeShifterCurseAddon.client.renderer;

import net.jackcooper.shapeShifterCurseAddon.spell.ExplosionRules;
import net.minecraft.client.render.Camera;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.RotationAxis;
import net.minecraft.util.math.Vec3d;

/** One atlas submission for the entire burst. A late snapshot resumes at the current frame. */
final class SpellBlast {
    private static final int FLASH = 0, FIRE = 1, SMOKE = 2, WAVE = 3;

    private SpellBlast() {}

    static void render(MatrixStack matrices, Camera camera, Vec3d center, float age, double core, double outer) {
        if (age >= ExplosionRules.AFTER_GLOW_TICKS) return;
        SpellSprites.begin();
        Vec3d eye = camera.getPos().subtract(center);
        float scale = (float)core;
        if (age < ExplosionRules.SHOCKWAVE_TICKS) {
            float progress = age / ExplosionRules.SHOCKWAVE_TICKS;
            matrices.push();
            matrices.translate(0, .3, 0);
            SpellSprites.blast(matrices, WAVE, (int)(progress*8), (float)outer*progress, 1-progress, true);
            matrices.pop();
        }
        // A crown of rising smoke trails the expanding flame front. Never spawn per-frame particles.
        for (int i = 0; i < 14; i++) {
            float t = (age - 3 - i%5) / 32;
            if (t < 0 || t >= 1) continue;
            double angle = i * 2.399963;
            double distance = core * (.16 + i%4 * .115 + t*.22);
            billboard(matrices, camera, eye, Math.cos(angle)*distance, scale*(.08 + t*(.55 + i%3*.19)),
                    Math.sin(angle)*distance, scale*(.14f + t*.24f), SMOKE, t, .88f*(1-t*t), 0);
        }
        for (int i = 0; i < 18; i++) {
            float t = (age - (i%6)*.56f) / (11 + i%5);
            if (t < 0 || t >= 1) continue;
            double angle = i * 2.399963;
            float travel = 1 - (1-t)*(1-t)*(1-t);
            double distance = core * travel * (.35 + i%3 * .23);
            double height = core*(.08 + travel*(.09 + .115*(i%5)) + .16*t);
            billboard(matrices, camera, eye, Math.cos(angle)*distance, height, Math.sin(angle)*distance,
                    scale*(.08f+.21f*travel+.024f*(i%4)), FIRE, t, Math.min(1, (1-t)*3), i*1.7f);
        }
        if (age < 9) {
            float t = age / 9;
            billboard(matrices, camera, eye, 0, core*.23, 0, scale*(.4f + .52f*t), FLASH, t, 1-t, .15f*t);
        }
        SpellSprites.flush(SpellSprites.BLAST);
    }

    private static void billboard(MatrixStack matrices, Camera camera, Vec3d eye, double x, double y, double z,
                                  float size, int row, float progress, float alpha, float spin) {
        // Fade near the viewer instead of filling the camera when inside the blast.
        float near = Math.min(1, (float)Math.sqrt(eye.squaredDistanceTo(x,y,z)) / size * .8f);
        matrices.push();
        matrices.translate(x,y,z);
        matrices.multiply(camera.getRotation());
        if (spin != 0) matrices.multiply(RotationAxis.POSITIVE_Z.rotation(spin));
        SpellSprites.blast(matrices, row, (int)(progress*8), size, alpha*near*near, false);
        matrices.pop();
    }
}
