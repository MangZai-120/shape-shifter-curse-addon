package net.jackcooper.shapeShifterCurseAddon.client.screen;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.jackcooper.shapeShifterCurseAddon.entity.OrcafisEntity;
import net.jackcooper.shapeShifterCurseAddon.entity.OrcafisFamilyMenu;
import net.jackcooper.shapeShifterCurseAddon.entity.OrcafisFamilyMenu.Action;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.tooltip.Tooltip;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import org.jetbrains.annotations.Nullable;

public final class OrcafisFamilyScreen extends Screen {
    private static final Identifier WINDOW = new Identifier("minecraft", "textures/gui/demo_background.png");
    private static final int WIDTH = 236;
    private final int adultId, flags, fish, panelHeight;
    private final Text supplies;

    private OrcafisFamilyScreen(int adultId, int flags, int fish) {
        super(label((flags & OrcafisFamilyMenu.FATHER) != 0 ? "father"
                : (flags & OrcafisFamilyMenu.ADOPTION) != 0 ? "guardian" : "mother"));
        this.adultId = adultId;
        this.flags = flags;
        this.fish = fish;
        boolean single = has(OrcafisFamilyMenu.ADOPTION | OrcafisFamilyMenu.RESCUE);
        panelHeight = single ? 52 : has(OrcafisFamilyMenu.AT_SEA) ? 100 : 76;
        supplies = label(single ? "cost" : "fish", fish);
    }

    public static void register() {
        ClientPlayNetworking.registerGlobalReceiver(OrcafisFamilyMenu.MENU, (client, handler, buf, sender) -> {
            if (buf.readableBytes() != 10) return;
            int id = buf.readInt();
            int flags = buf.readUnsignedShort();
            int fish = buf.readInt();
            client.execute(() -> {
                if (client.getNetworkHandler() == handler && client.world != null
                        && client.world.getEntityById(id) instanceof OrcafisEntity adult && adult.isAlive()) {
                    client.setScreen(new OrcafisFamilyScreen(id, flags, fish));
                }
            });
        });
    }

    private static Text label(String key, Object... args) {
        return Text.translatable("orcafis_family.ssc_addon." + key, args);
    }

    private boolean has(int mask) { return (flags & mask) != 0; }

    @Override protected void init() {
        int x = (width - WIDTH) / 2 + 8, y = (height - panelHeight) / 2 + 23;
        if (has(OrcafisFamilyMenu.ADOPTION | OrcafisFamilyMenu.RESCUE)) {
            boolean adopt = has(OrcafisFamilyMenu.ADOPTION);
            String text = adopt ? "adopt" : has(OrcafisFamilyMenu.FATHER) ? "save_father" : "save_mother";
            button(x, y, WIDTH - 16, adopt ? Action.ADOPT : Action.RESCUE, text,
                    fish < 8 ? "need_eight" : null, adopt ? "adopt_hint" : "rescue_hint");
            return;
        }
        boolean away = has(OrcafisFamilyMenu.AWAY), grown = has(OrcafisFamilyMenu.GROWN);
        String busy = has(OrcafisFamilyMenu.BROODING) ? "brooding" : has(OrcafisFamilyMenu.BUSY) ? "busy" : null;
        button(x, y, 108, Action.FOOD, grown ? "hunt" : "food",
                has(OrcafisFamilyMenu.FED_TODAY) ? "tomorrow" : away ? "busy" : busy,
                grown ? "hunt_hint" : "food_hint");
        button(x + 112, y, 108, away ? Action.HOME : Action.PROTECT, away ? "home" : "protect",
                away ? null : busy, away ? "home_hint" : "protect_hint");
        button(x, y + 24, WIDTH - 16, Action.FEED, "feed",
                has(OrcafisFamilyMenu.FULL_HEALTH) ? "healthy" : fish < 1 ? "need_one" : null, "feed_hint");
        if (has(OrcafisFamilyMenu.AT_SEA)) {
            button(x, y + 48, WIDTH - 16, Action.TOGETHER, "together", null, "together_hint");
        }
    }

    private void button(int x, int y, int w, Action action, String text, @Nullable String blocked, String hint) {
        ButtonWidget button = addDrawableChild(ButtonWidget.builder(label(text), ignored -> {
            var buf = PacketByteBufs.create();
            buf.writeInt(adultId);
            buf.writeByte(action.ordinal());
            ClientPlayNetworking.send(OrcafisFamilyMenu.ACTION, buf);
            close();
        }).dimensions(x, y, w, 20).build());
        button.active = blocked == null;
        Text description = action == Action.TOGETHER
                ? label(hint, client.options.sneakKey.getBoundKeyLocalizedText())
                : label(blocked == null ? hint : blocked);
        button.setTooltip(Tooltip.of(description));
    }

    @Override public void tick() {
        if (client.world == null || client.player == null || !client.player.isAlive()
                || !(client.world.getEntityById(adultId) instanceof OrcafisEntity adult) || !adult.isAlive()) close();
    }

    @Override public boolean shouldPause() { return false; }

    @Override public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        renderBackground(context);
        int x = (width - WIDTH) / 2, y = (height - panelHeight) / 2;
        context.drawNineSlicedTexture(WINDOW, x, y, WIDTH, panelHeight, 4, 248, 166, 0, 0);
        context.drawText(textRenderer, title, x + 8, y + 8, 0x404040, false);
        context.drawText(textRenderer, supplies, x + WIDTH - 8 - textRenderer.getWidth(supplies),
                y + 8, 0x37585E, false);
        super.render(context, mouseX, mouseY, delta);
    }
}
