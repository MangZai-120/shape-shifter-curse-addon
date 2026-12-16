package net.jackcooper.shapeShifterCurseAddon.client;

import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.jackcooper.shapeShifterCurseAddon.ability.BoughTailStrike;
import net.jackcooper.shapeShifterCurseAddon.ability.BoughWeapons;
import net.jackcooper.shapeShifterCurseAddon.item.BoughTailWeaponItem;
import net.minecraft.client.render.item.ItemRenderer;
import net.minecraft.item.ItemStack;
import software.bernie.geckolib.cache.GeckoLibCache;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.model.json.ModelTransformationMode;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;
import net.onixary.shapeShifterCurseFabric.render.form_render.FormRenderer;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.util.RenderUtils;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;

final class BoughTailAim {
    private static final Identifier GRIP_MODEL = new Identifier("ssc_addon", "geo/equipment/bough_work_grip.geo.json");
    private static final Identifier GRIP_TEXTURE = new Identifier("ssc_addon", "textures/equipment/bough_work_grip.png");
    private static final Quaternionf GRIP = new Quaternionf().rotationZYX(-.79f * MathHelper.RADIANS_PER_DEGREE,
            -10.80101f * MathHelper.RADIANS_PER_DEGREE, -144.12523f * MathHelper.RADIANS_PER_DEGREE);
    private static final Quaternionf TOOL = new Quaternionf().rotationZYX(0,
            -7f * MathHelper.RADIANS_PER_DEGREE, 99f * MathHelper.RADIANS_PER_DEGREE);
    private static final Quaternionf HANDLE = new Quaternionf().rotationY(-MathHelper.HALF_PI).rotateZ(MathHelper.PI / 4);
    private final GeoBone[] chain;
    private final Quaternionf spearRotation = new Quaternionf();
    private final Quaternionf beltRotation = new Quaternionf();
    private final String[] trackNames;
    private final int[] offsets;
    private final int tailStart;
    private final float[] jointAngles;
    private final Quaternionf parent = new Quaternionf(), local = new Quaternionf(), steered = new Quaternionf();
    private final Matrix3f rotation = new Matrix3f();
    private final Vector3f axis = new Vector3f(), angles = new Vector3f();
    private final Vector3f bladeRoot = new Vector3f(), bladeTip = new Vector3f();
    private final Quaternionf parryBladeRoll = new Quaternionf();
    private final Quaternionf swordRotation = new Quaternionf();
    private final Matrix4f boneMatrix = new Matrix4f();
    private final Matrix3f boneNormal = new Matrix3f();
    private final Matrix3f stretched = new Matrix3f(), rigid = new Matrix3f();
    private final Matrix4f hammerCorrection = new Matrix4f();
    private final MatrixStack renderedBones = new MatrixStack();
    private final float[] trailPose;
    private final BoughJumpPose jumpPose;
    private final BoughParryRig parry;
    private final BoughHammerPose hammerPose;

    BoughTailAim(GeoBone tip, String[] names) {
        trackNames = names;
        var ancestors = new ArrayList<GeoBone>();
        for (GeoBone b = tip; b != null; b = b.getParent()) ancestors.add(b);
        Collections.reverse(ancestors);
        chain = ancestors.toArray(GeoBone[]::new);
        offsets = new int[chain.length];
        var tracks = Arrays.asList(names);
        int root = chain.length;
        for (int i = 0; i < chain.length; i++) {
            chain[i].saveInitialSnapshot();
            offsets[i] = tracks.indexOf(chain[i].getName()) * BoughClips.STRIDE;
            if (chain[i].getName().equals("tail_1")) root = i;
        }
        tailStart = root;
        jointAngles = new float[chain.length - tailStart];
        trailPose = new float[names.length * BoughClips.STRIDE];
        var clips = BoughClips.INSTANCE;
        jumpPose = names == clips.bones ? clips.jumpPose : new BoughJumpPose(names);
        if (tip != null) {
            bladeRoot.set(tip.getPivotX(), tip.getPivotY(), tip.getPivotZ()).div(16f);
            bladeTip.set(bladeRoot);
            // The distal corner belongs to a rotated flat cube, well beyond the final joint's pivot.
            MatrixStack stack = new MatrixStack();
            Vector3f v = new Vector3f();
            for (var cube : tip.getCubes()) {
                stack.push();
                RenderUtils.translateToPivotPoint(stack, cube);
                RenderUtils.rotateMatrixAroundCube(stack, cube);
                RenderUtils.translateAwayFromPivotPoint(stack, cube);
                for (var quad : cube.quads()) {
                    if (quad == null) continue;
                    for (var vertex : quad.vertices()) {
                        stack.peek().getPositionMatrix().transformPosition(v.set(vertex.position()));
                        if (v.distanceSquared(bladeRoot) > bladeTip.distanceSquared(bladeRoot)) bladeTip.set(v);
                    }
                }
                stack.pop();
            }
        }
        if (bladeTip.distanceSquared(bladeRoot) > 1e-8f) {
            // Present the flat cutting face to the owner. Rotating along the blade fixes both its socket and contact tip.
            axis.set(bladeTip).sub(bladeRoot).normalize();
            parryBladeRoll.rotationAxis(55f * MathHelper.RADIANS_PER_DEGREE, axis);
            // Generated sword models run diagonally from pommel to point in their texture plane.
            beltRotation.rotationTo(0, 1, 0, axis.x, axis.y, axis.z);
            spearRotation.rotationX(-8f * MathHelper.RADIANS_PER_DEGREE).mul(beltRotation);
            swordRotation.set(beltRotation)
                    .rotateY(90f * MathHelper.RADIANS_PER_DEGREE).rotateZ(45f * MathHelper.RADIANS_PER_DEGREE);
        }
        hammerPose = new BoughHammerPose(chain, offsets, tailStart, bladeRoot, bladeTip, beltRotation);
        parry = new BoughParryRig(chain, offsets, tailStart, bladeTip);
    }

    void fitParry(float[] pose, BoughClips.Clip clip, BoughParryVisual stroke, float ticks) {
        parry.fit(pose, trailPose, clip, stroke, ticks);
    }

    boolean canTrace(String[] names) {
        return trackNames == names && bladeTip.distanceSquared(bladeRoot) > 1e-8f;
    }

    void renderedBlade(Matrix4f root, Vector3f tip, Vector3f base) {
        renderedBlade(root, false, tip, base);
    }

    void renderedBlade(Matrix4f root, boolean hammer, Vector3f tip, Vector3f base) {
        renderedBones.push();
        renderedBones.peek().getPositionMatrix().set(root);
        for (GeoBone bone : chain) RenderUtils.prepMatrixForBone(renderedBones, bone);
        traceEdge(renderedBones.peek().getPositionMatrix(), hammer, null, tip, base);
        renderedBones.pop();
    }

    void sampleBlade(PlayerEntity player, float delta, float seconds, BoughAction action, float pitch,
                     BoughClips.Clip strike, BoughGait gait, float gaitClock,
                     BoughJumpMotion jump, float sampleTime, Matrix4f root, Vector3f tip, Vector3f base) {
        sampleTracks(strike, seconds, gait, gaitClock, action.hammerSlash() && player.isOnGround());
        if (gait != null) jump.overlay(jumpPose, trailPose, sampleTime, true);
        apply(player, delta, seconds, action, pitch, trailPose, trailPose);
        sampleBlade(root, action.hammerSlash(), tip, base);
    }

    void sampleFirstPersonBlade(BoughClips.Clip strike, float seconds, boolean hammer, Matrix4f root, Vector3f tip, Vector3f base) {
        sampleTracks(strike, seconds, null, 0, false);
        sampleBlade(root, hammer, tip, base);
    }

    private void sampleTracks(BoughClips.Clip strike, float seconds, BoughGait gait, float gaitClock, boolean hammerOnGait) {
        for (int i = 0; i < chain.length; i++) {
            if (offsets[i] < 0) continue;
            if (i < tailStart && gait != null) {
                gait.sample(gaitClock, trailPose, offsets[i], BoughClips.STRIDE);
                if (hammerOnGait) strike.sample(seconds, trailPose, offsets[i], BoughClips.STRIDE, true);
            } else strike.sampleBone(offsets[i], seconds, trailPose);
        }
    }

    private void sampleBlade(Matrix4f root, boolean hammer, Vector3f tip, Vector3f base) {
        boneMatrix.set(root);
        for (int i = 0; i < chain.length; i++) transformBone(i, trailPose);
        traceEdge(boneMatrix, hammer, trailPose, tip, base);
    }

    private void traceEdge(Matrix4f frame, boolean hammer, float[] pose, Vector3f tip, Vector3f base) {
        if (!hammer) {
            frame.transformPosition(bladeTip, tip);
            frame.transformPosition(bladeRoot, base);
            return;
        }
        // Sample the same rigid iron head as drawTailWeapon, including on frames between renders.
        renderedBones.push();
        renderedBones.peek().getPositionMatrix().set(frame);
        renderedBones.translate(bladeRoot.x, bladeRoot.y, bladeRoot.z);
        keepHammerRigid(renderedBones, pose, false);
        renderedBones.multiply(beltRotation);
        var head = renderedBones.peek().getPositionMatrix();
        head.transformPosition(BoughHammerPose.CORE_X, BoughHammerPose.CORE_Y + BoughHammerPose.CORE_HALF, 0, tip);
        head.transformPosition(BoughHammerPose.CORE_X, BoughHammerPose.CORE_Y - BoughHammerPose.CORE_HALF, 0, base);
        renderedBones.pop();
    }

    void drawMountedItem(FormRenderer renderer, PlayerEntity player, MatrixStack matrices, VertexConsumerProvider buffers,
                         int light, int overlay, BoughBlockMotion work, float delta) {
        ItemStack accessory = BoughTailWeaponItem.mounted(player);
        if (chain.length == 0 || work == null && accessory.isEmpty() && !BoughWeapons.mainHandOnTail(player)) return;
        matrices.push();
        try {
            // Same SSC pre-render origin as the axolotl's tail flint.
            matrices.translate(0.5, 0.51, 0.5);
            for (GeoBone bone : chain) RenderUtils.prepMatrixForBone(matrices, bone);
            if (work != null) drawWorkItem(work, renderer, player, matrices, buffers, light, overlay, delta);
            else if (accessory.isEmpty()) drawSwordAtTip(player, matrices, buffers, light, overlay);
            else drawTailWeapon(accessory, renderer, matrices, buffers, light, overlay, null, false);
        } finally {
            matrices.pop();
        }
    }

    private void drawWorkItem(BoughBlockMotion work, FormRenderer renderer, PlayerEntity player, MatrixStack matrices,
                              VertexConsumerProvider buffers, int light, int overlay, float delta) {
        ItemStack stack = work.displayed(player, player.age + delta);
        if (stack.isEmpty()) return;
        // The grip is a fixed child of tail_6 in the approved Blockbench rig. Neither item
        // has a second swing transform or a look-direction constraint.
        matrices.translate(bladeRoot.x, bladeRoot.y + 12.8f / 16, bladeRoot.z - 2.93f / 16);
        matrices.multiply(GRIP);
        if (!work.placing) matrices.multiply(TOOL);
        var grip = GeckoLibCache.getBakedModels().get(GRIP_MODEL);
        if (grip != null) {
            var layer = RenderLayer.getEntityCutoutNoCull(GRIP_TEXTURE);
            String name = work.placing ? "block" : "tool";
            var bone = grip.getBone(name).orElseThrow(() -> new IllegalStateException("Missing " + name + " in " + GRIP_MODEL));
            renderer.renderCubesOfBone(matrices, bone, buffers.getBuffer(layer), light, overlay, 1, 1, 1, 1);
        }
        if (work.placing) {
            matrices.translate(0, 0, .74f / 16);
            matrices.scale(.35625f, .35625f, .35625f);
        } else {
            // Flat item textures have a diagonal handle running from bottom left to top right.
            matrices.multiply(HANDLE);
            matrices.scale(.88f, .88f, .88f);
            matrices.translate(.14f, .14f, 0);
        }
        MinecraftClient.getInstance().getItemRenderer().renderItem(stack, ModelTransformationMode.NONE,
                light, overlay, matrices, buffers, player.getWorld(), player.getId());
    }

    private void drawTailWeapon(ItemStack stack, FormRenderer renderer, MatrixStack matrices, VertexConsumerProvider buffers,
                                int light, int overlay, float[] pose, boolean parrying) {
        BoughTailWeaponItem weapon = (BoughTailWeaponItem)stack.getItem();
        var model = GeckoLibCache.getBakedModels().get(weapon.head.model);
        if (model == null) return;
        var layer = RenderLayer.getEntityCutoutNoCull(weapon.texture);
        var buffer = ItemRenderer.getArmorGlintConsumer(buffers, layer, false, stack.hasGlint());
        matrices.translate(bladeRoot.x, bladeRoot.y, bladeRoot.z);
        if (weapon.head == BoughTailWeaponItem.Head.HAMMER) keepHammerRigid(matrices, pose, parrying);
        matrices.multiply(weapon.head == BoughTailWeaponItem.Head.SPEAR ? spearRotation : beltRotation);
        for (GeoBone mount : model.topLevelBones()) {
            matrices.push();
            try {
                matrices.translate(-mount.getPivotX() / 16f, -mount.getPivotY() / 16f, -mount.getPivotZ() / 16f);
                renderer.renderRecursively(matrices, renderer.realAnimatable, mount, layer, buffers, buffer, true,
                        MinecraftClient.getInstance().getTickDelta(), light, overlay, 1, 1, 1, 1);
            } finally {
                matrices.pop();
            }
        }
    }

    // Keep the socket on the animated tail, but do not stretch the iron head with the attack keyframes.
    private void keepHammerRigid(MatrixStack matrices, float[] pose, boolean parrying) {
        stretched.identity();
        rigid.identity();
        boolean scaled = false;
        for (int i = 0; i < chain.length; i++) {
            GeoBone bone = chain[i];
            int o = offsets[i];
            float sx, sy, sz;
            if (pose == null) {
                local.rotationZYX(bone.getRotZ(), bone.getRotY(), bone.getRotX());
                sx = bone.getScaleX(); sy = bone.getScaleY(); sz = bone.getScaleZ();
            } else {
                var bind = bone.getInitialSnapshot();
                float x = bind.getRotX(), y = bind.getRotY(), z = bind.getRotZ();
                sx = sy = sz = 1f;
                if (o >= 0) {
                    x -= pose[o] * MathHelper.RADIANS_PER_DEGREE;
                    y -= pose[o + 1] * MathHelper.RADIANS_PER_DEGREE;
                    z += pose[o + 2] * MathHelper.RADIANS_PER_DEGREE;
                    sx = pose[o + 6]; sy = pose[o + 7]; sz = pose[o + 8];
                }
                local.rotationZYX(z, y, x);
            }
            stretched.rotate(local).scale(sx, sy, sz);
            rigid.rotate(local);
            scaled |= sx != 1f || sy != 1f || sz != 1f;
        }
        if (!scaled || Math.abs(stretched.determinant()) < 1e-6f) return;
        if (parrying) {
            stretched.rotate(parryBladeRoll);
            rigid.rotate(parryBladeRoll);
        }
        stretched.invert().mul(rigid);
        matrices.peek().getPositionMatrix().mul(hammerCorrection.set(stretched));
        matrices.peek().getNormalMatrix().mul(stretched.normal(boneNormal));
    }

    private void drawSwordAtTip(PlayerEntity player, MatrixStack matrices, VertexConsumerProvider buffers, int light, int overlay) {
        matrices.translate(bladeTip.x, bladeTip.y, bladeTip.z);
        matrices.multiply(swordRotation);
        // Seat the grip in the stinger so the pommel overlaps the last tail segment.
        matrices.translate(0.19, 0.19, 0);
        MinecraftClient.getInstance().getItemRenderer().renderItem(player.getMainHandStack(),
                ModelTransformationMode.NONE, light, overlay, matrices, buffers, player.getWorld(), player.getId());
    }

    void drawFirstPerson(BoughClips.Clip strike, float seconds, Matrix4f root, FormRenderer renderer,
                         WorldRenderContext ctx, PlayerEntity player, RenderLayer layer, int light, int overlay) {
        sampleTracks(strike, seconds, null, 0, false);
        BoughAnimation.blendHammerReturn(player, player.age + ctx.tickDelta(), trailPose);
        drawTail(trailPose, root, renderer, ctx, player, layer, light, overlay, false, null);
    }

    void drawTail(float[] pose, Matrix4f root, FormRenderer renderer, WorldRenderContext ctx, PlayerEntity player,
                  RenderLayer layer, int light, int overlay, boolean parrying, BoughBlockMotion work) {
        var matrices = ctx.matrixStack();
        var buffer = ctx.consumers().getBuffer(layer);
        boneMatrix.set(root);
        for (int i = 0; i < chain.length; i++) {
            transformBone(i, pose);
            if (i < tailStart) continue;
            if (parrying && i == chain.length - 1) {
                boneMatrix.translate(bladeRoot).rotate(parryBladeRoll).translate(-bladeRoot.x, -bladeRoot.y, -bladeRoot.z);
            }
            matrices.push();
            matrices.multiplyPositionMatrix(boneMatrix);
            matrices.peek().getNormalMatrix().mul(boneMatrix.normal(boneNormal));
            boolean tip = i == chain.length - 1;
            ItemStack accessory = tip && work == null ? BoughTailWeaponItem.mounted(player) : ItemStack.EMPTY;
            if (accessory.isEmpty()) {
                renderer.renderCubesOfBone(matrices, chain[i], buffer, light, overlay, 1f, 1f, 1f, 1f);
                if (tip && work != null) drawWorkItem(work, renderer, player, matrices, ctx.consumers(), light, overlay, ctx.tickDelta());
                else if (tip && BoughWeapons.mainHandOnTail(player)) drawSwordAtTip(player, matrices, ctx.consumers(), light, overlay);
            } else {
                drawTailWeapon(accessory, renderer, matrices, ctx.consumers(), light, overlay, pose, parrying);
            }
            matrices.pop();
        }
    }

    private void transformBone(int i, float[] pose) {
        transformBone(i, pose, null);
    }

    private void transformBone(int i, float[] pose, Matrix3f unscaled) {
        GeoBone b = chain[i];
        var bind = b.getInitialSnapshot();
        int o = offsets[i];
        float x = bind.getRotX(), y = bind.getRotY(), z = bind.getRotZ();
        if (o >= 0) {
            x -= pose[o] * MathHelper.RADIANS_PER_DEGREE;
            y -= pose[o + 1] * MathHelper.RADIANS_PER_DEGREE;
            z += pose[o + 2] * MathHelper.RADIANS_PER_DEGREE;
            boneMatrix.translate(-pose[o + 3] / 16, pose[o + 4] / 16, pose[o + 5] / 16);
        }
        float px = b.getPivotX() / 16, py = b.getPivotY() / 16, pz = b.getPivotZ() / 16;
        boneMatrix.translate(px, py, pz).rotateZYX(z, y, x);
        if (unscaled != null) unscaled.rotateZYX(z, y, x);
        if (o >= 0) boneMatrix.scale(pose[o + 6], pose[o + 7], pose[o + 8]);
        boneMatrix.translate(-px, -py, -pz);
    }

    void apply(PlayerEntity player, float delta, float seconds, BoughAction action, float sweepPitch, float[] body, float[] tail) {
        if (tailStart == chain.length || action == BoughAction.SLAM) return;
        boolean thrust = action == BoughAction.THRUST;
        float strength = action.hammerSlash()
                ? smooth((seconds - .30f) / .23f) * (1f - smooth((seconds - .74f) / .35f))
                : smooth(seconds / .22f) * (1f - smooth((seconds - (thrust ? .36f : .50f)) / .27f));
        if (strength <= 0) return;
        float angle;
        if (thrust) {
            float bodyYaw = MathHelper.lerpAngleDegrees(delta, player.prevBodyYaw, player.bodyYaw);
            float lookYaw = player == MinecraftClient.getInstance().player ? player.getYaw()
                    : MathHelper.lerpAngleDegrees(delta, player.prevHeadYaw, player.headYaw);
            float pitch = player == MinecraftClient.getInstance().player ? player.getPitch() : player.getPitch(delta);
            var aim = BoughTailStrike.direction(0, lookYaw - bodyYaw, pitch);
            angle = (float) Math.acos(MathHelper.clamp(aim.z, -1, 1)) * strength;
            axis.set((float) -aim.y, (float) aim.x, 0);
        } else {
            angle = sweepPitch * MathHelper.RADIANS_PER_DEGREE * strength;
            axis.set(1, 0, 0);
        }
        if (Math.abs(angle) < 1e-5f) return;
        axis.normalize();
        int count = jointAngles.length;
        if (action.hammerSlash() && count > 1) {
            // The hammer pivots about the hips. Let the next three links aim the sweep without winding the socket.
            int active = Math.min(count, 4);
            jointAngles[0] = 0f;
            Arrays.fill(jointAngles, 1, active, angle / (active - 1));
            rotateTail(body, tail, active);
            return;
        }
        float weightSum = count * (count + 1) / 2f;
        // The light slash pitches at the root. The thrust steers along the chain.
        int active = thrust ? count : 1;
        for (int j = 0; j < active; j++) jointAngles[j] = thrust ? angle * ((j + 1) / weightSum) : angle;
        rotateTail(body, tail, active);
    }

    void sampleHammerGait(BoughGait gait, float clock, float weight, float[] pose) {
        float rate = BoughClips.INSTANCE.get(gait.name).loop ? .45f : 1f;
        for (int i = tailStart; i < chain.length; i++) {
            int offset = offsets[i];
            if (offset < 0) continue;
            gait.sample(clock, trailPose, offset, 3, rate);
            // The unladen sitting tail curls around the body. Leave room beside the hips for the iron head.
            trailPose[offset + 1] = MathHelper.clamp(MathHelper.wrapDegrees(trailPose[offset + 1]) * .55f, -14f, 14f);
            for (int k = offset; k < offset + 3; k++)
                pose[k] += weight * MathHelper.wrapDegrees(trailPose[k] - pose[k]);
        }
    }

    void dragHammer(BoughHammerDrag drag, float delta, float[] pose) {
        boneMatrix.identity();
        rigid.identity();
        for (int i = 0; i < tailStart; i++) transformBone(i, pose, rigid);
        hammerPose.apply(boneMatrix, rigid, drag, delta, pose);
    }

    void followTurn(BoughTailTurn turn, BoughHammerDrag drag, float delta, float[] pose) {
        boolean turning = false;
        float weight = drag.weight(delta);
        int count = jointAngles.length;
        // The body frame uses -bodyYaw, so its lead over the hammer counter-rotates the tail about +Y.
        float lag = weight > 0f && count > 1 ? drag.bodyLeadDegrees(delta) * 2f / (count * (count - 1)) : 0f;
        for (int j = 0; j < count; j++) {
            jointAngles[j] = MathHelper.lerp(weight, turn.jointDegrees(j, delta), lag * j) * MathHelper.RADIANS_PER_DEGREE;
            turning |= jointAngles[j] != 0f;
        }
        if (!turning) return;
        // Minecraft's body yaw rotates clockwise about model-up. Counter-rotate
        // the segments in that plane, including when their authored local axes are tilted.
        axis.set(0, 1, 0);
        rotateTail(pose, pose, jointAngles.length);
    }

    private void rotateTail(float[] body, float[] tail, int active) {
        parent.identity();
        for (int i = 0; i < tailStart + active; i++) {
            int offset = offsets[i];
            float[] pose = i < tailStart ? body : tail;
            var bind = chain[i].getInitialSnapshot();
            float x = bind.getRotX(), y = bind.getRotY(), z = bind.getRotZ();
            if (offset >= 0) {
                x -= pose[offset] * MathHelper.RADIANS_PER_DEGREE;
                y -= pose[offset + 1] * MathHelper.RADIANS_PER_DEGREE;
                z += pose[offset + 2] * MathHelper.RADIANS_PER_DEGREE;
            }
            local.rotationZYX(z, y, x);
            if (i >= tailStart && offset >= 0 && jointAngles[i - tailStart] != 0f) {
                // Express this segment's share of the model-space turn in its authored parent frame.
                parent.conjugate(steered).rotateAxis(jointAngles[i - tailStart], axis).mul(parent).mul(local).normalize().get(rotation);
                angles.set((float) Math.atan2(rotation.m12(), rotation.m22()),
                        (float) Math.atan2(-rotation.m02(), Math.hypot(rotation.m00(), rotation.m01())),
                        (float) Math.atan2(rotation.m01(), rotation.m00()));
                // Choose the equivalent Euler representation nearest the keyframe at gimbal crossings.
                if (distance(angles.x, x) + distance(angles.y, y) + distance(angles.z, z)
                        > distance(angles.x + MathHelper.PI, x) + distance(MathHelper.PI - angles.y, y) + distance(angles.z + MathHelper.PI, z)) {
                    angles.set(angles.x + MathHelper.PI, MathHelper.PI - angles.y, angles.z + MathHelper.PI);
                }
                pose[offset] -= MathHelper.wrapDegrees((angles.x - x) * MathHelper.DEGREES_PER_RADIAN);
                pose[offset + 1] -= MathHelper.wrapDegrees((angles.y - y) * MathHelper.DEGREES_PER_RADIAN);
                pose[offset + 2] += MathHelper.wrapDegrees((angles.z - z) * MathHelper.DEGREES_PER_RADIAN);
            }
            parent.mul(local);
        }
    }

    private static float distance(float a, float b) {
        return Math.abs(MathHelper.wrapDegrees((a - b) * MathHelper.DEGREES_PER_RADIAN));
    }

    private static float smooth(float t) {
        t = MathHelper.clamp(t, 0f, 1f);
        return t * t * (3f - 2f * t);
    }
}
