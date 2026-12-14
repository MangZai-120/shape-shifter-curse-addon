package net.jackcooper.shapeShifterCurseAddon.client.model;

import net.jackcooper.shapeShifterCurseAddon.entity.BrainFruitEntity;
import net.minecraft.util.Identifier;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.core.animation.Animation;
import software.bernie.geckolib.core.animation.AnimationState;
import software.bernie.geckolib.model.GeoModel;

public final class BrainFruitModel extends GeoModel<BrainFruitEntity> {
    private static final Identifier MODEL = new Identifier("ssc_addon", "geo/brain_fruit.geo.json");
    private static final Identifier TEXTURE = new Identifier("ssc_addon", "textures/entity/brain_fruit.png");
    private static final Identifier ANIMATION = new Identifier("ssc_addon", "animations/brain_fruit.animation.json");
    private final SharedBoneAnimations petals = new SharedBoneAnimations();
    private BakedGeoModel prepared;

    @Override public Animation getAnimation(BrainFruitEntity fruit, String name) {
        return petals.resolve(super.getAnimation(fruit, name), base -> super.getAnimation(fruit, base));
    }

    @Override public BakedGeoModel getBakedModel(Identifier location) {
        BakedGeoModel model = super.getBakedModel(location);
        if (model != prepared) {
            BoughGeometry.removeFlatSides(model);
            prepared = model;
        }
        return model;
    }

    @Override public void setCustomAnimations(BrainFruitEntity fruit, long id, AnimationState<BrainFruitEntity> state) {
        var innerStem = getAnimationProcessor().getBone("Brain_Fruit_Inner_Stem");
        if (innerStem != null) innerStem.setHidden(fruit.hideCore());
    }

    @Override public Identifier getModelResource(BrainFruitEntity fruit) { return MODEL; }
    @Override public Identifier getTextureResource(BrainFruitEntity fruit) { return TEXTURE; }
    @Override public Identifier getAnimationResource(BrainFruitEntity fruit) { return ANIMATION; }
}
