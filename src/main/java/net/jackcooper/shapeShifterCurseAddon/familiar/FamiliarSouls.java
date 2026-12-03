package net.jackcooper.shapeShifterCurseAddon.familiar;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.jackcooper.shapeShifterCurseAddon.SscAddon;
import net.jackcooper.shapeShifterCurseAddon.entity.FamiliarSoulEntity;
import net.jackcooper.shapeShifterCurseAddon.entity.WitchFamiliarEntity;
import net.jackcooper.shapeShifterCurseAddon.familiar.FamiliarSoul.Phase;
import net.jackcooper.shapeShifterCurseAddon.item.RegAddonItems;
import net.minecraft.entity.ItemEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ItemUsage;
import net.minecraft.item.Items;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtList;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.util.math.GlobalPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.PersistentState;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

public final class FamiliarSouls extends PersistentState {
    private final Map<UUID, FamiliarSoul> souls = new HashMap<>();
    private final Set<UUID> active = new HashSet<>();
    private final Map<UUID, FamiliarSoulSearch> searches = new LinkedHashMap<>();

    public static FamiliarSouls get(ServerWorld world) {
        return world.getServer().getOverworld().getPersistentStateManager().getOrCreate(
                FamiliarSouls::read, FamiliarSouls::new, "ssc_addon_familiar_souls");
    }

    public static boolean safeForFamiliar(ServerWorld world, WitchFamiliarEntity fox) {
        BlockPos support = BlockPos.ofFloored(fox.getX(), fox.getY() - 0.05, fox.getZ());
        return !fox.isTouchingWater() && !fox.isInLava() && !FamiliarSoulSearch.hazard(world.getBlockState(support))
                && !FamiliarSoulSearch.hazard(world.getBlockState(fox.getBlockPos()));
    }

    public static void register() {
        ServerEntityEvents.ENTITY_UNLOAD.register((entity, world) -> {
            if (entity instanceof ItemEntity item && item.getStack().isOf(RegAddonItems.FAMILIAR_SOUL)) {
                FamiliarSouls state = get(world);
                if (item.getItemAge() >= 6000) {
                    FamiliarSoul abandoned = state.souls.get(FamiliarSoul.id(item.getStack()));
                    if (abandoned != null && abandoned.phase == Phase.DROPPED) {
                        state.souls.remove(abandoned.id);
                        state.markDirty();
                    }
                }
            }
        });
        ServerTickEvents.END_SERVER_TICK.register(server -> get(server.getOverworld()).tick(server));
    }

    public void died(WitchFamiliarEntity fox, ServerWorld world, @Nullable BlockPos lastSafe) {
        BlockPos death = fox.getBlockPos();
        boolean voidDeath = death.getY() < world.getBottomY();
        boolean returning = voidDeath || fox.isInLava() || world.getStatesInBoxIfLoaded(fox.getBoundingBox()).anyMatch(FamiliarSoulSearch::destroysItem)
                || FamiliarSoulSearch.destroysItem(world.getBlockState(death.down()));
        BlockPos center = voidDeath && lastSafe != null ? lastSafe : death;
        if (center.getY() < world.getBottomY()) center = center.withY(world.getBottomY() + 1);
        FamiliarSoul soul = FamiliarSoul.from(fox, GlobalPos.create(world.getRegistryKey(), center), returning);
        souls.put(soul.id, soul);
        if (returning) active.add(soul.id);
        else drop(world, fox.getPos(), soul);
        markDirty();
    }

    private static void drop(ServerWorld world, Vec3d at, FamiliarSoul soul) {
        ItemEntity item = new ItemEntity(world, at.x, at.y + 0.12, at.z, soul.item(RegAddonItems.FAMILIAR_SOUL));
        item.setToDefaultPickupDelay();
        world.spawnEntity(item);
    }

    public boolean activate(ServerPlayerEntity player, ItemStack compass) {
        FamiliarSoul soul = souls.get(FamiliarSoul.id(compass));
        if (soul == null || !soul.owner.equals(player.getUuid()) || player.isSpectator()
                || player.getWorld().getRegistryKey() != soul.origin.getDimension()) return false;
        if (soul.phase != Phase.DROPPED && soul.phase != Phase.SEEKING) return false;
        if (soul.target != null) {
            point(compass, soul);
            return true;
        }
        searches.computeIfAbsent(soul.id, key -> new FamiliarSoulSearch(player.getServerWorld(), soul.origin.getPos(),
                player.getBlockPos(), key.getLeastSignificantBits()));
        return true;
    }

    private static void point(ItemStack compass, FamiliarSoul soul) {
        if (compass.getSubNbt("SoulTarget") == null && soul.target != null) {
            compass.setSubNbt("SoulTarget", FamiliarSoul.position(GlobalPos.create(soul.origin.getDimension(), soul.target)));
        }
    }

    public void updateCompass(ItemStack compass, ServerPlayerEntity holder) {
        UUID id = FamiliarSoul.id(compass);
        if (id == null) return;
        FamiliarSoul soul = souls.get(id);
        if (soul == null || soul.phase == Phase.BOTTLED || soul.phase == Phase.NESTED) {
            replaceCompasses(holder, id);
        } else if (soul.phase == Phase.SEEKING && soul.owner.equals(holder.getUuid())) {
            point(compass, soul);
        }
    }

    private static void replaceCompasses(ServerPlayerEntity player, UUID id) {
        for (int slot = 0; slot < player.getInventory().size(); slot++) {
            ItemStack item = player.getInventory().getStack(slot);
            if (item.isOf(RegAddonItems.SOUL_COMPASS) && id.equals(FamiliarSoul.id(item))) {
                player.getInventory().setStack(slot, Items.COMPASS.getDefaultStack());
            }
        }
    }

    private void advanceSearch(MinecraftServer server) {
        if (searches.isEmpty()) return;
        var iterator = searches.entrySet().iterator();
        var entry = iterator.next();
        FamiliarSoul soul = souls.get(entry.getKey());
        FamiliarSoulSearch search = entry.getValue();
        iterator.remove();
        if (soul == null || soul.phase != Phase.DROPPED) return;
        ServerWorld world = server.getWorld(soul.origin.getDimension());
        if (world == null) return;
        search.advance(world);
        if (!search.finished) {
            searches.put(soul.id, search);
        } else if (search.result != null) {
            soul.target = search.result;
            soul.phase = Phase.SEEKING;
            active.add(soul.id);
            markDirty();
        }
    }

    private void tick(MinecraftServer server) {
        advanceSearch(server);
        if (server.getTicks() % 10 != 0) return;
        for (UUID id : active) {
            FamiliarSoul soul = souls.get(id);
            ServerPlayerEntity owner = server.getPlayerManager().getPlayer(soul.owner);
            if (owner == null || !owner.isAlive() || owner.isSpectator()) continue;
            ServerWorld world = owner.getServerWorld();
            if (soul.phase == Phase.RETURNING) {
                Vec3d landing = landing(owner);
                if (landing == null || soul.flight != null && world.getEntity(soul.flight) != null) continue;
                Vec3d origin = Vec3d.ofCenter(soul.origin.getPos());
                if (soul.origin.getDimension() != world.getRegistryKey() || origin.squaredDistanceTo(landing) > 48 * 48
                        || origin.y < world.getBottomY() + 1 || !world.isChunkLoaded(soul.origin.getPos().getX() >> 4, soul.origin.getPos().getZ() >> 4)) {
                    origin = landing.add(Vec3d.fromPolar(0, owner.getYaw()).multiply(10)).add(0, 2.5, 0);
                }
                FamiliarSoulEntity flight = new FamiliarSoulEntity(SscAddon.FAMILIAR_SOUL_ENTITY, world);
                flight.start(soul.id, soul.owner, origin, true);
                soul.flight = flight.getUuid();
                if (!world.spawnEntity(flight)) soul.flight = null;
                markDirty();
            } else if (soul.target != null && world.getRegistryKey() == soul.origin.getDimension()
                    && soul.target.isWithinDistance(owner.getPos(), 28) && world.shouldTickEntity(soul.target)
                    && world.isChunkLoaded(ChunkPos.toLong(soul.target)) && world.getEntity(soul.id) == null
                    && FamiliarSoulSearch.safeLoadedTarget(world, soul.target)) {
                FamiliarSoulEntity spirit = new FamiliarSoulEntity(SscAddon.FAMILIAR_SOUL_ENTITY, world);
                spirit.setUuid(soul.id);
                spirit.start(soul.id, soul.owner, Vec3d.ofBottomCenter(soul.target).add(0, 0.55, 0), false);
                world.spawnEntity(spirit);
            }
        }
    }

    @Nullable public static Vec3d landing(ServerPlayerEntity owner) {
        if (!owner.isOnGround() || owner.isInLava() || !owner.isAlive()) return null;
        ServerWorld world = owner.getServerWorld();
        Vec3d front = owner.getPos().add(Vec3d.fromPolar(0, owner.getYaw()).multiply(1.55));
        BlockPos base = BlockPos.ofFloored(front);
        for (int dy : new int[]{0, -1, 1, -2}) {
            BlockPos pos = base.up(dy);
            if (world.getWorldBorder().contains(pos) && FamiliarSoulSearch.safe(world, pos)) return Vec3d.ofBottomCenter(pos);
        }
        return FamiliarSoulSearch.safe(world, owner.getBlockPos()) ? owner.getPos() : null;
    }

    public boolean currentEntity(UUID id, UUID entity, boolean flying, ServerWorld world) {
        FamiliarSoul soul = souls.get(id);
        return soul != null && (flying ? soul.phase == Phase.RETURNING && entity.equals(soul.flight)
                : soul.phase == Phase.SEEKING && soul.origin.getDimension() == world.getRegistryKey() && entity.equals(soul.id));
    }

    public void finishFlight(ServerWorld world, UUID id, UUID entity, Vec3d landing) {
        if (!currentEntity(id, entity, true, world)) return;
        FamiliarSoul soul = souls.get(id);
        drop(world, landing, soul);
        soul.flight = null;
        soul.phase = Phase.DROPPED;
        active.remove(id);
        markDirty();
    }

    public boolean bottle(ServerPlayerEntity player, UUID id, Hand hand) {
        FamiliarSoul soul = souls.get(id);
        if (soul == null || soul.phase != Phase.SEEKING || !soul.owner.equals(player.getUuid())
                || player.isSpectator() || !player.getStackInHand(hand).isOf(Items.GLASS_BOTTLE)) return false;
        ItemStack bottle = soul.item(RegAddonItems.FAMILIAR_SOUL_BOTTLE);
        player.setStackInHand(hand, ItemUsage.exchangeStack(player.getStackInHand(hand), player, bottle));
        replaceCompasses(player, soul.id);
        soul.phase = Phase.BOTTLED;
        active.remove(id);
        markDirty();
        player.getWorld().playSound(null, player.getBlockPos(), SoundEvents.ITEM_BOTTLE_FILL, SoundCategory.PLAYERS, 0.7F, 1F);
        return true;
    }

    public boolean mayCraftMeatball(ServerPlayerEntity player, ItemStack bottle) {
        FamiliarSoul soul = souls.get(FamiliarSoul.id(bottle));
        return soul != null && soul.phase == Phase.BOTTLED && soul.owner.equals(player.getUuid());
    }

    public boolean putInNest(ServerPlayerEntity player, ItemStack ball, BlockPos pos) {
        if (!mayCraftMeatball(player, ball)) return false;
        FamiliarSoul soul = souls.get(FamiliarSoul.id(ball));
        soul.phase = Phase.NESTED;
        soul.nest = GlobalPos.create(player.getWorld().getRegistryKey(), pos);
        markDirty();
        return true;
    }

    @Nullable private FamiliarSoul incubating(ServerWorld world, BlockPos pos, ItemStack ball) {
        FamiliarSoul soul = souls.get(FamiliarSoul.id(ball));
        return soul != null && soul.phase == Phase.NESTED && GlobalPos.create(world.getRegistryKey(), pos).equals(soul.nest) ? soul : null;
    }

    public void removeFromNest(ServerWorld world, BlockPos pos, ItemStack ball) {
        FamiliarSoul soul = incubating(world, pos, ball);
        if (soul != null) {
            soul.phase = Phase.BOTTLED;
            soul.nest = null;
            markDirty();
        }
    }

    public boolean hatch(ServerWorld world, BlockPos nest, ItemStack ball) {
        FamiliarSoul soul = incubating(world, nest, ball);
        if (soul == null) return false;
        for (ServerWorld dimension : world.getServer().getWorlds()) {
            if (dimension.getEntity(soul.pet.getUuid("UUID")) != null) return false;
        }
        WitchFamiliarEntity fox = SscAddon.WITCH_FAMILIAR_ENTITY.create(world);
        if (fox == null) return false;
        // The nest's cushion is two model pixels tall. A full block immediately above must not trap the pet.
        Vec3d at = Vec3d.ofBottomCenter(nest).add(0, 0.1875, 0);
        fox.refreshPositionAndAngles(at.x, at.y, at.z, world.random.nextFloat() * 360F, 0);
        if (!world.isSpaceEmpty(fox, fox.getBoundingBox())) return false;
        NbtCompound living = fox.writeNbt(new NbtCompound());
        living.copyFrom(soul.pet);
        fox.readNbt(living);
        fox.setHealth(fox.getMaxHealth());
        if (!world.spawnEntity(fox)) return false;
        souls.remove(soul.id);
        markDirty();
        world.playSound(null, nest, SoundEvents.ENTITY_FOX_AMBIENT, SoundCategory.NEUTRAL, 0.8F, 1.1F);
        return true;
    }

    @Override public NbtCompound writeNbt(NbtCompound data) {
        NbtList list = new NbtList();
        souls.values().forEach(soul -> list.add(soul.write()));
        data.put("Souls", list);
        return data;
    }

    private static FamiliarSouls read(NbtCompound data) {
        FamiliarSouls state = new FamiliarSouls();
        for (NbtElement element : data.getList("Souls", NbtElement.COMPOUND_TYPE)) {
            FamiliarSoul soul = FamiliarSoul.read((NbtCompound)element);
            if (soul == null) continue;
            state.souls.put(soul.id, soul);
            if (soul.phase == Phase.SEEKING || soul.phase == Phase.RETURNING) state.active.add(soul.id);
        }
        return state;
    }
}
