package net.jackcooper.shapeShifterCurseAddon.ability.bough;

import java.util.UUID;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.entity.event.v1.EntitySleepEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.minecraft.entity.Entity;
import net.minecraft.entity.ItemEntity;
import net.minecraft.registry.RegistryKey;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.world.World;
import net.onixary.shapeShifterCurseFabric.player_form.RegPlayerForms;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.jackcooper.shapeShifterCurseAddon.ability.BoughAttunement;
import net.jackcooper.shapeShifterCurseAddon.ability.BoughEffectLayers;
import net.jackcooper.shapeShifterCurseAddon.compat.FormPerks;
import net.jackcooper.shapeShifterCurseAddon.cooldown.SkillCastManager;
import net.jackcooper.shapeShifterCurseAddon.cooldown.SkillCooldowns;
import net.jackcooper.shapeShifterCurseAddon.event.PlayerSessionCleanup;
import net.jackcooper.shapeShifterCurseAddon.SscAddon;
import net.jackcooper.shapeShifterCurseAddon.entity.BrainFruitEntity;
import net.jackcooper.shapeShifterCurseAddon.entity.BrainFruitOccupant;
import net.jackcooper.shapeShifterCurseAddon.forms.BoughForm;
import net.jackcooper.shapeShifterCurseAddon.item.RegAddonItems;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.item.ItemStack;
import net.minecraft.inventory.SimpleInventory;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtList;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.math.Vec3d;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.world.GameMode;
import net.minecraft.world.GameRules;
import net.onixary.shapeShifterCurseFabric.event.SSCEvent;
import net.onixary.shapeShifterCurseFabric.player_form.utils.FormUtils;

public final class BrainFruitLife {
    private enum Planting { ROOTED, TRANSFORMATION, RESPAWN }

    private static final int REGROW_TICKS = 15 * 20;
    private static final int RECOVER_ITEMS_TICKS = 3 * 60 * 20;
    private static final int LEGACY_RECOVER_ITEMS_TICKS = 5 * 60 * 20;
    private static final int FRUIT_LOAD_GRACE_TICKS = 5 * 20;
    private static final String ALERT = FormPerks.SHARED_ROOTS.toString();
    private static final String GUARD = FormPerks.BUD_GUARD.toString();
    private static final String[] DIRECTIONS = {"north", "ne", "east", "se", "south", "sw", "west", "nw"};

    private BrainFruitLife() {}

    public static void register() {
        ServerLivingEntityEvents.ALLOW_DAMAGE.register((entity, source, amount) -> {
            if (!(entity instanceof ServerPlayerEntity owner)) return true;
            var link = links(owner).find(owner.getUuid());
            return link == null || link.emergeAt == 0 || link.destroyed;
        });
        ServerLivingEntityEvents.ALLOW_DEATH.register(BrainFruitLife::allowDeath);
        ServerPlayerEvents.AFTER_RESPAWN.register(BrainFruitLife::respawn);
        EntitySleepEvents.ALLOW_SETTING_SPAWN.register((player, pos) -> !(player instanceof ServerPlayerEntity owner && isBough(owner)));
        ServerEntityEvents.ENTITY_LOAD.register((entity, world) -> {
            if (!(entity instanceof ItemEntity item) || !item.getStack().isOf(RegAddonItems.BRAIN_FRUIT)) return;
            item.setNeverDespawn();
            var tag = item.getStack().getNbt();
            if (tag == null || !tag.containsUuid("FruitOwner") || !tag.containsUuid("Fruit")) return;
            var state = BrainFruitLinks.get(world.getServer());
            var link = state.find(tag.getUuid("FruitOwner"));
            if (link != null && link.fruit.equals(tag.getUuid("Fruit"))) {
                link.droppedItem = item.getUuid();
                link.dropDimension = world.getRegistryKey();
                state.markDirty();
            } else {
                // A previous life's drop may only become visible when its chunk loads again.
                world.getServer().execute(() -> retireDrop(item));
            }
        });
        ServerEntityEvents.ENTITY_UNLOAD.register((entity, world) -> {
            if (entity instanceof ItemEntity item && item.getRemovalReason() == Entity.RemovalReason.KILLED) lostItem(item);
            if (entity instanceof BrainFruitEntity fruit && fruit.getRemovalReason() != null && fruit.getRemovalReason().shouldDestroy())
                destroyed(fruit);
        });
        SSCEvent.FORM_CHANGE_END.register((player, previous, next) -> {
            if (!(player instanceof ServerPlayerEntity owner)) return;
            if (previous instanceof BoughForm && !(next instanceof BoughForm)) {
                BrainFruitProjection.end(owner);
                retireFruit(owner);
            }
            if (!(previous instanceof BoughForm) && next instanceof BoughForm)
                plantFirst(owner, BoughTransformation.startsBirth(owner, previous) ? Planting.TRANSFORMATION : Planting.ROOTED);
        });
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            for (ServerPlayerEntity player : server.getPlayerManager().getPlayerList()) {
                BrainFruitLinks.Link link = links(player).find(player.getUuid());
                // Older saves can still link a fruit after its owner switched away from Bough.
                if (link != null && player.age % 20 == 0 && player.isAlive() && !isBough(player)) retireFruit(player);
                else if (link != null && (link.destroyed || link.emergeAt != 0)) tickLife(player, link);
                else if (player.age % 20 == 0 && isBough(player)) {
                    if (link == null && player.isOnGround()) plantFirst(player, Planting.ROOTED);
                    else if (link != null && !link.carried && !link.destroyed && player.isAlive()) repairMissingFruit(player, link);
                }
            }
            BrainFruitProjection.tick(server);
        });
        PlayerSessionCleanup.register((handler, server) -> {
            var owner = handler.player;
            BrainFruitProjection.end(owner);
            // A loaded fruit can still be attacked after its owner logs out.
            var state = links(owner);
            var link = state.find(owner.getUuid());
            if (link == null) return;
            boolean guard = FormPerks.has(owner, FormPerks.BUD_GUARD);
            if (link.guardWhenAway != guard) {
                link.guardWhenAway = guard;
                state.markDirty();
            }
        });
        BrainFruitTargetGoal.register();
        BrainFruitInteraction.register();
    }

    public static boolean regrowing(PlayerEntity player) {
        if (!(player instanceof ServerPlayerEntity owner)) return false;
        if (owner.getVehicle() instanceof BrainFruitEntity fruit && fruit.occupant().birthing()) return true;
        var link = links(owner).find(owner.getUuid());
        return link != null && link.emergeAt != 0 && canUseAnchor(link);
    }

    private static void retireFruit(ServerPlayerEntity owner) {
        var state = links(owner);
        var link = state.find(owner.getUuid());
        if (link == null) return;
        var fruit = loaded(owner, link);
        state.remove(owner.getUuid());
        if (link.emergeAt != 0) restoreMode(owner, link);
        if (fruit != null) fruit.wither();
        for (NbtElement bag : link.belongings) {
            for (NbtElement item : ((NbtCompound)bag).getList("Items", NbtElement.COMPOUND_TYPE))
                owner.dropStack(ItemStack.fromNbt((NbtCompound)item));
        }
        if (!link.carried) return;
        if (link.droppedItem != null) {
            ServerWorld world = owner.getServer().getWorld(link.dropDimension);
            if (world != null && world.getEntity(link.droppedItem) instanceof ItemEntity drop) retireDrop(drop);
        }
        for (int i = 0; i < owner.getInventory().size(); i++) {
            ItemStack stack = owner.getInventory().getStack(i);
            NbtCompound tag = stack.getNbt();
            if (stack.isOf(RegAddonItems.BRAIN_FRUIT) && tag != null && tag.containsUuid("Fruit")
                    && link.fruit.equals(tag.getUuid("Fruit"))) {
                scatterPackedStorage(owner, tag);
                owner.getInventory().removeStack(i);
            }
        }
    }

    public static boolean isBough(ServerPlayerEntity owner) { return FormUtils.getPlayerForm(owner) instanceof BoughForm; }
    static BrainFruitLinks links(ServerPlayerEntity player) { return BrainFruitLinks.get(player.getServer()); }
    static long time(ServerPlayerEntity player) { return player.getServer().getOverworld().getTime(); }

    private static void plantFirst(ServerPlayerEntity owner, Planting planting) {
        if (!owner.isAlive() || owner.isSpectator() || links(owner).find(owner.getUuid()) != null) return;
        ServerWorld world = owner.getServerWorld();
        BrainFruitEntity fruit = plant(owner, world, owner.getPos(), planting);
        if (fruit == null) return;
        links(owner).put(owner.getUuid(), new BrainFruitLinks.Link(fruit.getUuid(), world, fruit.getBlockPos()));
        if (planting == Planting.TRANSFORMATION) owner.startRiding(fruit, true);
        if (planting == Planting.RESPAWN) fruit.startBirth(owner, BrainFruitOccupant.BIRTH);
        owner.sendMessage(Text.translatable("brain_fruit.ssc_addon.rooted"), false);
    }

    private static BrainFruitEntity plant(ServerPlayerEntity owner, ServerWorld world, Vec3d at, Planting planting) {
        BrainFruitEntity fruit = SscAddon.BRAIN_FRUIT_ENTITY.create(world);
        if (fruit == null || planting == Planting.ROOTED && !fruit.canRootAt(at)) return null;
        fruit.bind(owner.getUuid());
        fruit.setPosition(at);
        // The initial tracking packet must already describe a buried bud.
        if (planting == Planting.TRANSFORMATION) fruit.prepareSprout(owner);
        return world.spawnEntity(fruit) ? fruit : null;
    }

    static BrainFruitEntity loaded(ServerPlayerEntity owner, BrainFruitLinks.Link link) {
        ServerWorld world = owner.getServer().getWorld(link.dimension);
        return world != null && world.getEntity(link.fruit) instanceof BrainFruitEntity fruit && fruit.isAlive() ? fruit : null;
    }

    private static boolean canUseAnchor(BrainFruitLinks.Link link) {
        return !link.carried && !link.destroyed && !link.awaitingReplant;
    }

    private static BrainFruitEntity repairMissingFruit(ServerPlayerEntity owner, BrainFruitLinks.Link link) {
        BrainFruitEntity fruit = loaded(owner, link);
        if (fruit != null && !link.awaitingReplant) return fruit;
        ServerWorld world = owner.getServer().getWorld(link.dimension);
        if (fruit == null && !link.awaitingReplant && world != null) {
            // Wait for the entity section to finish loading and to be visible to the UUID lookup.
            ChunkPos chunk = new ChunkPos(link.pos);
            if (!world.isChunkLoaded(chunk.toLong()) || !world.shouldTick(chunk)) return null;
            fruit = plant(owner, world, Vec3d.ofBottomCenter(link.pos), Planting.ROOTED);
        }
        if (fruit == null && link.emergeAt == 0 && owner.isOnGround() && !owner.isSpectator()) {
            fruit = plant(owner, owner.getServerWorld(), owner.getPos(), Planting.ROOTED);
        }
        if (fruit != null) {
            link.fruit = fruit.getUuid();
            link.dimension = fruit.getWorld().getRegistryKey();
            link.pos = fruit.getBlockPos();
            link.awaitingReplant = false;
            links(owner).markDirty();
        } else if (!link.awaitingReplant) {
            link.awaitingReplant = true;
            links(owner).markDirty();
        }
        return fruit;
    }

    public static boolean isCurrent(BrainFruitEntity fruit) {
        BrainFruitLinks.Link link = BrainFruitLinks.get(fruit.getServer()).find(fruit.owner());
        return link != null && !link.carried && !link.destroyed && link.fruit.equals(fruit.getUuid());
    }

    public static void hurt(BrainFruitEntity fruit, float healthBefore) {
        var server = fruit.getServer();
        UUID id = fruit.owner();
        var link = BrainFruitLinks.get(server).find(id);
        if (link == null || link.carried || !link.fruit.equals(fruit.getUuid())) return;
        var owner = server.getPlayerManager().getPlayer(id);
        if (owner != null && FormPerks.has(owner, FormPerks.SHARED_ROOTS)
                && SkillCooldowns.remaining(owner, ALERT) == 0) {
            alert(owner, fruit);
            SkillCooldowns.force(owner, ALERT, 10 * 20);
        }
        float half = fruit.getMaxHealth() / 2;
        if (link.destroyed || !fruit.isAlive() || healthBefore <= half || fruit.getHealth() > half) return;
        if (!(owner == null ? link.guardWhenAway : FormPerks.has(owner, FormPerks.BUD_GUARD))) return;
        // Key the cooldown by the owner, not the fruit entity that replanting replaces.
        var manager = SkillCastManager.get(server.getOverworld());
        long now = server.getOverworld().getTime();
        var cooldown = manager.cooldown(id, GUARD);
        if (cooldown != null && cooldown.isActive(now)) return;
        var shield = new StatusEffectInstance(StatusEffects.ABSORPTION, 10 * 20, 1);
        if (fruit.addStatusEffect(BoughEffectLayers.fromAbility(shield))) {
            manager.force(id, GUARD, 60 * 20, now);
        }
    }

    private static void alert(ServerPlayerEntity owner, BrainFruitEntity fruit) {
        int hp = (int)Math.ceil(fruit.getHealth());
        int max = (int)Math.ceil(fruit.getMaxHealth());
        if (owner.getWorld() != fruit.getWorld()) {
            var dimension = fruit.getWorld().getRegistryKey().getValue();
            owner.sendMessage(Text.translatable("brain_fruit.ssc_addon.alert_remote", dimension.toString(), hp, max), true);
            return;
        }
        double dx = fruit.getX() - owner.getX(), dz = fruit.getZ() - owner.getZ();
        int octant = (int)Math.round(Math.atan2(dx, -dz) * 4 / Math.PI) & 7;
        String bearing = dx * dx + dz * dz < 1 ? "here" : DIRECTIONS[octant];
        owner.sendMessage(Text.translatable("brain_fruit.ssc_addon.alert",
                Text.translatable("brain_fruit.ssc_addon." + bearing), Math.round(owner.distanceTo(fruit)), hp, max), true);
    }

    public static void positionChanged(BrainFruitEntity fruit) {
        if (fruit.owner() == null || !isCurrent(fruit)) return;
        BrainFruitLinks state = BrainFruitLinks.get(fruit.getServer());
        state.find(fruit.owner()).pos = fruit.getBlockPos();
        state.markDirty();
    }

    public static void interact(ServerPlayerEntity player, BrainFruitEntity fruit) {
        if (!player.getUuid().equals(fruit.owner()) || !isCurrent(fruit) || !isBough(player) || player.isSpectator()) return;
        BrainFruitLinks.Link link = links(player).find(player.getUuid());
        if (link.emergeAt != 0 || fruit.busy()) return;
        if (player.isSneaking()) {
            BrainFruitProjection.end(player);
            fruit.startPacking();
        } else {
            fruit.tend();
            BrainFruitInteraction.menu(player, fruit);
        }
    }

    public static void finishPacking(BrainFruitEntity fruit) {
        if (!isCurrent(fruit)) { fruit.discard(); return; }
        ServerWorld world = (ServerWorld)fruit.getWorld();
        BrainFruitLinks state = BrainFruitLinks.get(world.getServer());
        BrainFruitLinks.Link link = state.find(fruit.owner());
        ItemStack stack = RegAddonItems.BRAIN_FRUIT.getDefaultStack();
        NbtCompound nbt = stack.getOrCreateNbt();
        nbt.putUuid("FruitOwner", fruit.owner());
        nbt.putUuid("Fruit", link.fruit);
        fruit.saveContents(nbt);
        ItemEntity drop = new ItemEntity(world, fruit.getX(), fruit.getY()+.12, fruit.getZ(), stack, 0, .13, 0);
        drop.setNeverDespawn();
        drop.setPickupDelay(30);
        if (!world.spawnEntity(drop)) { fruit.retryPacking(); return; }
        link.carried = true;
        state.markDirty();
        fruit.discard();
    }

    private static void retireDrop(ItemEntity item) {
        if (!item.isAlive()) return;
        var tag = item.getStack().getNbt();
        if (tag != null) scatterPackedStorage(item, tag);
        item.discard();
    }

    private static void scatterPackedStorage(Entity at, NbtCompound tag) {
        var storage = new SimpleInventory(27);
        storage.readNbtList(tag.getList("Storage", NbtElement.COMPOUND_TYPE));
        for (ItemStack stack : storage.clearToList()) at.dropStack(stack);
    }

    public static void lostItem(ItemEntity item) {
        if (!(item.getWorld() instanceof ServerWorld world)) return;
        NbtCompound tag = item.getStack().getNbt();
        if (!item.getStack().isOf(RegAddonItems.BRAIN_FRUIT) || tag == null || !tag.containsUuid("FruitOwner") || !tag.containsUuid("Fruit")) return;
        var state = BrainFruitLinks.get(world.getServer());
        var link = state.find(tag.getUuid("FruitOwner"));
        if (link == null || !link.carried || link.destroyed || !link.fruit.equals(tag.getUuid("Fruit"))) return;
        link.destroyed = true;
        state.markDirty();
    }

    public static BlockPos spawnPos(ServerPlayerEntity owner) {
        var link = links(owner).find(owner.getUuid());
        return link == null || !canUseAnchor(link) ? null : link.pos;
    }

    public static RegistryKey<World> spawnDimension(ServerPlayerEntity owner) {
        var link = links(owner).find(owner.getUuid());
        return link == null || !canUseAnchor(link) ? World.OVERWORLD : link.dimension;
    }

    private static void respawn(ServerPlayerEntity old, ServerPlayerEntity player, boolean alive) {
        if (alive || !isBough(old)) return;
        var state = links(player);
        var previous = state.find(player.getUuid());
        boolean prone = BoughForm.isProne(old);
        if (!isBough(player)) FormUtils.setForm(player, RegPlayerForms.getPlayerForm(BoughForm.ID));
        BoughForm.restorePosture(player, prone);
        if (previous != null && canUseAnchor(previous)) {
            BrainFruitEntity fruit = loaded(player, previous);
            if (fruit != null && fruit.stopForRegrowth()) { fruit.startBirth(player, BrainFruitOccupant.BIRTH); return; }
        }
        if (previous != null && previous.droppedItem != null) {
            ServerWorld dropWorld = player.getServer().getWorld(previous.dropDimension);
            if (dropWorld != null && dropWorld.getEntity(previous.droppedItem) instanceof ItemEntity item) retireDrop(item);
        }
        state.remove(player.getUuid());
        plantFirst(player, Planting.RESPAWN);
        var next = state.find(player.getUuid());
        if (next != null && previous != null) {
            next.belongings.addAll(previous.belongings);
            BrainFruitEntity fruit = loaded(player, next);
            // keepInventory may have carried the old core through actual death.
            for (int i = 0; i < player.getInventory().size(); i++) {
                var stack = player.getInventory().getStack(i);
                var nbt = stack.getNbt();
                if (stack.isOf(RegAddonItems.BRAIN_FRUIT) && nbt != null && nbt.containsUuid("Fruit")
                        && previous.fruit.equals(nbt.getUuid("Fruit"))) {
                    if (fruit != null) {
                        fruit.restoreContents(nbt);
                        fruit.setHealth(fruit.getMaxHealth());
                    }
                    player.getInventory().removeStack(i);
                }
            }
            state.markDirty();
        }
    }

    public static boolean replant(ServerPlayerEntity player, ItemStack stack, Vec3d at) {
        BrainFruitLinks.Link link = links(player).find(player.getUuid());
        NbtCompound nbt = stack.getNbt();
        if (link == null || !link.carried || nbt == null || !nbt.containsUuid("FruitOwner") || !nbt.containsUuid("Fruit")
                || !nbt.getUuid("FruitOwner").equals(player.getUuid()) || !nbt.getUuid("Fruit").equals(link.fruit) || !isBough(player)) return false;
        BrainFruitEntity fruit = SscAddon.BRAIN_FRUIT_ENTITY.create(player.getServerWorld());
        if (fruit == null || !fruit.canRootAt(at)) return false;
        fruit.bind(player.getUuid());
        fruit.restoreContents(nbt);
        fruit.setPosition(at);
        fruit.emerge();
        if (!player.getServerWorld().spawnEntity(fruit)) return false;
        link.fruit = fruit.getUuid();
        link.pos = fruit.getBlockPos();
        link.dimension = player.getWorld().getRegistryKey();
        link.droppedItem = null;
        link.dropDimension = null;
        link.carried = false;
        links(player).markDirty();
        stack.decrement(1);
        return true;
    }

    private static boolean allowDeath(LivingEntity entity, DamageSource source, float amount) {
        if (!(entity instanceof ServerPlayerEntity player) || !isBough(player)) return true;
        BrainFruitLinks.Link link = links(player).find(player.getUuid());
        if (link == null || !canUseAnchor(link)) return true;
        ServerWorld world = player.getServer().getWorld(link.dimension);
        if (world == null) return true;
        BrainFruitProjection.end(player);
        BrainFruitEntity fruit = loaded(player, link);
        if (fruit != null && !fruit.stopForRegrowth()) return true;
        BoughAttunement.clear(player);
        if (link.emergeAt == 0) {
            player.closeHandledScreen();
            if (!player.getWorld().getGameRules().getBoolean(GameRules.KEEP_INVENTORY)) stashInventory(player, link);
            link.previousMode = player.interactionManager.getGameMode().getId();
            link.emergeAt = time(player) + REGROW_TICKS;
            links(player).markDirty();
        }
        player.setHealth(1);
        player.extinguish();
        player.setFrozenTicks(0);
        player.fallDistance = 0;
        player.stopRiding();
        player.changeGameMode(GameMode.SPECTATOR);
        Vec3d at = fruit == null ? Vec3d.ofBottomCenter(link.pos) : fruit.getPos();
        player.teleport(world, at.x, at.y, at.z, player.getYaw(), player.getPitch());
        player.sendMessage(Text.translatable("brain_fruit.ssc_addon.regrowing"), false);
        return false;
    }

    private static void stashInventory(ServerPlayerEntity player, BrainFruitLinks.Link link) {
        NbtList stacks = new NbtList();
        for (int slot = 0; slot < player.getInventory().size(); slot++) {
            ItemStack stack = player.getInventory().removeStack(slot);
            if (!stack.isEmpty()) {
                NbtCompound item = stack.writeNbt(new NbtCompound());
                item.putInt("InventorySlot", slot);
                stacks.add(item);
            }
        }
        if (!stacks.isEmpty()) {
            NbtCompound bag = new NbtCompound();
            bag.put("Items", stacks);
            long storedAt = time(player);
            bag.putLong("StoredAt", storedAt);
            bag.putLong("Ready", storedAt + RECOVER_ITEMS_TICKS); // Older releases read this deadline.
            link.belongings.add(bag);
        }
        player.getInventory().markDirty();
    }

    static void recover(ServerPlayerEntity owner, BrainFruitLinks.Link link) {
        boolean claimed = false;
        long now = time(owner);
        long earliest = Long.MAX_VALUE;
        for (int i = 0; i < link.belongings.size();) {
            NbtCompound bag = link.belongings.getCompound(i);
            // Old bags only recorded the five-minute deadline. Count time already spent waiting.
            long storedAt = bag.contains("StoredAt", NbtElement.LONG_TYPE)
                    ? bag.getLong("StoredAt") : bag.getLong("Ready") - LEGACY_RECOVER_ITEMS_TICKS;
            long readyAt = storedAt + RECOVER_ITEMS_TICKS;
            if (readyAt > now) {
                earliest = Math.min(earliest, readyAt);
                i++;
                continue;
            }
            NbtList stacks = bag.getList("Items", NbtElement.COMPOUND_TYPE);
            for (int j = stacks.size() - 1; j >= 0; j--) {
                NbtCompound item = stacks.getCompound(j);
                int slot = item.getInt("InventorySlot");
                ItemStack stack = ItemStack.fromNbt(item);
                if (owner.getInventory().getStack(slot).isEmpty()) {
                    owner.getInventory().setStack(slot, stack);
                    stacks.remove(j);
                    claimed = true;
                } else {
                    int before = stack.getCount();
                    owner.getInventory().insertStack(stack);
                    if (stack.isEmpty()) stacks.remove(j);
                    else stack.writeNbt(item);
                    claimed |= stack.getCount() != before;
                }
            }
            if (stacks.isEmpty()) link.belongings.remove(i); else i++;
        }
        links(owner).markDirty();
        owner.getInventory().markDirty();
        if (claimed) owner.sendMessage(Text.translatable("brain_fruit.ssc_addon.claimed"), true);
        else if (earliest != Long.MAX_VALUE) owner.sendMessage(Text.translatable("brain_fruit.ssc_addon.wait", (earliest - now + 19) / 20), true);
        else owner.sendMessage(Text.translatable("brain_fruit.ssc_addon.no_claim"), true);
    }

    private static void restoreMode(ServerPlayerEntity owner, BrainFruitLinks.Link link) {
        restoreBody(owner, link);
        link.emergeAt = 0;
        link.fruitLoadDeadline = 0;
    }

    private static void restoreBody(ServerPlayerEntity owner, BrainFruitLinks.Link link) {
        if (link.previousMode >= 0 && owner.isSpectator()) owner.changeGameMode(GameMode.byId(link.previousMode));
        link.previousMode = -1;
        owner.setCameraEntity(owner);
    }

    private static void tickLife(ServerPlayerEntity owner, BrainFruitLinks.Link link) {
        if (!owner.isAlive()) return;
        ServerWorld world = owner.getServer().getWorld(link.dimension);
        if (world == null) {
            if (link.emergeAt != 0) {
                link.awaitingReplant = true;
                finishRegrowth(owner, link, null);
            }
            return;
        }
        if (link.destroyed) {
            if (!isBough(owner)) {
                links(owner).remove(owner.getUuid());
                return;
            }
            restoreMode(owner, link);
            // Let vanilla handle the real death, including keepInventory and hardcore.
            Vec3d at = Vec3d.ofBottomCenter(link.pos);
            if (!link.carried) {
                boolean crossing = owner.getWorld() != world;
                owner.teleport(world, at.x, at.y, at.z, owner.getYaw(), owner.getPitch());
                if (crossing && owner.getWorld() == world) owner.setOnGround(owner.isOnGround(), Vec3d.ZERO);
            }
            owner.kill();
            return;
        }
        if (link.carried) {
            finishRegrowth(owner, link, null);
            return;
        }
        BrainFruitEntity fruit = repairMissingFruit(owner, link);
        if (fruit != null && !fruit.stopForRegrowth()) {
            finishRegrowth(owner, link, null);
            return;
        }
        if (fruit == null && link.awaitingReplant) {
            finishRegrowth(owner, link, null);
            return;
        }
        Vec3d at = fruit == null ? Vec3d.ofBottomCenter(link.pos) : fruit.getPos();
        if (owner.getWorld() != world || (fruit == null || owner.getVehicle() != fruit) && owner.squaredDistanceTo(at) > 1)
            owner.teleport(world, at.x, at.y, at.z, owner.getYaw(), owner.getPitch());
        long now = time(owner);
        long remaining = link.emergeAt - now;
        if (fruit == null) {
            if (link.fruitLoadDeadline == 0) link.fruitLoadDeadline = now + FRUIT_LOAD_GRACE_TICKS;
            if (remaining <= 0 && now >= link.fruitLoadDeadline) finishRegrowth(owner, link, null);
            return;
        }
        link.fruitLoadDeadline = 0;
        if (remaining > BrainFruitOccupant.BIRTH) {
            if (!fruit.isMigrating()) fruit.grow();
            if (owner.isSpectator() && owner.getCameraEntity() != fruit) owner.setCameraEntity(fruit);
            return;
        }
        if (remaining > 0) {
            if (link.previousMode >= 0 || !fruit.occupant().birthing()) {
                restoreBody(owner, link);
                fruit.startBirth(owner, (int)remaining);
                links(owner).markDirty();
            } else if (owner.getVehicle() != fruit) owner.startRiding(fruit, true);
            return;
        }
        finishRegrowth(owner, link, fruit);
    }

    private static void finishRegrowth(ServerPlayerEntity owner, BrainFruitLinks.Link link, BrainFruitEntity fruit) {
        restoreMode(owner, link);
        if (fruit != null) fruit.finishBirth(owner);
        owner.clearStatusEffects();
        owner.setHealth(owner.getMaxHealth());
        owner.getHungerManager().setFoodLevel(20);
        links(owner).markDirty();
    }

    public static void destroyed(BrainFruitEntity fruit) {
        UUID owner = fruit.owner();
        if (owner == null || !isCurrent(fruit)) return;
        BrainFruitLinks state = BrainFruitLinks.get(fruit.getServer());
        BrainFruitLinks.Link link = state.find(owner);
        link.destroyed = true;
        link.pos = fruit.getBlockPos();
        for (NbtElement entry : link.belongings) {
            NbtList items = ((NbtCompound)entry).getList("Items", NbtElement.COMPOUND_TYPE);
            for (NbtElement item : items) fruit.dropStack(ItemStack.fromNbt((NbtCompound)item));
        }
        link.belongings.clear();
        state.markDirty();
    }

}
