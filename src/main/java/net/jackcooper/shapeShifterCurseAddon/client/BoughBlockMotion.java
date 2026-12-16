package net.jackcooper.shapeShifterCurseAddon.client;

import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.BlockItem;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.MathHelper;

/** The first six-tick stroke includes the curl. Further strokes start from the raised grip. */
final class BoughBlockMotion {
    private static final BoughClips CLIPS = BoughClips.INSTANCE;
    private static final int STROKE = 6;
    private static final int HOLD = 100;
    private static final int RETURN = 12;
    final ItemStack held;
    final boolean placing;
    private final float started;
    private float strokeStart;
    private float stop;
    private boolean lastBlock;

    BoughBlockMotion(ItemStack stack, float now) {
        held = stack.copyWithCount(1);
        placing = stack.getItem() instanceof BlockItem;
        started = strokeStart = now;
        stop = now + STROKE;
    }

    static boolean available() {
        return CLIPS.get("tail_work_first") != null && CLIPS.get("tail_work_swing") != null
                && CLIPS.get("tail_work_brace") != null && CLIPS.get("tail_work_return") != null;
    }

    void use(float now, boolean mining) {
        // Multiple placements may be accepted four ticks apart. Finish the current downstroke
        // and keep at most one successor, so input never rewinds the tip or builds a backlog.
        if (now >= stop) {
            strokeStart = now;
            stop = now + STROKE;
        } else if (!mining && stop - now <= STROKE) {
            stop += STROKE;
        }
        lastBlock = false;
    }

    boolean matches(ItemStack hand) {
        return hand.isOf(held.getItem()) || placing && hand.isEmpty();
    }

    boolean tick(PlayerEntity player) {
        ItemStack hand = player.getMainHandStack();
        if (!matches(hand)) return false;
        lastBlock = hand.isEmpty();
        return player.age < release() + RETURN;
    }

    private float release() {
        return stop + (lastBlock ? 0 : HOLD);
    }

    boolean carrying(float now) {
        return now < release();
    }

    ItemStack displayed(PlayerEntity player, float now) {
        float phase = (now - strokeStart) % STROKE;
        // The block leaves the tip just before contact. The next one is drawn on recoil.
        if (placing && now < stop && phase >= 3f) return ItemStack.EMPTY;
        ItemStack hand = player.getMainHandStack();
        return hand.isOf(held.getItem()) ? hand : held;
    }

    private static float pulse(float t) {
        float s = MathHelper.sin(MathHelper.PI * MathHelper.clamp(t, 0, 1));
        return s * s;
    }

    void apply(float now, boolean planted, String[] names, float[] pose, float[] scratch) {
        float elapsed = Math.max(0, now - started);
        float resting = now - stop;
        float returning = now - release();
        float phase = resting >= 0 ? 0 : Math.max(0, now - strokeStart) % STROKE;
        float lean = -2.628365f * pulse(phase / 3.6f) + 3.690523f * pulse((phase - 2) / 4);
        float weight = MathHelper.clamp(Math.min(elapsed, (RETURN - returning) / 3f), 0, 1);
        weight = weight * weight * (3 - 2 * weight);
        if (planted) CLIPS.get("tail_work_brace").sampleBrace(.6f + elapsed / 20, lean, scratch);
        var clip = CLIPS.get(returning >= 0 ? "tail_work_return"
                : elapsed < STROKE ? "tail_work_first" : "tail_work_swing");
        float seconds = (returning >= 0 ? returning : phase) / 20;
        for (int i = 0; i < names.length; i++) {
            int o = i * BoughClips.STRIDE;
            String name = names[i];
            boolean tail = name.length() == 6 && name.startsWith("tail_");
            if (tail) {
                clip.sampleBone(o, seconds, scratch);
                // Only fade out the difference from the arriving gait. Fading the whole pose
                // would also slow down the first tick of the already eased six-tick curl.
                if (elapsed < 1) {
                    clip.offsetFromStart(pose, scratch, o, 1 - weight);
                    System.arraycopy(scratch, o, pose, o, BoughClips.STRIDE);
                    continue;
                }
                if (resting > 0 && returning < 0 && (name.equals("tail_5") || name.equals("tail_6"))) {
                    float sway = resting * MathHelper.TAU / HOLD;
                    scratch[o] -= (name.equals("tail_5") ? 1.5f : .95f) * MathHelper.sin(2 * sway);
                    scratch[o + 1] -= 1.25f * MathHelper.sin(sway);
                }
            } else if (planted) {
                if (name.equals("BipedHead")) {
                    clip.sample(seconds, scratch, o, 3, false);
                    if (resting >= 0 && returning < 0) {
                        float settle = MathHelper.clamp(resting / 7.8f, 0, 1);
                        scratch[o] = MathHelper.lerp(settle, scratch[o], 20);
                        scratch[o + 1] *= 1 - settle;
                    }
                }
            } else continue;
            BoughAnimation.blendBone(pose, scratch, pose, o, weight);
        }
    }
}
