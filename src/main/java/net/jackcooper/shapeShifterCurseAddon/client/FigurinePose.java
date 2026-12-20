package net.jackcooper.shapeShifterCurseAddon.client;

import com.google.gson.JsonObject;
import net.jackcooper.shapeShifterCurseAddon.block.Figurine;
import net.minecraft.resource.ResourceManager;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.loading.FileLoader;

final class FigurinePose {
    private FigurinePose() {}

    // Only operate on the private copy being baked. GeckoLib's live bones can be mid-animation.
    static void apply(ResourceManager resources, Figurine form, BakedGeoModel model, JsonObject config) {
        if (form == Figurine.BOUGH || form == Figurine.ORCAFIS_BABY) {
            JsonObject idle = FileLoader.loadFile(new Identifier(config.get("animations").getAsString()), resources)
                    .getAsJsonObject("animations").getAsJsonObject("idle");
            String[] names = idle.getAsJsonObject("bones").keySet().toArray(String[]::new);
            float[] pose = new float[names.length * BoughClips.STRIDE];
            // The hatchling's flippers reach past the cushion. Catch the tail as it settles between them.
            new BoughClips.Clip(idle, names).sample(form == Figurine.ORCAFIS_BABY ? 1.9f : 0f, pose);
            for (int i = 0; i < names.length; i++) {
                GeoBone bone = model.getBone(names[i]).orElseThrow();
                bone.saveInitialSnapshot();
                BoughAnimation.applyPose(bone, pose, i * BoughClips.STRIDE);
            }
        } else if (form == Figurine.AXOLOTL_FLUORESCENT) {
            // The three axolotl variants share a silhouette and nearly identical pink skins.
            model.getBone("bipedHead").ifPresent(head -> head.setRotZ(-.16f));
            model.getBone("bipedLeftArm").ifPresent(arm -> arm.updateRotation(-.32f, 0, .42f));
            model.getBone("bipedRightArm").ifPresent(arm -> arm.updateRotation(-.32f, 0, -.42f));
        } else if (form == Figurine.AXOLOTL_SP) {
            model.getBone("bipedHead").ifPresent(head -> head.setRotY(-.32f));
            model.getBone("bipedRightArm").ifPresent(arm -> arm.updateRotation(-.95f, 0, -.12f));
        } else if (form.isQuadruped()) {
            // SSC form_feral_common_idle / weasel_idle, in GeckoLib joint coordinates.
            // The global body translation drops out when the feet are placed on the plinth.
            boolean polecat = form == Figurine.SNOW_FOX_3_SUB_MARBLED_POLECAT;
            // Seat the front pads level with the hind paws on the rigid base.
            float forelegY = polecat ? 1.75f : 1.25f;
            for (GeoBone bone : model.topLevelBones()) {
                switch (bone.getName()) {
                    case "bipedBody" -> bone.setRotX(MathHelper.HALF_PI);
                    case "bipedHead" -> bone.setPosY(2);
                    case "bipedLeftArm" -> bone.updatePosition(1.2f, forelegY, -1);
                    case "bipedRightArm" -> bone.updatePosition(-1.2f, forelegY, -1);
                    case "bipedLeftLeg" -> bone.updatePosition(-.9f, 13, polecat ? -19.1f : -15.1f);
                    case "bipedRightLeg" -> bone.updatePosition(.9f, 13, polecat ? -19.1f : -15.1f);
                    case "neckMount" -> bone.setPosY(1);
                    case "lowerBody" -> {
                        bone.setRotX(MathHelper.HALF_PI);
                        bone.updatePosition(0, 10, -13);
                    }
                }
            }
            model.getBone("tail_0").ifPresent(tail -> tail.setRotX(18 * MathHelper.RADIANS_PER_DEGREE));
            model.getBone("tail_1").ifPresent(tail -> tail.setRotX(12 * MathHelper.RADIANS_PER_DEGREE));
        }
    }
}
