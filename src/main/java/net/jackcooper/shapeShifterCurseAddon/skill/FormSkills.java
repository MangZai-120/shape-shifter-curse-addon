package net.jackcooper.shapeShifterCurseAddon.skill;

import dev.onyxstudios.cca.api.v3.component.ComponentKey;
import dev.onyxstudios.cca.api.v3.component.ComponentRegistry;
import dev.onyxstudios.cca.api.v3.entity.EntityComponentFactoryRegistry;
import dev.onyxstudios.cca.api.v3.entity.EntityComponentInitializer;
import dev.onyxstudios.cca.api.v3.entity.RespawnCopyStrategy;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.fabric.api.screenhandler.v1.ExtendedScreenHandlerFactory;
import net.fabricmc.fabric.api.screenhandler.v1.ExtendedScreenHandlerType;
import net.jackcooper.shapeShifterCurseAddon.util.FormIdMigration;
import net.jackcooper.shapeShifterCurseAddon.util.FormUtils;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.screen.ScreenHandlerType;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

public final class FormSkills implements EntityComponentInitializer {
    public static final Identifier ID = new Identifier("ssc_addon", "form_skills");
    public static final ComponentKey<FormSkillLoadout> LOADOUT = ComponentRegistry.getOrCreate(ID, FormSkillLoadout.class);
    public static final ScreenHandlerType<FormSkillsHandler> SCREEN = new ExtendedScreenHandlerType<>(
            (syncId, inventory, buf) -> new FormSkillsHandler(syncId, inventory.player, buf.readNullable(PacketByteBuf::readIdentifier)));

    @Override
    public void registerEntityComponentFactories(EntityComponentFactoryRegistry registry) {
        registry.registerForPlayers(LOADOUT, FormSkillLoadout::new, RespawnCopyStrategy.ALWAYS_COPY);
    }

    public static void register() {
        Registry.register(Registries.SCREEN_HANDLER, ID, SCREEN);
        ServerPlayNetworking.registerGlobalReceiver(ID, (server, player, handler, buf, sender) -> {
            if (buf.isReadable()) return;
            server.execute(() -> {
                if (!player.isAlive() || player.currentScreenHandler != player.playerScreenHandler) return;
                Identifier form = FormIdMigration.canonical(FormUtils.getCurrentFormId(player));
                player.openHandledScreen(new ExtendedScreenHandlerFactory() {
                    @Override public Text getDisplayName() { return Text.translatable("gui.ssc_addon.form_skills.title"); }
                    @Override public FormSkillsHandler createMenu(int syncId, PlayerInventory inv, PlayerEntity actor) {
                        return new FormSkillsHandler(syncId, actor, form);
                    }
                    @Override public void writeScreenOpeningData(ServerPlayerEntity actor, PacketByteBuf data) {
                        data.writeNullable(form, PacketByteBuf::writeIdentifier);
                    }
                });
            });
        });
    }
}
