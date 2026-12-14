package net.jackcooper.shapeShifterCurseAddon.ability;

import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import net.fabricmc.fabric.api.entity.event.v1.ServerEntityWorldChangeEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.AttackBlockCallback;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.fabricmc.fabric.api.networking.v1.EntityTrackingEvents;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.jackcooper.shapeShifterCurseAddon.SscAddon;
import net.jackcooper.shapeShifterCurseAddon.cooldown.SkillCooldowns;
import net.jackcooper.shapeShifterCurseAddon.effect.RegAddonEffects;
import net.jackcooper.shapeShifterCurseAddon.event.PlayerSessionCleanup;
import net.jackcooper.shapeShifterCurseAddon.network.SkillBarSync;
import net.jackcooper.shapeShifterCurseAddon.skill.FormSkillLoadout;
import net.jackcooper.shapeShifterCurseAddon.sound.AddonSoundRange;
import net.jackcooper.shapeShifterCurseAddon.spell.DomainManager;
import net.jackcooper.shapeShifterCurseAddon.spell.NeoLegacyCasting;
import net.jackcooper.shapeShifterCurseAddon.util.AbilityUseGuard;
import net.jackcooper.shapeShifterCurseAddon.util.FormIdentifiers;
import net.jackcooper.shapeShifterCurseAddon.util.FormUtils;
import net.jackcooper.shapeShifterCurseAddon.util.ImpactDamageSource;
import net.jackcooper.shapeShifterCurseAddon.util.SkillBlocker;
import net.jackcooper.shapeShifterCurseAddon.util.WhitelistUtils;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.decoration.ArmorStandEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.registry.tag.DamageTypeTags;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Identifier;
import net.minecraft.util.TypedActionResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;

public final class SandSkills {
    public static final Identifier INPUT = new Identifier("ssc_addon", "sand_input");
    public static final Identifier STEER = new Identifier("ssc_addon", "sand_steer");
    public static final Identifier VISUAL = new Identifier("ssc_addon", "sand_state");
    public static final String TRAP = "ssc_addon:" + FormSkillLoadout.QUICKSAND;
    public static final String STRIDE = "ssc_addon:" + FormSkillLoadout.SAND_STRIDE;
    public static final int FIELD_TICKS = 120, TRAVEL_TICKS = 100;
    public static final int RADIUS = 5;
    private static final Map<ServerPlayerEntity, Quicksand> FIELDS = new IdentityHashMap<>();
    private static final Map<ServerPlayerEntity, SandStride> TRAVELS = new IdentityHashMap<>();

    private SandSkills() {}

    public static void register() {
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            // Resolve the wave at the new feet position, including on the tick of a wall crossing.
            tick(TRAVELS);
            tick(FIELDS);
        });
        ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> {
            if (entity instanceof ServerPlayerEntity player) clear(player);
        });
        ServerEntityWorldChangeEvents.AFTER_PLAYER_CHANGE_WORLD.register((p, from, to) -> clear(p));
        PlayerSessionCleanup.register((handler, server) -> clear(handler.player));
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
            FIELDS.clear();
            TRAVELS.clear();
            Quicksand.clear();
        });
        EntityTrackingEvents.START_TRACKING.register((entity, viewer) -> {
            if (entity instanceof ServerPlayerEntity owner) {
                var field = FIELDS.get(owner);
                if (field != null) field.send(viewer, field.remaining());
                var travel = TRAVELS.get(owner);
                if (travel != null) travel.send(viewer, travel.remaining());
            }
        });
        AttackBlockCallback.EVENT.register((p, w, hand, pos, face) -> action(p));
        AttackEntityCallback.EVENT.register((p, w, hand, victim, hit) -> action(p));
        UseBlockCallback.EVENT.register((p, w, hand, hit) -> action(p));
        UseEntityCallback.EVENT.register((p, w, hand, target, hit) -> action(p));
        UseItemCallback.EVENT.register((p, w, hand) -> travelling(p)
                ? TypedActionResult.fail(p.getStackInHand(hand)) : TypedActionResult.pass(p.getStackInHand(hand)));
        PlayerBlockBreakEvents.BEFORE.register((w,p,pos,state,be) -> !travelling(p));
    }

    private static ActionResult action(PlayerEntity player) {
        return travelling(player) ? ActionResult.FAIL : ActionResult.PASS;
    }

    private static void clear(ServerPlayerEntity player) {
        end(player, 2);
        end(player, 3);
    }

    private static void tick(Map<ServerPlayerEntity, ? extends Cast> casts) {
        if (casts.isEmpty()) return;
        for (Cast cast : List.copyOf(casts.values())) {
            if (casts.get(cast.owner) != cast) continue;
            int left = cast.remaining();
            if (left <= 0 || !cast.valid() || !cast.advance()) {
                if (casts.remove(cast.owner, cast)) cast.finish();
            } else if (left % 20 == 0) cast.sync(left);
        }
    }

    public static boolean active(ServerPlayerEntity p, int index) {
        return index == 2 ? FIELDS.containsKey(p) : index == 3 && travelling(p);
    }

    public static boolean travelling(PlayerEntity p) {
        return p instanceof ServerPlayerEntity && TRAVELS.containsKey(p);
    }

    public static boolean evades(ServerPlayerEntity p, DamageSource source) {
        if (!travelling(p) || source.isIn(DamageTypeTags.IS_EXPLOSION)
                || source instanceof ImpactDamageSource hit && hit.center() != null) return false;
        return FrostArmorManager.isMeleeHit(source) || source.isIn(DamageTypeTags.IS_PROJECTILE);
    }

    static boolean dealingStrideDamage(ServerPlayerEntity p, LivingEntity target) {
        var travel = TRAVELS.get(p);
        return travel != null && travel.striking == target;
    }

    public static void steer(ServerPlayerEntity p, byte x, byte z) {
        var travel = TRAVELS.get(p);
        if (travel != null) travel.steer(x,z);
    }

    public static void end(ServerPlayerEntity p, int index) {
        Cast cast = index == 2 ? FIELDS.remove(p) : index == 3 ? TRAVELS.remove(p) : null;
        if (cast != null) cast.finish();
    }

    public static void start(ServerPlayerEntity p, int index) {
        if (index < 2 || index > 3 || !FormUtils.isGoldenSandstormSP(p)
                || !p.isAlive() || p.isSpectator() || active(p,index) || p.hasStatusEffect(SscAddon.PURIFIED)
                || AbilityUseGuard.cannotStart(p) || FormSkillLoadout.slotOf(p, FormIdentifiers.GOLDEN_SANDSTORM_SP, index) < 0
                || SkillBlocker.isSkillBlocked(p, "golden_sandstorm", index == 2 ? FormSkillLoadout.QUICKSAND : FormSkillLoadout.SAND_STRIDE)) return;
        Cast cast;
        if (index == 2) {
            if (!SkillCooldowns.begin(p,TRAP)) return;
            var field = new Quicksand(p);
            FIELDS.put(p,field);
            cast = field;
        } else {
            if (!p.isOnGround() || rooted(p) || GoldenSandstormWitherSand.isCharging(p.getUuid())
                    || NeoLegacyCasting.isCasting(p) || !TeleportLanding.safe(p.getServerWorld(),p,p.getPos(),true)
                    || !SkillCooldowns.begin(p,STRIDE)) return;
            p.stopUsingItem();
            p.setSprinting(false);
            p.setVelocity(Vec3d.ZERO);
            p.velocityModified = true;
            var travel = new SandStride(p);
            TRAVELS.put(p,travel);
            cast = travel;
        }
        SkillCooldowns.released(p, cast.id, cast.castId);
        SkillBarSync.countdown(p,cast.id,cast.duration);
        cast.sync(cast.duration);
        cast.play(SoundEvents.BLOCK_SAND_BREAK,1,.68f);
    }

    static boolean rooted(PlayerEntity p) {
        return p.hasStatusEffect(SscAddon.ROOTED) || p.hasStatusEffect(RegAddonEffects.SAND_BOUND)
                || p.hasStatusEffect(RegAddonEffects.SPIDER_WEB_BOUND);
    }

    static boolean enemy(ServerPlayerEntity owner, LivingEntity target) {
        if (owner == target || target.isSpectator() || !target.isAlive() || target instanceof ArmorStandEntity
                || target instanceof PlayerEntity player && (player.isCreative() || !owner.shouldDamagePlayer(player)
                || !owner.getServer().isPvpEnabled())) return false;
        return !WhitelistUtils.ownedBy(owner,target) && !WhitelistUtils.isProtected(owner,target)
                && !DomainManager.blocksTargeting(owner,target);
    }

    static boolean clearLine(ServerPlayerEntity owner, Vec3d from, LivingEntity target) {
        return owner.getWorld().raycast(new RaycastContext(from.add(0,.45,0),target.getBoundingBox().getCenter(),
                RaycastContext.ShapeType.COLLIDER, RaycastContext.FluidHandling.NONE,owner)).getType() == HitResult.Type.MISS;
    }

    abstract static class Cast {
        final ServerPlayerEntity owner;
        final ServerWorld world;
        final String id;
        final int duration;
        final long castId, start;

        Cast(ServerPlayerEntity owner, String id, int duration) {
            this.owner = owner;
            this.world = owner.getServerWorld();
            this.id = id;
            this.duration = duration;
            castId = SkillCooldowns.currentCastId(owner, id);
            start = world.getTime();
        }

        int remaining() { return (int)(start + duration - world.getTime()); }

        boolean valid() {
            return owner.isAlive() && !owner.isRemoved() && !owner.isSpectator() && owner.getWorld() == world
                    && FormUtils.isGoldenSandstormSP(owner) && !owner.hasStatusEffect(SscAddon.PURIFIED)
                    && SkillCooldowns.currentCastId(owner, id) == castId;
        }

        abstract boolean advance();

        void finish() {
            sync(0);
            if (SkillCooldowns.currentCastId(owner,id) == castId) {
                SkillBarSync.clear(owner,id);
                SkillCooldowns.ended(owner,id,castId);
            }
            if (owner.getWorld() == world && owner.isAlive() && !owner.isRemoved())
                play(SoundEvents.BLOCK_SAND_BREAK,1,1.1f);
        }

        final void play(SoundEvent sound, float volume, float pitch) {
            AddonSoundRange.play(world, null, owner.getX(), owner.getY(), owner.getZ(), sound, SoundCategory.PLAYERS,volume,pitch);
        }

        void sync(int left) {
            if (owner.getWorld() != world || owner.isRemoved()) return;
            send(owner,left);
            for (var viewer : PlayerLookup.tracking(owner)) if (viewer != owner) send(viewer,left);
        }

        void send(ServerPlayerEntity viewer, int left) {
            if (!ServerPlayNetworking.canSend(viewer, VISUAL)) return;
            var buf = PacketByteBufs.create();
            buf.writeIdentifier(world.getRegistryKey().getValue());
            buf.writeVarInt(owner.getId());
            buf.writeUuid(owner.getUuid());
            buf.writeLong(castId);
            buf.writeBoolean(this instanceof SandStride);
            buf.writeVarInt(Math.max(0,left));
            ServerPlayNetworking.send(viewer, VISUAL, buf);
        }
    }
}
