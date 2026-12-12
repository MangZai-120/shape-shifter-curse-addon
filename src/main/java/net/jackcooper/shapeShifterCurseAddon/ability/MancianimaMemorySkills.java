package net.jackcooper.shapeShifterCurseAddon.ability;

import net.jackcooper.shapeShifterCurseAddon.anomaly.AnomalyEffects;
import net.jackcooper.shapeShifterCurseAddon.anomaly.AnomalyTeleportGuard;
import net.jackcooper.shapeShifterCurseAddon.balance.BalanceReader;
import net.jackcooper.shapeShifterCurseAddon.cooldown.SkillCooldowns;
import net.jackcooper.shapeShifterCurseAddon.entity.RegAddonEntities;
import net.jackcooper.shapeShifterCurseAddon.skill.FormSkillLoadout;
import net.jackcooper.shapeShifterCurseAddon.sound.AddonSoundRange;
import net.jackcooper.shapeShifterCurseAddon.spell.DomainManager;
import net.jackcooper.shapeShifterCurseAddon.util.FormIdentifiers;
import net.jackcooper.shapeShifterCurseAddon.util.FormUtils;
import net.jackcooper.shapeShifterCurseAddon.util.WhitelistUtils;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.CampfireBlock;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.decoration.ArmorStandEntity;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.ChunkSectionPos;
import net.minecraft.util.math.Vec3d;
import net.onixary.shapeShifterCurseFabric.mana.ManaUtils;

public final class MancianimaMemorySkills {
    public static final int SWAP_MANA_COST = 10;
    public static final int SUNSET_MANA_COST = 20;
    public static final double SWAP_RANGE = 16.0;
    private static final BalanceReader SWAP = new BalanceReader("abilities.mancianima_swap");
    private static final BalanceReader SUNSET = new BalanceReader("abilities.mancianima_sunset");

    private MancianimaMemorySkills() {}

    public static double swapRange() {
        return SWAP.d("range", SWAP_RANGE);
    }

    static boolean equipped(ServerPlayerEntity player, int index) {
        return player.isAlive() && !player.isSpectator() && player.currentScreenHandler == player.playerScreenHandler
                && FormUtils.isForm(player, FormIdentifiers.FAMILIAR_FOX_MANCIANIMA)
                && FormSkillLoadout.slotOf(player, FormIdentifiers.FAMILIAR_FOX_MANCIANIMA, index) >= 0;
    }

    public static boolean isActive(ServerPlayerEntity player) {
        return MancianimaMarkManager.getMark(player.getUuid()) != null
                || MancianimaMarkManager.CHANNELING.containsKey(player.getUuid())
                || MancianimaSunset.hasActiveCast(player);
    }

    public static void cast(ServerPlayerEntity caster, int index) {
        if (!equipped(caster, index)) return;
        boolean swap = index == 2;
        String id = "ssc_addon:" + (swap ? FormSkillLoadout.SWAP : FormSkillLoadout.SUNSET);
        if (!SkillCooldowns.ready(caster, id) || (swap && AnomalyTeleportGuard.reject(caster))) return;
        int cost = swap ? SWAP.i("mana_cost", SWAP_MANA_COST) : SUNSET.i("mana_cost", SUNSET_MANA_COST);
        var mana = ManaUtils.getManaComponent(caster);
        if (mana.getMana() < cost) {
            caster.sendMessage(Text.translatable("gui.ssc_addon.form_skills.need_mana", cost), true);
            return;
        }

        double range = swap ? swapRange() : MancianimaPrimary.markRange();
        LivingEntity target = MancianimaPrimary.raycastLiving(caster, range,
                entity -> !(entity instanceof ArmorStandEntity) && (swap || canBlind(caster, entity)));
        if (target == null) {
            caster.sendMessage(Text.translatable("message.ssc_addon.mancianima.no_target"), true);
            return;
        }
        if (swap) {
            if (!exchange(caster, target)) {
                caster.sendMessage(Text.translatable("message.ssc_addon.mancianima.swap_failed"), true);
                return;
            }
        } else {
            MancianimaSunset.apply(caster, target);
            caster.getServerWorld().spawnParticles(ParticleTypes.SMALL_FLAME, target.getX(), target.getEyeY(),
                    target.getZ(), 6, 0.16, 0.04, 0.16, 0.005);
            AddonSoundRange.play(target, SoundEvents.BLOCK_AMETHYST_BLOCK_RESONATE, 0.6F, 0.55F);
        }
        mana.consumeMana(cost);
        SkillCooldowns.instant(caster, id);
    }

    private static boolean canBlind(ServerPlayerEntity caster, LivingEntity target) {
        if (WhitelistUtils.isProtected(caster, target)) return false;
        return !(target instanceof PlayerEntity player) || !player.isCreative()
                && caster.getServerWorld().getServer().isPvpEnabled() && caster.shouldDamagePlayer(player);
    }

    public static boolean canPreviewAttack(ServerPlayerEntity caster, LivingEntity target) {
        boolean mark = equipped(caster, 0);
        if ((!mark && !equipped(caster, 3)) || target == caster || !target.isAlive() || target.isSpectator()) return false;
        double range = MancianimaPrimary.markRange();
        if (caster.getEyePos().squaredDistanceTo(target.getBoundingBox().getCenter()) > range * range
                || DomainManager.blocksTargeting(caster, target) || !caster.canSee(target)) return false;
        return mark ? !WhitelistUtils.isProtected(caster, target) : canBlind(caster, target);
    }

    private static boolean exchange(ServerPlayerEntity caster, LivingEntity target) {
        ServerWorld world = caster.getServerWorld();
        Vec3d from = caster.getPos();
        Vec3d to = target.getPos();
        if (target.getType().isIn(RegAddonEntities.PULL_IMMUNE) || AnomalyEffects.teleportBlocked(target)
                || !canStand(world, caster, to) || !canStand(world, target, from)) return false;

        // Both endpoints have been checked. Keep each participant's own look direction.
        target.requestTeleport(from.x, from.y, from.z);
        if (!arrived(target, from)) return false;
        caster.requestTeleport(to.x, to.y, to.z);
        if (!arrived(caster, to)) {
            target.requestTeleport(to.x, to.y, to.z);
            return false;
        }
        if (target instanceof MobEntity mob) mob.getNavigation().stop();
        arrival(world, caster);
        arrival(world, target);
        return true;
    }

    private static boolean arrived(LivingEntity entity, Vec3d feet) {
        return entity.getPos().squaredDistanceTo(feet) < 1.0E-6;
    }

    private static boolean canStand(ServerWorld world, LivingEntity traveler, Vec3d feet) {
        if (traveler.hasVehicle() || traveler.hasPassengers() || traveler.isSleeping()
                || DomainManager.blocksTeleport(traveler, world, feet)
                || !world.getChunkManager().isChunkLoaded(ChunkSectionPos.getSectionCoord(feet.x),
                        ChunkSectionPos.getSectionCoord(feet.z))) return false;
        Box box = traveler.getBoundingBox().offset(feet.subtract(traveler.getPos()));
        if (box.minY < world.getBottomY() || box.maxY > world.getTopY() || !world.getWorldBorder().contains(box)
                || !world.isSpaceEmpty(traveler, box) || world.containsFluid(box)) return false;
        Box support = new Box(box.minX, box.minY - 0.0625, box.minZ, box.maxX, box.minY, box.maxZ);
        return world.getBlockCollisions(traveler, support).iterator().hasNext()
                && world.getStatesInBox(box.union(support).contract(1.0E-6)).noneMatch(MancianimaMemorySkills::hazard);
    }

    private static boolean hazard(BlockState block) {
        return block.isIn(BlockTags.FIRE) || block.isOf(Blocks.MAGMA_BLOCK) || block.isOf(Blocks.CACTUS)
                || block.isOf(Blocks.POWDER_SNOW) || block.isOf(Blocks.SWEET_BERRY_BUSH)
                || block.isOf(Blocks.WITHER_ROSE) || CampfireBlock.isLitCampfire(block);
    }

    private static void arrival(ServerWorld world, LivingEntity entity) {
        entity.fallDistance = 0;
        world.spawnParticles(ParticleTypes.REVERSE_PORTAL, entity.getX(), entity.getBodyY(0.5),
                entity.getZ(), 12, 0.2, 0.35, 0.2, 0.08);
        AddonSoundRange.play(entity, SoundEvents.ENTITY_ENDERMAN_TELEPORT, 0.65F, 1.45F);
    }
}
