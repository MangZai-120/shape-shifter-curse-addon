package net.jackcooper.shapeShifterCurseAddon.client.model;

import net.jackcooper.shapeShifterCurseAddon.entity.GhostCatEntity;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.model.GeoModel;

import java.util.List;

public class GhostCatModel extends GeoModel<GhostCatEntity> {
	private static final Identifier MODEL = new Identifier("ssc_addon", "geo/form_wild_cat_sp.geo.json");
	private static final Identifier FUR = new Identifier("ssc_addon", "textures/form_wild_cat_sp/form_wild_cat_sp.png");
	private static final Identifier MOTION = new Identifier("ssc_addon", "animations/witch_familiar.animation.json");
	private BakedGeoModel source;
	private BakedGeoModel quadruped;

	@Override
	public Identifier getModelResource(GhostCatEntity entity) {
		return MODEL;
	}

	@Override
	public Identifier getTextureResource(GhostCatEntity entity) {
		return FUR;
	}

	@Override
	public Identifier getAnimationResource(GhostCatEntity entity) {
		return MOTION;
	}

	@Override
	public BakedGeoModel getBakedModel(Identifier location) {
		BakedGeoModel model = super.getBakedModel(location);
		if (model != source) {
			quadruped = bindQuadruped(model);
			getAnimationProcessor().setActiveModel(quadruped);
			source = model;
		}
		return quadruped;
	}

	// The player model has six independent roots. Match the familiar's rest pose so its
	// run and jump tracks can move each joint relative to its own socket.
	private static BakedGeoModel bindQuadruped(BakedGeoModel model) {
		GeoBone body = new GeoBone(null, "body", false, null, false, false);
		body.updatePosition(0, -13, 6);
		for (GeoBone root : model.topLevelBones()) {
			GeoBone socket = new GeoBone(body, root.getName() + "_socket", false, null, false, false);
			body.getChildBones().add(socket);
			String name = root.getName();
			switch (name) {
				case "bipedHead" -> {
					socket.setPosY(2);
					name = "headLook";
				}
				case "bipedBody" -> name = "torso";
				case "bipedLeftArm" -> socket.updatePosition(1.2f, 2, -1);
				case "bipedRightArm" -> socket.updatePosition(-1.2f, 2, -1);
				case "bipedLeftLeg" -> socket.updatePosition(-0.9f, 13, -15.1f);
				case "bipedRightLeg" -> socket.updatePosition(0.9f, 13, -15.1f);
			}
			GeoBone joint = copyBone(root, socket, name);
			if (name.equals("torso")) joint.setRotX(MathHelper.HALF_PI);
		}
		return new BakedGeoModel(List.of(body), model.properties());
	}

	// Share immutable cubes, never the mutable bones used by either player form.
	private static GeoBone copyBone(GeoBone source, GeoBone parent, String name) {
		GeoBone copy = new GeoBone(parent, name, source.getMirror(), source.getInflate(),
				source.shouldNeverRender(), source.getReset());
		copy.updatePivot(source.getPivotX(), source.getPivotY(), source.getPivotZ());
		var rest = source.getInitialSnapshot();
		copy.updateRotation(rest.getRotX(), rest.getRotY(), rest.getRotZ());
		copy.getCubes().addAll(source.getCubes());
		parent.getChildBones().add(copy);
		for (GeoBone child : source.getChildBones()) copyBone(child, copy, child.getName());
		return copy;
	}
}
