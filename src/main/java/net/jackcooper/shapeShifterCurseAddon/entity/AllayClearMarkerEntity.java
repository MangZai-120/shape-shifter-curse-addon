package net.jackcooper.shapeShifterCurseAddon.entity;

import net.jackcooper.shapeShifterCurseAddon.SscAddon;
import net.jackcooper.shapeShifterCurseAddon.ability.AllaySPGroupHeal;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.projectile.thrown.ThrownItemEntity;
import net.minecraft.item.Item;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.world.World;

public class AllayClearMarkerEntity extends AllayMarkerEntity {

	public AllayClearMarkerEntity(EntityType<? extends ThrownItemEntity> entityType, World world) {
		super(entityType, world);
	}

	public AllayClearMarkerEntity(World world, LivingEntity owner) {
		super(SscAddon.CLEAR_MARKER_ENTITY_TYPE, owner, world);
	}

	public AllayClearMarkerEntity(World world, double x, double y, double z) {
		super(SscAddon.CLEAR_MARKER_ENTITY_TYPE, x, y, z, world);
	}

	@Override
	protected Item getDefaultItem() {
		return SscAddon.CLEAR_FRIEND_MARKER;
	}

	@Override
	protected void onEntityHit(EntityHitResult entityHitResult) {
		super.onEntityHit(entityHitResult);
		Entity entity = entityHitResult.getEntity();
		Entity owner = this.getOwner();

		if (owner instanceof ServerPlayerEntity player && entity instanceof LivingEntity target) {
			// 从白名单移除 + 移除 ssc_raid_friend
			AllaySPGroupHeal.removeFromWhitelist(player, target);
			target.getCommandTags().remove("ssc_raid_friend");
		}
	}
}
