package net.jackcooper.shapeShifterCurseAddon.spell.banishment;

import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.function.BooleanSupplier;
import net.fabricmc.fabric.api.entity.event.v1.ServerEntityWorldChangeEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.AttackBlockCallback;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.jackcooper.shapeShifterCurseAddon.event.PlayerSessionCleanup;
import net.jackcooper.shapeShifterCurseAddon.entity.FrostWallPillarEntity;
import net.minecraft.block.AbstractCauldronBlock;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.CakeBlock;
import net.minecraft.block.CandleCakeBlock;
import net.minecraft.block.EnderChestBlock;
import net.minecraft.block.FlowerPotBlock;
import net.minecraft.block.PumpkinBlock;
import net.minecraft.block.TntBlock;
import net.minecraft.entity.AreaEffectCloudEntity;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.TntEntity;
import net.minecraft.entity.attribute.EntityAttributeModifier;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.projectile.ProjectileEntity;
import net.minecraft.item.BlockItem;
import net.minecraft.item.BucketItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.item.SpawnEggItem;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Identifier;
import net.minecraft.util.TypedActionResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

public final class Banishment {
    public static final Identifier STATE = new Identifier("ssc_addon", "banishment");
    private static final UUID SLOW_ID = UUID.fromString("e51e500d-e667-4487-9ccf-408f3990066e");
    private static final Set<Duel> DUELS = new LinkedHashSet<>();
    private static final Map<UUID, Duel> PARTICIPANTS = new HashMap<>();
    private static final Map<Entity, BanishmentArena> ATTACKS = new IdentityHashMap<>();
    public static Function<Entity, BanishmentArena> clientArena = entity -> null;
    public static BooleanSupplier clientActive = () -> false;

    private Banishment() {}

    private static final class Duel {
        final ServerPlayerEntity caster;
        final ServerPlayerEntity target;
        final ServerWorld world;
        final BanishmentArena arena;
        int endTick;

        Duel(ServerPlayerEntity caster, ServerPlayerEntity target) {
            this.caster = caster;
            this.target = target;
            world = caster.getServerWorld();
            Vec3d a = new Vec3d(caster.getX(), caster.getBodyY(0.65), caster.getZ());
            Vec3d b = new Vec3d(target.getX(), target.getBodyY(0.65), target.getZ());
            arena = new BanishmentArena(caster.getUuid(), target.getUuid(), a.lerp(b, 0.5));
            endTick = world.getServer().getTicks() + 300;
        }
    }

    public static void init() {
        ServerTickEvents.END_SERVER_TICK.register(Banishment::tick);
        ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> leaving(entity));
        PlayerSessionCleanup.register((handler, server) -> leaving(handler.player));
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> send(handler.player));
        ServerEntityWorldChangeEvents.AFTER_PLAYER_CHANGE_WORLD.register((player, from, to) -> send(player));
        ServerEntityEvents.ENTITY_LOAD.register((entity, world) -> {
            if (DUELS.isEmpty()) return;
            BanishmentArena source = arena(attackOwner(entity));
            if (source != null) ATTACKS.put(entity, source);
        });
        ServerEntityEvents.ENTITY_UNLOAD.register((entity, world) -> {
            if (!ATTACKS.isEmpty()) ATTACKS.remove(entity);
        });
        ServerLifecycleEvents.SERVER_STOPPING.register(server -> {
            for (Duel duel : List.copyOf(DUELS)) finish(duel);
        });
        AttackBlockCallback.EVENT.register((player, world, hand, pos, side) ->
                arena(player) != null ? ActionResult.FAIL : ActionResult.PASS);
        PlayerBlockBreakEvents.BEFORE.register((world, player, pos, state, blockEntity) -> arena(player) == null);
        UseBlockCallback.EVENT.register((player, world, hand, hit) -> {
            if (arena(player) == null) return ActionResult.PASS;
            ItemStack stack = player.getStackInHand(hand);
            Item item = stack.getItem();
            BlockState state = world.getBlockState(hit.getBlockPos());
            Block block = state.getBlock();
            if (item instanceof BlockItem || item instanceof BucketItem || item instanceof SpawnEggItem
                    || block instanceof EnderChestBlock || state.createScreenHandlerFactory(world, hit.getBlockPos()) != null) {
                return ActionResult.FAIL;
            }
            // Sneaking with an item skips vanilla block use, so food and drinks still work.
            if (!stack.isEmpty() && player.shouldCancelInteraction()) return ActionResult.PASS;
            // Vanilla can grant items, feed players or spawn entities even when the block change fails.
            return block instanceof FlowerPotBlock || block instanceof AbstractCauldronBlock
                    || block instanceof CakeBlock || block instanceof CandleCakeBlock
                    || (block instanceof PumpkinBlock && item == Items.SHEARS)
                    || (block instanceof TntBlock && (item == Items.FLINT_AND_STEEL || item == Items.FIRE_CHARGE))
                    ? ActionResult.FAIL : ActionResult.PASS;
        });
        UseItemCallback.EVENT.register((player, world, hand) -> {
            ItemStack stack = player.getStackInHand(hand);
            return arena(player) != null && (stack.getItem() instanceof BucketItem || stack.getItem() instanceof SpawnEggItem)
                    ? TypedActionResult.fail(stack) : TypedActionResult.pass(stack);
        });
        AttackEntityCallback.EVENT.register((player, world, hand, target, hit) ->
                separated(player, target) ? ActionResult.FAIL : ActionResult.PASS);
        UseEntityCallback.EVENT.register((player, world, hand, target, hit) ->
                separated(player, target) ? ActionResult.FAIL : ActionResult.PASS);
    }

    public static boolean isReserved(ServerPlayerEntity player) {
        return PARTICIPANTS.containsKey(player.getUuid());
    }

    public static void start(ServerPlayerEntity caster, ServerPlayerEntity target) {
        if (isReserved(caster) || isReserved(target)) return;
        Duel duel = new Duel(caster, target);
        for (ServerPlayerEntity player : List.of(caster, target)) {
            player.stopRiding();
            player.removeAllPassengers();
            if (player.currentScreenHandler != player.playerScreenHandler) player.closeHandledScreen();
            PARTICIPANTS.put(player.getUuid(), duel);
        }
        DUELS.add(duel);
        var speed = target.getAttributeInstance(EntityAttributes.GENERIC_MOVEMENT_SPEED);
        speed.removeModifier(SLOW_ID);
        speed.addTemporaryModifier(new EntityAttributeModifier(SLOW_ID, "Banishment", -0.2,
                EntityAttributeModifier.Operation.MULTIPLY_TOTAL));
        sync(duel.world);
    }

    private static void leaving(LivingEntity entity) {
        Duel duel = PARTICIPANTS.get(entity.getUuid());
        if (duel != null && (entity == duel.target || entity == duel.caster)) {
            duel.endTick = Math.min(duel.endTick, duel.world.getServer().getTicks() + 20);
        }
    }

    public static void purify(ServerPlayerEntity player) {
        Duel duel = PARTICIPANTS.get(player.getUuid());
        if (duel != null && (player == duel.caster || player == duel.target)) finish(duel);
    }

    private static void tick(MinecraftServer server) {
        if (DUELS.isEmpty()) return;
        for (Duel duel : List.copyOf(DUELS)) {
            if (!duel.caster.isAlive() || duel.caster.isRemoved()) leaving(duel.caster);
            if (!duel.target.isAlive() || duel.target.isRemoved()) leaving(duel.target);
            if (server.getTicks() >= duel.endTick) finish(duel);
        }
    }

    private static void finish(Duel duel) {
        DUELS.remove(duel);
        PARTICIPANTS.remove(duel.caster.getUuid());
        PARTICIPANTS.remove(duel.target.getUuid());
        ATTACKS.values().removeIf(arena -> arena == duel.arena);
        duel.target.getAttributeInstance(EntityAttributes.GENERIC_MOVEMENT_SPEED).removeModifier(SLOW_ID);
        sync(duel.world);
    }

    private static void sync(ServerWorld world) {
        for (ServerPlayerEntity player : world.getPlayers()) send(player);
    }

    private static void send(ServerPlayerEntity player) {
        if (!ServerPlayNetworking.canSend(player, STATE)) return;
        var visible = DUELS.stream().filter(duel -> duel.world == player.getWorld()).toList();
        var buffer = PacketByteBufs.create();
        buffer.writeIdentifier(player.getWorld().getRegistryKey().getValue());
        buffer.writeVarInt(visible.size());
        for (Duel duel : visible) duel.arena.write(buffer);
        ServerPlayNetworking.send(player, STATE, buffer);
    }

    public static BanishmentArena arena(Entity entity) {
        if (!(entity instanceof PlayerEntity)) return null;
        if (entity.getWorld().isClient) return clientArena.apply(entity);
        if (PARTICIPANTS.isEmpty()) return null;
        Duel duel = PARTICIPANTS.get(entity.getUuid());
        return duel != null && (duel.caster == entity || duel.target == entity) && entity.getWorld() == duel.world
                ? duel.arena : null;
    }

    public static BanishmentArena phase(Entity entity) {
        if (entity == null) return null;
        if (!active(entity.getWorld())) return null;
        if (entity instanceof PlayerEntity) return arena(entity);
        return entity.getWorld().isClient ? arena(attackOwner(entity)) : ATTACKS.get(entity);
    }

    private static Entity attackOwner(Entity entity) {
        if (entity instanceof FrostWallPillarEntity pillar) return pillar.getCaster();
        if (entity instanceof ProjectileEntity projectile) return projectile.getOwner();
        if (entity instanceof AreaEffectCloudEntity cloud) return cloud.getOwner();
        if (entity instanceof TntEntity tnt) return tnt.getOwner();
        return null;
    }

    public static boolean separated(Entity first, Entity second) {
        return first != null && second != null && first != second && phase(first) != phase(second);
    }

    public static boolean blocksTeleport(Entity entity, World destination, Vec3d feet) {
        BanishmentArena arena = arena(entity);
        if (arena == null || !entity.isAlive()) return false;
        return destination != entity.getWorld() || arena.shells.get(0).blocks(entity.getPos(),
                feet.subtract(entity.getPos()), entity.getWidth() * 0.5);
    }

    public static boolean activeOnServer() {
        return !DUELS.isEmpty();
    }

    public static boolean active(World world) {
        return world.isClient ? clientActive.getAsBoolean() : activeOnServer();
    }
}
