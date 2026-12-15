package net.jackcooper.shapeShifterCurseAddon.ability.fruit;

import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.entity.event.v1.ServerEntityWorldChangeEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.jackcooper.shapeShifterCurseAddon.SscAddon;
import net.jackcooper.shapeShifterCurseAddon.ability.AllaySPGroupHeal;
import net.jackcooper.shapeShifterCurseAddon.balance.BalanceIntegration;
import net.jackcooper.shapeShifterCurseAddon.cooldown.SkillCooldowns;
import net.jackcooper.shapeShifterCurseAddon.entity.FruitShot;
import net.jackcooper.shapeShifterCurseAddon.entity.FruitTurret;
import net.jackcooper.shapeShifterCurseAddon.event.PlayerSessionCleanup;
import net.jackcooper.shapeShifterCurseAddon.resource.BarKeys;
import net.jackcooper.shapeShifterCurseAddon.resource.ResourceBars;
import net.jackcooper.shapeShifterCurseAddon.skill.FormSkillLoadout;
import net.jackcooper.shapeShifterCurseAddon.sound.AddonSoundRange;
import net.jackcooper.shapeShifterCurseAddon.sound.GardenSound;
import net.jackcooper.shapeShifterCurseAddon.spell.DomainManager;
import net.jackcooper.shapeShifterCurseAddon.util.AbilityUseGuard;
import net.jackcooper.shapeShifterCurseAddon.util.FormIdentifiers;
import net.jackcooper.shapeShifterCurseAddon.util.FormUtils;
import net.jackcooper.shapeShifterCurseAddon.util.SkillBlocker;
import net.jackcooper.shapeShifterCurseAddon.util.WhitelistUtils;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.ai.TargetPredicate;
import net.minecraft.entity.boss.dragon.EnderDragonEntity;
import net.minecraft.entity.decoration.ArmorStandEntity;
import net.minecraft.entity.mob.Angerable;
import net.minecraft.entity.mob.DrownedEntity;
import net.minecraft.entity.mob.MagmaCubeEntity;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.mob.Monster;
import net.minecraft.entity.mob.SlimeEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.Identifier;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.ChunkSectionPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;
import org.jetbrains.annotations.Nullable;

public final class FruitGarden {
    public static final Identifier INPUT = new Identifier("ssc_addon","fruit_garden");
    public static final String TURRET = "ssc_addon:" + FormSkillLoadout.FRUIT_TURRET;
    public static final String VINE = "ssc_addon:" + FormSkillLoadout.GRUDGE_VINE;
    public static final int THROW = 5;
    private static final Map<UUID,FruitGarden> GARDENS = new HashMap<>();
    private static final Map<UUID,Map<UUID,Integer>> AGGRESSORS = new HashMap<>();
    final ServerPlayerEntity owner;
    final ServerWorld world;
    final ArrayDeque<FruitTurret> plants = new ArrayDeque<>();
    final ArrayDeque<GrudgeVines.Buried> traps = new ArrayDeque<>();

    private FruitGarden(ServerPlayerEntity p) {
        owner=p;
        world=p.getServerWorld();
    }

    public static void register() {
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            if (!GARDENS.isEmpty()) for (var garden : List.copyOf(GARDENS.values())) garden.tick();
            GrudgeVines.tick();
            if (!AGGRESSORS.isEmpty() && server.getTicks()%20==0)
                AGGRESSORS.values().removeIf(hits -> {
                    hits.values().removeIf(end -> end <= server.getTicks());
                    return hits.isEmpty();
                });
        });
        ServerLivingEntityEvents.AFTER_DEATH.register((e,source) -> {
            if (e instanceof ServerPlayerEntity player) clear(player);
            GrudgeVines.free(e);
        });
        ServerEntityWorldChangeEvents.AFTER_PLAYER_CHANGE_WORLD.register((p,from,to) -> clear(p));
        PlayerSessionCleanup.register((handler,server) -> clear(handler.player));
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
            GARDENS.clear();
            AGGRESSORS.clear();
            GrudgeVines.clear();
        });
    }

    public static boolean listed(ServerPlayerEntity p, LivingEntity target) {
        return WhitelistUtils.explicitFriend(p, target);
    }

    // Compare only planted, loaded turrets during a mob's normal player search. Never overwrite revenge or taunts.
    public static @Nullable LivingEntity nearestTarget(MobEntity mob, @Nullable LivingEntity player, double range) {
        if (GARDENS.isEmpty() || !(mob instanceof Monster) || mob instanceof Angerable
                || mob instanceof SlimeEntity slime && slime.getSize() == 1 && !(slime instanceof MagmaCubeEntity)) {
            return player;
        }
        LivingEntity best = player;
        double limit = player == null ? Double.POSITIVE_INFINITY
                : player.squaredDistanceTo(mob.getX(), mob.getEyeY(), mob.getZ());
        for (FruitGarden garden : GARDENS.values()) {
            if (garden.world != mob.getWorld()) continue;
            for (FruitTurret plant : garden.plants) {
                if (mob.squaredDistanceTo(plant) > range * range) continue;
                double distance = plant.squaredDistanceTo(mob.getX(), mob.getEyeY(), mob.getZ());
                if (distance >= limit || !plant.canBeHuntedBy(mob)
                        || mob instanceof DrownedEntity drowned && !drowned.canDrownedAttackTarget(plant)
                        || !TargetPredicate.DEFAULT.test(mob, plant)) continue;
                best = plant;
                limit = distance;
            }
        }
        return best;
    }

    public static boolean enemy(ServerPlayerEntity p, LivingEntity target) {
        if (target == p || !target.isAlive() || target.isSpectator() || target instanceof ArmorStandEntity
                || target instanceof FruitTurret || target.getWorld()!=p.getWorld()
                || listed(p,target) || DomainManager.blocksTargeting(p,target)) return false;
        if (target instanceof PlayerEntity other)
            return !other.isCreative() && p.getServer().isPvpEnabled() && p.shouldDamagePlayer(other);
        if (target instanceof Monster || target instanceof EnderDragonEntity) return true;
        var hits=AGGRESSORS.get(target.getUuid());
        if (hits==null) return false;
        for (var hit:hits.entrySet()) {
            UUID victim=hit.getKey();
            if (hit.getValue()>p.getServer().getTicks() && (victim.equals(p.getUuid())
                    || p.getCommandTags().contains(AllaySPGroupHeal.WHITELIST_TAG_PREFIX+victim)
                    || WhitelistUtils.isMobWhitelisted(p,victim))) return true;
        }
        return false;
    }

    public static void hurt(LivingEntity victim, LivingEntity attacker) {
        if (!(victim.getWorld() instanceof ServerWorld world) || attacker instanceof Monster
                || attacker instanceof PlayerEntity || attacker == victim || !attacker.isAlive()) return;
        AGGRESSORS.computeIfAbsent(attacker.getUuid(),id -> new HashMap<>())
                .put(victim.getUuid(),world.getServer().getTicks()+200);
    }

    public static boolean visible(ServerWorld world, Entity context, Vec3d a, Vec3d b) {
        return world.raycast(new RaycastContext(a,b, RaycastContext.ShapeType.COLLIDER,
                RaycastContext.FluidHandling.NONE,context)).getType()==HitResult.Type.MISS;
    }

    public static boolean canPay(PlayerEntity p) { return ResourceBars.get(p, BarKeys.SEED)>=2; }

    public static void press(ServerPlayerEntity p,int action) {
        boolean trap=action==THROW;
        PlantKind kind=PlantKind.of(action);
        if (kind==null && !trap || !p.isAlive() || p.isSpectator() || p.isRemoved()
                || !FormUtils.isBatParasiticFruit(p) || AbilityUseGuard.cannotStart(p)
                || p.hasStatusEffect(SscAddon.PURIFIED) || !BalanceIntegration.isPlayerReady(p)
                || FormSkillLoadout.slotOf(p,FormIdentifiers.BAT_PARASITIC_FRUIT,trap?3:2)<0
                || SkillBlocker.isSkillBlocked(p,"bat_parasitic_fruit",trap?FormSkillLoadout.GRUDGE_VINE:FormSkillLoadout.FRUIT_TURRET)
                || !canPay(p)) return;
        String id=trap?VINE:TURRET;
        if (!SkillCooldowns.ready(p,id)) return;
        ServerWorld w=p.getServerWorld();
        var plot=trap ? null : plantingSite(p);
        if (!trap && plot==null || !SkillCooldowns.begin(p,id)) return;
        long cast=SkillCooldowns.currentCastId(p,id);
        Entity e=trap ? FruitShot.vine(w,p) : new FruitTurret(w,p,kind,plot);
        if (!w.spawnEntity(e)) {
            SkillCooldowns.aborted(p,id,cast);
            return;
        }
        if (!ResourceBars.consume(p,BarKeys.SEED,2)) {
            e.discard();
            SkillCooldowns.aborted(p,id,cast);
            return;
        }
        SkillCooldowns.completed(p,id,cast);
        if (e instanceof FruitTurret plant) {
            var list=garden(p).plants;
            list.removeIf(FruitTurret::expired);
            if (list.size() >= 3) {
                var oldest = list.removeFirst();
                if (oldest.isAlive() && oldest.elapsed() < FruitTurret.GROW + FruitTurret.LIFE) {
                    GardenSound.WILT.play(w, oldest.getPos());
                }
                oldest.discard();
            }
            list.addLast(plant);
        }
        AddonSoundRange.play(w,null,e.getX(),e.getY(),e.getZ(),trap ? SoundEvents.ENTITY_SNOWBALL_THROW
                : SoundEvents.ITEM_CROP_PLANT, SoundCategory.PLAYERS,.9f,.92f);
    }

    private static @Nullable Vec3d plantingSite(ServerPlayerEntity p) {
        ServerWorld w=p.getServerWorld();
        Vec3d start=p.getPos().add(0,.085,0);
        var hit=w.raycast(new RaycastContext(start,p.getPos().add(0,-3.001,0), RaycastContext.ShapeType.COLLIDER,
                RaycastContext.FluidHandling.NONE,p));
        if (hit.getType()!=HitResult.Type.BLOCK || hit.getSide()!=Direction.UP) return null;
        BlockPos ground=hit.getBlockPos();
        Vec3d center=new Vec3d(ground.getX()+.5, hit.getPos().y, ground.getZ()+.5);
        if (!support(w,center) || DomainManager.blocksAimBoundary(w,start,center)) return null;
        var space=new Box(center.x-.46,center.y+.005,center.z-.46,center.x+.46,center.y+1.62,center.z+.46);
        if (!w.isSpaceEmpty(space) || w.containsFluid(space)
                || !w.getEntitiesByClass(FruitTurret.class,space,LivingEntity::isAlive).isEmpty()) return null;
        return center;
    }

    public static boolean isPlotLoaded(ServerWorld world, BlockPos pos) {
        return world.getChunkManager().isChunkLoaded(ChunkSectionPos.getSectionCoord(pos.getX()),
                ChunkSectionPos.getSectionCoord(pos.getZ()));
    }

    public static boolean support(ServerWorld world, Vec3d pos) {
        var ground = BlockPos.ofFloored(pos.add(0, -.01, 0));
        if (!world.getWorldBorder().contains(ground)) return false;
        // Buried seeds tick after players leave. Reading through World can renew an UNKNOWN chunk ticket.
        var chunk = world.getChunkManager().getWorldChunk(ChunkSectionPos.getSectionCoord(ground.getX()),
                ChunkSectionPos.getSectionCoord(ground.getZ()));
        return chunk != null && chunk.getBlockState(ground).isSideSolidFullSquare(world, ground, Direction.UP)
                && chunk.getFluidState(BlockPos.ofFloored(pos.add(0, .01, 0))).isEmpty();
    }

    static FruitGarden garden(ServerPlayerEntity owner) {
        return GARDENS.computeIfAbsent(owner.getUuid(),key -> new FruitGarden(owner));
    }

    private void tick() {
        if (!owner.isAlive() || owner.isRemoved() || owner.getWorld()!=world || !FormUtils.isBatParasiticFruit(owner)) {
            clear(owner);
            return;
        }
        plants.removeIf(FruitTurret::expired);
        for (var plant : plants) plant.ensureLoaded(world);
        traps.removeIf(t -> t.tick(this));
        if (plants.isEmpty() && traps.isEmpty()) GARDENS.remove(owner.getUuid(),this);
    }

    private static void clear(ServerPlayerEntity p) {
        var garden=GARDENS.remove(p.getUuid());
        if (garden!=null) {
            for (var e:garden.plants) e.discard();
            for (var t:garden.traps) t.remove(garden);
        }
        GrudgeVines.cleanup(p);
    }
}
