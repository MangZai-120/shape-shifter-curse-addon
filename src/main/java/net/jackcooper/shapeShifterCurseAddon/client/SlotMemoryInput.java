package net.jackcooper.shapeShifterCurseAddon.client;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.jackcooper.shapeShifterCurseAddon.ability.TideSkills;
import net.jackcooper.shapeShifterCurseAddon.ability.NovaRescue;
import net.jackcooper.shapeShifterCurseAddon.ability.WindFields;
import net.jackcooper.shapeShifterCurseAddon.skill.FormSkillLoadout;
import net.jackcooper.shapeShifterCurseAddon.util.FormIdentifiers;
import net.jackcooper.shapeShifterCurseAddon.util.FormUtils;
import net.minecraft.client.MinecraftClient;
import net.minecraft.util.Identifier;

final class SlotMemoryInput {
    private static final boolean[] DOWN = new boolean[2];

    private SlotMemoryInput() {}

    static void register() {
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> DOWN[0] = DOWN[1] = false);
        ClientTickEvents.END_CLIENT_TICK.register(SlotMemoryInput::input);
    }

    private static void input(MinecraftClient mc) {
        Identifier id = mc.player == null ? null : FormUtils.getCurrentFormId(mc.player);
        Identifier channel;
        if (FormIdentifiers.OCELOT_SP.equals(id)) channel = WindFields.INPUT;
        else if (FormIdentifiers.OCELOT_NOVA.equals(id)) channel = NovaRescue.INPUT;
        else if (FormIdentifiers.AXOLOTL_SP.equals(id)) channel = TideSkills.INPUT;
        else {
            DOWN[0] = DOWN[1] = false;
            return;
        }
        for (int i = 0; i < 2; i++) {
            int slot = FormSkillLoadout.slotOf(mc.player, id, i + 2);
            boolean pressed = slot >= 0 && (FormIdentifiers.AXOLOTL_SP.equals(id)
                    ? AxolotlSecondaryInput.skillPressed(slot)
                    : SscAddonKeybindings.slotPressed(id.getPath(), slot == 0));
            if (pressed && !DOWN[i] && ClientPlayNetworking.canSend(channel)) {
                var buf = PacketByteBufs.create();
                buf.writeByte(i + 2);
                ClientPlayNetworking.send(channel, buf);
            }
            DOWN[i] = pressed;
        }
    }
}
