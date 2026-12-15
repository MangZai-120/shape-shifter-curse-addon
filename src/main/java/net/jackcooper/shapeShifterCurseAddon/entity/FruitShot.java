package net.jackcooper.shapeShifterCurseAddon.entity;

import net.jackcooper.shapeShifterCurseAddon.SscAddon;
import net.jackcooper.shapeShifterCurseAddon.ability.fruit.FruitGarden;
import net.jackcooper.shapeShifterCurseAddon.ability.fruit.GrudgeVines;
import net.jackcooper.shapeShifterCurseAddon.ability.fruit.PlantKind;
import net.jackcooper.shapeShifterCurseAddon.sound.GardenSound;
import net.jackcooper.shapeShifterCurseAddon.spell.DomainManager;
import net.jackcooper.shapeShifterCurseAddon.util.FormUtils;
import net.jackcooper.shapeShifterCurseAddon.util.ImpactDamageSource;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.entity.data.TrackedData;
import net.minecraft.entity.data.TrackedDataHandlerRegistry;
import net.minecraft.entity.projectile.thrown.ThrownItemEntity;
import net.minecraft.item.Item;
import net.minecraft.item.Items;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

public final class FruitShot extends ThrownItemEntity {
    private static final TrackedData<Integer> TYPE=DataTracker.registerData(FruitShot.class,TrackedDataHandlerRegistry.INTEGER);
    private static final TrackedData<Boolean> FALLING=DataTracker.registerData(FruitShot.class,TrackedDataHandlerRegistry.BOOLEAN);
    private LivingEntity target;
    private FruitTurret source;

    public FruitShot(EntityType<? extends FruitShot> type, World world) { super(type,world); }

    @Override protected void initDataTracker() {
        super.initDataTracker();
        dataTracker.startTracking(TYPE,FruitGarden.THROW);
        dataTracker.startTracking(FALLING,false);
    }

    public PlantKind kind() {return PlantKind.of(dataTracker.get(TYPE));}
    @Override protected Item getDefaultItem() {return Items.MELON_SEEDS;}
    @Override public boolean shouldSave() {return false;}

    public static FruitShot vine(ServerWorld w,ServerPlayerEntity p) {
        var shot=new FruitShot(SscAddon.FRUIT_SHOT,w);
        shot.setOwner(p);
        shot.setPosition(p.getEyePos().add(0,-.05,0));
        shot.setVelocity(p.getRotationVec(1).multiply(1.09).add(0,.174,0));
        shot.setItem(Items.MANGROVE_PROPAGULE.getDefaultStack());
        return shot;
    }

    public static FruitShot launch(ServerWorld w,ServerPlayerEntity p,FruitTurret plant,
                                   LivingEntity victim,PlantKind kind,int frame) {
        var shot=new FruitShot(SscAddon.FRUIT_SHOT,w);
        shot.setOwner(p);
        shot.source=plant;
        shot.target=victim;
        shot.dataTracker.set(TYPE,kind.ordinal());
        shot.setItem((switch(kind) {
            case POD -> Items.LIME_DYE;
            case NUT -> Items.COCOA_BEANS;
            case BERRY -> Items.SWEET_BERRIES;
            default -> Items.GLOW_BERRIES;
        }).getDefaultStack());
        Vec3d aim=victim.getBoundingBox().getCenter();
        Vec3d origin=plant.getPos().add(0, switch(kind){
            case POD -> 1.08; case HONEY -> .36; case BERRY -> 1.14; default -> 1.24;
        },0);
        Vec3d dir=aim.subtract(origin).multiply(1,0,1).normalize();
        // The sockets match the last visible fruit frame in each exported clip.
        double advance=switch(kind) {
            case POD -> .34; case HONEY -> .66; case BERRY -> .26; default -> .08;
        };
        double side=kind==PlantKind.POD ? (frame<15?-.34:.34) : 0;
        var socket=origin.add(dir.multiply(advance)).add(dir.z*side,0,-dir.x*side);
        if (FruitGarden.visible(w,plant,origin,socket)) origin=socket;
        shot.setPosition(origin);
        Vec3d span=aim.subtract(origin);
        if (kind==PlantKind.NUT) {
            double ticks=Math.max(14, Math.ceil(span.horizontalLength()*1.15));
            Vec3d lead = plant.nutLead(ticks);
            double travel=(1-Math.pow(.99,ticks))/.01;
            shot.setVelocity(span.add(lead).add(0,shot.getGravity()*(ticks-travel)/.01,0).multiply(1/travel));
        } else {
            shot.setNoGravity(true);
            shot.setVelocity(span.normalize().multiply(kind==PlantKind.POD?1.28:.59));
        }
        return shot;
    }

    @Override protected float getGravity(){return kind()==PlantKind.NUT?.058f:.03f;}

    @Override protected boolean canHit(Entity entity) {
        if (!(getOwner() instanceof ServerPlayerEntity player) || !(entity instanceof LivingEntity e)
                || e==source || !e.isAlive() || e.isSpectator()) return false;
        var k=kind();
        if(k==null) return e!=player && !dataTracker.get(FALLING);
        if(k==PlantKind.HONEY) return e==target && FruitGarden.listed(player,e);
        if (e instanceof FruitTurret plant) return plant.canHit() && !plant.friendly(player);
        return FruitGarden.enemy(player,e);
    }

    @Override public void tick() {
        if (!getWorld().isClient) {
            if (!(getOwner() instanceof ServerPlayerEntity player) || !player.isAlive() || player.isRemoved()
                    || player.getWorld()!=getWorld() || age>85 || isInLava()
                    || kind()==null && !FormUtils.isBatParasiticFruit(player)) {discard();return;}
            if (target!=null && (kind()==PlantKind.HONEY || kind()==PlantKind.BERRY)) {
                if(!target.isAlive() || target.getWorld()!=getWorld()) {discard();return;}
                Vec3d d=target.getBoundingBox().getCenter().subtract(getPos());
                if(d.lengthSquared()<.24 && canHit(target) && FruitGarden.visible(player.getServerWorld(),this,getPos(),
                        target.getBoundingBox().getCenter())) {onCollision(new EntityHitResult(target));return;}
                setVelocity(getVelocity().normalize().lerp(d.normalize(),.38).normalize().multiply(.59));
                velocityDirty=true;
            }
        }
        super.tick();
        if (getWorld().isClient && !isRemoved() && age%2==0) {
            var particle=kind()==PlantKind.HONEY?ParticleTypes.END_ROD:kind()==PlantKind.BERRY?ParticleTypes.CRIT:ParticleTypes.COMPOSTER;
            getWorld().addParticle(particle,getX(),getY(),getZ(),0,.005,0);
        }
    }

    @Override protected void onCollision(HitResult hit) {
        if (!(getWorld() instanceof ServerWorld world) || isRemoved() || !(getOwner() instanceof ServerPlayerEntity owner)) return;
        var k=kind();
        Vec3d point=hit.getPos();
        LivingEntity victim=hit instanceof EntityHitResult ehr && ehr.getEntity() instanceof LivingEntity e ? e : null;
        if (k==null) {
            if (victim!=null && !FruitGarden.listed(owner,victim)) {
                GrudgeVines.burst(owner,point);
            } else if (hit instanceof BlockHitResult ground && ground.getSide()==Direction.UP) {
                if (FruitGarden.support(world,point)) GrudgeVines.bury(owner,point.add(0,.006,0));
            } else {
                if (!dataTracker.get(FALLING)) GardenSound.IMPACT.play(world, point, .8f);
                if(hit instanceof BlockHitResult wall)point=point.add(Vec3d.of(wall.getSide().getVector()).multiply(.055));
                dataTracker.set(FALLING,true);
                setPosition(point);
                setVelocity(0,-.23,0);
                velocityModified=true;
                return;
            }
        } else if(k==PlantKind.HONEY) {
            if (victim==target && victim!=null && FruitGarden.listed(owner,victim)
                    && !DomainManager.blocksTargeting(owner,victim)) {
                float before = victim.getHealth();
                victim.heal(k.amount);
                if (victim.getHealth() > before) {
                    GardenSound.MEND.play(world, point);
                    world.spawnParticles(ParticleTypes.HAPPY_VILLAGER,point.x,point.y,point.z,6,.12,.16,.12,.01);
                } else GardenSound.IMPACT.play(world, point, 1.3f);
            } else GardenSound.IMPACT.play(world, point, .88f);
        } else if(k==PlantKind.BERRY) {
            if(hit instanceof BlockHitResult wall)point=point.add(Vec3d.of(wall.getSide().getVector()).multiply(.05));
            var damage=ImpactDamageSource.fromCenter(owner.getDamageSources().thrown(this,owner),point);
            for (var e:world.getEntitiesByClass(LivingEntity.class,new Box(point,point).expand(3),e->e!=source)) {
                if (e.getBoundingBox().getCenter().squaredDistanceTo(point)<=9 && canHit(e)
                        && FruitGarden.visible(world,this,point,e.getBoundingBox().getCenter())) e.damage(damage,k.amount);
            }
            world.spawnParticles(ParticleTypes.EXPLOSION,point.x,point.y,point.z,1,0,0,0,0);
            GardenSound.BURST.play(world, point);
        } else {
            if (victim!=null && canHit(victim)) {
                Vec3d before = victim.getVelocity();
                boolean damaged = victim.damage(owner.getDamageSources().thrown(this, owner), k.amount);
                if (damaged && k == PlantKind.POD && victim.isAlive() && !before.equals(victim.getVelocity())) {
                    // Scale the change after vanilla has applied knockback resistance, preserving existing motion.
                    victim.setVelocity(before.lerp(victim.getVelocity(), .25));
                }
            }
            GardenSound.IMPACT.play(world, point, k == PlantKind.NUT ? .73f : 1.08f);
        }
        discard();
    }
}
