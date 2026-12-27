package net.jackcooper.shapeShifterCurseAddon.ability.bough;

import static net.jackcooper.shapeShifterCurseAddon.ability.BoughEffectLayers.fromAbility;

import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.util.Identifier;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.jackcooper.shapeShifterCurseAddon.entity.BrainFruitEntity;
import net.jackcooper.shapeShifterCurseAddon.compat.FormPerks;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.tag.ItemTags;
import net.minecraft.screen.GenericContainerScreenHandler;
import net.minecraft.screen.SimpleNamedScreenHandlerFactory;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.text.Text;
import net.fabricmc.fabric.api.event.player.AttackBlockCallback;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.minecraft.util.ActionResult;
import net.minecraft.util.TypedActionResult;

public final class BrainFruitInteraction {
    private static final String[] ACTIONS = {"store", "recover", "rest", "move"};
    public static final Identifier MENU = new Identifier("ssc_addon", "brain_fruit_menu");
    public static final Identifier ACTION = new Identifier("ssc_addon", "brain_fruit_action");
    private static final int MEAL_COOLDOWN = 60 * 20;

    private BrainFruitInteraction() {}

    static void register() {
        CommandRegistrationCallback.EVENT.register((dispatcher, access, environment) -> {
            var root = CommandManager.literal("brainfruit");
            for (String action : ACTIONS) {
                root.then(CommandManager.literal(action).executes(ctx -> perform(ctx.getSource().getPlayerOrThrow(), action)));
            }
            root.then(CommandManager.literal("cancel").executes(ctx -> {
                BrainFruitProjection.end(ctx.getSource().getPlayerOrThrow());
                return 1;
            }));
            dispatcher.register(root);
        });
        ServerPlayNetworking.registerGlobalReceiver(ACTION, (server, player, handler, buf, sender) -> {
            int id = buf.readVarInt();
            String action = buf.readString(16);
            server.execute(() -> {
                if (!(player.getWorld().getEntityById(id) instanceof BrainFruitEntity fruit)
                        || !player.getUuid().equals(fruit.owner()) || !BrainFruitLife.isCurrent(fruit)
                        || player.squaredDistanceTo(fruit) > 36 || fruit.busy()) return;
                if (action.equals("close")) fruit.requestClose();
                else perform(player, action);
            });
        });
        AttackBlockCallback.EVENT.register((player, world, hand, pos, side) -> lockResult(player));
        AttackEntityCallback.EVENT.register((player, world, hand, target, hit) -> lockResult(player));
        UseBlockCallback.EVENT.register((player, world, hand, hit) -> lockResult(player));
        UseEntityCallback.EVENT.register((player, world, hand, target, hit) -> lockResult(player));
        UseItemCallback.EVENT.register((player, world, hand) -> new TypedActionResult<>(lockResult(player), player.getStackInHand(hand)));
        BrainFruitProjection.register();
    }

    private static ActionResult lockResult(PlayerEntity player) {
        return BrainFruitEntity.locksControls(player) || player instanceof ServerPlayerEntity owner && BrainFruitProjection.controlling(owner)
                ? ActionResult.FAIL : ActionResult.PASS;
    }

    static void menu(ServerPlayerEntity player, BrainFruitEntity fruit) {
        if (!ServerPlayNetworking.canSend(player, MENU)) return;
        var buf = PacketByteBufs.create();
        buf.writeVarInt(fruit.getId());
        ServerPlayNetworking.send(player, MENU, buf);
    }

    private static int perform(ServerPlayerEntity player, String action) {
        BrainFruitLinks.Link link = BrainFruitLife.links(player).find(player.getUuid());
        if (link == null || link.carried || link.destroyed || link.emergeAt != 0 || player.isSpectator()
                || !player.isAlive() || !BrainFruitLife.isBough(player)) return 0;
        BrainFruitEntity fruit = BrainFruitLife.loaded(player, link);
        if (fruit == null || fruit.getWorld() != player.getWorld() || fruit.squaredDistanceTo(player) > 36 || fruit.busy()) return 0;
        switch (action) {
            case "store" -> player.openHandledScreen(new SimpleNamedScreenHandlerFactory(
                    (id, inventory, who) -> GenericContainerScreenHandler.createGeneric9x3(id, inventory, fruit.storage()), fruit.getName()));
            case "recover" -> { BrainFruitLife.recover(player, link); fruit.requestClose(); }
            case "rest" -> fruit.enter(player);
            case "move" -> {
                fruit.requestClose();
                return BrainFruitProjection.begin(player, fruit) ? 1 : 0;
            }
            default -> { return 0; }
        }
        return 1;
    }

    public static void feed(ServerPlayerEntity player, BrainFruitEntity fruit) {
        long now = BrainFruitLife.time(player);
        if (now < fruit.nextMeal()) {
            player.sendMessage(Text.translatable("brain_fruit.ssc_addon.wait", (fruit.nextMeal()-now+19)/20), true);
            return;
        }
        for (int i = 0; i < fruit.storage().size(); i++) {
            ItemStack stack = fruit.storage().getStack(i);
            if (!stack.isIn(ItemTags.LOGS) && !stack.isOf(Items.BONE_MEAL)) continue;
            fruit.storage().removeStack(i, 1);
            player.getHungerManager().add(10, 0.8F);
            player.heal(6);
            player.addStatusEffect(fromAbility(new StatusEffectInstance(StatusEffects.ABSORPTION, 60 * 20, 0)));
            fruit.fed(now + MEAL_COOLDOWN);
            if (FormPerks.has(player, FormPerks.NOURISH)) fruit.heal(6);
            return;
        }
        player.sendMessage(Text.translatable("brain_fruit.ssc_addon.fuel"), true);
    }
}
