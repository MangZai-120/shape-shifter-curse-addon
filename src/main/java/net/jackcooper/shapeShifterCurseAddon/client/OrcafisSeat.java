package net.jackcooper.shapeShifterCurseAddon.client;

import net.jackcooper.shapeShifterCurseAddon.SscAddon;
import net.jackcooper.shapeShifterCurseAddon.util.FormIdentifiers;
import net.jackcooper.shapeShifterCurseAddon.util.FormUtils;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.Identifier;
import net.onixary.shapeShifterCurseFabric.player_form.IForm;
import net.onixary.shapeShifterCurseFabric.player_form.PlayerFormBodyType;
import net.onixary.shapeShifterCurseFabric.player_form.RegPlayerForms;
import net.onixary.shapeShifterCurseFabric.player_form.forms.Form_AnubisWolf3;
import net.onixary.shapeShifterCurseFabric.player_form.forms.Form_Bat3;
import net.onixary.shapeShifterCurseFabric.player_form.forms.Form_Ocelot3;
import net.onixary.shapeShifterCurseFabric.player_form.forms.Form_Spider3;

/** The support point is measured on the posed rider, before Pehkui scaling. */
enum OrcafisSeat {
    BIPED(4, .16f, .56f),
    SHORT_LEGS(4, .12f, .38f),
    YOUNG_OCELOT(4, .12f, .43f),
    BAT(5, -.06f, -.04f),
    ALLAY(4, 0, .56f),
    AXOLOTL(4, .12f, .36f),
    SPIDER(4, 0, .62f),
    COCOON(4, 0, .02f),
    // The ride pose braces both hands on the sloping chest, ahead of the folded hind legs.
    BOUGH(8.5f, .46f, .735f),
    PAWS(3.5f, .29f, .055f),
    OCELOT(3, .30f, .29f),
    WOLF(3, .27f, -.065f),
    DEER(1.5f, .42f, .04f),
    SHEEP(2, .39f, .11f);

    final float backPixels;
    final float forward;
    final float height;

    OrcafisSeat(float backPixels, float forward, float height) {
        this.backPixels = backPixels;
        this.forward = forward;
        this.height = height;
    }

    static OrcafisSeat forRider(PlayerEntity rider) {
        if (rider.hasStatusEffect(SscAddon.SHEEP_FORM)) return SHEEP;
        IForm form = FormUtils.getCurrentForm(rider);
        if (form == null) return BIPED;
        Identifier id = form.getFormID();
        if (FormIdentifiers.SIKA_DEER.equals(id) || FormIdentifiers.UPGRADE_SIKA_DEER.equals(id)
                || FormIdentifiers.MISTVEIL.equals(id) || FormIdentifiers.CROWNWOOD.equals(id)) return DEER;
        if (form instanceof Form_Ocelot3) return OCELOT;
        if (form instanceof Form_AnubisWolf3 || FormIdentifiers.ANUBIS_WOLF_SP.equals(id)
                || FormIdentifiers.GOLDEN_SANDSTORM_SP.equals(id) || form == RegPlayerForms.SNOW_FOX_3) return WOLF;
        if (form.getBodyType() == PlayerFormBodyType.FERAL) return PAWS;
        if (form instanceof Form_Bat3) return BAT;
        if (form instanceof Form_Spider3) return SPIDER;
        if (form == RegPlayerForms.SPIDER_1) return COCOON;
        if (form == RegPlayerForms.OCELOT_2) return YOUNG_OCELOT;
        if (form == RegPlayerForms.BAT_2 || form == RegPlayerForms.FAMILIAR_FOX_2
                || form == RegPlayerForms.SNOW_FOX_2) return SHORT_LEGS;
        if (form == RegPlayerForms.AXOLOTL_3 || FormIdentifiers.AXOLOTL_SP.equals(id)
                || FormIdentifiers.UPGRADE_AXOLOTL.equals(id) || FormIdentifiers.AXOLOTL_FLUORESCENT.equals(id)
                || FormIdentifiers.AXOLOTL_ALING.equals(id)) return AXOLOTL;
        if (form == RegPlayerForms.ALLAY_SP || FormIdentifiers.ALLAY_SP.equals(id)
                || FormIdentifiers.FALLEN_ALLAY_SP.equals(id)) return ALLAY;
        if (FormIdentifiers.BOUGH.equals(id)) return BOUGH;
        return BIPED;
    }
}
