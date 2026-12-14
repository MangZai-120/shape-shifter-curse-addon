package net.jackcooper.shapeShifterCurseAddon.ability.silk;

import net.jackcooper.shapeShifterCurseAddon.skill.FormSkillLoadout;
import net.jackcooper.shapeShifterCurseAddon.util.FormIdentifiers;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.Identifier;

public enum MoonSilk {
    SNARE(FormSkillLoadout.MOON_SNARE, 2, 12),
    CURTAIN(FormSkillLoadout.MOON_CURTAIN, 3, 20);

    public static final Identifier INPUT = new Identifier("ssc_addon", "moon_silk");
    public static final Identifier SYNC = new Identifier("ssc_addon", "moon_silk_sync");
    public static final int LIFETIME = 600, OPEN_TIME = 160, REACH = 20, TRIGGER_RANGE = 32;

    public final String id;
    public final int index;
    public final int cost;
    public final Identifier first, second;

    MoonSilk(String id, int index, int cost) {
        this.id = id;
        this.index = index;
        this.cost = cost;
        first = new Identifier("ssc_addon", id);
        second = new Identifier("ssc_addon", id + "_second");
    }

    public int slot(PlayerEntity player) {
        return FormSkillLoadout.slotOf(player, FormIdentifiers.SPIDER_MOON_WEAVER, index);
    }

    public enum Action {
        SNARE_START(SNARE), SNARE_END(SNARE), FLOOR_START(CURTAIN), FLOOR_END(CURTAIN),
        WALL(CURTAIN), TOGGLE(CURTAIN), CANCEL(null);
        public final MoonSilk silk;
        Action(MoonSilk silk) { this.silk = silk; }
    }
}
