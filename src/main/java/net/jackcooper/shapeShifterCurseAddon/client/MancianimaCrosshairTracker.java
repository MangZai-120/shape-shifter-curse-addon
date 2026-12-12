package net.jackcooper.shapeShifterCurseAddon.client;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.minecraft.client.MinecraftClient;
import net.jackcooper.shapeShifterCurseAddon.ability.MancianimaMemorySkills;
import net.jackcooper.shapeShifterCurseAddon.ability.MancianimaPrimary;
import net.jackcooper.shapeShifterCurseAddon.client.renderer.DomainRenderer;
import net.jackcooper.shapeShifterCurseAddon.network.SscAddonNetworking;
import net.jackcooper.shapeShifterCurseAddon.skill.FormSkillLoadout;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.decoration.ArmorStandEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.passive.TameableEntity;
import net.jackcooper.shapeShifterCurseAddon.util.FormIdentifiers;
import net.jackcooper.shapeShifterCurseAddon.util.FormUtils;

import java.util.UUID;

/**
 * 客户端：契灵准星目标缓存。
 * 绿色高亮沿用烙印的视锥与遮挡判定。友方仅在已装备的换位射程内参与预览。
 */
@Environment(EnvType.CLIENT)
public final class MancianimaCrosshairTracker {
	private MancianimaCrosshairTracker() {}

	private static volatile UUID currentTarget = null;
	private static int pendingId = -1;
	private static boolean allowed;
	private static int lastCheck;
	// 上次 raycast 时的视角/位置快照：均未变时跳过重算（每 4t 强制刷新兜底目标自身移动）
	private static int tickCounter = 0;
	private static float lastYaw = Float.NaN, lastPitch = Float.NaN;
	private static double lastX = Double.NaN, lastY = Double.NaN, lastZ = Double.NaN;

	public static boolean isCurrent(UUID uuid) {
		UUID cur = currentTarget;
		return cur != null && uuid != null && cur.equals(uuid);
	}

	public static void register() {
		ClientPlayNetworking.registerGlobalReceiver(SscAddonNetworking.PACKET_MANCIANIMA_AIM, (client, handler, buf, sender) -> {
			if (buf.readableBytes() != Integer.BYTES + 1) return;
			int id = buf.readInt();
			boolean accepted = buf.readBoolean();
			client.execute(() -> {
				if (client.getNetworkHandler() == handler && pendingId == id) allowed = accepted;
			});
		});
		ClientTickEvents.END_CLIENT_TICK.register(MancianimaCrosshairTracker::onTick);
	}

	private static void onTick(MinecraftClient mc) {
		if (mc.player == null || mc.world == null || !FormUtils.isForm(mc.player, FormIdentifiers.FAMILIAR_FOX_MANCIANIMA)) {
			currentTarget = null;
			pendingId = -1;
			return;
		}
		PlayerEntity player = mc.player;

		// 性能：准星指向 + 位置都没变时跳过双 raycast（原每 tick 无条件重算）；
		// 每 4t 强制刷新兜底（目标自己移动/死亡不会被视角检测捕获）
		if (tickCounter++ % 4 == 0
				|| player.getYaw() != lastYaw || player.getPitch() != lastPitch
				|| player.getX() != lastX || player.getY() != lastY || player.getZ() != lastZ) {
			lastYaw = player.getYaw(); lastPitch = player.getPitch();
			lastX = player.getX(); lastY = player.getY(); lastZ = player.getZ();
			raycastTarget(player);
		}
	}

	private static void raycastTarget(PlayerEntity player) {
		var form = FormIdentifiers.FAMILIAR_FOX_MANCIANIMA;
		double swap = FormSkillLoadout.slotOf(player, form, 2) >= 0 ? MancianimaMemorySkills.swapRange() : 0;
		double attack = FormSkillLoadout.slotOf(player, form, 0) >= 0 || FormSkillLoadout.slotOf(player, form, 3) >= 0
				? MancianimaPrimary.markRange() : 0;
		double range = Math.max(attack, swap);
		LivingEntity target = MancianimaPrimary.raycastLiving(player, range, MancianimaCrosshairTracker::visible);
		// 换位可直接选择友方。超出换位范围的玩家和宠物需由服务端确认白名单和 PvP 规则。
		if (target != null && needsApproval(player, target, swap)) {
			int id = target.getId();
			boolean changed = pendingId != id;
			if (changed) allowed = false;
			pendingId = id;
			if ((changed || tickCounter - lastCheck >= 10) && ClientPlayNetworking.canSend(SscAddonNetworking.PACKET_MANCIANIMA_AIM)) {
				lastCheck = tickCounter;
				var buf = PacketByteBufs.create();
				buf.writeInt(id);
				ClientPlayNetworking.send(SscAddonNetworking.PACKET_MANCIANIMA_AIM, buf);
			}
			if (!allowed) {
				target = MancianimaPrimary.raycastLiving(player, range,
						candidate -> visible(candidate) && !needsApproval(player, candidate, swap));
			}
		} else {
			pendingId = -1;
		}
		currentTarget = target == null ? null : target.getUuid();
	}

	private static boolean visible(LivingEntity candidate) {
		return !(candidate instanceof ArmorStandEntity) && !DomainRenderer.blocksTargetingClient(candidate);
	}

	private static boolean needsApproval(PlayerEntity player, LivingEntity target, double swap) {
		return (target instanceof PlayerEntity || target instanceof TameableEntity tame && tame.getOwnerUuid() != null)
				&& player.getEyePos().squaredDistanceTo(target.getPos().add(0, target.getHeight() * 0.5, 0)) > swap * swap;
	}
}
