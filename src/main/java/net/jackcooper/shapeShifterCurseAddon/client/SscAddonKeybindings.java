package net.jackcooper.shapeShifterCurseAddon.client;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.util.Identifier;
import net.jackcooper.shapeShifterCurseAddon.skill.FormSkillLoadout;
import net.onixary.shapeShifterCurseFabric.client.ShapeShifterCurseFabricClient;
import net.onixary.shapeShifterCurseFabric.magic.MagicUtils;
import net.onixary.shapeShifterCurseFabric.magic.PressKeyMagic;
import net.onixary.shapeShifterCurseFabric.player_form.IForm;
import net.onixary.shapeShifterCurseFabric.player_form.utils.RegPlayerFormComponent;
import net.jackcooper.shapeShifterCurseAddon.config.SSCAddonClientConfig;
import net.jackcooper.shapeShifterCurseAddon.config.SSCAddonConfig;
import net.jackcooper.shapeShifterCurseAddon.util.FormIdMigration;
import net.jackcooper.shapeShifterCurseAddon.util.FormIdentifiers;
import org.lwjgl.glfw.GLFW;

import java.lang.reflect.Field;
import net.jackcooper.shapeShifterCurseAddon.util.AbilityUseGuard;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * SSCA 主动技能键位管理（特殊键位系统核心）。
 *
 * <p>原理：Apoli 客户端每 tick 用 {@code getKeyBinding("key.ssc_addon.sp_primary").isPressed()}
 * 判断技能键是否按下（见 ApoliClient.onInitializeClient 的 START_CLIENT_TICK）。该 ID 解析成哪个
 * KeyBinding 完全由我们通过 {@code ApoliClient.registerPowerKeybinding} 决定。
 *
 * <p>因此这里提供两个「虚拟 KeyBinding」并重写其 {@link KeyBinding#isPressed()} 动态返回：
 * <ul>
 *   <li>当前形态<b>启用</b>了自定义键位 → 返回该形态自定义键的物理按下状态；</li>
 *   <li>否则（<b>同步 SSC</b>）→ 返回 SSC 原版 G 键（primary_active / secondary_active）的状态。</li>
 * </ul>
 * 这样启用自定义后 Apoli 读不到 G、G 在该形态自动失效，只认自定义键；未启用则照旧跟随 G。
 * 全程零侵入：不 mixin Apoli、不改任何 powers JSON、技能执行链（onUse + 发包）由 Apoli 原样处理。
 */
public class SscAddonKeybindings {
	private static final Logger LOGGER = LoggerFactory.getLogger("ssc_addon/keybindings");
	public static final String CATEGORY = "key.categories.ssc_addon";

	private static KeyBinding virtualPrimary;
	private static KeyBinding virtualSecondary;

	/** 原版 SSC 主动技能键位缓存（反射一次性获取，规避 IDE 对本地 jar 字段索引失效的误报）。 */
	private static volatile boolean sscKeysResolved = false;
	private static KeyBinding sscSkill1Key;
	private static KeyBinding sscSkill2Key;

	/**
	 * 通过反射获取原版 SSC 主动技能键位绑定，并缓存结果。
	 *
	 * <p>原版 {@link ShapeShifterCurseFabricClient} 的 {@code useActiveSkill1/2PowerKeybind}
	 * 为 public static 字段，附属可直接引用；但 VS Code Java 扩展对本地文件 jar 依赖
	 * （{@code files("../...jar")}）的字段索引经常失效，导致 IDE 误报
	 * 「cannot be resolved or is not a field」。改用反射访问可规避该误报，
	 * 运行时行为与直接引用完全一致（字段确实存在且为 public）。字段缺失时安全降级返回 null。</p>
	 */
	private static KeyBinding getSscSkillKey(boolean primary) {
		if (!sscKeysResolved) {
			resolveSscSkillKeys();
		}
		return primary ? sscSkill1Key : sscSkill2Key;
	}

	private static synchronized void resolveSscSkillKeys() {
		if (sscKeysResolved) {
			return;
		}
		try {
			Class<?> cls = ShapeShifterCurseFabricClient.class;
			Field f1 = cls.getDeclaredField("useActiveSkill1PowerKeybind");
			Field f2 = cls.getDeclaredField("useActiveSkill2PowerKeybind");
			f1.setAccessible(true);
			f2.setAccessible(true);
			sscSkill1Key = (KeyBinding) f1.get(null);
			sscSkill2Key = (KeyBinding) f2.get(null);
		} catch (Throwable t) {
			// 原版字段缺失或不可访问：降级为 null，键位检测返回 false
			sscSkill1Key = null;
			sscSkill2Key = null;
		}
		sscKeysResolved = true;
	}

	private SscAddonKeybindings() {
		// This utility class should not be instantiated
	}

	/** 取得 SP 主动技能键位（虚拟键，按形态路由 自定义键 / SSC G 键）。 */
	public static KeyBinding getPrimaryKey() {
		if (virtualPrimary == null) {
			virtualPrimary = new VirtualSkillKey("key.ssc_addon.virtual_sp_primary", true);
		}
		return virtualPrimary;
	}

	/** 取得 SP 副技能键位（虚拟键，按形态路由 自定义键 / SSC G 键）。 */
	public static KeyBinding getSecondaryKey() {
		if (virtualSecondary == null) {
			virtualSecondary = new VirtualSkillKey("key.ssc_addon.virtual_sp_secondary", false);
		}
		return virtualSecondary;
	}

	/** 兼容旧调用：现在改用虚拟键，无需向 GameOptions 注册。 */
	public static void register() {
		getPrimaryKey();
		getSecondaryKey();
	}

	/** 取得当前客户端玩家的 SSCA 形态（无则 null）。 */
	private static Identifier getCurrentFormId() {
		MinecraftClient mc = MinecraftClient.getInstance();
		if (mc.player == null) {
			return null;
		}
		try {
			IForm form = RegPlayerFormComponent.PLAYER_FORM.get(mc.player).nowForm;
			if (form == null || form.getFormID() == null) {
				return null;
			}
			// These path-keyed settings belong to SSCA; another addon may reuse the same path.
			if (!"ssc_addon".equals(form.getFormID().getNamespace())) return null;
			return FormIdMigration.canonical(form.getFormID());
		} catch (Throwable t) {
			return null;
		}
	}

	/**
	 * 计算虚拟技能键当前是否按下。
	 *
	 * @param primary true=主技能，false=副技能
	 */
	public static boolean computePressed(boolean primary) {
		// 任意 GUI 界面打开时不触发技能（与原版键位一致）。
		// 自定义键用裸 GLFW 检测，不像原版键位会在开界面时被 unpress，
		// 故必须在此显式拦截，否则在「特殊键位设置」等界面内按绑定键会误放技能。
		if (MinecraftClient.getInstance().currentScreen != null) {
			if (!primary) AxolotlSecondaryInput.reset();
			return false;
		}
		if (AbilityUseGuard.blocked(MinecraftClient.getInstance().player)) {
			if (!primary) AxolotlSecondaryInput.reset();
			return false;
		}
		if (PlayDeadEndClient.blocksSkillInput(primary)) {
			if (!primary) AxolotlSecondaryInput.reset();
			return false;
		}
		Identifier form = getCurrentFormId();
		String formPath = form == null ? null : form.getPath();
		// Stance switching uses the physical primary slot even after its original skill is unequipped.
		if (FormIdentifiers.SNOW_FOX_SP.equals(form) && MinecraftClient.getInstance().player.isSneaking()) {
			return primary && slotPressed(formPath, true);
		}
		int slot = FormSkillLoadout.slotOf(MinecraftClient.getInstance().player, form, primary ? 0 : 1);
        if (FormIdentifiers.AXOLOTL_SP.equals(form)) {
            if (!primary && AxolotlSecondaryInput.waterBurstPressed()) return true;
            return AxolotlSecondaryInput.skillPressed(slot);
        }
        if (!primary) AxolotlSecondaryInput.reset();
        return slot >= 0 && slotPressed(formPath, slot == 0);
    }

    public static boolean slotPressed(String formPath, boolean primarySlot) {
        if (MinecraftClient.getInstance().currentScreen != null || AbilityUseGuard.blocked(MinecraftClient.getInstance().player)) return false;
		if (formPath != null) {
			SSCAddonClientConfig cfg = SSCAddonConfig.client();
			SSCAddonClientConfig.FormKeybind entry = cfg.getFormKeybind(formPath);
			if (entry != null && entry.enabled) {
				// 启用自定义：只认自定义键（G 在此形态被自动屏蔽）
				return isPhysicalKeyDown(primarySlot ? entry.primaryKey : entry.secondaryKey);
			}
		}
		// 同步 SSC：跟随原版主动技能键（active_skill_1/2）
		KeyBinding sscKey = getSscSkillKey(primarySlot);
		return sscKey != null && sscKey.isPressed();
	}

	private static boolean isPhysicalKeyDown(String translationKey) {
		if (translationKey == null
				|| translationKey.isEmpty()
				|| "key.keyboard.unknown".equals(translationKey)) {
			return false;
		}
		try {
			InputUtil.Key key = InputUtil.fromTranslationKey(translationKey);
			long window = MinecraftClient.getInstance().getWindow().getHandle();
			if (key.getCategory() == InputUtil.Type.KEYSYM) {
				return InputUtil.isKeyPressed(window, key.getCode());
			}
			if (key.getCategory() == InputUtil.Type.MOUSE) {
				return GLFW.glfwGetMouseButton(window, key.getCode()) == GLFW.GLFW_PRESS;
			}
		} catch (Throwable ignored) {
			LOGGER.debug("Unable to poll physical key state for " + translationKey, ignored);
		}
		return false;
	}

	/**
	 * 裸 GLFW 物理检测副技能键当前是否按下，<b>绕过</b> {@code KeyBinding.isPressed()}
	 * （即绕过 StunnedKeyBindingMixin 在装死/眩晕期对技能键的屏蔽）。
	 *
	 * <p>专供美西螈装死「再按副技能键提前结束」检测：装死期 StunnedKeyBindingMixin 会把
	 * sp_secondary / key.shape-shifter-curse.active_skill_2 的 isPressed 强制返回 false，导致虚拟键
	 * 读不到按键。此方法直接读物理键状态，不受该 mixin 影响。
	 */
	public static boolean isSecondaryRawPressed() {
		if (MinecraftClient.getInstance().currentScreen != null) {
			return false;
		}
		Identifier form = getCurrentFormId();
		String formPath = form == null ? null : form.getPath();
		int slot = FormSkillLoadout.slotOf(MinecraftClient.getInstance().player, form, 1);
        if (slot < 0) return false;
        boolean primarySlot = slot == 0;
		if (formPath != null) {
			SSCAddonClientConfig cfg = SSCAddonConfig.client();
			SSCAddonClientConfig.FormKeybind entry = cfg.getFormKeybind(formPath);
			if (entry != null && entry.enabled) {
				return isPhysicalKeyDown(primarySlot ? entry.primaryKey : entry.secondaryKey);
			}
		}
		KeyBinding ssc = getSscSkillKey(primarySlot);
		if (ssc == null) return false;
		if (isPhysicalKeyDown(ssc.getBoundKeyTranslationKey())) return true;
		// SSC can invoke an unbound skill through the selected spell-bar slot (normally G).
		var player = MinecraftClient.getInstance().player;
		if (player != null && MagicUtils.getNowSelectMagic(player) instanceof PressKeyMagic magic
				&& ssc.getTranslationKey().equals(magic.getKeyBindID())) {
			KeyBinding toolbar = ShapeShifterCurseFabricClient.activeSkillKeybind;
			return toolbar != null && isPhysicalKeyDown(toolbar.getBoundKeyTranslationKey());
		}
		return false;
	}

	/** 虚拟键位：不绑定任何物理键，isPressed 动态计算。 */
	private static final class VirtualSkillKey extends KeyBinding {
		private final boolean primary;

		private VirtualSkillKey(String translationKey, boolean primary) {
			super(translationKey, InputUtil.UNKNOWN_KEY.getCode(), CATEGORY);
			this.primary = primary;
		}

		@Override
		public boolean isPressed() {
			return computePressed(this.primary);
		}
	}
}
