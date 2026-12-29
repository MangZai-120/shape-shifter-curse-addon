package net.jackcooper.shapeShifterCurseAddon.client.screen;

import net.jackcooper.shapeShifterCurseAddon.client.FamiliarClient;
import net.jackcooper.shapeShifterCurseAddon.client.ui.UiText;
import net.jackcooper.shapeShifterCurseAddon.familiar.FamiliarSettings.Combat;
import net.jackcooper.shapeShifterCurseAddon.familiar.FamiliarSettings.Command;
import net.jackcooper.shapeShifterCurseAddon.familiar.FamiliarSettings.Fetch;
import net.jackcooper.shapeShifterCurseAddon.familiar.FamiliarSettings.Fight;
import net.jackcooper.shapeShifterCurseAddon.familiar.FamiliarSettings.Filter;
import net.jackcooper.shapeShifterCurseAddon.familiar.FamiliarSettings.Move;
import net.jackcooper.shapeShifterCurseAddon.familiar.FamiliarSettings.Movement;
import net.jackcooper.shapeShifterCurseAddon.familiar.FamiliarSettings.Simple;
import net.jackcooper.shapeShifterCurseAddon.familiar.FamiliarSettings.Status;
import net.jackcooper.shapeShifterCurseAddon.familiar.FamiliarSettings.View;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class FamiliarScreen extends Screen {
    private static final Identifier PANEL = new Identifier("minecraft", "textures/gui/demo_background.png");
    private static final Identifier CHEST = new Identifier("minecraft", "textures/gui/container/generic_54.png");
    private static final Identifier WIDGETS = new Identifier("minecraft", "textures/gui/widgets.png");
    private static final int WIDTH = 214, HEIGHT = 212, LABEL_COLOR = 0x404040;
    private static final int SAMPLE_Y = 89;
    private static final int INVENTORY_X = (WIDTH - 9 * 18) / 2;
    private View view;
    private int left, top, sample;
    private boolean pending;
    private Text feedback = Text.empty();

    public FamiliarScreen(View view) {
        super(view.name());
        this.view = view;
    }

    private static Text label(String key, Object... args) { return Text.translatable("familiar.ssc_addon." + key, args); }
    private static String key(Enum<?> value) { return value.name().toLowerCase(Locale.ROOT); }

    @Override
    protected void init() {
        left = (width - WIDTH) / 2;
        top = (height - HEIGHT) / 2;
        int x = 8;
        for (Movement mode : Movement.values()) {
            int buttonWidth = mode == Movement.HOME ? 72 : 60;
            ButtonWidget button = button(x, 20, buttonWidth, label("movement." + key(mode)), () -> send(new Move(mode)));
            button.active = mode != view.movement() && !pending;
            x += buttonWidth + 3;
        }
        button(8, 42, WIDTH - 16, label("combat", label("combat." + key(view.combat()))), () -> {
            Combat[] modes = Combat.values();
            send(new Fight(modes[(view.combat().ordinal() + 1) % modes.length]));
        });
        button(8, 65, 84, label("set_home"), () -> send(Simple.SET_HOME));
        button(8, SAMPLE_Y - 1, 99, label(view.fetch() ? "fetch_on" : "fetch_off"), () -> send(new Fetch(!view.fetch())));
    }

    private ButtonWidget button(int x, int y, int w, Text label, Runnable action) {
        ButtonWidget button = ButtonWidget.builder(label, b -> action.run()).dimensions(left + x, top + y, w, 20).build();
        button.active = !pending;
        return addDrawableChild(button);
    }

    private void send(Command command) {
        if (pending || client == null) return;
        pending = true;
        FamiliarClient.execute(view.id(), command).whenComplete((result, error) -> client.execute(() -> {
            if (client.currentScreen != this) return;
            pending = false;
            if (error != null || result.view() == null) {
                if (client.player != null) client.player.sendMessage(label("status." + key(error == null ? result.status() : Status.UNAVAILABLE)), true);
                close();
                return;
            }
            view = result.view();
            if (command != Simple.INSPECT) {
                feedback = result.status() == Status.OK ? Text.empty() : label("status." + key(result.status()));
            }
            clearAndInit();
        }));
    }

    @Override public boolean shouldPause() { return false; }

    public void update(View state) {
        if (!view.id().equals(state.id())) return;
        boolean modesChanged = view.movement() != state.movement() || view.combat() != state.combat()
                || view.fetch() != state.fetch();
        view = state;
        if (modesChanged) clearAndInit();
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        renderBackground(ctx);
        ctx.drawNineSlicedTexture(PANEL, left, top, WIDTH, HEIGHT, 4, 248, 166, 0, 0);
        ctx.drawText(textRenderer, textRenderer.trimToWidth(view.name().getString(), WIDTH - 16),
                left + 8, top + 7, LABEL_COLOR, false);
        Text bed = label("no_home");
        if (view.home() != null) {
            BlockPos pos = view.home().getPos();
            bed = label("bed", pos.getX(), pos.getY(), pos.getZ());
        }
        int bedX = left + 98;
        int bedWidth = WIDTH - 106;
        String bedText = bed.getString();
        boolean clipped = textRenderer.getWidth(bedText) > bedWidth;
        if (clipped) bedText = textRenderer.trimToWidth(bedText, bedWidth - textRenderer.getWidth("…")) + "…";
        ctx.drawText(textRenderer, bedText, bedX, top + 71, LABEL_COLOR, false);

        boolean error = !feedback.getString().isEmpty();
        Text inventoryLabel = error ? feedback : client.player.getInventory().getDisplayName();
        int labelX = error ? 8 : INVENTORY_X + 1;
        UiText.draw(ctx, textRenderer, inventoryLabel, left + labelX, top + 116,
                WIDTH - labelX - 8, error ? 0xA02020 : LABEL_COLOR, false);
        super.render(ctx, mouseX, mouseY, delta);

        ItemStack hoveredStack = ItemStack.EMPTY;
        boolean hoveringSample = false;
        for (int i = 0; i < 3; i++) {
            ItemStack stack = i < view.items().size() ? Registries.ITEM.get(view.items().get(i)).getDefaultStack() : ItemStack.EMPTY;
            int x = sampleX(i), y = top + SAMPLE_Y;
            boolean hovered = inside(mouseX, mouseY, x, y);
            slot(ctx, x, y, stack, hovered);
            if (i == sample) ctx.drawTexture(WIDGETS, x - 3, y - 3, 0, 22, 24, 24);
            if (hovered) {
                hoveringSample = true;
                hoveredStack = stack;
            }
        }
        for (int i = 0; i < 36; i++) {
            int x = inventoryX(i), y = inventoryY(i);
            ItemStack stack = client.player.getInventory().getStack(i);
            boolean hovered = inside(mouseX, mouseY, x, y);
            slot(ctx, x, y, stack, hovered);
            if (hovered) hoveredStack = stack;
        }
        if (hoveringSample) {
            Text hint = label("samples_hint");
            List<Text> lines = hoveredStack.isEmpty() ? List.of(hint) : List.of(hoveredStack.getName(), hint);
            UiText.tooltip(ctx, textRenderer, lines, mouseX, mouseY);
        } else if (!hoveredStack.isEmpty()) {
            ctx.drawItemTooltip(textRenderer, hoveredStack, mouseX, mouseY);
        } else if (clipped && mouseX >= bedX && mouseX < bedX + bedWidth && mouseY >= top + 65 && mouseY < top + 85) {
            UiText.tooltip(ctx, textRenderer, bed, mouseX, mouseY);
        } else if (error && mouseX >= left + 8 && mouseX < left + WIDTH - 8 && mouseY >= top + 114 && mouseY < top + 127) {
            UiText.tooltip(ctx, textRenderer, feedback, mouseX, mouseY);
        }
    }

    private int sampleX(int i) { return left + 139 + i * 23; }
    private int inventoryX(int i) { return left + INVENTORY_X + (i % 9) * 18; }
    private int inventoryY(int i) { return top + (i < 9 ? 186 : 128 + (i / 9 - 1) * 18); }
    private static boolean inside(double mx, double my, int x, int y) {
        return mx >= x && mx < x + 18 && my >= y && my < y + 18;
    }

    private void slot(DrawContext ctx, int x, int y, ItemStack stack, boolean hovered) {
        ctx.drawTexture(CHEST, x, y, 7, 17, 18, 18);
        if (!stack.isEmpty()) {
            ctx.drawItem(stack, x + 1, y + 1);
            ctx.drawItemInSlot(textRenderer, stack, x + 1, y + 1);
        }
        if (hovered) HandledScreen.drawSlotHighlight(ctx, x + 1, y + 1, 0);
    }

    @Override
    public boolean keyPressed(int key, int scanCode, int modifiers) {
        if (client.options.inventoryKey.matchesKey(key, scanCode)) {
            close();
            return true;
        }
        return super.keyPressed(key, scanCode, modifiers);
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (pending) return true;
        for (int i = 0; i < 3; i++) {
            if (!inside(mx, my, sampleX(i), top + SAMPLE_Y)) continue;
            sample = i;
            if (button == 1 && i < view.items().size()) {
                List<Identifier> filters = new ArrayList<>(view.items());
                filters.remove(i);
                send(new Filter(filters));
            }
            return true;
        }
        for (int i = 0; button == 0 && i < 36; i++) {
            if (!inside(mx, my, inventoryX(i), inventoryY(i))) continue;
            ItemStack stack = client.player.getInventory().getStack(i);
            if (stack.isEmpty()) return true;
            Identifier id = Registries.ITEM.getId(stack.getItem());
            List<Identifier> filters = new ArrayList<>(view.items());
            if (filters.contains(id)) {
                sample = filters.indexOf(id);
            } else {
                int slot = Math.min(sample, filters.size());
                if (slot == filters.size()) filters.add(id); else filters.set(slot, id);
                sample = Math.min(2, slot + 1);
                send(new Filter(filters));
            }
            return true;
        }
        return super.mouseClicked(mx, my, button);
    }
}
