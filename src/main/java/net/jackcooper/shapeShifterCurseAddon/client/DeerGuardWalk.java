package net.jackcooper.shapeShifterCurseAddon.client;

import dev.kosmx.playerAnim.api.TransformType;
import dev.kosmx.playerAnim.api.layered.IAnimation;
import dev.kosmx.playerAnim.api.layered.KeyframeAnimationPlayer;
import dev.kosmx.playerAnim.core.util.Vec3f;
import dev.kosmx.playerAnim.minecraftApi.PlayerAnimationFactory;
import dev.kosmx.playerAnim.minecraftApi.PlayerAnimationRegistry;
import net.jackcooper.shapeShifterCurseAddon.util.FormIdentifiers;
import net.jackcooper.shapeShifterCurseAddon.util.FormUtils;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;
import net.onixary.shapeShifterCurseFabric.player_animation.v3.IPlayerAnimController;

/** Blend SSC's own walk into the planted limbs of its antler guard. */
final class DeerGuardWalk implements IAnimation {
    private static final Identifier BLOCK = new Identifier("shape-shifter-curse", "antler_block");
    private static final Identifier WALK = new Identifier("shape-shifter-curse", "sika_deer_3_walk");
    // Vanilla limb distance advances by four units per block. A braced stride covers 1.25 blocks.
    private static final float STRIDE = 5f;
    private final AbstractClientPlayerEntity player;
    private KeyframeAnimationPlayer walk;
    private float weight;
    private float heightOffset;

    private DeerGuardWalk(AbstractClientPlayerEntity player) {
        this.player = player;
    }

    static void register() {
        // SSC's form layer is priority 1. Leave higher-priority actions free to override the walk.
        PlayerAnimationFactory.ANIMATION_DATA_FACTORY.registerFactory(null, 2, DeerGuardWalk::new);
    }

    @Override
    public boolean isActive() {
        return weight > 0;
    }

    @Override
    public void setupAnim(float delta) {
        weight = 0;
        if (!(player instanceof IPlayerAnimController controller)
                || !BLOCK.equals(controller.shape_shifter_curse$getPowerAnimationID())
                || !player.isAlive() || !player.isOnGround() || player.hasVehicle()
                || player.isSleeping() || player.isSwimming()) return;
        var form = FormUtils.getCurrentFormId(player);
        if (!FormIdentifiers.SIKA_DEER.equals(form) && !FormIdentifiers.UPGRADE_SIKA_DEER.equals(form)
                && !FormIdentifiers.CROWNWOOD.equals(form)) return;

        float speed = player.limbAnimator.getSpeed(delta);
        if (speed <= .01f) return;
        var clip = PlayerAnimationRegistry.getAnimation(WALK);
        if (clip == null || !clip.isInfinite || clip.endTick <= clip.returnToTick) return;
        if (walk == null || walk.getData() != clip) walk = new KeyframeAnimationPlayer(clip, clip.returnToTick);

        // Sample by distance, including sub-ticks, without advancing the player's actual SSC animation.
        float cycle = MathHelper.fractionalPart(player.limbAnimator.getPos(delta) / STRIDE);
        float frame = clip.returnToTick + cycle * (clip.endTick - clip.returnToTick);
        int tick = MathHelper.floor(frame);
        int steps = Math.floorMod(tick - walk.getCurrentTick(), clip.endTick - clip.returnToTick + 1);
        for (int i = 0; i < steps; i++) walk.tick();
        walk.setupAnim(frame - tick);
        weight = Math.min(.68f, (speed - .01f) * 3.2f);
    }

    @Override
    public Vec3f get3DTransform(String part, TransformType type, float delta, Vec3f base) {
        if (type == TransformType.POSITION && part.equals("body")) {
            // The body track is in blocks. Limb pivots are in pixels below that root.
            float walkHeight = walk.get3DTransform(part, type, delta, base).getY();
            heightOffset = (base.getY() - walkHeight) * 16;
            return base;
        }
        boolean upper;
        switch (part) {
            case "leftLeg", "rightLeg", "leftArm", "rightArm" -> upper = true;
            case "LeftForeArm", "RightForeArm", "LeftCalf", "RightCalf", "LeftArch", "RightArch" -> upper = false;
            default -> { return base; }
        }
        if (type == TransformType.ROTATION) {
            float pitch = walk.get3DTransform(part, type, delta, base).getX();
            return new Vec3f(MathHelper.lerp(weight, base.getX(), pitch), base.getY(), base.getZ());
        }
        if (upper && type == TransformType.POSITION) {
            Vec3f step = walk.get3DTransform(part, type, delta, base);
            return new Vec3f(base.getX(), MathHelper.lerp(weight, base.getY(), step.getY() + heightOffset),
                    MathHelper.lerp(weight, base.getZ(), step.getZ()));
        }
        return base;
    }
}
