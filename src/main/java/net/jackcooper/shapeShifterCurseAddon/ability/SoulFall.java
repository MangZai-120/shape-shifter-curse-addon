package net.jackcooper.shapeShifterCurseAddon.ability;

import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.jackcooper.shapeShifterCurseAddon.SscAddon;
import net.jackcooper.shapeShifterCurseAddon.cooldown.SkillCooldowns;
import net.jackcooper.shapeShifterCurseAddon.event.PlayerSessionCleanup;
import net.jackcooper.shapeShifterCurseAddon.network.SkillBarSync;
import net.jackcooper.shapeShifterCurseAddon.skill.FormSkillLoadout;
import net.jackcooper.shapeShifterCurseAddon.sound.AddonSoundRange;
import net.jackcooper.shapeShifterCurseAddon.spell.DomainManager;
import net.jackcooper.shapeShifterCurseAddon.util.AbilityUseGuard;
import net.jackcooper.shapeShifterCurseAddon.util.FormIdentifiers;
import net.jackcooper.shapeShifterCurseAddon.util.FormUtils;
import net.jackcooper.shapeShifterCurseAddon.util.SkillBlocker;
import net.jackcooper.shapeShifterCurseAddon.util.WhitelistUtils;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.attribute.EntityAttributeModifier;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.boss.WitherEntity;
import net.minecraft.entity.boss.dragon.EnderDragonEntity;
import net.minecraft.entity.decoration.ArmorStandEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.Identifier;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;
import org.jetbrains.annotations.Nullable;

public final class SoulFall {
    public static final Identifier INPUT = new Identifier("ssc_addon", "judge_input");
    public static final Identifier VISUAL = new Identifier("ssc_addon", "judge_visual");
    public static final String SKILL = "ssc_addon:" + FormSkillLoadout.SOUL_FALL;
    public static final int AIM = 0, RELEASE = 1, CANCEL = 2, SEVER = 3;
    public static final int FALL = 0, LOCK = 1, FLASH = 2, UNLOCK = 3;
    private static final int DURATION = 100;
    private static final UUID SLOW_ID = UUID.fromString("a72ea641-58f1-4536-968c-63bf2007f584");
    private static final EntityAttributeModifier SLOW = new EntityAttributeModifier(SLOW_ID,
            "Soul Fall", -.2, EntityAttributeModifier.Operation.MULTIPLY_TOTAL);
    private record Aim(ServerWorld world, long cast) {}
    private static final Map<ServerPlayerEntity, Aim> AIMING = new IdentityHashMap<>();
    private static final Map<LivingEntity, Suppression> MARKS = new IdentityHashMap<>();
    private static final class Suppression {
        long silenceUntil, exposedUntil;
    }

    private SoulFall() {}

    public static void register() {
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            if (!AIMING.isEmpty()) AIMING.entrySet().removeIf(entry -> {
                var p = entry.getKey();
                var aim = entry.getValue();
                if (valid(p, aim)) return false;
                SkillCooldowns.aborted(p, SKILL, aim.cast);
                return true;
            });
            NetherSever.tick();
            if (MARKS.isEmpty()) return;
            MARKS.entrySet().removeIf(entry -> {
                var target = entry.getKey();
                var mark = entry.getValue();
                long now = target.getWorld().getTime();
                boolean gone = target.isRemoved() || !target.isAlive();
                if (mark.silenceUntil > 0 && (gone || now >= mark.silenceUntil)) {
                    var speed = target.getAttributeInstance(EntityAttributes.GENERIC_MOVEMENT_SPEED);
                    if (speed != null) speed.removeModifier(SLOW_ID);
                    mark.silenceUntil = 0;
                }
                return gone || now >= Math.max(mark.exposedUntil, mark.silenceUntil);
            });
        });
        ServerPlayerEvents.AFTER_RESPAWN.register((oldPlayer, newPlayer, alive) -> NetherSever.disconnect(oldPlayer));
        PlayerSessionCleanup.register((handler, server) -> {
            cancel(handler.player);
            NetherSever.disconnect(handler.player);
        });
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
            AIMING.clear();
            MARKS.clear();
            NetherSever.clear();
        });
    }

    public static boolean silenced(LivingEntity entity) {
        if (entity == null || entity.getWorld().isClient()) return false;
        var mark = MARKS.get(entity);
        return mark != null && mark.silenceUntil > entity.getWorld().getTime();
    }

    public static boolean exposed(LivingEntity entity) {
        if (entity.getWorld().isClient()) return false;
        var mark = MARKS.get(entity);
        return mark != null && mark.exposedUntil > entity.getWorld().getTime();
    }

    static boolean allowed(ServerPlayerEntity p, int index) {
        return p.isAlive() && !p.isSpectator() && !p.isRemoved() && !AbilityUseGuard.blocked(p)
                && !p.hasStatusEffect(SscAddon.PURIFIED) && FormUtils.isAnubisWolfSP(p)
                && FormSkillLoadout.slotOf(p, FormIdentifiers.ANUBIS_WOLF_SP, index) >= 0
                && !SkillBlocker.isSkillBlocked(p, "anubis_wolf", index == 2 ? FormSkillLoadout.SOUL_FALL : FormSkillLoadout.NETHER_SEVER);
    }

    static boolean eligible(ServerPlayerEntity p, LivingEntity target) {
        if (target == p || !target.isAlive() || target.isRemoved() || target.isSpectator()
                || target instanceof ArmorStandEntity || target.getWorld() != p.getWorld()) return false;
        if (target instanceof PlayerEntity other && (other.isCreative() || !p.shouldDamagePlayer(other)
                || !p.getServer().isPvpEnabled())) return false;
        return !WhitelistUtils.ownedBy(p, target) && !WhitelistUtils.isProtected(p, target)
                && !DomainManager.blocksTargeting(p, target);
    }

    public static @Nullable Vec3d ground(PlayerEntity player) {
        if (!(player.raycast(20, 1, false) instanceof BlockHitResult hit) || hit.getType() != HitResult.Type.BLOCK
                || hit.isInsideBlock() || hit.getSide() != Direction.UP || !player.getWorld().getWorldBorder().contains(hit.getBlockPos())
                || DomainManager.blocksAimBoundary(player.getWorld(), player.getEyePos(), hit.getPos())) return null;
        return hit.getPos().add(0, .045, 0);
    }

    public static int radius(boolean enhanced) { return enhanced ? 6 : 5; }

    private static boolean valid(ServerPlayerEntity p, Aim aim) {
        return p.getWorld() == aim.world && SkillCooldowns.currentCastId(p, SKILL) == aim.cast && allowed(p, 2);
    }

    public static void press(ServerPlayerEntity p, int action) {
        if (action == CANCEL) {
            cancel(p);
        } else if (action == SEVER) {
            NetherSever.start(p);
        } else if (action == AIM) {
            if (!silenced(p) && allowed(p, 2) && SkillCooldowns.begin(p, SKILL))
                AIMING.put(p, new Aim(p.getServerWorld(), SkillCooldowns.currentCastId(p, SKILL)));
        } else if (action == RELEASE) {
            var aim = AIMING.remove(p);
            if (aim == null) return;
            var point = valid(p, aim) ? ground(p) : null;
            if (point == null) {
                SkillCooldowns.aborted(p, SKILL, aim.cast);
                return;
            }
            boolean enhanced = AnubisWolfSpSoulEnergy.isFullEnergy(p);
            if (enhanced) AnubisWolfSpSoulEnergy.consumeEnergy(p);
            SkillCooldowns.completed(p, SKILL, aim.cast);
            if (strike(p, point, enhanced)) SkillBarSync.countdown(p, SKILL, DURATION);
            visual(p, FALL, point, null, enhanced);
            AddonSoundRange.play(aim.world, null, point.x, point.y, point.z, SoundEvents.BLOCK_BEACON_DEACTIVATE,
                    SoundCategory.PLAYERS, 1.05f, 1f);
            AddonSoundRange.play(aim.world, null, point.x, point.y, point.z, SoundEvents.BLOCK_RESPAWN_ANCHOR_DEPLETE.value(),
                    SoundCategory.PLAYERS, 1.3f, .73f);
        }
    }

    private static void cancel(ServerPlayerEntity p) {
        var aim = AIMING.remove(p);
        if (aim != null) SkillCooldowns.aborted(p, SKILL, aim.cast);
    }

    private static boolean strike(ServerPlayerEntity p, Vec3d point, boolean enhanced) {
        var w = p.getServerWorld();
        int r = radius(enhanced);
        boolean hit = false;
        long until = w.getTime() + DURATION;
        for (var e : w.getEntitiesByClass(LivingEntity.class, new Box(point, point).expand(r, 3.06, r), e -> e != p)) {
            Vec3d delta = e.getPos().subtract(point);
            if (delta.horizontalLengthSquared() > r*r || Math.abs(delta.y + .045) > 3 || !eligible(p, e)) continue;
            if (w.raycast(new RaycastContext(point.add(0, .4, 0), e.getEyePos(), RaycastContext.ShapeType.COLLIDER,
                    RaycastContext.FluidHandling.NONE, p)).getType() == HitResult.Type.BLOCK) continue;
            boolean boss = e instanceof WitherEntity || e instanceof EnderDragonEntity;
            if (boss && !enhanced) continue;
            var mark = MARKS.computeIfAbsent(e, key -> new Suppression());
            if (enhanced) mark.exposedUntil = until;
            if (!boss) {
                mark.silenceUntil = until;
                var speed = e.getAttributeInstance(EntityAttributes.GENERIC_MOVEMENT_SPEED);
                if (speed != null && speed.getModifier(SLOW_ID) == null) speed.addTemporaryModifier(SLOW);
            }
            hit = true;
        }
        return hit;
    }

    static void visual(ServerPlayerEntity player, int kind, Vec3d point, @Nullable LivingEntity target, boolean enhanced) {
        var world = player.getServerWorld();
        for (var viewer : PlayerLookup.around(world, point, 96)) {
            if (!ServerPlayNetworking.canSend(viewer, VISUAL)) continue;
            var buf = PacketByteBufs.create();
            buf.writeIdentifier(world.getRegistryKey().getValue());
            buf.writeByte(kind);
            buf.writeInt(player.getId());
            buf.writeDouble(point.x).writeDouble(point.y).writeDouble(point.z);
            buf.writeInt(target == null ? -1 : target.getId());
            buf.writeBoolean(enhanced);
            ServerPlayNetworking.send(viewer, VISUAL, buf);
        }
    }
}
