package net.jackcooper.shapeShifterCurseAddon.spell;

import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.world.World;
import net.jackcooper.shapeShifterCurseAddon.SscAddon;
import net.jackcooper.shapeShifterCurseAddon.item.MagicScrollItem;

/**
 * 魔法卷轴的 NBT 数据读写工具（jackcooper）。卷轴 NBT：
 * <ul>
 *   <li>{@code Spell}（String）：魔法 id 的 path（命名空间恒 ssc_addon）；</li>
 *   <li>{@code Uses}（int）：单独使用剩余次数（放入魔法书后不消耗，仅决定书内效果的耐久缩放比）；</li>
 *   <li>{@code Cd}（long）：单独使用时的冷却结束世界时间（放书内不用，书内 cd 存在书 NBT）。</li>
 *   <li>{@code Level}（int）：魔法等级（1-5，固定不可升级，只能开箱获得更高等级卷轴；缺省 1）。</li>
 * </ul>
 */
public final class ScrollData {
	public static final String NBT_SPELL = "Spell";
	public static final String NBT_USES = "Uses";
	public static final String NBT_CD = "Cd";
	public static final String NBT_LEVEL = "Level";
	/** 低阶选档施放档位（阶段 C / 计划书 §6.4）：0 = 未设置（用卷轴等级）；1-5 须 ≤ Level。 */
	public static final String NBT_CAST_LEVEL = "CastLevel";
	// Older Wrath Mark scrolls used level 1 for green. White now occupies that slot.
	private static final String NBT_WRATH_FIVE_TIERS = "WrathFiveTiers";
	private static final String NBT_FIVE_TIERS = "FiveScrollTiers";

	/** 魔法等级上限。 */
	public static final int MAX_SPELL_LEVEL = 5;

	private ScrollData() {
	}

	/** 读取卷轴绑定的魔法（无绑定或未注册返回 null）。 */
	public static Spell getSpell(ItemStack stack) {
		NbtCompound nbt = stack.getNbt();
		NbtElement value = nbt == null ? null : nbt.get(NBT_SPELL);
		return value != null && value.getType() == NbtElement.STRING_TYPE ? SpellRegistry.get(value.asString()) : null;
	}

	/** 剩余单独使用次数（未初始化时按等级对应品质的上限）。 */
	public static int getUses(ItemStack stack) {
		Spell spell = getSpell(stack);
		if (spell != null && spell.getRarity() == SpellRarity.RED) return 0;
		NbtCompound nbt = stack.getNbt();
		if (nbt != null && nbt.contains(NBT_USES)) return nbt.getInt(NBT_USES);
		return spell == null ? 0 : spell.getRarity(getLevel(stack)).soloUses;
	}

	public static void setUses(ItemStack stack, int uses) {
		stack.getOrCreateNbt().putInt(NBT_USES, Math.max(0, uses));
	}

	/** 该卷轴等级对应品质的单独使用次数上限。 */
	public static int getMaxUses(ItemStack stack) {
		Spell spell = getSpell(stack);
		return spell == null ? 0 : spell.getRarity(getLevel(stack)).soloUses;
	}

	/**
	 * 耐久比（0~1），用于装书内时的效果缩放：满次数=1（正常），用过则按剩余比例衰减。
	 * 红色（不可单独使用、上限 0）恒 1（书内满效果）。
	 */
	public static float getDurabilityRatio(ItemStack stack) {
		int max = getMaxUses(stack);
		if (max <= 0) {
			return 1.0f; // 红色恒满
		}
		int uses = Math.min(getUses(stack), max);
		return Math.max(0f, Math.min(1f, uses / (float) max));
	}

	/** 消耗 1 次单独使用次数，返回消耗后是否已耗尽（应销毁卷轴）。 */
	public static boolean consumeSoloUse(ItemStack stack) {
		int uses = getUses(stack) - 1;
		setUses(stack, uses);
		return uses <= 0;
	}

	// ---- 单独使用冷却（卷轴自身 NBT 时间戳，双端一致）----

	public static long getCooldownEnd(ItemStack stack) {
		NbtCompound nbt = stack.getNbt();
		return (nbt != null && nbt.contains(NBT_CD)) ? nbt.getLong(NBT_CD) : 0L;
	}

	public static void setCooldownEnd(ItemStack stack, long endTime) {
		stack.getOrCreateNbt().putLong(NBT_CD, endTime);
	}

	public static boolean isOnCooldown(ItemStack stack, World world) {
		return world.getTime() < getCooldownEnd(stack);
	}

	/** Only actual scroll items may enter a spellbook; diagrams and schemes also carry Spell data. */
	public static boolean isScroll(ItemStack stack) {
		return stack != null && stack.getItem() instanceof MagicScrollItem
				&& getSpell(stack) != null;
	}

	/** 魔法等级（1-5；无字段或缺省时为 1，与旧存档卷轴兼容）。 */
	public static int getLevel(ItemStack stack) {
		Spell spell = getSpell(stack);
		int maxLevel = spell == null ? MAX_SPELL_LEVEL : spell.getMaxLevel();
		NbtCompound nbt = stack.getNbt();
		int stored = nbt == null ? 1 : nbt.getInt(NBT_LEVEL);
		if (usesOldFourTiers(nbt)) {
			return 1 + Math.max(1, Math.min(4, stored));
		}
		return Math.max(1, Math.min(maxLevel, stored));
	}

	/** 写入魔法等级（内部工具/战利品生成用；等级固定不可升级，正常游玩无升级途径）。 */
	public static void setLevel(ItemStack stack, int level) {
		Spell spell = getSpell(stack);
		int maxLevel = spell == null ? MAX_SPELL_LEVEL : spell.getMaxLevel();
		prepareLevelWrite(stack).putInt(NBT_LEVEL, Math.max(1, Math.min(maxLevel, level)));
	}

	// ---- 低阶选档施放（阶段 C / 计划书 §6.4） ----

	/** 施放档位（0/缺省 = 用卷轴等级；1-5 且 ≤ Level）。 */
	public static int getCastLevel(ItemStack stack) {
		NbtCompound nbt = stack.getNbt();
		if (nbt != null && nbt.contains(NBT_CAST_LEVEL)) {
			int cl = nbt.getInt(NBT_CAST_LEVEL);
			int offset = usesOldFourTiers(nbt) ? 1 : 0;
			if (cl >= 1 && cl <= getLevel(stack) - offset) {
				return cl + offset;
			}
		}
		return getLevel(stack);
	}

	/** 写入施放档位（0 = 重置为跟随卷轴等级；自动夹到 [0, Level]）。 */
	public static void setCastLevel(ItemStack stack, int castLevel) {
		NbtCompound nbt = prepareLevelWrite(stack);
		int level = getLevel(stack);
		if (castLevel > 0 && castLevel < level) {
			nbt.putInt(NBT_CAST_LEVEL, castLevel);
		} else {
			nbt.remove(NBT_CAST_LEVEL);
		}
	}

	private static boolean usesOldFourTiers(NbtCompound nbt) {
		if (nbt == null) return false;
		return "wrath_mark".equals(nbt.getString(NBT_SPELL))
				? !nbt.getBoolean(NBT_WRATH_FIVE_TIERS) : legacyPactOrWitchcraft(nbt);
	}

	private static boolean legacyPactOrWitchcraft(NbtCompound nbt) {
		String spell = nbt.getString(NBT_SPELL);
		return ("calamity_pact".equals(spell) || "false_witchcraft".equals(spell)) && !nbt.getBoolean(NBT_FIVE_TIERS);
	}

	/** Rune layouts retain their original slot count. Translate only the scroll tier required by old plans. */
	public static int researchScrollLevel(NbtCompound plan) {
		int level = plan.getInt(NBT_LEVEL);
		// 旧版终焉的世界方案仍按原等级签名，装书校验按新版单级卷轴处理。
		if (level >= 1 && level <= MAX_SPELL_LEVEL && "finality".equals(plan.getString(NBT_SPELL))) return 1;
		return level >= 1 && level <= 4 && legacyPactOrWitchcraft(plan) ? level + 1 : level;
	}

	public static void writeNewSpellLevel(NbtCompound nbt, String spellPath, int level) {
		nbt.putString(NBT_SPELL, spellPath);
		nbt.putInt(NBT_LEVEL, level);
		switch (spellPath) {
			case "wrath_mark" -> nbt.putBoolean(NBT_WRATH_FIVE_TIERS, true);
			case "calamity_pact", "false_witchcraft" -> nbt.putBoolean(NBT_FIVE_TIERS, true);
		}
	}

	private static NbtCompound prepareLevelWrite(ItemStack stack) {
		NbtCompound nbt = stack.getOrCreateNbt();
		if (usesOldFourTiers(nbt)) {
			int level = getLevel(stack);
			int castLevel = getCastLevel(stack);
			writeNewSpellLevel(nbt, nbt.getString(NBT_SPELL), level);
			if (castLevel < level) {
				nbt.putInt(NBT_CAST_LEVEL, castLevel);
			} else {
				nbt.remove(NBT_CAST_LEVEL);
			}
		}
		return nbt;
	}

	/** 新建一张绑定指定魔法的卷轴（次数按品质上限；可选指定等级，0/缺省=1）。 */
	public static ItemStack create(String spellPath, int level) {
		ItemStack stack = new ItemStack(SscAddon.MAGIC_SCROLL);
		Spell spell = SpellRegistry.get(spellPath);
		int lv = Math.max(1, Math.min(spell == null ? MAX_SPELL_LEVEL : spell.getMaxLevel(), level));
		writeNewSpellLevel(stack.getOrCreateNbt(), spellPath, lv);
		stack.getOrCreateNbt().putInt(NBT_USES, spell == null ? 0 : spell.getRarity(lv).soloUses);
		return stack;
	}

	/** 新建一张绑定指定魔法的卷轴（1 级，次数按品质上限）。 */
	public static ItemStack create(String spellPath) {
		return create(spellPath, 1);
	}
}
