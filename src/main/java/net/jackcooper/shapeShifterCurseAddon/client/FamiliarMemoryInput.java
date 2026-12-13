package net.jackcooper.shapeShifterCurseAddon.client;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.jackcooper.shapeShifterCurseAddon.ability.FamiliarMemorySkills;
import net.jackcooper.shapeShifterCurseAddon.network.SscAddonNetworking;
import net.jackcooper.shapeShifterCurseAddon.skill.FormSkillLoadout;
import net.jackcooper.shapeShifterCurseAddon.util.FormIdentifiers;
import net.jackcooper.shapeShifterCurseAddon.util.FormUtils;
import net.minecraft.util.Identifier;

final class FamiliarMemoryInput {
    private static final boolean[] down = new boolean[2];
    private static boolean mancianima;
    private FamiliarMemoryInput() {}

    static void register() {
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> { down[0] = false; down[1] = false; });
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (client.player == null) return;
            Identifier form = FormUtils.getCurrentFormId(client.player);
            boolean contract = FormIdentifiers.FAMILIAR_FOX_MANCIANIMA.equals(form);
            boolean supported = contract || form != null && FormSkillLoadout.familiar(form);
            if (!supported && !down[0] && !down[1]) return;
            if (mancianima != contract) {
                // A held foxfire key must be released before it changes meaning.
                if (!mancianima) {
                    for (int i = 0; i < down.length; i++) if (down[i]) send(i + 2, false);
                }
                mancianima = contract;
            }
            for (int i = 0; i < down.length; i++) {
                int slot = supported ? FormSkillLoadout.slotOf(client.player, form, i + 2) : -1;
                boolean pressed = slot >= 0 && SscAddonKeybindings.slotPressed(form.getPath(), slot == 0);
                if (pressed == down[i]) continue;
                down[i] = pressed;
                send(i + 2, pressed);
            }
        });
    }

    private static void send(int index, boolean pressed) {
        if (mancianima && !pressed) return;
        Identifier channel = mancianima ? SscAddonNetworking.PACKET_MANCIANIMA_MEMORY : FamiliarMemorySkills.INPUT;
        if (!ClientPlayNetworking.canSend(channel)) return;
        var packet = PacketByteBufs.create();
        packet.writeByte(index);
        if (!mancianima) packet.writeBoolean(pressed);
        ClientPlayNetworking.send(channel, packet);
    }
}
