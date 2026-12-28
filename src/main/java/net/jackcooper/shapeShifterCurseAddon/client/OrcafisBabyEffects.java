package net.jackcooper.shapeShifterCurseAddon.client;

import io.github.apace100.apoli.power.Power;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.jackcooper.shapeShifterCurseAddon.ability.OrcafisBabySkills;
import net.jackcooper.shapeShifterCurseAddon.ability.OrcafisHomeSwim;
import net.jackcooper.shapeShifterCurseAddon.entity.OrcafisEntity;
import net.jackcooper.shapeShifterCurseAddon.entity.OrcafisFamily;
import net.jackcooper.shapeShifterCurseAddon.entity.OrcafisFamilyMenu;
import net.jackcooper.shapeShifterCurseAddon.compat.FormPerks;
import net.jackcooper.shapeShifterCurseAddon.forms.OrcafisBabyForm;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.ParticlesMode;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.particle.BlockStateParticleEffect;
import net.minecraft.particle.ParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.registry.tag.FluidTags;
import net.minecraft.text.Text;
import net.minecraft.util.math.Vec3d;
import virtuoel.pehkui.util.ScaleUtils;

/** The wake and spray follow the rendered rig once per game tick. */
public final class OrcafisBabyEffects {
    private static final Map<MobEntity, PlayerEntity> CARRIED = new IdentityHashMap<>();

    private OrcafisBabyEffects() {}

    /** Sample the modifier alongside the actual power, including remapped skill slots. */
    public static void brake(List<Power> powers) {
        MinecraftClient client = MinecraftClient.getInstance();
        var player = client.player;
        if (player == null || !client.options.backKey.isPressed() || client.options.forwardKey.isPressed()
                || !OrcafisBabySkills.rushing(player)) return;
        for (Power power : powers) {
            if (!OrcafisBabySkills.RUSH_ID.equals(power.getType().getIdentifier())) continue;
            if ((FormPerks.has(player, FormPerks.ANCHOR) || FormPerks.has(player, FormPerks.SLOW_FALL))
                    && ClientPlayNetworking.canSend(OrcafisBabySkills.BRAKE)) {
                var buf = PacketByteBufs.create();
                buf.writeLong(OrcafisBabySkills.STATE.get(player).rushStart());
                ClientPlayNetworking.send(OrcafisBabySkills.BRAKE, buf);
            }
            return;
        }
    }

    public static void register() {
        OrcafisImpact.register();
        ClientPlayNetworking.registerGlobalReceiver(OrcafisFamilyMenu.HOMEWARD, (client, handler, buf, sender) -> {
            if (buf.readableBytes() != 0 && buf.readableBytes() != Integer.BYTES + Long.BYTES) return;
            int id = buf.isReadable() ? buf.readInt() : -1;
            var home = buf.isReadable() ? buf.readBlockPos() : null;
            client.execute(() -> {
                if (client.getNetworkHandler() != handler) return;
                stopTrip(client, false);
                if (home == null || client.player == null || client.world == null) return;
                if (client.getCameraEntity() != client.player
                        || !(client.world.getEntityById(id) instanceof OrcafisEntity mother) || !mother.isMotherTo(client.player)) {
                    cancelTrip();
                    return;
                }
                var trip = new OrcafisHomeSwim(client.player, mother, home);
                OrcafisBabySkills.STATE.get(client.player).followHome(trip);
                OrcafisHomeCamera.start(client, trip);
                client.player.sendMessage(Text.translatable("orcafis_family.ssc_addon.on_way",
                        client.options.sneakKey.getBoundKeyLocalizedText()), true);
            });
        });
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            var trip = OrcafisHomeCamera.currentTrip();
            if (trip != null && (client.player != trip.calf || client.getCameraEntity() != trip.calf
                    || client.world != trip.calf.getWorld() || client.options.sneakKey.isPressed() || trip.finished())) {
                stopTrip(client, true);
            }
            OrcafisHomeCamera.tick(client);
        });
        ClientPlayNetworking.registerGlobalReceiver(OrcafisFamily.KINSHIP, (client, handler, buf, response) -> {
            if (buf.readableBytes() != 0 && buf.readableBytes() != 16) return;
            var mother = buf.isReadable() ? buf.readUuid() : null;
            client.execute(() -> {
                if (client.getNetworkHandler() == handler) OrcafisFamily.setLocalMother(mother);
            });
        });
        ClientPlayNetworking.registerGlobalReceiver(OrcafisBabySkills.BRAKE, (client, handler, buf, response) -> {
            if (buf.readableBytes() != Long.BYTES) return;
            long start = buf.readLong();
            client.execute(() -> {
                if (client.player != null && client.getNetworkHandler() == handler)
                    OrcafisBabySkills.STATE.get(client.player).anchor(start);
            });
        });
        AbilityVisualLifecycle.onDisconnect((handler, client) -> {
            stopTrip(client, false);
            OrcafisHomeCamera.clear(client);
            OrcafisFamily.setLocalMother(null);
            CARRIED.clear();
            OrcafisImpact.clear();
            OrcafisSlideSound.clear();
            OrcafisGroundTrail.clear();
        });
        WorldRenderEvents.AFTER_ENTITIES.register(OrcafisGroundTrail::render);
        WorldRenderEvents.LAST.register(OrcafisGroundTrail::renderSurface);
        ClientTickEvents.END_WORLD_TICK.register(world -> {
            if (!CARRIED.isEmpty()) CARRIED.clear();
            OrcafisGroundTrail.tick(world);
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
                MobEntity held = motion.heldMob();
                if (held != null) CARRIED.put(held, p);
                if (p == viewer && p.isMainPlayer()) {
                    Vec3d contact = motion.pollWallImpact();
                    if (contact != Vec3d.ZERO) OrcafisImpact.wall(contact);
                }
                Vec3d endpoint = motion.jetSprayPoint();
                if (endpoint != null) jet(world, p, endpoint, distance < 24 * 24);
                if (OrcafisBabySkills.rushing(p) || p.isTouchingWater()) wake(world, p, distance);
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

    private static void stopTrip(MinecraftClient client, boolean notifyServer) {
        var trip = OrcafisHomeCamera.currentTrip();
        if (trip == null) return;
        OrcafisBabySkills.STATE.get(trip.calf).followHome(null);
        OrcafisHomeCamera.stop(client);
        if (notifyServer && client.getNetworkHandler() != null) cancelTrip();
    }

    private static void cancelTrip() {
        if (ClientPlayNetworking.canSend(OrcafisFamilyMenu.HOMEWARD))
            ClientPlayNetworking.send(OrcafisFamilyMenu.HOMEWARD, PacketByteBufs.empty());
    }

    /** Correct the display lag of a separately interpolated mob without changing its physical location. */
    public static Vec3d mouthOffset(MobEntity prey, float delta, Vec3d original) {
        if (CARRIED.isEmpty()) return original;
        PlayerEntity carrier = CARRIED.get(prey);
        if (carrier == null || carrier.isRemoved() || !prey.isAlive() || prey.hasVehicle()
                || OrcafisBabySkills.STATE.get(carrier).heldMob() != prey) return original;
        Vec3d bite = OrcafisBabyAnimation.mouth(carrier, delta);
        Vec3d body = prey.getLerpedPos(delta).add(0, prey.getHeight() * .75, 0);
        if (bite.squaredDistanceTo(body) > 16) return original;
        return original.add(bite.subtract(body));
    }

    private static void jet(ClientWorld world, PlayerEntity p, Vec3d end, boolean near) {
        Vec3d from = OrcafisBabyAnimation.mouth(p, 0);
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

    private static void wake(ClientWorld world, PlayerEntity player, double distanceSquared) {
        Vec3d delta = player.getPos().subtract(player.prevX,player.prevY,player.prevZ);
        double speedSquared = delta.lengthSquared();
        if (player.isInvisible() || speedSquared < .0064 || speedSquared > 4) return;
        boolean detailed = distanceSquared < 24 * 24
                && MinecraftClient.getInstance().options.getParticles().getValue() != ParticlesMode.MINIMAL;
        boolean rushing = OrcafisBabySkills.rushing(player);
        if (OrcafisBabySkills.diving(player)) {
            if (detailed) OrcafisGroundTrail.dive(world, player, delta, rushing);
            else if (rushing && player.age % 2 == 0)
                world.addParticle(ParticleTypes.BUBBLE, player.getX(), player.getY() + .55, player.getZ(), 0, .04, 0);
            return;
        }
        if (delta.horizontalLengthSquared() < .0064) return;
        Vec3d dir = delta.multiply(1, 0, 1).normalize();
        var ground = player.getSteppingPos();
        var fluid = world.getFluidState(ground);
        boolean lava = player.isInLava() || fluid.isIn(FluidTags.LAVA);
        boolean water = player.isTouchingWater() || fluid.isIn(FluidTags.WATER);
        if (!lava && !water) {
            if (!player.isOnGround() || !OrcafisBabySkills.landRushing(player)) return;
            if (detailed) {
                OrcafisGroundTrail.stroke(world, player, dir, false, player.getY());
                if (player.age % 5 == 0) finSpray(world, player, dir);
            } else if (player.age % 2 == 0) {
                world.addParticle(new BlockStateParticleEffect(ParticleTypes.BLOCK, world.getBlockState(ground)),
                        player.getX(), player.getY() + .08, player.getZ(), -dir.x * .12, .06, -dir.z * .12);
            }
            return;
        }
        double level = lava ? player.getY() + .14 : OrcafisBabySkills.waterline(player);
        if (!Double.isFinite(level)) return;
        if (!lava && detailed) {
            OrcafisGroundTrail.stroke(world, player, dir, true, level);
            if (rushing && player.age % 5 == 0) finSpray(world, player, dir);
        }
        if (!rushing) return;
        ParticleEffect type = lava ? ParticleTypes.SMALL_FLAME : ParticleTypes.SPLASH;
        double width = ScaleUtils.getModelWidthScale(player);
        for (int side=-1;side<=1;side+=2) {
            double out = side * (1.35 + world.random.nextFloat() * .44) * width;
            double x = player.getX() + dir.z*out + dir.x*.48, z = player.getZ() - dir.x*out + dir.z*.48;
            world.addParticle(type, x, level + .06, z, dir.z*side*.22-dir.x*.24, .1, -dir.x*side*.22-dir.z*.24);
            if (!lava) world.addParticle(ParticleTypes.FISHING, x, level + .04, z, -dir.x*.08,.04,-dir.z*.08);
            if (lava && player.age%3==0) world.addParticle(ParticleTypes.SMOKE,x,player.getY()+.21,z,0,.06,0);
        }
    }

    // Same five-tick splash and nautilus accents as the axolotl, local to the two paddles.
    private static void finSpray(ClientWorld world, PlayerEntity player, Vec3d dir) {
        for (int side = -1; side <= 1; side += 2) {
            Vec3d fin = OrcafisBabyAnimation.paddle(player, side > 0);
            double x = fin.x + player.getX() - player.prevX;
            double z = fin.z + player.getZ() - player.prevZ;
            double y = player.getY() + .24;
            for (int i = 0; i < 3; i++) {
                double spread = (world.random.nextFloat() - .5) * .6;
                world.addParticle(ParticleTypes.SPLASH, x + dir.z * spread, y, z - dir.x * spread,
                        -dir.x * .12, .055, -dir.z * .12);
                world.addParticle(ParticleTypes.NAUTILUS, x, y, z,
                        dir.z * spread, world.random.nextFloat() * .35, -dir.x * spread);
            }
        }
    }
}
