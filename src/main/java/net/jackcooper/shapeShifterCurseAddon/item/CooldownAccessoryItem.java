package net.jackcooper.shapeShifterCurseAddon.item;

import net.fabricmc.api.EnvType;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.item.ItemStack;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.onixary.shapeShifterCurseFabric.items.accessory.AccessoryItem;

/** 饰品栏与提示文本共用原版物品冷却。客户端查询仍隔离在物理客户端。 */
abstract class CooldownAccessoryItem extends AccessoryItem {
	private final int maxCooldown;

	CooldownAccessoryItem(Settings settings, int maxCooldown) {
		super(settings);
		this.maxCooldown = maxCooldown;
	}

	private boolean isCoolingDown() {
		return FabricLoader.getInstance().getEnvironmentType() == EnvType.CLIENT
				&& LifesavingCatTailClient.isOnCooldown(this);
	}

	private int remainingTicks() {
		if (FabricLoader.getInstance().getEnvironmentType() != EnvType.CLIENT) return 0;
		return LifesavingCatTailClient.getCooldownRemaining(this, maxCooldown);
	}

	private float progress(int remaining) {
		return 1.0f - (float) remaining / maxCooldown;
	}

	private static Formatting color(float progress) {
		if (progress < 0.33f) return Formatting.RED;
		if (progress < 0.66f) return Formatting.GOLD;
		return Formatting.GREEN;
	}

	@Override
	public boolean isItemBarVisible(ItemStack stack) {
		return isCoolingDown();
	}

	@Override
	public int getItemBarStep(ItemStack stack) {
		return Math.round(13.0f * progress(remainingTicks()));
	}

	@Override
	public int getItemBarColor(ItemStack stack) {
		return color(progress(remainingTicks())).getColorValue();
	}

	protected Text cooldownStatus(String translationKey) {
		if (!isCoolingDown()) return Text.translatable(translationKey + ".ready").formatted(Formatting.GREEN);
		int remaining = remainingTicks();
		return Text.translatable(translationKey + ".cooldown", remaining / 20).formatted(color(progress(remaining)));
	}
}
