package net.jackcooper.shapeShifterCurseAddon.ability;

import net.jackcooper.shapeShifterCurseAddon.cooldown.SkillCastManager;
import net.jackcooper.shapeShifterCurseAddon.cooldown.SkillCooldowns;
import net.minecraft.entity.Entity;
import net.minecraft.entity.mob.VexEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.jackcooper.shapeShifterCurseAddon.network.SscAddonNetworking;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** 堕落悦灵召唤恼鬼：施放持续到最后一只恼鬼消失，之后按 power JSON 的 cooldown 起算（on_end）。 */
public final class FallenAllayVexSkill {
    private static final Logger LOGGER = LoggerFactory.getLogger("ssc_addon/fallen_allay_vex");

	public static final String SKILL_ID = "ssc_addon:form_fallen_allay_sp_active_vex_key_activation";
	/** 恼鬼自然寿命（与 SscAddonActions 召唤处的 setLifeTicks 保持一致，服务端权威推给 HUD 辅助栏）。 */
	public static final int VEX_LIFE_TICKS = 700; // 35s * 20 ticks
	private static final String CAST_TAG = "ssca_cast:";
	private static final String VEX_TAG = "ssc_fallen_allay_vex";
	private static final double SEARCH_RADIUS = 128.0;

	private FallenAllayVexSkill() {
	}

	public static boolean hasOwnedVex(ServerPlayerEntity owner, Entity except) {
		String ownerTag = "owner:" + owner.getUuidAsString();
		return !owner.getServerWorld().getEntitiesByClass(VexEntity.class, owner.getBoundingBox().expand(SEARCH_RADIUS),
				v -> v != except && v.isAlive() && v.getCommandTags().contains(VEX_TAG) && v.getCommandTags().contains(ownerTag)).isEmpty();
	}

    private static boolean hasOwnedVex(ServerPlayerEntity owner, Entity except, long castId) {
        String ownerTag = "owner:" + owner.getUuidAsString();
        String castTag = CAST_TAG + castId;
        return !owner.getServerWorld().getEntitiesByClass(VexEntity.class, owner.getBoundingBox().expand(SEARCH_RADIUS),
                v -> v != except && v.isAlive() && v.getCommandTags().contains(VEX_TAG)
                        && v.getCommandTags().contains(ownerTag) && v.getCommandTags().contains(castTag)).isEmpty();
    }

	/** 召唤动作之后调用：有恼鬼在场即进入持续阶段，一只都没召出按失败结算。 */
	public static void onSummoned(ServerPlayerEntity owner) {
		long castId = SkillCooldowns.currentCastId(owner, SKILL_ID);
        if (castId < 0) return;
        for (var vex : owner.getServerWorld().getEntitiesByClass(VexEntity.class, owner.getBoundingBox().expand(SEARCH_RADIUS),
                v -> v.isAlive() && v.getCommandTags().contains(VEX_TAG)
                        && v.getCommandTags().contains("owner:" + owner.getUuidAsString()))) {
            if (vex.getCommandTags().stream().noneMatch(tag -> tag.startsWith(CAST_TAG))) vex.addCommandTag(CAST_TAG + castId);
        }
        if (hasOwnedVex(owner, null, castId)) {
            SkillCooldowns.released(owner, SKILL_ID, castId);
            // 召唤成功：推送存活窗口给客户端（主技能辅助栏自满格倒数「召唤物消失时间」）
            SscAddonNetworking.syncFallenAllayVexWindow(owner, VEX_LIFE_TICKS);
        }
        else SkillCooldowns.failed(owner, SKILL_ID, castId);
	}

	/** 恼鬼死亡时调用：最后一只消失即结束施放。 */
	public static void onVexGone(ServerPlayerEntity owner, Entity vex) {
		for (String tag : vex.getCommandTags()) {
            if (!tag.startsWith(CAST_TAG)) continue;
            try {
                long castId = Long.parseLong(tag.substring(CAST_TAG.length()));
                if (owner.getWorld() == vex.getWorld() && SkillCooldowns.currentCastId(owner, SKILL_ID) == castId
                        && !hasOwnedVex(owner, vex, castId)) {
                    SkillCooldowns.ended(owner, SKILL_ID, castId);
                    // 全部恼鬼消失：关闭存活窗口（辅助栏立即归零）
                    SscAddonNetworking.syncFallenAllayVexWindow(owner, 0);
                }
            } catch (NumberFormatException ignored) {
                LOGGER.debug("Ignoring malformed cast tag " + tag, ignored);
            }
        }
	}

	/** 兜底：恼鬼被卸载/清除（不走死亡）时，持续阶段也能结束，避免技能永久锁死。 */
	public static void watchdog(ServerPlayerEntity owner) {
		SkillCastManager.Cast cast = SkillCastManager.get(owner.getServerWorld()).control(owner.getUuid(), SKILL_ID);
		if (cast != null && cast.phase == SkillCastManager.PHASE_ACTIVE && !hasOwnedVex(owner, null, cast.castId)) {
			SkillCooldowns.ended(owner, SKILL_ID, cast.castId);
			// 兜底路径全灭：同样关闭存活窗口
			SscAddonNetworking.syncFallenAllayVexWindow(owner, 0);
		}
	}
}
