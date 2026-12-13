package net.jackcooper.shapeShifterCurseAddon.ability;

import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import net.fabricmc.fabric.api.entity.event.v1.ServerEntityWorldChangeEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.jackcooper.shapeShifterCurseAddon.SscAddon;
import net.jackcooper.shapeShifterCurseAddon.ability.PrismPath.Lens;
import net.jackcooper.shapeShifterCurseAddon.ability.PrismPath.Segment;
import net.jackcooper.shapeShifterCurseAddon.compat.FluorescentAxolotlPerks;
import net.jackcooper.shapeShifterCurseAddon.cooldown.SkillCooldowns;
import net.jackcooper.shapeShifterCurseAddon.event.PlayerSessionCleanup;
import net.jackcooper.shapeShifterCurseAddon.network.SkillBarSync;
import net.jackcooper.shapeShifterCurseAddon.skill.FormSkillLoadout;
import net.jackcooper.shapeShifterCurseAddon.sound.AddonSoundRange;
import net.jackcooper.shapeShifterCurseAddon.spell.DomainManager;
import net.jackcooper.shapeShifterCurseAddon.util.FormIdentifiers;
import net.jackcooper.shapeShifterCurseAddon.util.FormUtils;
import net.jackcooper.shapeShifterCurseAddon.util.ImpactDamageSource;
import net.jackcooper.shapeShifterCurseAddon.util.WhitelistUtils;
import net.minecraft.entity.LivingEntity;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import org.jetbrains.annotations.Nullable;

public final class PrismSkills {
    public static final Identifier INPUT = new Identifier("ssc_addon", "prism_input");
    public static final Identifier PEARL = new Identifier("ssc_addon", "prism_state");
    public static final Identifier FLASH = new Identifier("ssc_addon", "prism_flash");
    public static final String PRISM = "ssc_addon:" + FormSkillLoadout.PRISM;
    public static final String JUMP = "ssc_addon:" + FormSkillLoadout.RICOCHET;
    private static final Map<ServerPlayerEntity, Pearl> ACTIVE = new IdentityHashMap<>();

    private PrismSkills() {}

    public static void register() {
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            if (ACTIVE.isEmpty()) return;
            for (var it = ACTIVE.values().iterator(); it.hasNext();) {
                Pearl pearl = it.next();
                int left = pearl.left();
                if (left <= 0 || !pearl.valid()) {
                    it.remove();
                    pearl.finish(false);
                } else if (left % 20 == 0) pearl.sync(left);
            }
        });
        ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> {
            if (entity instanceof ServerPlayerEntity player) clear(player);
        });
        PlayerSessionCleanup.register((handler, server) -> clear(handler.player));
        ServerEntityWorldChangeEvents.AFTER_PLAYER_CHANGE_WORLD.register((player, from, to) -> clear(player));
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> ACTIVE.clear());
    }

    private static void clear(ServerPlayerEntity owner) {
        var old = ACTIVE.remove(owner);
        if (old != null) old.finish(false);
    }

    public static @Nullable Lens lens(ServerPlayerEntity owner) {
        Pearl pearl = ACTIVE.get(owner);
        return pearl != null && pearl.lens.direction() != null && pearl.left() > 0 && pearl.valid() ? pearl.lens : null;
    }

    public static void press(ServerPlayerEntity player, int index) {
        if (!FormUtils.isAxolotlFluorescent(player) || !player.isAlive() || player.isSpectator()
                || player.hasStatusEffect(SscAddon.PURIFIED) || index < 2 || index > 3
                || FormSkillLoadout.slotOf(player, FormIdentifiers.AXOLOTL_FLUORESCENT, index) < 0) return;
        if (index == 3) {
            if (!SkillCooldowns.begin(player, JUMP)) return;
            SkillCooldowns.completed(player, JUMP);
            shoot(player, PrismPath.jump(player, lens(player)), (float) PrismPath.RICOCHET.d("damage", 10));
            return;
        }
        Pearl pearl = ACTIVE.get(player);
        if (pearl == null) {
            Vec3d pos = PrismPath.placement(player);
            if (pos == null || !SkillCooldowns.begin(player, PRISM)) return;
            pearl = new Pearl(player, pos);
            ACTIVE.put(player, pearl);
            SkillCooldowns.released(player, PRISM, pearl.cast);
            SkillBarSync.countdown(player, PRISM, pearl.left());
        } else if (pearl.left() <= 0 || !pearl.valid()) {
            clear(player);
            return;
        } else if (pearl.lens.direction() == null) {
            var direction = PrismPath.aim(player).subtract(pearl.lens.center());
            if (direction.lengthSquared() < 1e-6) return;
            pearl.lens = new Lens(pearl.lens.center(), direction.normalize(), pearl.lens.split());
        } else {
            if (FluorescentLaserManager.usingLaser(player)) return;
            Lens lens = pearl.lens;
            ACTIVE.remove(player);
            pearl.finish(true);
            shoot(player, PrismPath.fire(player, lens.center(), lens.direction()), (float) PrismPath.PEARL.d("damage", 16));
            return;
        }
        pearl.sync(pearl.left());
        var point = pearl.lens.center();
        AddonSoundRange.play(pearl.world, null, point.x, point.y, point.z,
                SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME, SoundCategory.PLAYERS, .8f, pearl.lens.direction() == null ? .94f : 1.58f);
    }

    private static final class Pearl {
        final ServerPlayerEntity owner;
        final ServerWorld world;
        final long until, cast;
        Lens lens;

        Pearl(ServerPlayerEntity owner, Vec3d center) {
            this.owner = owner;
            world = owner.getServerWorld();
            until = world.getTime() + PrismPath.PEARL.i("duration", 400);
            cast = SkillCooldowns.currentCastId(owner, PRISM);
            lens = new Lens(center, null, FormUtils.isForm(owner, FormIdentifiers.AXOLOTL_ALING));
        }

        int left() { return (int)(until - world.getTime()); }

        boolean valid() {
            return owner.getWorld() == world && owner.isAlive() && !owner.isSpectator() && !owner.isRemoved()
                    && !owner.hasStatusEffect(SscAddon.PURIFIED) && FormUtils.isAxolotlFluorescent(owner)
                    && lens.split() == FormUtils.isForm(owner, FormIdentifiers.AXOLOTL_ALING)
                    && SkillCooldowns.currentCastId(owner, PRISM) == cast;
        }

        void finish(boolean fired) {
            sync(0);
            if (SkillCooldowns.currentCastId(owner, PRISM) != cast) return;
            SkillBarSync.clear(owner, PRISM);
            if (fired) SkillCooldowns.completed(owner, PRISM, cast);
            else SkillCooldowns.failed(owner, PRISM, cast);
        }

        void sync(int left) {
            for (var player : world.getPlayers()) {
                if (player != owner && player.squaredDistanceTo(lens.center()) > 96*96) continue;
                if (!ServerPlayNetworking.canSend(player, PEARL)) continue;
                PacketByteBuf buf = PacketByteBufs.create();
                buf.writeIdentifier(world.getRegistryKey().getValue());
                buf.writeInt(owner.getId());
                buf.writeLong(cast);
                buf.writeVarInt(left);
                put(buf, lens.center());
                buf.writeBoolean(lens.split());
                boolean preview = player == owner && lens.direction() != null;
                buf.writeBoolean(preview);
                if (preview) put(buf, lens.direction());
                ServerPlayNetworking.send(player, PEARL, buf);
            }
        }
    }

    private static void put(PacketByteBuf buf, Vec3d pos) {
        buf.writeDouble(pos.x).writeDouble(pos.y).writeDouble(pos.z);
    }

    private static void shoot(ServerPlayerEntity player, List<Segment> path, float damage) {
        if (path.isEmpty()) return;
        ServerWorld world = player.getServerWorld();
        Vec3d origin = path.get(0).start();
        for (var viewer : PlayerLookup.around(world, origin, 112)) {
            if (!ServerPlayNetworking.canSend(viewer, FLASH)) continue;
            PacketByteBuf buf = PacketByteBufs.create();
            buf.writeIdentifier(world.getRegistryKey().getValue());
            buf.writeInt(player.getId());
            buf.writeVarInt(path.size());
            for (var part : path) {
                put(buf, part.start());
                put(buf, part.end());
                buf.writeBoolean(part.branch());
            }
            ServerPlayNetworking.send(viewer, FLASH, buf);
        }
        AddonSoundRange.play(world, null, origin.x, origin.y, origin.z,
                SoundEvents.BLOCK_BEACON_POWER_SELECT, SoundCategory.PLAYERS, .74f, 1.85f);
        Map<LivingEntity, Hits> hits = new IdentityHashMap<>();
        for (Segment ray : path) {
            Box scan = new Box(ray.start(), ray.end()).expand(.09);
            for (var target : world.getEntitiesByClass(LivingEntity.class, scan, e -> e != player && e.isAlive() && !e.isSpectator())) {
                Box bounds = target.getBoundingBox().expand(.09);
                if (!bounds.contains(ray.start()) && bounds.raycast(ray.start(), ray.end()).isEmpty()) continue;
                if (WhitelistUtils.isProtected(player, target) || DomainManager.blocksTargeting(player, target)) continue;
                hits.computeIfAbsent(target, ignored -> new Hits()).add(ray);
            }
        }
        boolean hit = false;
        for (var entry : hits.entrySet()) hit |= entry.getValue().damage(player, entry.getKey(), damage);
        if (hit) FluorescentAxolotlPerks.onLightHit(player);
    }

    private static final class Hits {
        private Segment first, second;

        // 先处理主光。同一次反弹前的入射、折射与透射只能命中同一目标一次。
        void add(Segment part) {
            if (first == null) first = part;
            else if (second == null && part.reflections() > first.reflections()) second = part;
        }

        boolean damage(ServerPlayerEntity player, LivingEntity target, float amount) {
            if (!strike(player, target, first, amount)) return false;
            if (second != null && target.isAlive()) {
                int previous = target.timeUntilRegen;
                try {
                    target.timeUntilRegen = 0;
                    strike(player, target, second, amount * .5f);
                } finally {
                    target.timeUntilRegen = Math.max(previous, target.timeUntilRegen);
                }
            }
            return true;
        }

        private static boolean strike(ServerPlayerEntity player, LivingEntity target, Segment ray, float amount) {
            var source = player.getDamageSources().indirectMagic(player, player);
            return target.damage(ImpactDamageSource.fromFlight(source, ray.end().subtract(ray.start()).normalize()),
                    ray.branch() ? amount * .5f : amount);
        }
    }
}
