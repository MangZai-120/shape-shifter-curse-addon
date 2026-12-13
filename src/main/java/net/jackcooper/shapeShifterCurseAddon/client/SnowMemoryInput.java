package net.jackcooper.shapeShifterCurseAddon.client;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.jackcooper.shapeShifterCurseAddon.ability.snowfox.SnowMemorySkills;
import net.jackcooper.shapeShifterCurseAddon.skill.FormSkillLoadout;
import net.jackcooper.shapeShifterCurseAddon.util.FormIdentifiers;
import net.jackcooper.shapeShifterCurseAddon.util.FormUtils;

final class SnowMemoryInput {
    private static final boolean[] pressed = new boolean[2];
    private static int breathSlot = -1;

    private SnowMemoryInput() {}

    static void register() {
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> reset());
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            var player = client.player;
            var form = FormIdentifiers.SNOW_FOX_SP;
            if (player == null || !FormUtils.isSnowFoxSP(player)) {
                reset();
                return;
            }
            boolean ranged = FormSkillLoadout.snowRanged(player);
            boolean switching = player.isSneaking() || client.options.sneakKey.isPressed();
            // Track physical slots so a held switch key cannot fire a newly selected skill.
            for (int slot = 0; slot < 2; slot++) {
                boolean down = SscAddonKeybindings.slotPressed(form.getPath(), slot == 0);
                if (breathSlot == slot && (!down || ranged || switching)) {
                    send(SnowMemorySkills.STOP_BREATH);
                    breathSlot = -1;
                }
                boolean start = down && !pressed[slot];
                pressed[slot] = down;
                if (!start || switching) continue;
                for (int index = 2; index <= 3; index++) {
                    if (FormSkillLoadout.slotOf(player, form, index, ranged) != slot) continue;
                    send(index + (ranged ? FormSkillLoadout.RANGED_START : 0));
                    if (!ranged && index == 3) breathSlot = slot;
                    break;
                }
            }
        });
    }

    private static void send(int action) {
        if (!ClientPlayNetworking.canSend(SnowMemorySkills.INPUT)) return;
        var buf = PacketByteBufs.create();
        buf.writeByte(action);
        ClientPlayNetworking.send(SnowMemorySkills.INPUT, buf);
    }

    private static void reset() {
        pressed[0] = pressed[1] = false;
        breathSlot = -1;
    }
}
