package net.jackcooper.shapeShifterCurseAddon.client.model;

import net.jackcooper.shapeShifterCurseAddon.entity.OrcafisEntity;
import net.minecraft.client.MinecraftClient;
import net.minecraft.util.Identifier;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.core.animation.AnimationState;

public final class OrcafisModel extends GeoModel<OrcafisEntity> {
    public static final Identifier GEO = new Identifier("ssc_addon", "geo/orcafis.geo.json");
    private static final Identifier SKIN = new Identifier("ssc_addon", "textures/entity/orcafis/orcafis_boss.png");
    public static final Identifier LAND_SKIN = new Identifier("ssc_addon", "textures/entity/orcafis/orcafis_land.png");
    private static final Identifier MOTHER_WATER = new Identifier("ssc_addon", "textures/entity/orcafis/orcafis_mother_water.png");
    private static final Identifier MOTHER_LAND = new Identifier("ssc_addon", "textures/entity/orcafis/orcafis_mother_land.png");
    private static final Identifier FATHER_WATER = new Identifier("ssc_addon", "textures/entity/orcafis/orcafis_father_water.png");
    public static final Identifier FATHER_LAND = new Identifier("ssc_addon", "textures/entity/orcafis/orcafis_father_land.png");
    private static final Identifier MOTION = new Identifier("ssc_addon", "animations/orcafis.animation.json");

    @Override public Identifier getModelResource(OrcafisEntity entity) { return GEO; }
    @Override public Identifier getTextureResource(OrcafisEntity entity) {
        boolean onLand = switch (entity.motion()) {
            case WALK, BURROW_ENTER, BURROW_EXIT, BURROW, BREACH, RISE, SWEEP, PLOW, LAND_BITE, ROCK_TOSS, ROLL_LEFT, ROLL_RIGHT -> true;
            case REST, SWALLOW, LAY -> !entity.isTouchingWater();
            default -> false;
        };
        if (entity.isFather()) return onLand ? FATHER_LAND : FATHER_WATER;
        if (entity.isMotherTo(MinecraftClient.getInstance().player)) return onLand ? MOTHER_LAND : MOTHER_WATER;
        return onLand ? LAND_SKIN : SKIN;
    }
    @Override public Identifier getAnimationResource(OrcafisEntity entity) { return MOTION; }

    @Override public void setCustomAnimations(OrcafisEntity entity, long id,
            AnimationState<OrcafisEntity> state) {
        super.setCustomAnimations(entity,id,state);
        // These two unanimated helper bones are common to the render and collision rigs.
        var neck = getAnimationProcessor().getBone("shore_neck_aim");
        var height = getAnimationProcessor().getBone("shore_water_height");
        if (neck != null) neck.setRotX(entity.jetElevation());
        if (height != null) height.setPosY(16 * entity.undertowOffset());
    }
}
