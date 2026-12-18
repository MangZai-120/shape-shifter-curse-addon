package net.jackcooper.shapeShifterCurseAddon.client;

import net.jackcooper.shapeShifterCurseAddon.ability.BoughStance;
import net.jackcooper.shapeShifterCurseAddon.ability.BoughTailStrike;
import net.jackcooper.shapeShifterCurseAddon.ability.BoughParryStroke;
import net.jackcooper.shapeShifterCurseAddon.sound.AddonSoundRange;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.Vec3d;

enum BoughAction {
    SLASH_1("tail_attack_1", Kind.TAIL),
    SLASH_2("tail_attack_2", Kind.TAIL),
    THRUST("tail_attack_3", Kind.TAIL),
    HAMMER_LEFT("tail_hammer_sweep_left", Kind.TAIL),
    HAMMER_RIGHT("tail_hammer_sweep_right", Kind.TAIL),
    SLAM("tail_hammer_slam", Kind.TAIL),
    FRONT("tail_block_front", Kind.BLOCK),
    RIGHT("tail_block_right", Kind.BLOCK),
    LEFT("tail_block_left", Kind.BLOCK),
    BACK("tail_block_back", Kind.BLOCK),
    FRONT_RIGHT("tail_block_front_right", Kind.BLOCK),
    BACK_RIGHT("tail_block_back_right", Kind.BLOCK),
    BACK_LEFT("tail_block_back_left", Kind.BLOCK),
    FRONT_LEFT("tail_block_front_left", Kind.BLOCK),
    HAND_1("hand_attack_1", Kind.HAND),
    HAND_2("hand_attack_2", Kind.HAND),
    HAND_3("hand_attack_3", Kind.HAND);

    private enum Kind { TAIL, BLOCK, HAND }

    final String clip;
    private final Kind kind;

    BoughAction(String clip, Kind kind) {
        this.clip = clip;
        this.kind = kind;
    }

    static BoughAction byId(int id) {
        return switch (id) {
            case 1 -> SLASH_1;
            case 2 -> SLASH_2;
            case 3 -> THRUST;
            case BoughStance.HAMMER_LEFT -> HAMMER_LEFT;
            case BoughStance.HAMMER_RIGHT -> HAMMER_RIGHT;
            case BoughStance.HAMMER_SLAM -> SLAM;
            case BoughStance.TAIL_BLOCK_FRONT -> FRONT;
            case BoughStance.TAIL_BLOCK_RIGHT -> RIGHT;
            case BoughStance.TAIL_BLOCK_LEFT -> LEFT;
            case BoughStance.TAIL_BLOCK_BACK -> BACK;
            case BoughStance.HAND_1 -> HAND_1;
            case BoughStance.HAND_2 -> HAND_2;
            case BoughStance.HAND_3 -> HAND_3;
            default -> null;
        };
    }

    boolean hammerSlash() { return this == HAMMER_LEFT || this == HAMMER_RIGHT; }

    boolean isHammer() { return hammerSlash() || this == SLAM; }

    boolean isHand() { return kind == Kind.HAND; }

    boolean isTailStrike() { return kind == Kind.TAIL; }

    boolean isBlock() { return kind == Kind.BLOCK; }

    private float windup() {
        return switch (this) {
            case THRUST -> BoughTailStrike.THRUST_CONTACT;
            case SLASH_1, SLASH_2 -> BoughTailStrike.SLASH_CONTACT;
            default -> 0f;
        };
    }

    // Play the original windup at double speed, then follow the authored return at normal speed.
    float clipTime(float elapsed) {
        return elapsed + Math.min(elapsed, windup());
    }

    float elapsedTime(float clipTime) {
        return clipTime - Math.min(clipTime * .5f, windup());
    }

    static BoughAction forSector(BoughParryStroke.Sector sector) {
        return switch (sector) {
            case FRONT -> FRONT;
            case FRONT_RIGHT -> FRONT_RIGHT;
            case RIGHT -> RIGHT;
            case BACK_RIGHT -> BACK_RIGHT;
            case BACK -> BACK;
            case BACK_LEFT -> BACK_LEFT;
            case LEFT -> LEFT;
            case FRONT_LEFT -> FRONT_LEFT;
        };
    }

    static void playBlockSound(ClientWorld world, Vec3d pos) {
        play(world, pos, SoundEvents.BLOCK_ANVIL_PLACE, 0.4875f);
        play(world, pos, SoundEvents.ITEM_SHIELD_BLOCK, 1f);
    }

    private static void play(ClientWorld world, Vec3d pos, SoundEvent sound, float volume) {
        world.playSound(pos.x, pos.y, pos.z, AddonSoundRange.extend(sound, volume), SoundCategory.PLAYERS, volume, 1f, false);
    }
}
