package net.jackcooper.shapeShifterCurseAddon.client.screen;

import java.util.List;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.jackcooper.shapeShifterCurseAddon.client.hud.SkillHudCatalog;
import net.jackcooper.shapeShifterCurseAddon.client.hud.SkillHudCatalog.Skill;
import net.jackcooper.shapeShifterCurseAddon.client.tutorial.FormTutorialKeys;
import net.jackcooper.shapeShifterCurseAddon.client.ui.UiText;
import net.jackcooper.shapeShifterCurseAddon.skill.FormSkillLoadout;
import net.jackcooper.shapeShifterCurseAddon.skill.FormSkills;
import net.jackcooper.shapeShifterCurseAddon.skill.FormSkillsHandler;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.client.gui.screen.ingame.HandledScreens;
import net.minecraft.client.gui.tooltip.Tooltip;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.resource.language.I18n;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.Items;
import net.minecraft.screen.ScreenTexts;
import net.minecraft.text.OrderedText;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;
import net.onixary.shapeShifterCurseFabric.ShapeShifterCurseFabric;
import net.onixary.shapeShifterCurseFabric.custom_ui.BookOfShapeShifterScreenV2_P1;
import org.jetbrains.annotations.Nullable;

public final class FormSkillsScreen extends HandledScreen<FormSkillsHandler> {
    private static final Identifier PANEL = new Identifier("minecraft", "textures/gui/demo_background.png");
    private static final Identifier BUTTONS = new Identifier("minecraft", "textures/gui/widgets.png");
    private static final Identifier SWITCH = new Identifier("ssc_addon", "textures/gui/form_skills_switch.png");
    private static final int INK = 0x404040;
    private final Screen parent;
    private final boolean snow;
    private final Skill[] skills;
    private final SkillButton[] slots;
    private final SkillButton[] choices;
    private final int[] targetSlots = {0, 2};
    private final Text[] slotKeys = new Text[2];
    private int study = -1;
    private ButtonWidget learn;
    private int selectedSlot;

    public FormSkillsScreen(FormSkillsHandler handler, PlayerInventory inventory, Text title) {
        super(handler, inventory, title);
        int count = FormSkillLoadout.poolSize(handler.form());
        snow = FormSkillLoadout.snowFox(handler.form());
        slots = new SkillButton[snow ? 4 : 2];
        if (snow && FormSkillLoadout.snowRanged(inventory.player)) selectedSlot = 2;
        skills = new Skill[count];
        choices = new SkillButton[count];
        Screen previous = MinecraftClient.getInstance().currentScreen;
        parent = previous instanceof BookOfShapeShifterScreenV2_P1 ? previous : null;
    }

    public static void register() {
        HandledScreens.register(FormSkills.SCREEN, FormSkillsScreen::new);
        ScreenEvents.AFTER_INIT.register((client, screen, width, height) -> {
            if (!(screen instanceof BookOfShapeShifterScreenV2_P1 book) || client.player == null
                    || book.currentPlayer != client.player || !ClientPlayNetworking.canSend(FormSkills.ID)) return;
            int scale = ShapeShifterCurseFabric.clientConfig.newStartBookForBiggerScreen ? 2 : 1;
            int left = width / 2 - BookOfShapeShifterScreenV2_P1.BookSizeX * scale / 2;
            int top = height / 2 - BookOfShapeShifterScreenV2_P1.BookSizeY * scale / 2;
            int size = 14 * scale;
            int x = MathHelper.clamp(left + 35 * scale, 0, Math.max(0, width - size));
            int y = MathHelper.clamp(top + 15 * scale, 0, Math.max(0, height - size));
            ButtonWidget button = new ButtonWidget(x, y, size, size, tr("title"),
                    b -> ClientPlayNetworking.send(FormSkills.ID, PacketByteBufs.empty()), label -> label.get()) {
                @Override protected void renderButton(DrawContext ctx, int mouseX, int mouseY, float delta) {
                    buttonFace(ctx, getX(), getY(), getWidth(), getHeight(), isSelected());
                    int iconSize = 10 * scale;
                    ctx.drawTexture(SWITCH, getX() + 2 * scale, getY() + 2 * scale, iconSize, iconSize, 0, 0, 10, 10, 10, 10);
                }
            };
            button.setTooltip(Tooltip.of(tr("title")));
            Screens.getButtons(screen).add(button);
        });
    }

    @Override protected void init() {
        // The single-set layout needs 128 pixels for its wrapped description column.
        backgroundWidth = Math.min(snow ? 404 : 310, Math.max(120, width - 10));
        backgroundHeight = snow ? MathHelper.clamp(height - 8, 202, 272)
                : Math.min(skills.length > 2 ? 212 : 178, Math.max(skills.length > 2 ? 181 : 140, height - 8));
        super.init();
        if (FormSkillLoadout.initial(handler.form()) != null) {
            if (snow) initSnowColumns();
            else initSingleSet();
            if (handler.learning()) {
                learn = addDrawableChild(ButtonWidget.builder(tr("learn"), b -> {
                    if (canStudy() && study >= 0 && !known(study)) {
                        client.interactionManager.clickButton(handler.syncId, FormSkillsHandler.LEARN + study);
                    }
                }).dimensions(x + backgroundWidth - 115, y + backgroundHeight - 25, 56, 17).build());
            }
            refreshSkills();
        }
        addDrawableChild(ButtonWidget.builder(ScreenTexts.BACK, button -> close())
                .dimensions(x + backgroundWidth - 55, y + backgroundHeight - 25, 46, 17).build());
    }

    private void initSingleSet() {
        int slotWidth = (backgroundWidth - 22) / 2;
        int slotHeight = backgroundHeight < 160 ? 25 : 32;
        int rowHeight = Math.min(22, (backgroundHeight - 39 - bodyTop()) / choices.length - 1);
        for (int i = 0; i < 2; i++) {
            slots[i] = addDrawableChild(new SkillButton(x + 9 + i * (slotWidth + 4), y + 26, slotWidth, slotHeight, i, true));
        }
        for (int i = 0; i < choices.length; i++) {
            choices[i] = addDrawableChild(new SkillButton(x + 10, y + bodyTop() + 1 + i * (rowHeight + 1),
                    listWidth() - 2, rowHeight, i, false));
        }
    }

    private int columnWidth() { return (backgroundWidth - 26) / 2; }
    private int columnLeft(int column) { return x + 9 + column * (columnWidth() + 8); }
    private int snowRowStep() {
        // Keep five lines for the skill name and description in the narrow two-column view.
        int detailHeight = 5 * (textRenderer.fontHeight + 1);
        int available = y + backgroundHeight - 34 - snowListTop() - 12 - detailHeight;
        return MathHelper.clamp(available / 4, 15, 25);
    }
    private int snowListTop() { return y + (backgroundHeight < 240 ? 70 : 76); }

    private void initSnowColumns() {
        int slotWidth = (columnWidth() - 4) / 2;
        for (int column = 0; column < 2; column++) {
            int left = columnLeft(column);
            for (int i = 0; i < 2; i++) {
                int slot = column * 2 + i;
                slots[slot] = addDrawableChild(new SkillButton(left + i * (slotWidth + 4), y + 40,
                        slotWidth, snowListTop() - y - 44, slot, true));
            }
            for (int i = 0; i < 4; i++) {
                int index = column * 4 + i;
                choices[index] = addDrawableChild(new SkillButton(left + 1, snowListTop() + 1 + i * snowRowStep(),
                        columnWidth() - 2, snowRowStep() - 1, index, false));
            }
        }
        for (int i = 0; i < 2; i++) {
            slotKeys[i] = tr("slot_key", tr(i == 0 ? "primary_short" : "secondary_short"),
                    FormTutorialKeys.shortSlotKey(handler.form(), i == 0));
        }
    }

    private int listWidth() { return (backgroundWidth - 22) / 2; }
    private int bodyTop() { return backgroundHeight < 160 ? 67 : 78; }
    private static Text tr(String suffix, Object... args) { return Text.translatable("gui.ssc_addon.form_skills." + suffix, args); }
    private static Text slotName(int slot) { return tr(slot % 2 == 0 ? "primary" : "secondary"); }
    private static Text stanceName(int column) { return tr(column == 0 ? "snow_melee" : "snow_ranged"); }

    private boolean canStudy() {
        return handler.learning() && handler.holdsMemory() && (!snow || handler.lock() == FormSkillsHandler.READY);
    }

    private void refreshSkills() {
        for (int start = 0; start < skills.length; start += 4) {
            List<Skill> available = snow ? SkillHudCatalog.snowSkills(start > 0)
                    : SkillHudCatalog.forForm(handler.form(), client.player);
            skills[start] = available.stream().filter(Skill::primary).findFirst().orElse(null);
            skills[start + 1] = available.stream().filter(skill -> !skill.primary()).findFirst().orElse(null);
            for (int i = start + 2; i < Math.min(start + 4, skills.length); i++) {
                skills[i] = SkillHudCatalog.memorySkill(FormSkillLoadout.skill(handler.form(), i));
            }
        }
        if (study >= 0 && (!canStudy() || known(study))) study = -1;
        if (learn != null) learn.active = study >= 0;
        for (int i = 0; i < slots.length; i++) {
            slots[i].describe(tr("slot_skill", slotName(i), skillName(skills[sourceAt(i)])),
                    tr("slot_binding", FormTutorialKeys.slotKey(handler.form(), i % 2 == 0)));
        }
        for (int i = 0; i < skills.length; i++) {
            choices[i].describe(skillName(skills[i]), skills[i] == null ? ScreenTexts.EMPTY : description(skills[i]));
            choices[i].active = skills[i] != null && (known(i) ? handler.lock() == FormSkillsHandler.READY : canStudy());
        }
    }

    private int sourceAt(int slot) {
        String id = FormSkills.LOADOUT.get(client.player).equipped(handler.form(), slot >= 2).slot(slot % 2 == 0);
        int start = slot / 2 * 4;
        for (int i = start; i < Math.min(start + 4, skills.length); i++) {
            if (FormSkillLoadout.skill(handler.form(), i).equals(id)) return i;
        }
        return start + slot % 2;
    }

    private boolean known(int i) { return FormSkills.LOADOUT.get(client.player).knows(handler.form(), i); }

    private static String skillId(Skill skill) {
        String path = skill.icon().getPath();
        return path.substring(path.lastIndexOf('/') + 1, path.length() - ".png".length());
    }

    private static Text skillName(@Nullable Skill skill) {
        return skill == null ? ScreenTexts.EMPTY : tr("skill." + skillId(skill));
    }

    private static Text description(Skill skill) { return tr("skill." + skillId(skill) + ".desc"); }

    private void press(int index, boolean isSlot) {
        if (isSlot) {
            selectedSlot = index;
            targetSlots[index / 2] = index;
            study = -1;
        } else {
            selectedSlot = targetSlots[index / 4];
            study = !known(index) && canStudy() ? index : -1;
            if (known(index) && client.interactionManager != null && handler.lock() == FormSkillsHandler.READY
                    && index != sourceAt(selectedSlot)) {
                client.interactionManager.clickButton(handler.syncId, index * 2 + selectedSlot % 2);
            }
        }
        refreshSkills();
    }

    @Override protected void handledScreenTick() {
        super.handledScreenTick();
        if (slots[0] != null) refreshSkills();
    }

    @Override protected void drawBackground(DrawContext ctx, float delta, int mouseX, int mouseY) {
        ctx.drawNineSlicedTexture(PANEL, x, y, backgroundWidth, backgroundHeight, 4, 248, 166, 0, 0);
        insetRule(ctx, x + 8, y + 21, backgroundWidth - 16);
        insetRule(ctx, x + 8, y + backgroundHeight - 30, backgroundWidth - 16);
        if (slots[0] == null) {
            ctx.drawItem(Items.BOOK.getDefaultStack(), x + backgroundWidth / 2 - 8, y + backgroundHeight / 2 - 17);
            ctx.drawCenteredTextWithShadow(textRenderer, tr("empty"), x + backgroundWidth / 2, y + backgroundHeight / 2 + 9, 0xFFFFFF);
            return;
        }
        if (snow) {
            drawSnowColumns(ctx, mouseX, mouseY);
            return;
        }
        int top = y + bodyTop(), bottom = y + backgroundHeight - 37;
        well(ctx, x + 9, top, listWidth(), bottom - top, 0xFF555555);
        int dx = x + listWidth() + 17;
        int dw = backgroundWidth - listWidth() - 26;
        well(ctx, dx, top, dw, bottom - top, 0xFFC0BDB5);
        Skill detail = detailAt(mouseX, mouseY);
        if (detail != null) {
            ctx.drawTexture(detail.resolveIcon(client.player), dx + 6, top + 5, 14, 14, 0, 0, 16, 16, 16, 16);
            UiText.draw(ctx, textRenderer, skillName(detail), dx + 24, top + 8, dw - 29, INK, false);
            int ty = top + 24;
            for (OrderedText line : textRenderer.wrapLines(description(detail), dw - 12)) {
                if (ty + textRenderer.fontHeight > bottom - 2) break;
                ctx.drawText(textRenderer, line, dx + 6, ty, INK, false);
                ty += textRenderer.fontHeight + 1;
            }
        }
    }

    private Skill detailAt(int mouseX, int mouseY) {
        int index = study >= 0 ? study : sourceAt(selectedSlot);
        for (SkillButton row : choices) {
            if (row.isFocused()) index = row.index;
            if (row.isMouseOver(mouseX, mouseY)) return skills[row.index];
        }
        for (SkillButton slot : slots) {
            if (slot.isMouseOver(mouseX, mouseY)) return skills[sourceAt(slot.index)];
        }
        return skills[index];
    }

    private void drawSnowColumns(DrawContext ctx, int mouseX, int mouseY) {
        int current = FormSkillLoadout.snowRanged(client.player) ? 1 : 0;
        for (int column = 0; column < 2; column++) {
            int left = columnLeft(column);
            boolean active = current == column;
            ctx.fill(left, y + 25, left + columnWidth(), y + 39, active ? 0xFF275D74 : 0xFF555555);
            Skill mode = SkillHudCatalog.snowSkills(column == 1).get(2);
            ctx.drawTexture(mode.icon(), left + 2, y + 26, 12, 12, 0, 0, 16, 16, 16, 16);
            ctx.drawTextWithShadow(textRenderer, stanceName(column), left + 18, y + 28, 0xFFFFFF);
            if (active) {
                Text label = tr("snow_current");
                ctx.drawTextWithShadow(textRenderer, label, left + columnWidth() - textRenderer.getWidth(label) - 5,
                        y + 28, 0xACF2FF);
            }
            well(ctx, left, snowListTop(), columnWidth(), 4 * snowRowStep() + 1, 0xFF555555);
        }
        int top = snowListTop() + 4 * snowRowStep() + 5;
        int bottom = y + backgroundHeight - 34;
        well(ctx, x + 9, top, backgroundWidth - 18, bottom - top, 0xFFC0BDB5);
        Skill detail = detailAt(mouseX, mouseY);
        ctx.drawTexture(detail.resolveIcon(client.player), x + 14, top + 5, 16, 16, 0, 0, 16, 16, 16, 16);
        Text text = Text.empty().append(skillName(detail).copy().formatted(Formatting.BOLD))
                .append("　").append(description(detail));
        int lineTop = top + 5;
        for (OrderedText line : textRenderer.wrapLines(text, backgroundWidth - 50)) {
            if (lineTop + textRenderer.fontHeight > bottom - 2) break;
            ctx.drawText(textRenderer, line, x + 35, lineTop, INK, false);
            lineTop += textRenderer.fontHeight + 1;
        }
    }

    @Override protected void drawForeground(DrawContext ctx, int mouseX, int mouseY) {
        ctx.drawText(textRenderer, title, 9, 8, INK, false);
        if (handler.form() != null) {
            String key = "codex.form." + handler.form().toTranslationKey() + ".name";
            if (I18n.hasTranslation(key)) {
                String name = textRenderer.trimToWidth(I18n.translate(key), backgroundWidth - textRenderer.getWidth(title) - 28);
                ctx.drawText(textRenderer, name, backgroundWidth - 9 - textRenderer.getWidth(name), 8, 0x555555, false);
            }
        }
        if (slots[0] != null) {
            if (!snow) {
                ctx.drawText(textRenderer, tr(skills.length > 2 ? "catalog" : "learned"), 10, bodyTop() - 13, INK, false);
                ctx.drawText(textRenderer, tr("details"), listWidth() + 18, bodyTop() - 13, INK, false);
            }
            Text help = switch (handler.lock()) {
                case FormSkillsHandler.IN_COMBAT -> tr("combat");
                case FormSkillsHandler.USING_SKILL -> tr("casting");
                default -> actionHint();
            };
            int helpWidth = backgroundWidth - (learn != null ? 131 : 70);
            int color = handler.lock() == FormSkillsHandler.READY ? INK : 0x8A2626;
            if (textRenderer.getWidth(help) > helpWidth) {
                var lines = textRenderer.wrapLines(help, helpWidth);
                if (lines.size() == 2) {
                    ctx.drawText(textRenderer, lines.get(0), 10, backgroundHeight - 25, color, false);
                    ctx.drawText(textRenderer, lines.get(1), 10, backgroundHeight - 15, color, false);
                    return;
                }
            }
            UiText.draw(ctx, textRenderer, help, 10, backgroundHeight - 20, helpWidth, color, false);
        }
    }

    private Text actionHint() {
        if (study >= 0) {
            Text item = FormSkillLoadout.learningItem(handler.form()).getName();
            return snow ? tr("snow_confirm", item, skillName(skills[study])) : tr("confirm_memory", item);
        }
        if (canStudy()) return tr("pick_memory");
        return snow ? tr("snow_choose", stanceName(selectedSlot / 2), slotName(selectedSlot)) : tr("choose", slotName(selectedSlot));
    }

    @Override public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        renderBackground(ctx);
        super.render(ctx, mouseX, mouseY, delta);
    }

    @Override public void close() {
        super.close();
        if (parent != null && client.player != null && client.player.isAlive()) client.setScreen(parent);
    }

    private static void insetRule(DrawContext ctx, int left, int top, int width) {
        ctx.fill(left, top, left + width, top + 1, 0xFF898989);
        ctx.fill(left, top + 1, left + width, top + 2, 0xFFFFFFFF);
    }

    private static void well(DrawContext ctx, int left, int top, int width, int height, int fill) {
        ctx.fill(left, top, left + width, top + height, 0xFFFFFFFF);
        ctx.fill(left, top, left + width - 1, top + height - 1, 0xFF373737);
        ctx.fill(left + 1, top + 1, left + width - 1, top + height - 1, fill);
    }

    private static void buttonFace(DrawContext ctx, int left, int top, int width, int height, boolean hover) {
        ctx.drawNineSlicedTexture(BUTTONS, left, top, width, height, 2, 200, 20, 0, hover ? 86 : 66);
    }

    private final class SkillButton extends ButtonWidget {
        private final int index;
        private final boolean slot;
        private Text tip;

        SkillButton(int x, int y, int width, int height, int index, boolean slot) {
            super(x, y, width, height, Text.empty(), button -> press(index, slot), DEFAULT_NARRATION_SUPPLIER);
            this.index = index;
            this.slot = slot;
            setTooltipDelay(650);
        }

        private void describe(Text name, Text tooltip) {
            if (!name.equals(getMessage())) setMessage(name);
            if (!tooltip.equals(tip)) {
                tip = tooltip;
                setTooltip(Tooltip.of(tooltip));
            }
        }

        @Override protected void renderButton(DrawContext ctx, int mouseX, int mouseY, float delta) {
            int left = getX(), top = getY();
            int nativeSkill = slot ? sourceAt(index) : index;
            Skill skill = skills[nativeSkill];
            boolean marked = slot ? targetSlots[index / 2] == index : (study >= 0 ? study : sourceAt(selectedSlot)) == index;
            buttonFace(ctx, left, top, width, height, isSelected() && active);
            if (marked) ctx.drawBorder(left, top, width, height, slot ? 0xFFFFDF76 : 0xFFB4CB8A);
            boolean stacked = slot && snow;
            int size = Math.min(stacked ? 11 : slot ? 20 : 16, height - 4);
            int ix = left + 4, iy = top + (height - (stacked ? 21 : size)) / 2;
            well(ctx, ix, iy, size, size, 0xFF8B8B8B);
            if (skill != null) {
                ctx.drawTexture(skill.resolveIcon(client.player), ix + 1, iy + 1, size - 2, size - 2, 0, 0, 16, 16, 16, 16);
            }
            int tx = ix + size + 4, room = left + width - tx - 4;
            if (slot) {
                UiText.draw(ctx, textRenderer, snow ? slotKeys[index % 2] : slotName(index), tx, top + (height - 21) / 2, room,
                        marked ? 0xFFFFA0 : 0xDADADA, true);
                UiText.draw(ctx, textRenderer, skillName(skill), stacked ? ix : tx, top + (height - 21) / 2 + 12,
                        stacked ? width - 8 : room, 0xFFFFFF, true);
            } else {
                int first = index / 4 * 2;
                Text badge = !known(index) ? tr("unlearned") : sourceAt(first) == index ? tr("primary_short")
                        : sourceAt(first + 1) == index ? tr("secondary_short") : ScreenTexts.EMPTY;
                int bw = textRenderer.getWidth(badge);
                int textY = top + (height - 8) / 2;
                UiText.draw(ctx, textRenderer, skillName(skill), tx, textY, room - bw - 6,
                        active ? 0xFFFFFF : 0xB0B0B0, true);
                ctx.drawTextWithShadow(textRenderer, badge, left + width - bw - 5, textY, 0xE2DFB4);
            }
        }
    }
}
