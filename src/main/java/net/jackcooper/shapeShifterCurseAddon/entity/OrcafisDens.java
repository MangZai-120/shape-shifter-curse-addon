package net.jackcooper.shapeShifterCurseAddon.entity;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.jackcooper.shapeShifterCurseAddon.forms.OrcafisBabyForm;
import net.jackcooper.shapeShifterCurseAddon.util.UuidStringList;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtList;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.PersistentState;
import net.minecraft.world.World;

/** The nest, not either loaded mob, owns the family. A child can die in another dimension. */
final class OrcafisDens extends PersistentState {
    private final Map<UUID, Den> nests = new HashMap<>();
    private final Map<UUID, Den> children = new HashMap<>();
    private final Map<UUID, Set<Den>> huntedMobs = new HashMap<>();
    private final Set<Den> awake = new HashSet<>();

    static OrcafisDens get(MinecraftServer server) {
        return server.getOverworld().getPersistentStateManager().getOrCreate(
                OrcafisDens::read, OrcafisDens::new, "ssc_addon_orcafis_families");
    }

    Den child(UUID id) { return children.get(id); }
    Den find(UUID id) { return nests.get(id); }

    Den mother(OrcafisEntity adult) {
        Den den = nests.get(adult.getUuid());
        if (den == null) {
            den = new Den(this, adult.getUuid(), UUID.randomUUID(), adult.getWorld().getRegistryKey(), adult.nest().home());
            // Both templates spawn the guardian facing the surveyed channel. Remember that
            // direction once, before she turns around to follow a calf or fight.
            if (Math.abs(den.home.getY() - adult.getWorld().getSeaLevel()) <= 2) {
                den.seaward = adult.getHorizontalFacing();
            }
            nests.put(den.id, den);
            markDirty();
        }
        return den;
    }

    void tick(MinecraftServer server) {
        // Only loaded families participate. A visit due while unloaded waits for the next visit to the nest.
        if (awake.isEmpty()) return;
        var iterator = awake.iterator();
        while (iterator.hasNext()) {
            Den den = iterator.next();
            if (den.mother == null && den.father == null && !den.waiting()) {
                iterator.remove();
                continue;
            }
            ServerWorld world = server.getWorld(den.dimension);
            if (world != null) OrcafisVoyage.tick(world, den);
        }
    }

    void wake(Den den) { awake.add(den); }

    void gone(UUID id) {
        Set<Den> families = huntedMobs.remove(id);
        if (families == null) return;
        for (Den den : families) {
            den.foes.remove(id);
            if (id.equals(den.attackedMother)) den.attackedMother = null;
            if (id.equals(den.attackedFather)) den.attackedFather = null;
        }
        markDirty();
    }

    private void link(Den den, UUID id) {
        Den previous = children.put(id, den);
        if (previous != null && previous != den) {
            if (previous.orphaned()) previous.formerCalves.add(id);
            previous.calves.remove(id);
            if (id.equals(previous.requester)) previous.finish();
        }
    }

    private static OrcafisDens read(NbtCompound nbt) {
        OrcafisDens state = new OrcafisDens();
        NbtList list = nbt.getList("Nests", NbtElement.COMPOUND_TYPE);
        for (int i = 0; i < list.size(); i++) {
            NbtCompound tag = list.getCompound(i);
            Identifier dimension = Identifier.tryParse(tag.getString("Dimension"));
            if (dimension == null || !tag.containsUuid("Mother") || !tag.containsUuid("Father")) continue;
            Den den = new Den(state, tag.getUuid("Mother"), tag.getUuid("Father"),
                    RegistryKey.of(RegistryKeys.WORLD, dimension), BlockPos.fromLong(tag.getLong("Home")));
            den.load(tag);
            state.nests.put(den.id, den);
            for (UUID child : den.calves.keySet()) state.link(den, child);
            if (den.waiting()) state.wake(den);
        }
        return state;
    }

    @Override public NbtCompound writeNbt(NbtCompound nbt) {
        NbtList list = new NbtList();
        for (Den den : nests.values()) list.add(den.save());
        nbt.put("Nests", list);
        return nbt;
    }

    enum Duty { REST, FISH, LESSON, ESCORT, HOMEWARD }

    static final class Calf {
        long meal = -1;
        int fishing;
        final List<ItemStack> catchOfDay = new ArrayList<>();

        NbtCompound save(UUID id) {
            NbtCompound tag = new NbtCompound();
            tag.putUuid("Child", id);
            tag.putLong("Meal", meal);
            tag.putInt("Fishing", fishing);
            if (!catchOfDay.isEmpty()) {
                NbtList stacks = new NbtList();
                for (ItemStack stack : catchOfDay) stacks.add(stack.writeNbt(new NbtCompound()));
                tag.put("Catch", stacks);
            }
            return tag;
        }

        void load(NbtCompound tag) {
            meal = tag.getLong("Meal");
            fishing = Math.max(0, Math.min(2400, tag.getInt("Fishing")));
            NbtList stacks = tag.getList("Catch", NbtElement.COMPOUND_TYPE);
            for (int i = 0; i < stacks.size(); i++) {
                ItemStack stack = ItemStack.fromNbt(stacks.getCompound(i));
                if (!stack.isEmpty()) catchOfDay.add(OrcafisProvisions.unclaimedFish(stack));
            }
        }
    }

    static final class Den {
        final OrcafisDens state;
        final UUID id, fatherId;
        final RegistryKey<World> dimension;
        final BlockPos home;
        Direction seaward;
        BlockPos basket, lastMother, lastFather;
        Vec3d fatherRest;
        final Map<UUID, Calf> calves = new LinkedHashMap<>();
        // Access to belongings left in the old nest must survive adoption into a new family.
        final Set<UUID> formerCalves = new HashSet<>();
        final Set<UUID> rejected = new HashSet<>();
        final Set<UUID> foes = new LinkedHashSet<>();
        final Set<UUID> playerFoes = new HashSet<>();
        final Map<UUID, Long> threats = new HashMap<>();
        UUID attackedMother, attackedFather;
        OrcafisEntity mother, father;
        boolean motherDead, fatherDead, reply, offshore = true;
        NbtCompound atSea, motherAtSea;
        long nextSeaSearch;
        long deliveryDay = -1, arrival, leaveAt, cryAt, roarAt;
        BlockPos rescueAt;
        Duty duty = Duty.REST;
        UUID requester;
        long requestAt;
        int lessonTicks;
        boolean returning;
        long nextBasketCheck, fatherTicketUntil, motherTicketUntil;

        Den(OrcafisDens state, UUID id, UUID fatherId, RegistryKey<World> dimension, BlockPos home) {
            this.state = state;
            this.id = id;
            this.fatherId = fatherId;
            this.dimension = dimension;
            this.home = home;
        }

        void dirty() { state.markDirty(); }
        // Membership survives a form change. Its privileges only apply to an actual calf.
        boolean isCalf(LivingEntity entity) {
            return entity instanceof PlayerEntity player && calves.containsKey(player.getUuid()) && OrcafisBabyForm.is(player);
        }

        boolean isCalf(MinecraftServer server, UUID player) {
            if (!calves.containsKey(player)) return false;
            ServerPlayerEntity online = server.getPlayerManager().getPlayer(player);
            return online != null && OrcafisBabyForm.is(online);
        }
        boolean orphaned() { return motherDead && fatherDead; }
        boolean waiting() {
            return motherAtSea != null || (!fatherDead && (arrival > 0 || motherDead && offshore))
                    || motherTicketUntil > 0;
        }

        void adopt(ServerPlayerEntity player) {
            UUID child = player.getUuid();
            if (calves.putIfAbsent(child, new Calf()) != null) return;
            state.link(this, child);
            if (deliveryDay < 0) schedule(player.getServerWorld());
            rejected.remove(child);
            dirty();
        }

        void schedule(ServerWorld world) {
            deliveryDay = day(world) + 3 + world.random.nextInt(3);
            dirty();
        }

        static long day(World world) { return world.getTimeOfDay() / 24000; }

        void assign(ServerPlayerEntity player, Duty task) {
            duty = task;
            requester = player.getUuid();
            requestAt = player.getWorld().getTime();
            returning = false;
            lessonTicks = 0;
            dirty();
        }

        void finish() {
            if (duty == Duty.HOMEWARD && mother != null) {
                OrcafisFamilyMenu.stopReturn(mother.getServer().getPlayerManager().getPlayer(requester));
            }
            duty = Duty.REST;
            requester = null;
            requestAt = 0;
            lessonTicks = 0;
            returning = false;
            dirty();
        }

        // A mob may unload while the parent is waiting for help. Track its identity until
        // the rescue ends or a real death/despawn eliminates this particular attacker.
        void awaitingRescue(boolean father, UUID mob) {
            UUID prior = father ? attackedFather : attackedMother;
            if (father) attackedFather = mob;
            else attackedMother = mob;
            if (mob != null) state.huntedMobs.computeIfAbsent(mob, k -> new HashSet<>()).add(this);
            if (prior != null && !prior.equals(attackedMother) && !prior.equals(attackedFather) && !foes.contains(prior)) {
                Set<Den> watching = state.huntedMobs.get(prior);
                if (watching != null && watching.remove(this) && watching.isEmpty()) state.huntedMobs.remove(prior);
            }
            if (prior != null || mob != null) dirty();
        }

        void enemy(UUID uuid, boolean player, ServerWorld world) {
            if (id.equals(uuid) || fatherId.equals(uuid)
                    || player && isCalf(world.getServer(), uuid)
                    || !foes.add(uuid)) return;
            if (player) playerFoes.add(uuid);
            else state.huntedMobs.computeIfAbsent(uuid, k -> new HashSet<>()).add(this);
            roarAt = world.getTime() + 60;
            dirty();
        }

        void settle(UUID id) {
            if (!playerFoes.remove(id)) return;
            foes.remove(id);
            threats.remove(id);
            dirty();
        }

        void load(NbtCompound tag) {
            Direction exit = Direction.byName(tag.getString("SeaExit"));
            if (exit != null && exit.getAxis().isHorizontal()) seaward = exit;
            motherDead = tag.getBoolean("MotherDead");
            fatherDead = tag.getBoolean("FatherDead");
            offshore = tag.getBoolean("Offshore");
            if (tag.contains("AtSea", NbtElement.COMPOUND_TYPE)) atSea = tag.getCompound("AtSea");
            if (!motherDead && tag.contains("MotherAtSea", NbtElement.COMPOUND_TYPE))
                motherAtSea = tag.getCompound("MotherAtSea");
            if (tag.contains("Basket")) basket = BlockPos.fromLong(tag.getLong("Basket"));
            if (tag.contains("MotherAt")) lastMother = BlockPos.fromLong(tag.getLong("MotherAt"));
            if (tag.contains("FatherAt")) lastFather = BlockPos.fromLong(tag.getLong("FatherAt"));
            deliveryDay = tag.getLong("DeliveryDay");
            arrival = tag.getLong("Arrival");
            leaveAt = tag.getLong("Leave");
            cryAt = tag.getLong("Cry");
            reply = tag.getBoolean("Reply");
            UuidStringList.read(tag, "FormerCalves", formerCalves);
            roarAt = tag.getLong("Roar");
            if (tag.contains("RescueAt")) rescueAt = BlockPos.fromLong(tag.getLong("RescueAt"));
            if (tag.containsUuid("AttackedMother")) awaitingRescue(false, tag.getUuid("AttackedMother"));
            if (tag.containsUuid("AttackedFather")) awaitingRescue(true, tag.getUuid("AttackedFather"));
            UuidStringList.read(tag, "Rejected", rejected);
            UuidStringList.read(tag, "Foes", foes);
            UuidStringList.read(tag, "Players", playerFoes);
            playerFoes.retainAll(foes);
            for (UUID foe : foes) {
                if (!playerFoes.contains(foe)) state.huntedMobs.computeIfAbsent(foe, k -> new HashSet<>()).add(this);
            }
            NbtList list = tag.getList("Children", NbtElement.COMPOUND_TYPE);
            for (int i = 0; i < list.size(); i++) {
                NbtCompound child = list.getCompound(i);
                if (!child.containsUuid("Child")) continue;
                Calf calf = new Calf();
                calf.load(child);
                calves.put(child.getUuid("Child"), calf);
            }
            if (tag.containsUuid("Requester") && calves.containsKey(tag.getUuid("Requester"))) {
                for (Duty value : Duty.values()) {
                    if (value == Duty.REST || value == Duty.HOMEWARD || !value.name().equals(tag.getString("Duty"))) continue;
                    duty = value;
                    requester = tag.getUuid("Requester");
                    requestAt = tag.getLong("RequestAt");
                    lessonTicks = tag.getInt("Lesson");
                    returning = tag.getBoolean("Returning");
                }
            }
        }

        NbtCompound save() {
            NbtCompound tag = new NbtCompound();
            tag.putUuid("Mother", id);
            tag.putUuid("Father", fatherId);
            tag.putString("Dimension", dimension.getValue().toString());
            tag.putLong("Home", home.asLong());
            if (seaward != null) tag.putString("SeaExit", seaward.asString());
            if (basket != null) tag.putLong("Basket", basket.asLong());
            BlockPos motherPos = mother != null ? mother.getBlockPos() : lastMother;
            BlockPos fatherPos = father != null ? father.getBlockPos() : lastFather;
            if (!motherDead && motherPos != null) tag.putLong("MotherAt", motherPos.asLong());
            if (!fatherDead && !offshore && fatherPos != null) tag.putLong("FatherAt", fatherPos.asLong());
            tag.putBoolean("MotherDead", motherDead);
            tag.putBoolean("FatherDead", fatherDead);
            tag.putBoolean("Offshore", offshore);
            if (atSea != null) tag.put("AtSea", atSea);
            if (motherAtSea != null) tag.put("MotherAtSea", motherAtSea);
            tag.putLong("DeliveryDay", deliveryDay);
            tag.putLong("Arrival", arrival);
            tag.putLong("Leave", leaveAt);
            tag.putLong("Cry", cryAt);
            if (reply) tag.putBoolean("Reply", true);
            if (!formerCalves.isEmpty()) UuidStringList.write(tag, "FormerCalves", formerCalves);
            tag.putLong("Roar", roarAt);
            if (rescueAt != null) tag.putLong("RescueAt", rescueAt.asLong());
            if (attackedMother != null) tag.putUuid("AttackedMother", attackedMother);
            if (attackedFather != null) tag.putUuid("AttackedFather", attackedFather);
            // Automatic movement is a live opt-in. Never resume it after reconnect or reload.
            if (requester != null && duty != Duty.HOMEWARD) {
                tag.putUuid("Requester", requester);
                tag.putString("Duty", duty.name());
                tag.putLong("RequestAt", requestAt);
                tag.putInt("Lesson", lessonTicks);
                tag.putBoolean("Returning", returning);
            }
            UuidStringList.write(tag, "Rejected", rejected);
            UuidStringList.write(tag, "Foes", foes);
            UuidStringList.write(tag, "Players", playerFoes);
            NbtList list = new NbtList();
            calves.forEach((id, child) -> list.add(child.save(id)));
            tag.put("Children", list);
            return tag;
        }
    }
}
