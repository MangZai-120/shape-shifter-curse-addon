package net.jackcooper.shapeShifterCurseAddon.client;

import net.minecraft.block.Blocks;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.LivingEntity;
import net.minecraft.particle.BlockStateParticleEffect;
import net.minecraft.particle.DustColorTransitionParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.util.math.MathHelper;
import org.joml.Vector3f;

final class BoughRootParticles {
    private static final Vector3f MOSS = new Vector3f(.26f, .35f, .27f);
    private static final DustColorTransitionParticleEffect VINE = new DustColorTransitionParticleEffect(
            new Vector3f(.59f, .67f, .45f), MOSS, .66f);
    private static final DustColorTransitionParticleEffect BUD = new DustColorTransitionParticleEffect(
            new Vector3f(.99f, .78f, .22f), new Vector3f(.71f, .31f, .10f), .78f);
    private static final BlockStateParticleEffect BARK = new BlockStateParticleEffect(
            ParticleTypes.BLOCK, Blocks.OAK_WOOD.getDefaultState());
    private static final double TURN = 2 * Math.PI;

    private BoughRootParticles() {}

    private static double radius(LivingEntity target) {
        return MathHelper.clamp(target.getWidth() * 0.68 + 0.12, 0.30, 2.4);
    }

    static void emerge(ClientWorld world, LivingEntity target) {
        double radius = radius(target) * 1.28;
        for (int i = 0; i < 12; i++) {
            double angle = target.getId() + TURN * i / 12;
            double x = Math.cos(angle), z = Math.sin(angle);
            double px = target.getX() + x * radius, pz = target.getZ() + z * radius;
            world.addParticle(VINE, px, target.getY() + 0.05, pz, -x * 0.05, 0.02, -z * 0.05);
            if (i % 2 == 0) world.addParticle(BARK, px, target.getY() + 0.05, pz, x * 0.08, 0.13, z * 0.08);
        }
    }

    static void curl(ClientWorld world, LivingEntity target, int age) {
        if (age % (age < 10 ? 2 : 6) != 0) return;
        double radius = radius(target);
        double growth = Math.min(1, age / 10.0);
        double phase = target.getId() + age * 0.16;
        // Three bright tips wind in from the first wide ring, leaving a low trail around the feet.
        for (int root = 0; root < 3; root++) {
            for (int tip = 0; tip < 2; tip++) {
                double angle = phase + root * TURN / 3 + tip * 0.19;
                double reach = radius * (1.28 - 0.37 * growth + 0.08 * Math.cos(angle * 2));
                double y = 0.05 + growth * (0.07 + 0.055 * Math.sin(angle * 2 + root));
                world.addParticle(tip == 1 ? BUD : VINE,
                        target.getX() + Math.cos(angle) * reach, target.getY() + y,
                        target.getZ() + Math.sin(angle) * reach, 0, 0.007, 0);
            }
        }
    }

    static void release(ClientWorld world, LivingEntity target) {
        double radius = radius(target);
        for (int i = 0; i < 9; i++) {
            double angle = target.getId() + i * TURN / 9;
            double x = Math.cos(angle), z = Math.sin(angle);
            double px = target.getX() + x * radius, pz = target.getZ() + z * radius;
            world.addParticle(i % 3 == 0 ? BARK : VINE, px, target.getY() + 0.12, pz,
                    x * 0.14, 0.055, z * 0.14);
        }
    }
}
