package net.jackcooper.shapeShifterCurseAddon.ability;

import net.jackcooper.shapeShifterCurseAddon.spell.DomainManager;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.CampfireBlock;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.ChunkSectionPos;
import net.minecraft.entity.LivingEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.Vec3d;

final class TeleportLanding {
    private TeleportLanding() {}

    static boolean safe(ServerWorld world, LivingEntity traveler, Vec3d feet, boolean requireFloor) {
        if (traveler.hasVehicle() || traveler.hasPassengers() || traveler.isSleeping()
                || DomainManager.blocksTeleport(traveler, world, feet)
                || !world.getChunkManager().isChunkLoaded(ChunkSectionPos.getSectionCoord(feet.x),
                        ChunkSectionPos.getSectionCoord(feet.z))) return false;
        return dry(world, traveler, traveler.getBoundingBox().offset(feet.subtract(traveler.getPos())), requireFloor);
    }

    static boolean dry(ServerWorld world, LivingEntity traveler, Box box, boolean requireFloor) {
        if (box.minY < world.getBottomY() || box.maxY > world.getTopY() || !world.getWorldBorder().contains(box)
                || !world.isSpaceEmpty(traveler, box) || world.containsFluid(box)) return false;
        Box support = new Box(box.minX, box.minY - 0.0625, box.minZ, box.maxX, box.minY, box.maxZ);
        return (!requireFloor || world.getBlockCollisions(traveler, support).iterator().hasNext())
                && world.getStatesInBox(box.union(support).contract(1.0E-6)).noneMatch(TeleportLanding::hazard);
    }

    private static boolean hazard(BlockState block) {
        return block.isIn(BlockTags.FIRE) || block.isOf(Blocks.MAGMA_BLOCK) || block.isOf(Blocks.CACTUS)
                || block.isOf(Blocks.POWDER_SNOW) || block.isOf(Blocks.SWEET_BERRY_BUSH)
                || block.isOf(Blocks.WITHER_ROSE) || CampfireBlock.isLitCampfire(block);
    }
}
