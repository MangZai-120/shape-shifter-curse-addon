package net.jackcooper.shapeShifterCurseAddon.client;

import net.jackcooper.shapeShifterCurseAddon.ability.BatSkills;
import net.jackcooper.shapeShifterCurseAddon.ability.SandSkills;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.jackcooper.shapeShifterCurseAddon.SscAddon;
import net.jackcooper.shapeShifterCurseAddon.ability.NovaRescue;
import net.jackcooper.shapeShifterCurseAddon.ability.PrismSkills;
import net.jackcooper.shapeShifterCurseAddon.ability.TideSkills;
import net.jackcooper.shapeShifterCurseAddon.ability.WindFields;
import net.jackcooper.shapeShifterCurseAddon.client.renderer.PrismClient;
import net.jackcooper.shapeShifterCurseAddon.skill.FormSkillLoadout;
import net.jackcooper.shapeShifterCurseAddon.network.SscAddonNetworking;
import net.jackcooper.shapeShifterCurseAddon.util.AbilityUseGuard;
import net.jackcooper.shapeShifterCurseAddon.util.FormIdentifiers;
import net.jackcooper.shapeShifterCurseAddon.util.FormUtils;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.util.Identifier;

final class SlotMemoryInput {
    private static final boolean[] DOWN = new boolean[2];
    private static final int[] aimSlot = {-1, -1};
    private static ClientPlayerEntity aimingPlayer;
    private static Identifier aimingForm;

    private SlotMemoryInput() {}

    static void register() {
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> reset());
        ClientTickEvents.END_CLIENT_TICK.register(SlotMemoryInput::input);
    }

    private static void reset() {
        DOWN[0] = DOWN[1] = false;
        aimSlot[0] = aimSlot[1] = -1;
        aimingPlayer = null;
        aimingForm = null;
        PrismClient.clearPreview();
    }

    private static void input(MinecraftClient mc) {
        Identifier id = mc.player == null ? null : FormUtils.getCurrentFormId(mc.player);
        if (aimingPlayer != null && (mc.player != aimingPlayer || !aimingForm.equals(id))) reset();
        Identifier channel;
        if (FormIdentifiers.OCELOT_SP.equals(id)) channel = WindFields.INPUT;
        else if (FormIdentifiers.OCELOT_NOVA.equals(id)) channel = NovaRescue.INPUT;
        else if (FormIdentifiers.GOLDEN_SANDSTORM_SP.equals(id)) channel = SandSkills.INPUT;
        else if (FormIdentifiers.SPIDER_SALTICIDAE.equals(id)) channel = SscAddonNetworking.SALTICIDAE_INPUT;
        else if (FormIdentifiers.BAT_DESMODUS.equals(id)) channel = BatSkills.INPUT;
        else if (FormIdentifiers.AXOLOTL_SP.equals(id)) channel = TideSkills.INPUT;
        else if (FormIdentifiers.AXOLOTL_FLUORESCENT.equals(id) || FormIdentifiers.AXOLOTL_ALING.equals(id)) channel = PrismSkills.INPUT;
        else {
            DOWN[0] = DOWN[1] = false;
            return;
        }
        boolean prism = PrismSkills.INPUT.equals(channel);
        if (prism) {
            aimingPlayer = mc.player;
            aimingForm = id;
            // 打开界面和被控制都会让 slotPressed 返回 false，不能当成主动松键。
            if (mc.world == null || mc.currentScreen != null || !mc.isWindowFocused()
                    || !mc.player.isAlive() || mc.player.isSpectator() || AbilityUseGuard.blocked(mc.player)
                    || mc.player.hasStatusEffect(SscAddon.PURIFIED)) {
                aimSlot[0] = aimSlot[1] = -1;
                PrismClient.clearPreview();
                return;
            }
        }
        for (int i = 0; i < 2; i++) {
            int slot = FormSkillLoadout.slotOf(mc.player, id, i + 2);
            boolean pressed = slot >= 0 && (FormIdentifiers.AXOLOTL_SP.equals(id)
                    ? AxolotlSecondaryInput.skillPressed(slot)
                    : SscAddonKeybindings.slotPressed(id.getPath(), slot == 0));
            boolean trigger = prism ? prismInput(mc, i, slot, pressed) : pressed && !DOWN[i];
            if (trigger && ClientPlayNetworking.canSend(channel)) {
                var buf = PacketByteBufs.create();
                buf.writeByte(i + 2);
                ClientPlayNetworking.send(channel, buf);
            }
            DOWN[i] = pressed;
        }
        if (prism) PrismClient.preview(mc.player, aimSlot[0] >= 0, aimSlot[1] >= 0);
    }

    private static boolean prismInput(MinecraftClient mc, int i, int slot, boolean pressed) {
        if (slot != aimSlot[i]) aimSlot[i] = -1;
        if (pressed == DOWN[i]) return false;
        boolean placed = i == 0 && PrismClient.hasPearl(mc.player);
        if (pressed) {
            // 场上已有折光珠时，点按直接定向或独立发射，松键不再推进一步。
            if (placed) return true;
            var cd = SkillCooldownClient.get(i == 0 ? PrismSkills.PRISM : PrismSkills.JUMP);
            if (cd == null || cd.remainingNow(mc.world.getTime()) == 0) aimSlot[i] = slot;
            return false;
        }
        boolean release = aimSlot[i] >= 0 && !placed;
        aimSlot[i] = -1;
        return release;
    }
}
