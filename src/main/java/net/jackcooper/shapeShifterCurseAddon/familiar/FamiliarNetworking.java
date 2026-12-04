package net.jackcooper.shapeShifterCurseAddon.familiar;

import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.jackcooper.shapeShifterCurseAddon.entity.TamedFamiliarEntity;
import net.jackcooper.shapeShifterCurseAddon.familiar.FamiliarSettings.Combat;
import net.jackcooper.shapeShifterCurseAddon.familiar.FamiliarSettings.Command;
import net.jackcooper.shapeShifterCurseAddon.familiar.FamiliarSettings.Fetch;
import net.jackcooper.shapeShifterCurseAddon.familiar.FamiliarSettings.Fight;
import net.jackcooper.shapeShifterCurseAddon.familiar.FamiliarSettings.Filter;
import net.jackcooper.shapeShifterCurseAddon.familiar.FamiliarSettings.Move;
import net.jackcooper.shapeShifterCurseAddon.familiar.FamiliarSettings.Movement;
import net.jackcooper.shapeShifterCurseAddon.familiar.FamiliarSettings.Result;
import net.jackcooper.shapeShifterCurseAddon.familiar.FamiliarSettings.Simple;
import net.jackcooper.shapeShifterCurseAddon.familiar.FamiliarSettings.Status;
import net.jackcooper.shapeShifterCurseAddon.familiar.FamiliarSettings.View;
import net.jackcooper.shapeShifterCurseAddon.network.ServerPacketExecutor;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Identifier;

import java.util.ArrayList;
import java.util.UUID;

public final class FamiliarNetworking {
    public static final Identifier CONTROL = channel("control");
    public static final Identifier RESULT = channel("result");
    private enum Operation { INSPECT, SET_HOME, MOVE, FIGHT, FETCH, FILTER }
    private FamiliarNetworking() {}
    private static Identifier channel(String name) { return new Identifier("ssc_addon", "familiar/panel/" + name); }

    public static void register() {
        ServerPlayNetworking.registerGlobalReceiver(CONTROL, (server, player, handler, buf, sender) -> {
            if (buf.readableBytes() > 4096) return;
            int serial = buf.readVarInt();
            UUID pet = buf.readUuid();
            Command command = readCommand(buf);
            if (serial <= 0 || buf.isReadable()) return;
            ServerPacketExecutor.execute(server, player, handler, () ->
                    send(player, serial, FamiliarSettings.execute(player, pet, command)));
        });
    }

    public static void open(ServerPlayerEntity owner, TamedFamiliarEntity fox) {
        if (ServerPlayNetworking.canSend(owner, RESULT)) send(owner, 0, FamiliarSettings.execute(owner, fox.getUuid(), Simple.INSPECT));
    }

    static void refresh(TamedFamiliarEntity fox) {
        if (fox.getWorld().getPlayerByUuid(fox.getOwnerUuid()) instanceof ServerPlayerEntity player
                && player.squaredDistanceTo(fox) <= 64.0 && ServerPlayNetworking.canSend(player, RESULT)) {
            send(player, -1, new Result(Status.OK, FamiliarSettings.inspect(fox)));
        }
    }

    private static void send(ServerPlayerEntity owner, int serial, Result response) {
        PacketByteBuf out = PacketByteBufs.create();
        out.writeVarInt(serial);
        out.writeEnumConstant(response.status());
        out.writeNullable(response.view(), FamiliarNetworking::writeView);
        ServerPlayNetworking.send(owner, RESULT, out);
    }

    public static void writeCommand(PacketByteBuf out, Command command) {
        if (command instanceof Simple simple) {
            out.writeEnumConstant(Operation.valueOf(simple.name()));
        } else if (command instanceof Move move) {
            out.writeEnumConstant(Operation.MOVE);
            out.writeEnumConstant(move.mode());
        } else if (command instanceof Fight fight) {
            out.writeEnumConstant(Operation.FIGHT);
            out.writeEnumConstant(fight.mode());
        } else if (command instanceof Fetch fetch) {
            out.writeEnumConstant(Operation.FETCH);
            out.writeBoolean(fetch.enabled());
        } else if (command instanceof Filter filter) {
            out.writeEnumConstant(Operation.FILTER);
            out.writeCollection(filter.items(), PacketByteBuf::writeIdentifier);
        }
    }

    private static Command readCommand(PacketByteBuf in) {
        return switch (in.readEnumConstant(Operation.class)) {
            case INSPECT -> Simple.INSPECT;
            case SET_HOME -> Simple.SET_HOME;
            case MOVE -> new Move(in.readEnumConstant(Movement.class));
            case FIGHT -> new Fight(in.readEnumConstant(Combat.class));
            case FETCH -> new Fetch(in.readBoolean());
            case FILTER -> new Filter(in.readCollection(PacketByteBuf.getMaxValidator(ArrayList::new, 3), PacketByteBuf::readIdentifier));
        };
    }

    private static void writeView(PacketByteBuf out, View view) {
        out.writeUuid(view.id());
        out.writeText(view.name());
        out.writeEnumConstant(view.movement());
        out.writeEnumConstant(view.combat());
        out.writeBoolean(view.fetch());
        out.writeCollection(view.items(), PacketByteBuf::writeIdentifier);
        out.writeNullable(view.home(), PacketByteBuf::writeGlobalPos);
    }

    public static View readView(PacketByteBuf in) {
        return new View(in.readUuid(), in.readText(), in.readEnumConstant(Movement.class), in.readEnumConstant(Combat.class),
                in.readBoolean(), in.readCollection(PacketByteBuf.getMaxValidator(ArrayList::new, 3), PacketByteBuf::readIdentifier),
                in.readNullable(PacketByteBuf::readGlobalPos));
    }
}
