package net.jackcooper.shapeShifterCurseAddon.block;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import net.jackcooper.shapeShifterCurseAddon.forms.FormBodyScales;
import net.jackcooper.shapeShifterCurseAddon.util.FormIdentifiers;
import net.minecraft.item.BlockItem;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.state.property.EnumProperty;
import net.minecraft.util.Identifier;
import net.minecraft.util.StringIdentifiable;

/** Creative tab order. The registered paths are unique across both sets. */
public enum Figurine implements StringIdentifiable {
    // RegPlayerForms in SSC 1.10.0 and 1.10.1 applies these sizes to players but exposes no scale getter.
    ORIGINAL_BEFORE_ENABLE("original_before_enable", Family.ORIGINAL, 1f),
    ORIGINAL_SHIFTER("original_shifter", Family.ORIGINAL, 1f),
    BAT_0("bat_0", Family.BAT, .9f),
    BAT_1("bat_1", Family.BAT, .75f),
    BAT_2("bat_2", Family.BAT, .6f),
    BAT_3("bat_3", Family.BAT, .6f),
    BAT_3_SUB_AVALI("bat_3_sub_avali", Family.BAT, .65f),
    AXOLOTL_0("axolotl_0", Family.AXOLOTL, 1f),
    AXOLOTL_1("axolotl_1", Family.AXOLOTL, 1f),
    AXOLOTL_2("axolotl_2", Family.AXOLOTL, .9f),
    AXOLOTL_3("axolotl_3", Family.AXOLOTL, .9f),
    OCELOT_0("ocelot_0", Family.OCELOT, .95f),
    OCELOT_1("ocelot_1", Family.OCELOT, .85f),
    OCELOT_2("ocelot_2", Family.OCELOT, .65f),
    OCELOT_3("ocelot_3", Family.OCELOT, .75f),
    FAMILIAR_FOX_0("familiar_fox_0", Family.FAMILIAR_FOX, .8f),
    FAMILIAR_FOX_1("familiar_fox_1", Family.FAMILIAR_FOX, .65f),
    FAMILIAR_FOX_2("familiar_fox_2", Family.FAMILIAR_FOX, .55f),
    FAMILIAR_FOX_3("familiar_fox_3", Family.FAMILIAR_FOX, .55f),
    SNOW_FOX_0("snow_fox_0", Family.SNOW_FOX, .8f),
    SNOW_FOX_1("snow_fox_1", Family.SNOW_FOX, .65f),
    SNOW_FOX_2("snow_fox_2", Family.SNOW_FOX, .55f),
    SNOW_FOX_3("snow_fox_3", Family.SNOW_FOX, .55f),
    SNOW_FOX_3_SUB_MARBLED_POLECAT("snow_fox_3_sub_marbled_polecat", Family.SNOW_FOX, .55f),
    ANUBIS_WOLF_0("anubis_wolf_0", Family.ANUBIS_WOLF, 1f),
    ANUBIS_WOLF_1("anubis_wolf_1", Family.ANUBIS_WOLF, 1f),
    ANUBIS_WOLF_2("anubis_wolf_2", Family.ANUBIS_WOLF, .9f),
    ANUBIS_WOLF_3("anubis_wolf_3", Family.ANUBIS_WOLF, .8f),
    SPIDER_0("spider_0", Family.SPIDER, 1f),
    SPIDER_1("spider_1", Family.SPIDER, .85f),
    SPIDER_2("spider_2", Family.SPIDER, .9f),
    SPIDER_3("spider_3", Family.SPIDER, .9f),
    ALLAY_SP("allay_sp", Family.ALLAY, .55f),
    FERAL_CAT_SP("feral_cat_sp", Family.WILD_CAT, .55f),

    BOUGH(FormIdentifiers.BOUGH, Family.BOUGH, FormBodyScales.BOUGH_MODEL),
    BAT_DESMODUS(FormIdentifiers.BAT_DESMODUS, Family.BAT, FormBodyScales.BAT),
    BAT_PARASITIC_FRUIT(FormIdentifiers.BAT_PARASITIC_FRUIT, Family.BAT, FormBodyScales.BAT),
    AXOLOTL_SP(FormIdentifiers.AXOLOTL_SP, Family.AXOLOTL, FormBodyScales.AXOLOTL),
    UPGRADE_AXOLOTL(FormIdentifiers.UPGRADE_AXOLOTL, Family.AXOLOTL, FormBodyScales.AXOLOTL),
    AXOLOTL_FLUORESCENT(FormIdentifiers.AXOLOTL_FLUORESCENT, Family.AXOLOTL, FormBodyScales.AXOLOTL_FLUORESCENT),
    AXOLOTL_ALING(FormIdentifiers.AXOLOTL_ALING, Family.AXOLOTL, FormBodyScales.AXOLOTL_FLUORESCENT),
    OCELOT_SP(FormIdentifiers.OCELOT_SP, Family.OCELOT, FormBodyScales.OCELOT),
    OCELOT_NOVA(FormIdentifiers.OCELOT_NOVA, Family.OCELOT, FormBodyScales.OCELOT),
    FAMILIAR_FOX_SP(FormIdentifiers.FAMILIAR_FOX_SP, Family.FAMILIAR_FOX, FormBodyScales.FAMILIAR_FOX_SP),
    UPGRADE_FAMILIAR_FOX(FormIdentifiers.UPGRADE_FAMILIAR_FOX, Family.FAMILIAR_FOX, FormBodyScales.FAMILIAR_FOX),
    FAMILIAR_FOX_MANCIANIMA(FormIdentifiers.FAMILIAR_FOX_MANCIANIMA, Family.FAMILIAR_FOX, FormBodyScales.FAMILIAR_FOX),
    FAMILIAR_FOX_RED(FormIdentifiers.FAMILIAR_FOX_RED, Family.FAMILIAR_FOX, FormBodyScales.FAMILIAR_FOX_RED),
    SNOW_FOX_SP(FormIdentifiers.SNOW_FOX_SP, Family.SNOW_FOX, FormBodyScales.SNOW_FOX),
    UPGRADE_SNOW_FOX(FormIdentifiers.UPGRADE_SNOW_FOX, Family.SNOW_FOX, FormBodyScales.SNOW_FOX),
    SNOW_FOX_FROSTSPINE(FormIdentifiers.SNOW_FOX_FROSTSPINE, Family.SNOW_FOX, FormBodyScales.SNOW_FOX),
    ANUBIS_WOLF_SP(FormIdentifiers.ANUBIS_WOLF_SP, Family.ANUBIS_WOLF, FormBodyScales.ANUBIS_WOLF),
    GOLDEN_SANDSTORM_SP(FormIdentifiers.GOLDEN_SANDSTORM_SP, Family.ANUBIS_WOLF, FormBodyScales.ANUBIS_WOLF),
    SPIDER_MOON_WEAVER(FormIdentifiers.SPIDER_MOON_WEAVER, Family.SPIDER, FormBodyScales.SPIDER_MOON_WEAVER),
    SPIDER_SALTICIDAE(FormIdentifiers.SPIDER_SALTICIDAE, Family.SPIDER, FormBodyScales.SPIDER_SALTICIDAE),
    ALLAY_CRYSTAL_SOUND(FormIdentifiers.ALLAY_SP, Family.ALLAY, FormBodyScales.ALLAY),
    DREAM_SPIRIT(FormIdentifiers.DREAM_SPIRIT, Family.ALLAY, FormBodyScales.ALLAY),
    FALLEN_ALLAY_SP(FormIdentifiers.FALLEN_ALLAY_SP, Family.ALLAY, FormBodyScales.ALLAY),
    WILD_CAT_SP(FormIdentifiers.WILD_CAT_SP, Family.WILD_CAT, FormBodyScales.WILD_CAT),
    WILD_CAT_NIGHTMARE(FormIdentifiers.WILD_CAT_NIGHTMARE, Family.WILD_CAT, FormBodyScales.WILD_CAT),
    UPGRADE_BAT(FormIdentifiers.UPGRADE_BAT, Family.BAT, FormBodyScales.BAT),
    UPGRADE_OCELOT(FormIdentifiers.UPGRADE_OCELOT, Family.OCELOT, FormBodyScales.OCELOT),
    UPGRADE_ANUBIS_WOLF(FormIdentifiers.UPGRADE_ANUBIS_WOLF, Family.ANUBIS_WOLF, FormBodyScales.ANUBIS_WOLF),
    UPGRADE_SPIDER(FormIdentifiers.UPGRADE_SPIDER, Family.SPIDER, FormBodyScales.SPIDER),
    ORCAFIS_BABY(FormIdentifiers.ORCAFIS_BABY, Family.ORCAFIS, .5f);

    public enum Family { ORIGINAL, BAT, AXOLOTL, OCELOT, FAMILIAR_FOX, SNOW_FOX, ANUBIS_WOLF, SPIDER, ALLAY, WILD_CAT, BOUGH, ORCAFIS }

    public static final Figurine DEFAULT = SNOW_FOX_3;
    // Keep pre-book stacks and placed blocks readable, but retire them from new collections.
    public static final List<Figurine> COLLECTION = Arrays.stream(values())
            .filter(form -> form != ORIGINAL_BEFORE_ENABLE).toList();
    static final EnumProperty<Figurine> PROPERTY = EnumProperty.of("form", Figurine.class);
    private final Identifier formId;
    private final Family family;
    private final float bodyScale;

    Figurine(String path, Family family, float bodyScale) {
        this(new Identifier("shape-shifter-curse", path), family, bodyScale);
    }

    Figurine(Identifier formId, Family family, float bodyScale) {
        this.formId = formId;
        this.family = family;
        this.bodyScale = bodyScale;
    }

    public Family family() { return family; }
    public float bodyScale() { return bodyScale; }

    public Identifier formId() {
        return formId;
    }

    @Override public String asString() {
        return formId.getPath();
    }

    public static Optional<Figurine> byName(String name) {
        return PROPERTY.parse(name);
    }

    public static Figurine fromStack(ItemStack stack) {
        NbtCompound state = stack.getSubNbt(BlockItem.BLOCK_STATE_TAG_KEY);
        return state == null ? DEFAULT : byName(state.getString(PROPERTY.getName())).orElse(DEFAULT);
    }

    public boolean isQuadruped() {
        return switch (this) {
            case OCELOT_3, FAMILIAR_FOX_3, SNOW_FOX_3, SNOW_FOX_3_SUB_MARBLED_POLECAT, ANUBIS_WOLF_3, FERAL_CAT_SP,
                    UPGRADE_OCELOT, OCELOT_SP, OCELOT_NOVA, FAMILIAR_FOX_SP, UPGRADE_FAMILIAR_FOX, FAMILIAR_FOX_MANCIANIMA,
                    FAMILIAR_FOX_RED, SNOW_FOX_SP, UPGRADE_SNOW_FOX, SNOW_FOX_FROSTSPINE, ANUBIS_WOLF_SP,
                    GOLDEN_SANDSTORM_SP, WILD_CAT_SP, WILD_CAT_NIGHTMARE, UPGRADE_ANUBIS_WOLF -> true;
            default -> false;
        };
    }
}
