package net.jackcooper.shapeShifterCurseAddon.client.screen;

import net.jackcooper.shapeShifterCurseAddon.evolution.BoughTree;
import net.jackcooper.shapeShifterCurseAddon.evolution.EvolutionTalents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.jackcooper.shapeShifterCurseAddon.ability.bough.BrainFruitInteraction;
import net.jackcooper.shapeShifterCurseAddon.ability.bough.BrainFruitProjection;
import net.jackcooper.shapeShifterCurseAddon.client.SkillCooldownClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

public final class BrainFruitScreen extends Screen {
    private static final Identifier WINDOW = new Identifier("minecraft", "textures/gui/demo_background.png");
    private static final int PANEL_WIDTH = 212, PANEL_HEIGHT = 76;
    private final int fruitId;
    private boolean chosen;
    private ButtonWidget movement;
    private int displayedSeconds;

    public BrainFruitScreen(int fruitId) {
        super(Text.translatable("entity.ssc_addon.brain_fruit"));
        this.fruitId = fruitId;
    }

    @Override protected void init() {
        int x = (width - PANEL_WIDTH) / 2 + 8, y = (height - PANEL_HEIGHT) / 2 + 23;
        String[] actions = {"store", "recover", "rest", "move"};
        for (int i = 0; i < actions.length; i++) {
            String action = actions[i];
            var widget = addDrawableChild(ButtonWidget.builder(Text.translatable("brain_fruit.ssc_addon." + action), button -> {
                chosen = true;
                send(action);
                close();
            }).dimensions(x + i % 2 * 92, y + i / 2 * 24, i % 2 == 0 ? 88 : 104, 20).build());
            if (action.equals("move")) movement = widget;
        }
        displayedSeconds = -1;
        updateCooldown();
    }

    @Override public void tick() {
        super.tick();
        updateCooldown();
    }

    private void updateCooldown() {
        var state = SkillCooldownClient.get(BrainFruitProjection.MOVEMENT, true);
        int seconds = state == null ? 0 : (state.remainingNow(SkillCooldownClient.now()) + 19) / 20;
        if (client == null || !EvolutionTalents.isActive(client.player, BoughTree.SOUL)) seconds = -2;
        if (seconds == displayedSeconds) return;
        displayedSeconds = seconds;
        movement.active = seconds == 0;
        movement.setMessage(seconds < 0 ? Text.translatable("brain_fruit.ssc_addon.move_locked")
                : movement.active ? Text.translatable("brain_fruit.ssc_addon.move")
                : Text.translatable("brain_fruit.ssc_addon.move_cooldown", seconds));
    }

    private void send(String action) {
        var buf = PacketByteBufs.create();
        buf.writeVarInt(fruitId);
        buf.writeString(action);
        ClientPlayNetworking.send(BrainFruitInteraction.ACTION, buf);
    }

    @Override public void removed() {
        if (!chosen && client != null && client.getNetworkHandler() != null) send("close");
    }
    @Override public boolean shouldPause() { return false; }

    @Override public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        renderBackground(context);
        int x = (width - PANEL_WIDTH) / 2, y = (height - PANEL_HEIGHT) / 2;
        context.drawNineSlicedTexture(WINDOW, x, y, PANEL_WIDTH, PANEL_HEIGHT, 4, 248, 166, 0, 0);
        context.drawText(textRenderer, title, x + 8, y + 8, 0x404040, false);
        super.render(context, mouseX, mouseY, delta);
    }
}
