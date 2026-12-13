package net.jackcooper.shapeShifterCurseAddon.ability;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerEntityWorldChangeEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.jackcooper.shapeShifterCurseAddon.balance.BalanceReader;
import net.jackcooper.shapeShifterCurseAddon.cooldown.SkillCooldowns;
import net.jackcooper.shapeShifterCurseAddon.event.PlayerSessionCleanup;
import net.jackcooper.shapeShifterCurseAddon.network.SkillBarSync;
import net.jackcooper.shapeShifterCurseAddon.skill.FormSkillLoadout;
import net.jackcooper.shapeShifterCurseAddon.sound.AddonSoundRange;
import net.jackcooper.shapeShifterCurseAddon.spell.banishment.Banishment;
import net.jackcooper.shapeShifterCurseAddon.util.FormIdentifiers;
import net.jackcooper.shapeShifterCurseAddon.util.FormUtils;
import net.jackcooper.shapeShifterCurseAddon.util.SkillAim;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import org.jetbrains.annotations.Nullable;

/** 借命跟随一名玩家，同命固定在施放时的地面。两者均在成功救援时付费。 */
public final class NovaRescue {
    public static final Identifier INPUT = new Identifier("ssc_addon", "nova_rescue_input");
    public static final Identifier VISUAL = new Identifier("ssc_addon", "nova_rescue");
    private static final String LEND = "ssc_addon:" + FormSkillLoadout.LEND_LIFE;
    private static final String SHARE = "ssc_addon:" + FormSkillLoadout.SHARED_LIFE;
    private static final BalanceReader MARK = new BalanceReader("abilities.nova_lend_life");
    private static final BalanceReader CIRCLE = new BalanceReader("abilities.nova_shared_life");
    private static final List<Ward> ACTIVE = new ArrayList<>();

    private NovaRescue() {}

    static void register() {
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            if (ACTIVE.isEmpty()) return;
            for (var it = ACTIVE.iterator(); it.hasNext();) {
                Ward ward = it.next();
                if (!ward.valid()) {
                    it.remove();
                    ward.end(false);
                } else if ((ward.until - ward.world.getTime()) % 20 == 0) {
                    ward.sync((int)(ward.until - ward.world.getTime()));
                }
            }
        });
        ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> {
            if (entity instanceof ServerPlayerEntity player) leave(player);
        });
        ServerEntityWorldChangeEvents.AFTER_PLAYER_CHANGE_WORLD.register((player, from, to) -> leave(player));
        PlayerSessionCleanup.register((handler, server) -> leave(handler.player));
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> ACTIVE.clear());
    }

    private static void leave(ServerPlayerEntity player) {
        endWards(player, true);
    }

    static void endAll(ServerPlayerEntity player) {
        endWards(player, false);
    }

    private static void endWards(ServerPlayerEntity player, boolean includeReceivedMarks) {
        for (var it = ACTIVE.iterator(); it.hasNext();) {
            Ward ward = it.next();
            if (ward.owner != player && !(includeReceivedMarks && ward.target == player)) continue;
            it.remove();
            ward.end(false);
        }
    }

    public static void press(ServerPlayerEntity player, int index) {
        if (index != 2 && index != 3) return;
        if (!player.isAlive() || player.isSpectator() || !FormUtils.isForm(player, FormIdentifiers.OCELOT_NOVA)
                || FormSkillLoadout.slotOf(player, FormIdentifiers.OCELOT_NOVA, index) < 0) return;
        if (NineLivesManager.lives(player) <= 0) {
            player.sendMessage(Text.translatable("message.ssc_addon.nova.no_lives"), true);
            return;
        }
        boolean circle = index == 3;
        String id = circle ? SHARE : LEND;
        if (!SkillCooldowns.ready(player, id)) return;
        ServerPlayerEntity target = null;
        Vec3d pos;
        if (circle) {
            HitResult hit = player.raycast(CIRCLE.d("range", 16), 1, false);
            if (!(hit instanceof BlockHitResult ground) || hit.getType() != HitResult.Type.BLOCK
                    || ground.isInsideBlock() || ground.getSide() != Direction.UP
                    || !player.getWorld().getWorldBorder().contains(BlockPos.ofFloored(hit.getPos()))) {
                player.sendMessage(Text.translatable("message.ssc_addon.nova.ground"), true);
                return;
            }
            pos = hit.getPos();
        } else {
            var hit = SkillAim.raycast(player, MARK.d("range", 24),
                    e -> e instanceof ServerPlayerEntity && e.isAlive() && !e.isSpectator() && e != player);
            if (!(hit instanceof EntityHitResult entityHit) || !(entityHit.getEntity() instanceof ServerPlayerEntity other)
                    || Banishment.separated(player, other)) {
                player.sendMessage(Text.translatable("message.ssc_addon.nova.target"), true);
                return;
            }
            target = other;
            pos = other.getPos();
        }
        if (!SkillCooldowns.begin(player, id)) return;
        int ticks = circle ? CIRCLE.i("duration", 160) : MARK.i("duration", 600);
        Ward ward = new Ward(player, target, id, pos, ticks);
        ACTIVE.add(ward);
        SkillCooldowns.released(player, id, ward.cast);
        SkillBarSync.countdown(player, id, ticks);
        ward.sync(ticks);
        if (target != null) {
            target.sendMessage(Text.translatable("message.ssc_addon.nova.lent", player.getDisplayName()), true);
            player.sendMessage(Text.translatable("message.ssc_addon.nova.lending", target.getDisplayName()), true);
        }
        AddonSoundRange.play(ward.world, null, pos.x, pos.y, pos.z, SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME,
                SoundCategory.PLAYERS, .65f, circle ? .85f : 1.3f);
    }

    /** 队友的同命先于借命。同类命数相同时保留先施放的候选。 */
    public static boolean saveAlly(ServerPlayerEntity victim) {
        Ward best = null;
        int most = 0;
        for (Ward ward : ACTIVE) {
            if (ward.owner == victim || !ward.owner.isAlive() || !ward.covers(victim) || !ward.valid()) continue;
            int lives = NineLivesManager.lives(ward.owner);
            if (best == null || !best.circle() && ward.circle()
                    || best.circle() == ward.circle() && lives > most) {
                best = ward;
                most = lives;
            }
        }
        if (best == null) return false;
        if (best.target != null) {
            ACTIVE.remove(best);
            best.end(true);
        } else best.rescued.add(victim.getUuid());
        NineLivesManager.spend(best.owner);
        NineLivesManager.restore(victim, false);
        rescued(best.owner, victim);
        return true;
    }

    public static void saveSelf(ServerPlayerEntity player) {
        for (Ward ward : ACTIVE) {
            if (ward.owner != player || ward.target != null || !ward.covers(player) || !ward.valid()) continue;
            ward.rescued.add(player.getUuid());
            NineLivesManager.doRevive(player);
            rescued(player, player);
            return;
        }
    }

    private static void rescued(ServerPlayerEntity owner, ServerPlayerEntity victim) {
        var world = victim.getServerWorld();
        world.spawnParticles(ParticleTypes.END_ROD, victim.getX(), victim.getBodyY(.6), victim.getZ(),
                18, .32, .55, .32, .045);
        AddonSoundRange.play(world, null, victim.getX(), victim.getY(), victim.getZ(),
                SoundEvents.BLOCK_BELL_USE, SoundCategory.PLAYERS, .42f, 1.95f);
        AddonSoundRange.play(world, null, victim.getX(), victim.getY(), victim.getZ(),
                SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME, SoundCategory.PLAYERS, .82f, 1.58f);
        owner.sendMessage(Text.translatable("message.ssc_addon.nova.saved", victim.getDisplayName(),
                NineLivesManager.lives(owner)), true);
        if (owner != victim) victim.sendMessage(Text.translatable("message.ssc_addon.nova.revived", owner.getDisplayName()), true);
    }

    private static final class Ward {
        final ServerPlayerEntity owner;
        final @Nullable ServerPlayerEntity target;
        final ServerWorld world;
        final String id;
        final long cast, until;
        final Vec3d center;
        final double radius, height;
        final Set<UUID> rescued = new HashSet<>();

        Ward(ServerPlayerEntity owner, @Nullable ServerPlayerEntity target, String id, Vec3d center, int ticks) {
            this.owner = owner;
            this.target = target;
            this.id = id;
            this.center = center;
            world = owner.getServerWorld();
            cast = SkillCooldowns.currentCastId(owner, id);
            until = world.getTime() + ticks;
            radius = target == null ? CIRCLE.d("radius", 6) : MARK.d("tether", 32);
            height = CIRCLE.d("vertical", 3);
        }

        boolean circle() { return target == null; }

        boolean valid() {
            // 伤害已扣到零，原版尚未判死，此时施法者或被标记者本身可能是获救者。
            if (world.getTime() >= until || owner.isRemoved() || owner.isSpectator() || owner.getWorld() != world
                    || !FormUtils.isForm(owner, FormIdentifiers.OCELOT_NOVA) || NineLivesManager.lives(owner) <= 0
                    || SkillCooldowns.currentCastId(owner, id) != cast) return false;
            return target == null || !target.isRemoved() && !target.isSpectator() && target.getWorld() == world
                    && target.squaredDistanceTo(owner) <= radius * radius && !Banishment.separated(owner, target);
        }

        boolean covers(ServerPlayerEntity player) {
            if (target != null) return target == player;
            if (player.getWorld() != world || rescued.contains(player.getUuid())) return false;
            double dx = player.getX() - center.x, dz = player.getZ() - center.z;
            if (dx*dx + dz*dz > radius*radius || Math.abs(player.getY() - center.y) > height) return false;
            return player == owner || AllaySPGroupHeal.isInWhitelist(owner.getCommandTags(), player.getUuid())
                    && !Banishment.separated(owner, player);
        }

        void end(boolean used) {
            sync(0);
            if (SkillCooldowns.currentCastId(owner, id) != cast) return;
            SkillBarSync.clear(owner, id);
            if (target != null && !used) SkillCooldowns.failed(owner, id, cast);
            else SkillCooldowns.completed(owner, id, cast);
        }

        void sync(int remaining) {
            Vec3d pos = target == null ? center : target.getPos();
            for (var observer : PlayerLookup.around(world, pos, 64)) {
                if (!ServerPlayNetworking.canSend(observer, VISUAL)) continue;
                var buf = PacketByteBufs.create();
                buf.writeIdentifier(world.getRegistryKey().getValue());
                buf.writeLong(cast);
                buf.writeVarInt(remaining);
                buf.writeInt(target == null ? -1 : target.getId());
                buf.writeDouble(pos.x).writeDouble(pos.y).writeDouble(pos.z);
                buf.writeFloat((float) radius);
                ServerPlayNetworking.send(observer, VISUAL, buf);
            }
        }
    }
}
