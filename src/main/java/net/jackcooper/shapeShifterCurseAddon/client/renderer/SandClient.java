package net.jackcooper.shapeShifterCurseAddon.client.renderer;

import net.minecraft.util.math.Direction;
import net.minecraft.world.RaycastContext;
import net.minecraft.util.hit.HitResult;
import net.minecraft.entity.Entity;
import org.jetbrains.annotations.Nullable;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.jackcooper.shapeShifterCurseAddon.ability.SandSkills;
import net.jackcooper.shapeShifterCurseAddon.client.AbilityVisualLifecycle;
import net.jackcooper.shapeShifterCurseAddon.sound.RegAddonSounds;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.input.Input;
import net.minecraft.client.sound.MovingSoundInstance;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.particle.DustParticleEffect;
import net.minecraft.sound.SoundCategory;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.random.Random;
import org.joml.Vector3f;

public final class SandClient {
    static final Map<UUID, Trace> STRIDES = new LinkedHashMap<>();
    static final Map<UUID, Trace> FIELDS = new LinkedHashMap<>();
    private static final DustParticleEffect DUST = new DustParticleEffect(new Vector3f(1,.72f,.23f),.67f);
    private static final DustParticleEffect FLASH = new DustParticleEffect(new Vector3f(1,.91f,.52f),.5f);
    private static ClientWorld current;
    private static int lastX, lastZ;
    private static boolean steering;

    private SandClient() {}

    public static void register() {
        ClientPlayNetworking.registerGlobalReceiver(SandSkills.VISUAL,(mc,handler,buf,reply) -> {
            var dimension = buf.readIdentifier();
            int entityId = buf.readVarInt();
            UUID uuid = buf.readUuid();
            long cast = buf.readLong();
            boolean stride = buf.readBoolean();
            int duration = stride ? SandSkills.TRAVEL_TICKS : SandSkills.FIELD_TICKS;
            int left = buf.readVarInt();
            Vec3d spikes = stride && left == 0 && buf.readableBytes() == 24
                    ? new Vec3d(buf.readDouble(), buf.readDouble(), buf.readDouble()) : null;
            Crossing path = stride && left > 0 && buf.readableBytes() == 49
                    ? new Crossing(new Vec3d(buf.readDouble(),buf.readDouble(),buf.readDouble()),
                    new Vec3d(buf.readDouble(),buf.readDouble(),buf.readDouble()),buf.readUnsignedByte()) : null;
            if (left < 0 || left > duration || buf.isReadable()
                    || spikes != null && !Double.isFinite(spikes.lengthSquared())
                    || path != null && !path.valid()) return;
            AbilityVisualLifecycle.receive(mc,handler,dimension,() -> {
                switchWorld(mc.world);
                var effects = stride ? STRIDES : FIELDS;
                var old = effects.get(uuid);
                long now = current.getTime();
                if (left == 0) {
                    if (old != null && old.cast == cast && old.entityId == entityId) {
                        old.finish(now);
                        old.spikes = spikes;
                    }
                    return;
                }
                if (old == null || old.cast != cast || old.entityId != entityId) {
                    var effect = new Trace(uuid,entityId,cast,stride,now+left,duration);
                    effects.put(uuid,effect);
                    if (old != null) old.dead = true;
                    mc.getSoundManager().play(new SandLoop(effect));
                } else old.end = now + left;
                if (path != null) effects.get(uuid).beginCrossing(path,now);
            });
        });
        ClientPlayConnectionEvents.DISCONNECT.register((h,mc) -> switchWorld(null));
        ClientTickEvents.END_WORLD_TICK.register(world -> {
            switchWorld(world);
            if (!FIELDS.isEmpty()) FIELDS.values().removeIf(e -> e.tick(world));
            if (!STRIDES.isEmpty()) STRIDES.values().removeIf(e -> e.tick(world));
        });
        WorldRenderEvents.AFTER_ENTITIES.register(SandSurface::render);
    }

    private static void switchWorld(ClientWorld next) {
        if (current == next) return;
        current = next;
        for (Trace trace : STRIDES.values()) trace.dead=true;
        for (Trace trace : FIELDS.values()) trace.dead=true;
        FIELDS.clear();
        STRIDES.clear();
        steering = false;
    }

    public static boolean buried(PlayerEntity player) {
        if (player == null || STRIDES.isEmpty() || player.getWorld()!=current) return false;
        var trace = STRIDES.get(player.getUuid());
        return trace != null && trace.entityId == player.getId() && current.getTime() < trace.end;
    }

    public static boolean movement(Input input) {
        var mc = MinecraftClient.getInstance();
        if (!buried(mc.player)) {
            steering = false;
            return false;
        }
        int forward = (input.pressingForward?1:0) - (input.pressingBack?1:0);
        int side = (input.pressingLeft?1:0) - (input.pressingRight?1:0);
        if (mc.currentScreen != null || !mc.isWindowFocused()) forward = side = 0;
        double yaw = Math.toRadians(mc.player.getYaw());
        int x=(int)Math.round(80*(side*Math.cos(yaw)-forward*Math.sin(yaw)));
        int z=(int)Math.round(80*(forward*Math.cos(yaw)+side*Math.sin(yaw)));
        if ((!steering || x!=lastX || z!=lastZ || mc.player.age%7==0) && ClientPlayNetworking.canSend(SandSkills.STEER)) {
            var buf=PacketByteBufs.create();
            buf.writeByte(x).writeByte(z);
            ClientPlayNetworking.send(SandSkills.STEER,buf);
            steering=true; lastX=x; lastZ=z;
        }
        input.movementForward=input.movementSideways=0;
        input.jumping=input.sneaking=false;
        mc.player.setVelocity(Vec3d.ZERO);
        return true;
    }

    private record Crossing(Vec3d from, Vec3d to, int ticks) {
        boolean valid() {
            return ticks>0 && ticks<=16 && from.squaredDistanceTo(to)<=16 && Double.isFinite(from.lengthSquared());
        }
    }

    public static @Nullable Vec3d crossingFeet(Entity player, float delta) {
        if (STRIDES.isEmpty() || player.getWorld()!=current) return null;
        Trace trace=STRIDES.get(player.getUuid());
        if (trace==null || trace.entityId!=player.getId() || trace.path==null) return null;
        return trace.interpolated(player,delta);
    }

    public static double cameraDistance(Entity player, float delta, double clipped) {
        if (STRIDES.isEmpty() || player.getWorld()!=current) return clipped;
        Trace trace=STRIDES.get(player.getUuid());
        if (trace==null || trace.entityId!=player.getId()) return clipped;
        return Math.min(clipped, MathHelper.lerp(delta, trace.previousDistance, trace.distance));
    }

    static final class Trace {
        final UUID uuid;
        final int entityId;
        final long cast, start;
        final boolean stride;
        final SandSurface surface;
        long end;
        boolean dead;
        Vec3d point, last, spikes;
        float speed, yaw;
        double previousDistance=4, distance=4;
        int riseTicks = 9;
        private Crossing path;
        private long pathStart;
        private Vec3d viewFrom;

        void beginCrossing(Crossing route,long now) {
            if (path!=null && path.to.equals(route.to)) return;
            path=route;
            pathStart=now+1;
            viewFrom=null;
        }

        @Nullable Vec3d interpolated(Entity player, float delta) {
            long age=current.getTime()-pathStart;
            if (age<0 || age>path.ticks) return null;
            // A position confirmation can land one client tick either side of the path packet.
            // Join to the actual previous and next positions, not two assumed tick boundaries.
            if (age==path.ticks) {
                Vec3d next=player.getPos();
                return next.squaredDistanceTo(path.to)<.81 ? path.to.lerp(next,delta) : null;
            }
            if (viewFrom==null && delta<1) {
                Vec3d lastFrame=player.getLerpedPos(0);
                viewFrom=lastFrame.squaredDistanceTo(path.from)<.64 ? lastFrame : path.from;
            }
            return (viewFrom!=null ? viewFrom : path.from).lerp(path.to,(age+delta)/path.ticks);
        }

        Trace(UUID uuid,int entityId,long cast,boolean stride,long end,int duration) {
            this.uuid=uuid; this.entityId=entityId; this.cast=cast;
            this.stride=stride; this.end=end; start=end-duration;
            surface=new SandSurface(stride);
            var e=current.getEntityById(entityId);
            if (e != null) {
                point=last=e.getPos();
                yaw=e.getYaw();
            }
        }

        void finish(long now) {
            path=null;
            if (now < end) {
                end=now;
                riseTicks=(int)MathHelper.clamp(now-start,1L,9L);
            }
        }

        float phase(float delta) {
            float age=current.getTime()-start+delta;
            float left=end-current.getTime()-delta;
            return MathHelper.clamp((left>=0?age:riseTicks+left)/9f,0,1);
        }

        // In third person, vanilla shortens the whole boom in a single frame as a wall passes
        // between the player and camera. Ease it in ahead of the obstacle and out after arrival.
        private void approachWall(ClientWorld world, Entity player, Vec3d move) {
            previousDistance=distance;
            double desired=4;
            if (path!=null) desired=0;
            else if (move.horizontalLengthSquared()>.001 && world.getTime()<end) {
                Vec3d from=point.add(0,.36,0);
                Vec3d ahead=move.multiply(1,0,1).normalize().multiply(4.5);
                var ray=world.raycast(new RaycastContext(from,from.add(ahead),
                        RaycastContext.ShapeType.COLLIDER,RaycastContext.FluidHandling.NONE,player));
                if (ray.getType()==HitResult.Type.BLOCK) {
                    var state=world.getBlockState(ray.getBlockPos());
                    if (state.getCollisionShape(world,ray.getBlockPos()).getMax(Direction.Axis.Y)>1
                            || !world.getBlockState(ray.getBlockPos().up()).isAir()) {
                        desired=Math.max(0,from.distanceTo(ray.getPos())-.9);
                    }
                }
            }
            distance+=MathHelper.clamp(desired-distance,-.62,.16);
        }

        boolean tick(ClientWorld world) {
            var e=world.getEntityById(entityId);
            long now=world.getTime();
            int tail = spikes != null ? 9 : stride ? riseTicks : 0;
            if (now >= end+tail || e==null && now-start>5 || e!=null && (!e.isAlive() || !uuid.equals(e.getUuid()))) {
                dead=true;
                return true;
            }
            if (e==null) return false;
            last=point==null ? e.getPos() : point;
            if (path!=null && now>pathStart+path.ticks) path=null;
            Vec3d crossing=SandClient.crossingFeet(e,1);
            point=crossing!=null ? crossing : e.getPos();
            Vec3d move=point.subtract(last);
            float v=(float)move.horizontalLength();
            speed=MathHelper.lerp(.55f,speed,Math.min(1,v/.35f));
            if (v>.01) yaw=(float)Math.toDegrees(Math.atan2(-move.x,move.z));
            var local=MinecraftClient.getInstance().player;
            if (local==null || local.squaredDistanceTo(e)>48*48) return false;
            if (stride && e==local && !MinecraftClient.getInstance().options.getPerspective().isFirstPerson())
                approachWall(world, e, move);
            surface.sample(world,point,yaw);
            var rnd=world.random;
            if (stride && phase(0)>.25f) {
                int amount=now-start<10 || now>=end?7:speed>.3?5:1;
                for(int i=0;i<amount;i++){
                    double x=rnd.nextGaussian()*.39,z=rnd.nextGaussian()*.39;
                    world.addParticle(i%3==0 ? FLASH : DUST,point.x+x-move.x,point.y+.12+rnd.nextDouble()*.18,point.z+z-move.z,
                            x*.35-move.x*.8,rnd.nextDouble()*.4,z*.35-move.z*.8);
                }
            } else if (!stride) {
                for(int i=0;i<6;i++) {
                    double theta=i*Math.PI/3+now*.11;
                    double x=Math.cos(theta),z=Math.sin(theta);
                    double ground=surface.edgeHeight(theta);
                    if (!Double.isFinite(ground)) continue;
                    world.addParticle(DUST,point.x+x*SandSkills.RADIUS,ground+.13,point.z+z*SandSkills.RADIUS,
                            -z*.18,.042,x*.18);
                }
            }
            return false;
        }
    }

    private static final class SandLoop extends MovingSoundInstance {
        private final Trace trace;
        SandLoop(Trace trace) {
            super(RegAddonSounds.SAND_FLOW,SoundCategory.PLAYERS,Random.create());
            this.trace=trace;
            repeat=true;
            tick();
        }
        @Override public void tick() {
            if (trace.dead || current==null || current.getTime()>=trace.end) {setDone();return;}
            if (trace.point==null){volume=0;return;}
            x=trace.point.x;y=trace.point.y+.15;z=trace.point.z;
            volume=(trace.stride?.52f+.23f*trace.speed: .36f)
                    *MathHelper.clamp(Math.min(current.getTime()-trace.start+1,trace.end-current.getTime())/4f,.2f,1);
            pitch=trace.stride?.83f+.22f*trace.speed:.76f;
        }
    }
}
