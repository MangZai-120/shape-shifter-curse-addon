package net.jackcooper.shapeShifterCurseAddon.client.tutorial;

import net.jackcooper.shapeShifterCurseAddon.config.SSCAddonConfig;
import net.jackcooper.shapeShifterCurseAddon.tutorial.FormTutorialCatalog;
import net.jackcooper.shapeShifterCurseAddon.skill.FormSkillLoadout;
import net.jackcooper.shapeShifterCurseAddon.util.FormIdentifiers;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.onixary.shapeShifterCurseFabric.client.ShapeShifterCurseFabricClient;

/** The native tutorial and the web tutorial show the same current key bindings. */
public final class FormTutorialKeys {
    private FormTutorialKeys() {}

    static Text lessonKey(MinecraftClient client, Identifier form, String lesson, String token) {
        if (FormIdentifiers.AXOLOTL_SP.equals(form) && "water_burst".equals(lesson) && "secondary".equals(token)) {
            return slotKey(form, false);
        }
        if (FormSkillLoadout.hasMemories(form) && ("primary".equals(token) || "secondary".equals(token))) {
            // A lesson may be for the opposite stance, including a skill no longer equipped.
            for (int index = 0; index < FormSkillLoadout.poolSize(form); index++) {
                if (!FormSkillLoadout.skill(form, index).equals(lesson)) continue;
                int slot = FormSkillLoadout.slotOf(client.player, form, index % FormSkillLoadout.RANGED_START,
                        index >= FormSkillLoadout.RANGED_START);
                return slot < 0 ? Text.translatable("gui.ssc_addon.form_skills.not_equipped") : slotKey(form, slot == 0);
            }
        }
        return key(client, form, token);
    }

    static Text key(MinecraftClient client, Identifier form, String token) {
        return switch (token) {
            case "primary" -> skillKey(form, true);
            case "secondary" -> skillKey(form, false);
            case "tertiary" -> sscSkillKey(ShapeShifterCurseFabricClient.useActiveSkill3PowerKeybind);
            case "sneak" -> keyName(client.options.sneakKey);
            case "attack" -> keyName(client.options.attackKey);
            case "use" -> keyName(client.options.useKey);
            case "jump" -> keyName(client.options.jumpKey);
            case "sprint" -> keyName(client.options.sprintKey);
            default -> Text.empty();
        };
    }

    private static Text skillKey(Identifier form, boolean primary) {
        if (FormSkillLoadout.snowFox(form)) return slotKey(form, primary);
        int slot = FormSkillLoadout.slotOf(MinecraftClient.getInstance().player, form, primary ? 0 : 1);
        return slot < 0 ? FormTutorialScreen.text("unbound") : slotKey(form, slot == 0);
    }

    public static Text slotKey(Identifier form, boolean primary) {
        return slotKey(form, primary, false);
    }

    public static Text shortSlotKey(Identifier form, boolean primary) {
        return slotKey(form, primary, true);
    }

    private static Text slotKey(Identifier form, boolean primary, boolean compact) {
        if (!primary && FormIdentifiers.UPGRADE_FAMILIAR_FOX.equals(form)) return FormTutorialScreen.text("no_secondary");
        var custom = SSCAddonConfig.client().getFormKeybind(form.getPath());
        // Crownwood inherits SSC's held antler block, but its primary uses the addon binding.
        boolean nativeKey = FormTutorialCatalog.usesSscKeys(form) || (!primary && FormIdentifiers.CROWNWOOD.equals(form));
        if (!nativeKey && custom != null && custom.enabled) {
            String name = primary ? custom.primaryKey : custom.secondaryKey;
            if (name == null || name.isBlank() || "key.keyboard.unknown".equals(name)) return unbound(compact);
            try { return InputUtil.fromTranslationKey(name).getLocalizedText(); }
            catch (IllegalArgumentException invalidKey) { return unbound(compact); }
        }
        KeyBinding direct = primary ? ShapeShifterCurseFabricClient.useActiveSkill1PowerKeybind
                : ShapeShifterCurseFabricClient.useActiveSkill2PowerKeybind;
        if (!compact) return sscSkillKey(direct);
        if (direct != null && !direct.isUnbound()) return direct.getBoundKeyLocalizedText();
        KeyBinding toolbar = ShapeShifterCurseFabricClient.activeSkillKeybind;
        return toolbar != null && !toolbar.isUnbound() ? toolbar.getBoundKeyLocalizedText() : unbound(true);
    }

    private static Text unbound(boolean compact) {
        return compact ? Text.literal("—") : FormTutorialScreen.text("unbound");
    }

    private static Text sscSkillKey(KeyBinding direct) {
        KeyBinding toolbar = ShapeShifterCurseFabricClient.activeSkillKeybind;
        if (direct != null && !direct.isUnbound()) {
            return toolbar != null && !toolbar.isUnbound()
                    ? FormTutorialScreen.text("bound_and_toolbar", direct.getBoundKeyLocalizedText(), toolbar.getBoundKeyLocalizedText())
                    : direct.getBoundKeyLocalizedText();
        }
        return toolbar != null && !toolbar.isUnbound()
                ? FormTutorialScreen.text("toolbar_key", toolbar.getBoundKeyLocalizedText()) : FormTutorialScreen.text("unbound");
    }

    private static Text keyName(KeyBinding key) {
        return key == null || key.isUnbound() ? FormTutorialScreen.text("unbound") : key.getBoundKeyLocalizedText();
    }
}
