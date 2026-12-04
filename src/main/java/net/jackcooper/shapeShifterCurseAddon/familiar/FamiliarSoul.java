package net.jackcooper.shapeShifterCurseAddon.familiar;

import net.jackcooper.shapeShifterCurseAddon.entity.TamedFamiliarEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.GlobalPos;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

/** One death has one token, even when the same familiar is brought back more than once. */
public final class FamiliarSoul {
    enum Phase { RETURNING, DROPPED, SEEKING, BOTTLED, NESTED }
    private static final String TOKEN = "FamiliarSoul";
    final UUID id;
    final UUID owner;
    final GlobalPos origin;
    final NbtCompound pet;
    Phase phase;
    @Nullable BlockPos target;
    @Nullable GlobalPos nest;
    @Nullable UUID flight;

    private FamiliarSoul(UUID id, UUID owner, GlobalPos origin, NbtCompound pet, Phase phase) {
        this.id = id;
        this.owner = owner;
        this.origin = origin;
        this.pet = pet;
        this.phase = phase;
    }

    static FamiliarSoul from(TamedFamiliarEntity fox, GlobalPos origin, boolean returning) {
        NbtCompound saved = fox.writeNbt(new NbtCompound());
        NbtCompound pet = new NbtCompound();
        for (String key : new String[]{"UUID", "Owner", "Sitting", "CustomName", "CustomNameVisible", "Tags",
                "Attributes", "Silent", "PlayerFamiliar", "FireRingCooldown"}) {
            if (saved.contains(key)) pet.put(key, saved.get(key).copy());
        }
        NbtCompound settings = pet.getCompound("PlayerFamiliar");
        settings.remove("Mouth");
        settings.remove("Announced");
        settings.remove("Stay");
        settings.remove("NestRest");
        return new FamiliarSoul(UUID.randomUUID(), fox.getOwnerUuid(), origin, pet, returning ? Phase.RETURNING : Phase.DROPPED);
    }

    ItemStack item(Item kind) {
        ItemStack stack = new ItemStack(kind);
        NbtCompound token = stack.getOrCreateSubNbt(TOKEN);
        token.putUuid("Id", id);
        token.putUuid("Owner", owner);
        if (pet.contains("CustomName", NbtElement.STRING_TYPE)) {
            Text name = Text.Serializer.fromJson(pet.getString("CustomName"));
            if (name != null) token.putString("Name", name.getString());
        }
        return stack;
    }

    public static ItemStack changeItem(ItemStack from, Item to) {
        NbtCompound token = from.getSubNbt(TOKEN);
        if (id(from) == null || owner(from) == null) return ItemStack.EMPTY;
        ItemStack result = new ItemStack(to);
        result.setSubNbt(TOKEN, token.copy());
        return result;
    }

    @Nullable public static UUID id(ItemStack stack) { return uuid(stack, "Id"); }
    @Nullable public static UUID owner(ItemStack stack) { return uuid(stack, "Owner"); }
    @Nullable private static UUID uuid(ItemStack stack, String key) {
        NbtCompound tag = stack.getSubNbt(TOKEN);
        return tag != null && tag.containsUuid(key) ? tag.getUuid(key) : null;
    }
    public static String name(ItemStack stack) {
        NbtCompound token = stack.getSubNbt(TOKEN);
        return token == null ? "" : token.getString("Name");
    }

    static NbtCompound position(GlobalPos pos) {
        NbtCompound data = new NbtCompound();
        data.putString("Dimension", pos.getDimension().getValue().toString());
        data.putLong("Pos", pos.getPos().asLong());
        return data;
    }

    @Nullable public static GlobalPos position(NbtCompound data) {
        Identifier dimension = Identifier.tryParse(data.getString("Dimension"));
        return dimension == null || !data.contains("Pos", NbtElement.LONG_TYPE) ? null
                : GlobalPos.create(RegistryKey.of(RegistryKeys.WORLD, dimension), BlockPos.fromLong(data.getLong("Pos")));
    }

    NbtCompound write() {
        NbtCompound tag = new NbtCompound();
        tag.putUuid("Id", id);
        tag.putUuid("Owner", owner);
        tag.put("Origin", position(origin));
        tag.put("Pet", pet);
        tag.putString("Phase", phase.name());
        if (target != null) tag.putLong("Target", target.asLong());
        if (nest != null) tag.put("Nest", position(nest));
        if (flight != null) tag.putUuid("Flight", flight);
        return tag;
    }

    @Nullable static FamiliarSoul read(NbtCompound tag) {
        GlobalPos origin = position(tag.getCompound("Origin"));
        NbtCompound pet = tag.getCompound("Pet");
        if (!tag.containsUuid("Id") || !tag.containsUuid("Owner") || !pet.containsUuid("UUID") || origin == null) return null;
        Phase phase;
        try { phase = Phase.valueOf(tag.getString("Phase")); }
        catch (IllegalArgumentException ex) { return null; }
        FamiliarSoul soul = new FamiliarSoul(tag.getUuid("Id"), tag.getUuid("Owner"), origin, pet, phase);
        if (tag.contains("Target", NbtElement.LONG_TYPE)) soul.target = BlockPos.fromLong(tag.getLong("Target"));
        soul.nest = position(tag.getCompound("Nest"));
        if (tag.containsUuid("Flight")) soul.flight = tag.getUuid("Flight");
        return soul;
    }
}
