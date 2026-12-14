package net.jackcooper.shapeShifterCurseAddon.ability;

import net.jackcooper.shapeShifterCurseAddon.ability.fruit.GrudgeVines;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.fabricmc.fabric.api.entity.event.v1.ServerEntityWorldChangeEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.AttackBlockCallback;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.jackcooper.shapeShifterCurseAddon.SscAddon;
import net.jackcooper.shapeShifterCurseAddon.balance.BalanceReader;
import net.jackcooper.shapeShifterCurseAddon.compat.AxolotlSpPerks;
import net.jackcooper.shapeShifterCurseAddon.compat.MoistureWaterRecovery;
import net.jackcooper.shapeShifterCurseAddon.cooldown.SkillCooldowns;
import net.jackcooper.shapeShifterCurseAddon.event.PlayerSessionCleanup;
import net.jackcooper.shapeShifterCurseAddon.network.SkillBarSync;
import net.jackcooper.shapeShifterCurseAddon.skill.FormSkillLoadout;
import net.jackcooper.shapeShifterCurseAddon.sound.AddonSoundRange;
import net.jackcooper.shapeShifterCurseAddon.sound.RegAddonSounds;
import net.jackcooper.shapeShifterCurseAddon.util.AbilityUseGuard;
import net.jackcooper.shapeShifterCurseAddon.util.FormIdentifiers;
import net.jackcooper.shapeShifterCurseAddon.util.FormUtils;
import net.jackcooper.shapeShifterCurseAddon.util.ImpactDamageSource;
import net.jackcooper.shapeShifterCurseAddon.util.WhitelistUtils;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.boss.WitherEntity;
import net.minecraft.entity.boss.dragon.EnderDragonEntity;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Identifier;
import net.minecraft.util.TypedActionResult;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;
import net.minecraft.util.hit.HitResult;

public final class TideSkills {
    public static final Identifier WATER_SPURT = new Identifier("shape-shifter-curse", "form_axolotl_2_water_spurt");
    public static final Identifier INPUT = new Identifier("ssc_addon", "tide_input");
    public static final Identifier VISUAL = new Identifier("ssc_addon", "tide_visual");
    public static final Identifier SHIELD = new Identifier("ssc_addon", FormSkillLoadout.TIDE_GUARD);
    static final BalanceReader GUARD = new BalanceReader("abilities.tide_guard");
    private static final BalanceReader EBB = new BalanceReader("abilities.ebb_tide");
    private static final String GUARD_ID = SHIELD.toString();
    private static final String EBB_ID = "ssc_addon:" + FormSkillLoadout.EBB;
    static final Map<ServerPlayerEntity, Guard> SHIELDS = new IdentityHashMap<>();
    private static final Map<ServerPlayerEntity, Wave> WAVES = new IdentityHashMap<>();

    private TideSkills() {}

    public static void register() {
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            tick(SHIELDS);
            tick(WAVES);
            TideInterception.clearPulses();
        });
        ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> {
            if (entity instanceof ServerPlayerEntity player) clear(player);
        });
        PlayerSessionCleanup.register((handler, server) -> clear(handler.player));
        ServerEntityWorldChangeEvents.AFTER_PLAYER_CHANGE_WORLD.register((player, from, to) -> clear(player));
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
            SHIELDS.clear();
            WAVES.clear();
            TideInterception.reset();
        });
        AttackEntityCallback.EVENT.register((player, world, hand, entity, hit) -> handAction(player));
        AttackBlockCallback.EVENT.register((player, world, hand, pos, dir) -> handAction(player));
        UseEntityCallback.EVENT.register((player, world, hand, entity, hit) -> handAction(player));
        UseBlockCallback.EVENT.register((player, world, hand, hit) -> handAction(player));
        UseItemCallback.EVENT.register((player, world, hand) -> guarding(player)
                ? TypedActionResult.fail(player.getStackInHand(hand)) : TypedActionResult.pass(player.getStackInHand(hand)));
    }

    private static ActionResult handAction(PlayerEntity player) {
        return guarding(player) ? ActionResult.FAIL : ActionResult.PASS;
    }

    public static boolean guarding(PlayerEntity player) {
        return player instanceof ServerPlayerEntity && SHIELDS.containsKey(player);
    }

    public static void lower(ServerPlayerEntity player) {
        Guard shield = SHIELDS.remove(player);
        if (shield != null) shield.end();
    }

    private static void clear(ServerPlayerEntity player) {
        lower(player);
        Wave wave = WAVES.remove(player);
        if (wave != null) wave.end();
    }

    private static void tick(Map<ServerPlayerEntity, ? extends Cast> casts) {
        if (casts.isEmpty()) return;
        // 伤害回调中可能有玩家死亡、换维度或主动收盾。
        for (Cast cast : casts.values().toArray(Cast[]::new)) {
            if (casts.get(cast.owner) != cast) continue;
            int age = (int)(cast.world.getTime() - cast.start);
            if (!cast.valid() || !cast.advance(age)) {
                if (casts.remove(cast.owner, cast)) cast.end();
            } else if (age > 0 && age % 20 == 0) cast.sync(cast.duration-age);
        }
    }

    private static int cost(PlayerEntity player, boolean guard) {
        int normal = guard ? GUARD.i("block_cost", 8) : EBB.i("cost", 45);
        return AxolotlSpPerks.vortexAirCost(normal, AxolotlSpPerks.hasWaterMagicEfficiency(player));
    }

    public static boolean canPay(PlayerEntity player, boolean guard) {
        return player.getAir() >= cost(player, guard);
    }

    public static void press(ServerPlayerEntity player, int index) {
        if (index != 2 && index != 3 || !FormUtils.isAxolotlSP(player) || player.isSpectator() || !player.isAlive()
                || AbilityUseGuard.blocked(player) || player.hasStatusEffect(SscAddon.PURIFIED)) return;
        int slot = FormSkillLoadout.slotOf(player, FormIdentifiers.AXOLOTL_SP, index);
        if (slot < 0 || slot == 1 && player.isSneaking() && player.isOnGround()) return;
        boolean guard = index == 2;
        if (guard && guarding(player)) {
            lower(player);
            return;
        }
        String id = guard ? GUARD_ID : EBB_ID;
        int cost = cost(player, guard);
        if (player.getAir() < cost || !SkillCooldowns.begin(player, id)) return;
        Cast cast;
        if (guard) {
            VortexChargeManager.interruptWithFullCooldown(player);
            player.stopUsingItem();
            Guard shield = new Guard(player, cost);
            SHIELDS.put(player, shield);
            cast = shield;
        } else {
            if (!MoistureWaterRecovery.consume(player, cost)) {
                SkillCooldowns.aborted(player, id, SkillCooldowns.currentCastId(player, id));
                return;
            }
            lower(player);
            Wave wave = new Wave(player);
            WAVES.put(player, wave);
            cast = wave;
        }
        SkillCooldowns.released(player, id, cast.castId);
        SkillBarSync.countdown(player, id, cast.duration);
        cast.sync(cast.duration);
        AddonSoundRange.play(cast.world, null, player.getX(), player.getY(), player.getZ(),
                guard ? SoundEvents.ITEM_BUCKET_EMPTY : RegAddonSounds.EBB_TIDE, SoundCategory.PLAYERS, .93f, guard ? .74f : 1f);
    }

    abstract static class Cast {
        final ServerPlayerEntity owner;
        final ServerWorld world;
        final String id;
        final long castId, start;
        final Vec3d origin;
        final int duration;
        final double radius;

        Cast(ServerPlayerEntity player, String id, int duration, double radius) {
            this.owner = player;
            this.world = player.getServerWorld();
            this.id = id;
            this.castId = SkillCooldowns.currentCastId(player, id);
            this.start = world.getTime();
            this.origin = player.getPos();
            this.duration = duration;
            this.radius = radius;
        }

        boolean valid() {
            return owner.isAlive() && !owner.isRemoved() && !owner.isSpectator() && owner.getWorld() == world
                    && FormUtils.isAxolotlSP(owner) && !owner.hasStatusEffect(SscAddon.PURIFIED)
                    && SkillCooldowns.currentCastId(owner, id) == castId;
        }

        abstract boolean advance(int age);

        void sync(int left) {
            boolean shield = this instanceof Guard;
            Vec3d p = shield ? owner.getPos() : origin;
            for (ServerPlayerEntity viewer : PlayerLookup.around(world, p, 64)) {
                if (!ServerPlayNetworking.canSend(viewer, VISUAL)) continue;
                var buf = PacketByteBufs.create();
                buf.writeIdentifier(world.getRegistryKey().getValue());
                buf.writeLong(castId);
                buf.writeInt(shield ? owner.getId() : -1);
                buf.writeVarInt(duration);
                buf.writeVarInt(left);
                buf.writeDouble(p.x).writeDouble(p.y).writeDouble(p.z).writeFloat((float)radius);
                ServerPlayNetworking.send(viewer, VISUAL, buf);
            }
        }

        void end() {
            sync(0);
            if (SkillCooldowns.currentCastId(owner, id) != castId) return;
            SkillBarSync.clear(owner, id);
            SkillCooldowns.completed(owner, id, castId);
        }
    }

    static final class Guard extends Cast {
        final int blockCost, upkeep;
        private int spent;

        Guard(ServerPlayerEntity player, int blockCost) {
            super(player, GUARD_ID, GUARD.i("duration", 100), 0);
            this.blockCost = blockCost;
            upkeep = AxolotlSpPerks.vortexAirCost(GUARD.i("upkeep", 5), AxolotlSpPerks.hasWaterMagicEfficiency(player));
        }

        TideShield surface() {
            return TideShield.at(new Vec3d(owner.getX(), owner.getBodyY(.62), owner.getZ()), owner.getYaw(), owner.getPitch());
        }

        @Override boolean advance(int age) {
            int due = Math.min(age, duration) * upkeep / 20;
            if (due > spent && !MoistureWaterRecovery.consume(owner, due-spent)) return false;
            spent = due;
            return age < duration && owner.getAir() >= blockCost && !AbilityUseGuard.blocked(owner);
        }

        @Override void end() {
            super.end();
            AddonSoundRange.play(world, null, owner.getX(), owner.getY(), owner.getZ(),
                    SoundEvents.ENTITY_PLAYER_SPLASH, SoundCategory.PLAYERS, .55f, 1.3f);
        }
    }

    private static final class Wave extends Cast {
        private final Set<UUID> struck = new HashSet<>();
        private final DamageSource source;
        private double previous;

        Wave(ServerPlayerEntity player) {
            super(player, EBB_ID, EBB.i("duration", 20), EBB.d("radius", 6));
            source = ImpactDamageSource.fromCenter(world.getDamageSources().indirectMagic(player, player), origin);
        }

        @Override boolean advance(int age) {
            if (age <= 0) return true;
            double edge = radius * Math.min(age, duration) / duration;
            GrudgeVines.area(owner,origin,edge);
            Box box = new Box(origin.x-edge, origin.y, origin.z-edge, origin.x+edge, origin.y+3, origin.z+edge);
            for (var target : world.getEntitiesByClass(LivingEntity.class, box, e -> e != owner && e.isAlive() && !e.isSpectator())) {
                if (struck.contains(target.getUuid()) || WhitelistUtils.isProtected(owner, target)) continue;
                double x = target.getX() - origin.x, z = target.getZ() - origin.z;
                double distance = Math.sqrt(x*x + z*z);
                if (distance > edge || distance + target.getWidth() * .5 < previous) continue;
                Vec3d to = target.getBoundingBox().getCenter();
                if (world.raycast(new RaycastContext(origin.add(0,.65,0), to, RaycastContext.ShapeType.COLLIDER,
                        RaycastContext.FluidHandling.NONE, owner)).getType() != HitResult.Type.MISS) continue;
                struck.add(target.getUuid());
                target.damage(source, (float) EBB.d("damage", 6));
                if (!target.isAlive()) continue;
                int ticks = EBB.i("slow_ticks", 40);
                if (ticks > 0) target.addStatusEffect(BoughEffectLayers.fromAbility(
                        new StatusEffectInstance(StatusEffects.SLOWNESS, ticks, 1)), owner);
                if (target instanceof WitherEntity || target instanceof EnderDragonEntity) continue;
                double scale = VortexChargeManager.getMovementForceScale(target);
                if (scale <= 0) continue;
                Vec3d dir = distance < .001 ? Vec3d.fromPolar(0, owner.getYaw()) : new Vec3d(x/distance, 0, z/distance);
                double force = EBB.d("push", 1.65) * scale;
                target.setVelocity(dir.x*force, .14*scale, dir.z*force);
                target.velocityModified = true;
            }
            previous = edge;
            return age < duration;
        }
    }
}
