package net.jackcooper.shapeShifterCurseAddon.ability.silk;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.fabricmc.fabric.api.entity.event.v1.ServerEntityWorldChangeEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.jackcooper.shapeShifterCurseAddon.SscAddon;
import net.jackcooper.shapeShifterCurseAddon.ability.silk.MoonSilk.Action;
import net.jackcooper.shapeShifterCurseAddon.ability.silk.SilkSpan.Pin;
import net.jackcooper.shapeShifterCurseAddon.ability.silk.SilkSpan.Placement;
import net.jackcooper.shapeShifterCurseAddon.cooldown.SkillCooldowns;
import net.jackcooper.shapeShifterCurseAddon.effect.RegAddonEffects;
import net.jackcooper.shapeShifterCurseAddon.event.PlayerSessionCleanup;
import net.jackcooper.shapeShifterCurseAddon.sound.AddonSoundRange;
import net.jackcooper.shapeShifterCurseAddon.sound.RegAddonSounds;
import net.jackcooper.shapeShifterCurseAddon.spell.DomainManager;
import net.jackcooper.shapeShifterCurseAddon.util.AbilityUseGuard;
import net.jackcooper.shapeShifterCurseAddon.util.FormIdentifiers;
import net.jackcooper.shapeShifterCurseAddon.util.FormUtils;
import net.jackcooper.shapeShifterCurseAddon.util.SkillBlocker;
import net.jackcooper.shapeShifterCurseAddon.util.WhitelistUtils;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.MovementType;
import net.minecraft.entity.boss.WitherEntity;
import net.minecraft.entity.boss.dragon.EnderDragonEntity;
import net.minecraft.entity.decoration.ArmorStandEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvent;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.onixary.shapeShifterCurseFabric.mana.RegManaComponent;

/** Server-owned anchors. A cast spends one of two independent cooldown powers only after both points validate. */
public final class MoonSilkManager {
    private static final Map<UUID, MoonSilkManager> LOOMS = new HashMap<>();
    private static final Map<UUID, Pull> PULLS = new HashMap<>();
    private final ServerPlayerEntity owner;
    private final ServerWorld world;
    private final List<Line> lines = new ArrayList<>(4);
    private final Set<UUID> viewers = new HashSet<>();
    private Pin first;
    private MoonSilk selecting;
    private boolean dirty;

    private static final class Line {
        final MoonSilk silk;
        final Placement pins;
        final SilkSpan span;
        long until;
        boolean open;

        Line(MoonSilk silk, Placement pins, long now) {
            this.silk = silk;
            this.pins = pins;
            span = pins.span();
            until = now + MoonSilk.LIFETIME;
        }
    }

    private MoonSilkManager(ServerPlayerEntity owner) {
        this.owner = owner;
        world = owner.getServerWorld();
    }

    public static void register() {
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            if (!LOOMS.isEmpty()) {
                for (var loom : List.copyOf(LOOMS.values())) loom.tick();
            }
            if (!PULLS.isEmpty()) {
                for (Pull pull : List.copyOf(PULLS.values())) {
                    if (!pull.advance()) PULLS.remove(pull.victim.getUuid(), pull);
                }
            }
        });
        ServerEntityWorldChangeEvents.AFTER_PLAYER_CHANGE_WORLD.register((p, from, to) -> clear(p));
        ServerLivingEntityEvents.AFTER_DEATH.register((e, source) -> {
            if (e instanceof ServerPlayerEntity p) clear(p);
            PULLS.remove(e.getUuid());
        });
        PlayerSessionCleanup.register((handler, server) -> clear(handler.player));
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
            LOOMS.clear();
            PULLS.clear();
        });
    }

    private static void clear(ServerPlayerEntity player) {
        var loom = LOOMS.remove(player.getUuid());
        for (var active : LOOMS.values()) active.viewers.remove(player.getUuid());
        if (loom != null) {
            loom.lines.clear();
            loom.publish();
            PULLS.values().removeIf(p -> p.loom == loom);
        }
        PULLS.remove(player.getUuid());
    }

    private static boolean weaver(ServerPlayerEntity p) {
        return p.isAlive() && !p.isRemoved() && !p.isSpectator()
                && FormUtils.isForm(p, FormIdentifiers.SPIDER_MOON_WEAVER);
    }

    public static void input(ServerPlayerEntity p, Action action, Vec3d look) {
        MoonSilk silk = action.silk;
        var previous = LOOMS.get(p.getUuid());
        if (action == Action.CANCEL) {
            if (previous != null) previous.first = null;
            return;
        }
        if (!weaver(p) || silk.slot(p) < 0 || AbilityUseGuard.blocked(p)
                || SkillBlocker.isSkillBlocked(p, FormIdentifiers.SPIDER_MOON_WEAVER.getPath(), silk.id)) return;
        if (action == Action.TOGGLE) {
            if (previous != null) previous.toggle(look);
            return;
        }
        if (AbilityUseGuard.cannotStart(p) || p.hasStatusEffect(SscAddon.PURIFIED)) return;
        Pin hit = SilkSpan.aim(p, look);
        if (hit == null) return;
        var loom = LOOMS.computeIfAbsent(p.getUuid(), key -> new MoonSilkManager(p));
        if (action == Action.SNARE_START || action == Action.FLOOR_START) {
            if (action == Action.FLOOR_START && hit.face() != Direction.UP) return;
            loom.selecting = silk;
            loom.first = hit;
            return;
        }
        Placement placement;
        if (action == Action.WALL) {
            placement = SilkSpan.wall(p, hit);
        } else {
            if (loom.first == null || loom.selecting != silk) return;
            placement = SilkSpan.between(p, silk, loom.first, hit);
        }
        if (placement != null && loom.place(silk, placement)) loom.first = null;
    }

    private boolean place(MoonSilk type, Placement placement) {
        var mana = RegManaComponent.MANA.get(owner);
        if (mana.getMana() < type.cost) return false;
        String power = type.first.toString();
        if (!SkillCooldowns.ready(owner, power)) power = type.second.toString();
        if (!SkillCooldowns.begin(owner, power)) return false;
        mana.consumeMana(type.cost);
        SkillCooldowns.completed(owner, power, SkillCooldowns.currentCastId(owner, power));
        Line oldest = null;
        int count = 0;
        for (Line line : lines) {
            if (line.silk != type) continue;
            if (count++ == 0) oldest = line;
        }
        if (count >= 2) {
            lines.remove(oldest);
            snap(oldest);
        }
        var line = new Line(type, placement, world.getTime());
        lines.add(line);
        play(line.span.start().lerp(line.span.end(), .5), RegAddonSounds.SILK_TIGHTEN, .59f);
        dirty = true;
        return true;
    }

    private void toggle(Vec3d look) {
        Line best = null;
        double score = 3;
        for (Line line : lines) {
            if (line.silk != MoonSilk.CURTAIN || !valid(line)) continue;
            double distance = line.span.aimDistance(owner.getEyePos(), look, line.open);
            if (distance <= score) {
                best = line;
                score = distance;
            }
        }
        if (best == null) return;
        if (best.open) {
            lines.remove(best);
            snap(best);
        } else {
            best.open = true;
            best.until = world.getTime() + MoonSilk.OPEN_TIME;
            play(best.span.start().lerp(best.span.end(), .5), RegAddonSounds.SILK_OPEN, .75f);
        }
        dirty = true;
    }

    private boolean valid(Line line) {
        if (world.getTime() >= line.until || line.silk.slot(owner) < 0) return false;
        if (line.open) return true;
        if (!loaded(line)) return true;
        return line.pins.supported(world) && (line.silk != MoonSilk.SNARE || line.span.clear(owner));
    }

    private boolean loaded(Line line) {
        return world.isChunkLoaded(BlockPos.ofFloored(line.span.start()))
                && world.isChunkLoaded(BlockPos.ofFloored(line.span.end()));
    }

    private void tick() {
        if (!weaver(owner) || owner.getWorld() != world) {
            clear(owner);
            return;
        }
        if (first != null && selecting.slot(owner) < 0) first = null;
        for (var it = lines.iterator(); it.hasNext();) {
            var line = it.next();
            if (!valid(line)) {
                it.remove();
                snap(line);
                dirty = true;
                continue;
            }
            if (!line.open && line.silk != MoonSilk.SNARE) continue;
            if (!loaded(line)) continue;
            var area = line.span.bounds(line.open).expand(2);
            for (LivingEntity e : world.getEntitiesByClass(LivingEntity.class, area, LivingEntity::isAlive)) {
                if (!contact(line, e) || !eligible(e)) continue;
                if (line.open) {
                    slow(e);
                } else {
                    it.remove();
                    dirty = true;
                    pull(line, e);
                    break;
                }
            }
        }
        if (dirty || !lines.isEmpty() && world.getTime() % 10 == 0) publish();
        if (lines.isEmpty() && first == null) LOOMS.remove(owner.getUuid(), this);
    }

    private boolean eligible(LivingEntity e) {
        if (e == owner || e.isSpectator() || !e.isAlive() || e instanceof ArmorStandEntity
                || e instanceof WitherEntity || e instanceof EnderDragonEntity
                || WhitelistUtils.explicitFriend(owner, e) || DomainManager.blocksTargeting(owner, e)) return false;
        return !(e instanceof PlayerEntity p) || !p.isCreative() && owner.getServer().isPvpEnabled() && owner.shouldDamagePlayer(p);
    }

    private static boolean contact(Line line, LivingEntity target) {
        Box box = target.getBoundingBox();
        if (line.span.touches(box, line.open)) return true;
        double dx = target.prevX - target.getX(), dy = target.prevY - target.getY(), dz = target.prevZ - target.getZ();
        double distance = dx*dx + dy*dy + dz*dz;
        // Sweep ordinary crossings, not long distance teleports.
        return distance > .01 && distance <= 64 && crosses(line, box, new Vec3d(dx, dy, dz));
    }

    private static boolean crosses(Line line, Box box, Vec3d step) {
        int slices = (int)Math.ceil(step.length() * 10);
        for (int i = 1; i <= slices; i++) {
            if (line.span.touches(box.offset(step.multiply((double)i / slices)), line.open)) return true;
        }
        return false;
    }

    // Forced movement happens after the normal trap scan. A narrow target can cross another strand
    // completely in one step, before vanilla captures a new previous position.
    private void afterMove(LivingEntity target, Box before, Vec3d moved) {
        Line next = null;
        for (var line : lines) {
            if (!line.open && line.silk != MoonSilk.SNARE) continue;
            if (!crosses(line, before, moved)) continue;
            if (line.open) slow(target);
            else if (next == null) next = line;
        }
        if (next != null) {
            lines.remove(next);
            pull(next, target);
            publish();
        }
    }

    private static void slow(LivingEntity target) {
        target.addStatusEffect(new StatusEffectInstance(RegAddonEffects.MOON_CURTAIN, 100, 0, false, false, true));
    }

    private void pull(Line line, LivingEntity target) {
        var previous = PULLS.get(target.getUuid());
        boolean relay = previous != null && previous.loom == this;
        int before = target.timeUntilRegen;
        if (relay) target.timeUntilRegen = 0;
        try {
            target.damage(owner.getDamageSources().playerAttack(owner), 4f);
        } finally {
            if (relay) target.timeUntilRegen = Math.max(before, target.timeUntilRegen);
        }
        if (target.isAlive()) {
            target.stopRiding();
            PULLS.put(target.getUuid(), new Pull(this, target, line.span.start()));
        }
        snap(line);
    }

    private static final class Pull {
        private final MoonSilkManager loom;
        private final LivingEntity victim;
        private final Vec3d anchor;
        private int stepsLeft = 8;

        Pull(MoonSilkManager loom, LivingEntity victim, Vec3d anchor) {
            this.loom = loom;
            this.victim = victim;
            this.anchor = anchor;
        }

        boolean advance() {
            if (!victim.isAlive() || victim.isRemoved() || victim.getWorld() != loom.world || !weaver(loom.owner)
                    || !loom.eligible(victim)) return false;
            Vec3d delta = anchor.subtract(victim.getPos());
            // Preserve the height of the contact point for low horizontal tripwires.
            double dy = delta.y > 0 ? Math.max(0, delta.y - victim.getHeight() * .5) : delta.y;
            delta = new Vec3d(delta.x, dy, delta.z);
            double distance = delta.length();
            if (distance < .035) return false;
            Vec3d step = delta.multiply(Math.min(1, 1 / distance));
            Vec3d from = victim.getPos();
            if (DomainManager.blocksCrossBoundary(loom.world, from, from.add(step))) return false;
            victim.setVelocity(Vec3d.ZERO);
            victim.velocityModified = true;
            Box before = victim.getBoundingBox();
            victim.move(MovementType.SELF, step);
            if (victim instanceof ServerPlayerEntity player) player.requestTeleport(victim.getX(), victim.getY(), victim.getZ());
            Vec3d moved = victim.getPos().subtract(from);
            loom.afterMove(victim, before, moved);
            return --stepsLeft > 0 && distance > 1 && moved.subtract(step).lengthSquared() < .0004;
        }
    }

    private void play(Vec3d point, SoundEvent sound, float volume) {
        AddonSoundRange.play(world, null, point.x, point.y, point.z, sound, SoundCategory.PLAYERS, volume, 1f);
    }

    private void snap(Line line) {
        play(line.span.start().lerp(line.span.end(), .5), RegAddonSounds.SILK_SNAP, .55f);
    }

    private void publish() {
        long now = world.getTime();
        viewers.removeIf(id -> world.getPlayerByUuid(id) == null);
        for (var p : world.getPlayers()) {
            if (!ServerPlayNetworking.canSend(p, MoonSilk.SYNC)) continue;
            boolean nearby = !lines.isEmpty() && (p == owner || lines.stream()
                    .anyMatch(line -> p.squaredDistanceTo(line.span.start()) < 96 * 96));
            boolean known = viewers.contains(p.getUuid());
            if (nearby ? known && !dirty : !known) continue;
            var buf = PacketByteBufs.create();
            buf.writeIdentifier(world.getRegistryKey().getValue());
            buf.writeUuid(owner.getUuid());
            buf.writeByte(nearby ? lines.size() : 0);
            if (nearby) {
                viewers.add(p.getUuid());
                for (Line line : lines) {
                    buf.writeByte(line.silk.ordinal());
                    buf.writeBoolean(line.span.hanging());
                    buf.writeBoolean(line.open);
                    buf.writeVarInt((int)Math.max(0, line.until - now));
                    writePoint(buf, line.span.start());
                    writePoint(buf, line.span.end());
                }
            } else viewers.remove(p.getUuid());
            ServerPlayNetworking.send(p, MoonSilk.SYNC, buf);
        }
        dirty = false;
    }

    private static void writePoint(PacketByteBuf buf, Vec3d point) {
        buf.writeDouble(point.x).writeDouble(point.y).writeDouble(point.z);
    }
}
