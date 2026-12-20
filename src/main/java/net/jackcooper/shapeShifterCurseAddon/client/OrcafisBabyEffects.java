package net.jackcooper.shapeShifterCurseAddon.client;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.jackcooper.shapeShifterCurseAddon.ability.OrcafisBabyCombat;
import net.jackcooper.shapeShifterCurseAddon.ability.OrcafisBabySkills;
import net.jackcooper.shapeShifterCurseAddon.forms.OrcafisBabyForm;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.particle.BlockStateParticleEffect;
import net.minecraft.particle.ParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.registry.tag.FluidTags;
import net.minecraft.util.math.Vec3d;

/** Only the player state crosses the wire. The wake and spray follow the rendered rig once per game tick. */
public final class OrcafisBabyEffects {
    private OrcafisBabyEffects() {}

    public static void register() {
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> OrcafisSlideSound.clear());
        ClientTickEvents.END_WORLD_TICK.register(world -> {
            var viewer = MinecraftClient.getInstance().getCameraEntity();
            if (viewer == null || viewer.getWorld() != world) {
                OrcafisSlideSound.clear();
                return;
            }
            for (var p : world.getPlayers()) {
                double distance = viewer.squaredDistanceTo(p);
                if (distance > 48 * 48) continue;
                OrcafisSlideSound.update(p, distance);
                var motion = OrcafisBabySkills.STATE.get(p);
                if (!motion.hasEffects()
                        || !p.isAlive() || !OrcafisBabyForm.is(p)) continue;
                if (motion.jetSpray()) jet(world, p, distance < 24 * 24);
                if (OrcafisBabySkills.rushing(p)) wake(world,p);
                int age = OrcafisBabySkills.attackTicks(p);
                if (OrcafisBabySkills.attack(p) == OrcafisBabySkills.SPIN && age >= 6 && age <= 16) {
                    Vec3d end = OrcafisBabyAnimation.tailTip(p, 0);
                    for (int k=0; k<5; k++) {
                        Vec3d at = p.getPos().add(0,.42,0).lerp(end,.45 + k*.12);
                        world.addParticle(p.isTouchingWater()?ParticleTypes.SPLASH:ParticleTypes.CLOUD,
                                at.x,at.y,at.z,0,.018,0);
                    }
                }
            }
            OrcafisSlideSound.finishTick();
        });
    }

    private static void jet(ClientWorld world, PlayerEntity p, boolean near) {
        Vec3d from = OrcafisBabyAnimation.mouth(p, 0);
        Vec3d end = OrcafisBabyCombat.traceJet(p).point();
        Vec3d dir = end.subtract(from).normalize();
        Vec3d camera = MinecraftClient.getInstance().gameRenderer.getCamera().getPos();
        boolean water = p.isSubmergedInWater();
        int steps = Math.min(near ? 22 : 10, (int)Math.ceil(from.distanceTo(end)*2));
        for (int i=0; i<steps; i++) {
            double u = (i+world.random.nextFloat()) / steps;
            Vec3d point = from.lerp(end,u);
            double distance = point.squaredDistanceTo(camera);
            if (distance < 1.5) continue;
            double jitter = .03 + u*.08;
            world.addParticle(water ? ParticleTypes.BUBBLE : ParticleTypes.SPLASH,
                    point.x+world.random.nextGaussian()*jitter, point.y+world.random.nextGaussian()*jitter,
                    point.z+world.random.nextGaussian()*jitter, dir.x*.32,dir.y*.32,dir.z*.32);
            if (distance >= 4 && i % 4 == 0) world.addParticle(ParticleTypes.BUBBLE_POP,
                    point.x,point.y,point.z,dir.x*.12,dir.y*.12,dir.z*.12);
        }
    }

    private static void wake(ClientWorld world, PlayerEntity player) {
        Vec3d delta = player.getPos().subtract(player.prevX,player.prevY,player.prevZ);
        if (delta.horizontalLengthSquared()<.012) return;
        Vec3d dir=delta.normalize();
        var ground = player.getSteppingPos();
        var fluid = world.getFluidState(ground);
        boolean lava = player.isInLava() || fluid.isIn(FluidTags.LAVA);
        boolean water = player.isTouchingWater() || fluid.isIn(FluidTags.WATER);
        if (!lava && !water && !player.isOnGround()) return;
        ParticleEffect type = lava ? ParticleTypes.SMALL_FLAME : water ? ParticleTypes.SPLASH :
                new BlockStateParticleEffect(ParticleTypes.BLOCK,world.getBlockState(ground));
        for (int side=-1;side<=1;side+=2) {
            double out=side*(.35+world.random.nextFloat()*.16);
            double x=player.getX()+dir.z*out-dir.x*.26, z=player.getZ()-dir.x*out-dir.z*.26;
            world.addParticle(type,x,player.getY()+.15,z,dir.z*out*.48-dir.x*.24,.1,-dir.x*out*.48-dir.z*.24);
            if (water) world.addParticle(ParticleTypes.FISHING,x,player.getY()+.16,z,-dir.x*.08,.04,-dir.z*.08);
            if (lava && player.age%3==0) world.addParticle(ParticleTypes.SMOKE,x,player.getY()+.21,z,0,.06,0);
        }
    }
}
