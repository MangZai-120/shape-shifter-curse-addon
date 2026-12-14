package net.jackcooper.shapeShifterCurseAddon.ability.fruit;

import java.util.List;
import net.jackcooper.shapeShifterCurseAddon.sound.GardenSound;

public enum PlantKind {
    POD("twin_pod", 12, 30, 2, 2, 0xa4eb69, GardenSound.POD),
    NUT("nut_lobber", 20, 40, 20, 6, 0xffb362, GardenSound.LOB),
    BERRY("burst_berry", 16, 60, 27, 4, 0xff768d, GardenSound.BERRY),
    DEW("dew_bloom", 5, 40, 18, 2, 0x62edd9, GardenSound.PULSE),
    HONEY("honey_drop", 16, 30, 16, 3, 0xf9da7a, GardenSound.HONEY);

    public static final List<PlantKind> TYPES = List.of(values());
    public final String key;
    public final int range, cycle, release, amount, color;

    public final GardenSound releaseSound;

    PlantKind(String kind, int range, int cycle, int release, int amount, int color, GardenSound releaseSound) {
        this.releaseSound = releaseSound;
        this.key = "fruit_" + kind;
        this.range = range;
        this.cycle = cycle;
        this.release = release;
        this.amount = amount;
        this.color = color;
    }

    public boolean healer() { return this == DEW || this == HONEY; }

    public static PlantKind of(int index) {
        return index >= 0 && index < TYPES.size() ? TYPES.get(index) : null;
    }
}
