package net.jackcooper.shapeShifterCurseAddon.ability.fruit;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.jackcooper.shapeShifterCurseAddon.ability.AllaySPGroupHeal;
import net.jackcooper.shapeShifterCurseAddon.effect.RegAddonEffects;
import net.jackcooper.shapeShifterCurseAddon.sound.GardenSound;
import net.jackcooper.shapeShifterCurseAddon.util.FormUtils;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.boss.WitherEntity;
import net.minecraft.entity.boss.dragon.EnderDragonEntity;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.damage.DamageTypes;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;

public final class GrudgeVines {
    public static final Identifier MARKER=new Identifier("ssc_addon","buried_vine");
    private static final Map<UUID,Binding> BOUND=new HashMap<>();
    private static final class Binding {
        final LivingEntity victim;
        final ServerWorld world;
        final Vec3d anchor;
        UUID owner;
        long until;
        float remaining=2;
        Binding(LivingEntity e) {
            victim=e;
            world=(ServerWorld)e.getWorld();
            anchor=e.getPos();
        }
    }

    private GrudgeVines() {}
    public static boolean bound(LivingEntity e) {
        if (e==null || e.getWorld()==null) return false;
        return e.getWorld().isClient ? e.hasStatusEffect(RegAddonEffects.GRUDGE)
                : !BOUND.isEmpty() && BOUND.containsKey(e.getUuid());
    }

    static final class Buried {
        final Vec3d pos;
        final long start;
        Buried(Vec3d pos,long start){this.pos=pos;this.start=start;}

        private void sync(FruitGarden garden, int remaining) {
            for(var player:garden.world.getPlayers()) {
                if (player.squaredDistanceTo(pos)>64*64 || !ServerPlayNetworking.canSend(player,MARKER)) continue;
                boolean own=player==garden.owner;
                if (!own && !garden.owner.getCommandTags().contains(AllaySPGroupHeal.WHITELIST_TAG_PREFIX+player.getUuidAsString())) continue;
                var b=PacketByteBufs.create();
                b.writeIdentifier(garden.world.getRegistryKey().getValue());
                b.writeVarInt(player.getId());
                b.writeDouble(pos.x).writeDouble(pos.y).writeDouble(pos.z);
                b.writeVarInt(remaining);
                b.writeBoolean(own);
                ServerPlayNetworking.send(player,MARKER,b);
                // The arming cue is as private as the buried marker, even with subtitles enabled.
                if (remaining == 600 && player.squaredDistanceTo(pos) <= 24 * 24) GardenSound.ROOT.playFor(player, pos);
            }
        }
        void remove(FruitGarden garden) { sync(garden,0); }
        boolean tick(FruitGarden garden) {
            int t=(int)(garden.world.getTime()-start);
            if(t>=620) {remove(garden);return true;}
            if (!FruitGarden.isPlotLoaded(garden.world, BlockPos.ofFloored(pos))) return false;
            if(!FruitGarden.support(garden.world,pos)) {remove(garden);return true;}
            if(t%10==0) sync(garden,620-t);
            if(t<20 || t%2!=0) return false;
            var hits=targets(garden.owner,pos);
            if(hits.isEmpty())return false;
            remove(garden);
            bind(garden.owner,pos,hits);
            return true;
        }
    }

    public static void bury(ServerPlayerEntity p,Vec3d point) {
        var garden=FruitGarden.garden(p);
        if (garden.traps.size()>=2) garden.traps.removeFirst().remove(garden);
        Buried trap=new Buried(point,garden.world.getTime());
        garden.traps.addLast(trap);
        trap.sync(garden,620);
    }

    private static List<LivingEntity> targets(ServerPlayerEntity p,Vec3d center) {
        return p.getWorld().getEntitiesByClass(LivingEntity.class,new Box(center,center).expand(3),
                e -> !(e instanceof WitherEntity || e instanceof EnderDragonEntity)
                        && e.getBoundingBox().getCenter().squaredDistanceTo(center)<=9
                        && FruitGarden.enemy(p,e) && FruitGarden.visible(p.getServerWorld(),p,center,e.getBoundingBox().getCenter()));
    }

    public static void burst(ServerPlayerEntity p,Vec3d center) {bind(p,center,targets(p,center));}

    private static void bind(ServerPlayerEntity p,Vec3d center,List<LivingEntity> targets) {
        ServerWorld w=p.getServerWorld();
        w.spawnParticles(ParticleTypes.COMPOSTER,center.x,center.y+.14,center.z,45,1.26,.36,1.26,.065);
        GardenSound.BIND.play(w, center);
        for (var e:targets) {
            e.stopRiding();
            e.stopUsingItem();
            var root=BOUND.computeIfAbsent(e.getUuid(),id -> new Binding(e));
            root.owner=p.getUuid();
            root.until=w.getTime()+100;
            e.addStatusEffect(new StatusEffectInstance(RegAddonEffects.GRUDGE,100,0,false,false,false),p);
            e.setVelocity(Vec3d.ZERO);
            e.velocityModified=true;
            e.fallDistance=0;
        }
    }

    /** This is the independent durability hit. The original hit still goes through normal armor and immunity. */
    public static void damage(LivingEntity target, DamageSource source,float damage) {
        if (BOUND.isEmpty() || !(damage>0) || !(source.getAttacker() instanceof LivingEntity)
                || source.isOf(DamageTypes.WITHER) || source.isOf(DamageTypes.ON_FIRE) || source.isOf(DamageTypes.IN_FIRE)
                || source.isOf(DamageTypes.STARVE) || source.isOf(DamageTypes.FALL)) return;
        var root=BOUND.get(target.getUuid());
        if (root!=null && (root.remaining-=damage)<=0) free(target);
    }

    /** A damaging area can cut tendrils even when its normal victim filter protects the caster. */
    public static void area(LivingEntity caster,Vec3d center,double radius) {
        if (!bound(caster) || !(caster.getWorld() instanceof ServerWorld world)) return;
        var box=caster.getBoundingBox();
        Vec3d nearest=new Vec3d(Math.max(box.minX,Math.min(box.maxX,center.x)),
                Math.max(box.minY,Math.min(box.maxY,center.y)),Math.max(box.minZ,Math.min(box.maxZ,center.z)));
        if (nearest.squaredDistanceTo(center)<=radius*radius && FruitGarden.visible(world,caster,center,box.getCenter()))
            free(caster);
    }

    public static void free(LivingEntity e) {
        if (BOUND.isEmpty() || BOUND.remove(e.getUuid())==null) return;
        e.removeStatusEffect(RegAddonEffects.GRUDGE);
        if (!e.isRemoved() && e.getWorld() instanceof ServerWorld sw) {
            sw.spawnParticles(ParticleTypes.COMPOSTER,e.getX(),e.getBodyY(.4),e.getZ(),11,.33,.26,.33,.07);
            GardenSound.SNAP.play(sw, e.getPos());
        }
    }

    static void tick() {
        if (BOUND.isEmpty()) return;
        for (var b: List.copyOf(BOUND.values())) {
            var e=b.victim;
            if(e.isRemoved() || !e.isAlive() || e.getWorld()!=b.world || b.world.getTime()>=b.until
                    || !(b.world.getPlayerByUuid(b.owner) instanceof ServerPlayerEntity p) || !FormUtils.isBatParasiticFruit(p)) {
                free(e);continue;
            }
            if(!e.hasStatusEffect(RegAddonEffects.GRUDGE))
                e.addStatusEffect(new StatusEffectInstance(RegAddonEffects.GRUDGE,(int)(b.until-b.world.getTime()),0,false,false,false));
            if(e.squaredDistanceTo(b.anchor)>.0001) e.requestTeleport(b.anchor.x,b.anchor.y,b.anchor.z);
            e.setVelocity(Vec3d.ZERO);
            e.fallDistance=0;
        }
    }
    public static void teleported(ServerPlayerEntity player) {
        var b=BOUND.get(player.getUuid());
        if(b!=null && player.squaredDistanceTo(b.anchor)>.0001) free(player);
    }

    static void cleanup(ServerPlayerEntity p) {
        for (var b:List.copyOf(BOUND.values())) if (p.getUuid().equals(b.owner) || b.victim==p) free(b.victim);
    }
    static void clear() {BOUND.clear();}
}
