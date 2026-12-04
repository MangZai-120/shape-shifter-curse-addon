package net.jackcooper.shapeShifterCurseAddon.familiar;

import net.jackcooper.shapeShifterCurseAddon.entity.TamedFamiliarEntity;
import net.minecraft.text.Text;
import net.minecraft.item.Items;
import net.minecraft.registry.Registries;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.GlobalPos;
import org.jetbrains.annotations.Nullable;

import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/** Owner controls for the nearby familiar's management screen. */
public final class FamiliarSettings {
    public enum Movement { FOLLOW, HOME, STAY }
    public enum Combat { PASSIVE, GUARD, ASSIST, GUARD_AND_ASSIST, HOSTILES }
    public enum Posture { STANDING, SITTING, SLEEPING }
    public enum Status {
        OK, UNAVAILABLE, NOT_OWNER, NO_BED, HOME_MISSING, OTHER_DIMENSION, TOO_MANY_ITEMS, INVALID_ITEM
    }

    public sealed interface Command permits Simple, Move, Fight, Fetch, Filter {}
    public enum Simple implements Command { INSPECT, SET_HOME }
    public record Move(Movement mode) implements Command {
        public Move { Objects.requireNonNull(mode, "movement mode"); }
    }
    public record Fight(Combat mode) implements Command {
        public Fight { Objects.requireNonNull(mode, "combat mode"); }
    }
    public record Fetch(boolean enabled) implements Command {}
    public record Filter(List<Identifier> items) implements Command {
        public Filter { items = List.copyOf(items); }
    }

    public record View(UUID id, Text name, Movement movement, Combat combat, boolean fetch,
                       List<Identifier> items, @Nullable GlobalPos home) {}
    public record Result(Status status, @Nullable View view) {}

    private FamiliarSettings() {}

    static Result execute(ServerPlayerEntity owner, UUID familiarId, Command command) {
        Objects.requireNonNull(command, "familiar command");
        if (!(owner.getServerWorld().getEntity(familiarId) instanceof TamedFamiliarEntity fox)
                || owner.squaredDistanceTo(fox) > 64.0 || !fox.isAlive() || !owner.isAlive() || owner.isSpectator()) {
            return new Result(Status.UNAVAILABLE, null);
        }
        if (!fox.isPlayerOwned() || !owner.getUuid().equals(fox.getOwnerUuid())) {
            return new Result(Status.NOT_OWNER, null);
        }
        Status status = apply(owner, fox, command);
        return new Result(status, inspect(fox));
    }

    private static Status apply(ServerPlayerEntity owner, TamedFamiliarEntity fox, Command command) {
        FamiliarCompanion pet = fox.companion();
        if (command == Simple.INSPECT) return Status.OK;
        if (command == Simple.SET_HOME) {
            if (owner.getWorld() != fox.getWorld()) return Status.OTHER_DIMENSION;
            BlockPos bed = FamiliarHome.nearestBed(owner.getServerWorld(), owner.getBlockPos());
            if (bed == null) return Status.NO_BED;
            pet.bindHome(GlobalPos.create(owner.getWorld().getRegistryKey(), bed));
        } else if (command instanceof Move move) {
            if (move.mode() == Movement.HOME) {
                if (pet.home() == null) return Status.NO_BED;
                if (pet.home().getDimension() != fox.getWorld().getRegistryKey()) return Status.OTHER_DIMENSION;
                if (!FamiliarHome.loaded((ServerWorld)fox.getWorld(), pet.home().getPos())) return Status.UNAVAILABLE;
                if (!pet.hasBed()) return Status.HOME_MISSING;
            }
            fox.setMovement(move.mode());
        } else if (command instanceof Fight fight) {
            pet.setCombat(fight.mode());
        } else if (command instanceof Fetch fetch) {
            pet.setFetch(fetch.enabled());
        } else if (command instanceof Filter filter) {
            if (filter.items().size() > 3) return Status.TOO_MANY_ITEMS;
            if (new HashSet<>(filter.items()).size() != filter.items().size()
                    || filter.items().stream().anyMatch(id -> !Registries.ITEM.containsId(id) || Registries.ITEM.get(id) == Items.AIR)) {
                return Status.INVALID_ITEM;
            }
            pet.setItems(filter.items());
        }
        return Status.OK;
    }

    static View inspect(TamedFamiliarEntity fox) {
        FamiliarCompanion pet = fox.companion();
        Text name = fox.getCustomName();
        return new View(fox.getUuid(), name != null ? name : Text.translatable("familiar.ssc_addon.title"),
                pet.movement(), pet.combat(), pet.fetch(), pet.items(), pet.home());
    }
}
