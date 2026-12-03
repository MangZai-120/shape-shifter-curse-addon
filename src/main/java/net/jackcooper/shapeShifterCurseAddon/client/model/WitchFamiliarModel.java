package net.jackcooper.shapeShifterCurseAddon.client.model;

import software.bernie.geckolib.model.GeoModel;
import net.minecraft.util.Identifier;
import net.jackcooper.shapeShifterCurseAddon.entity.WitchFamiliarEntity;

/**
 * 女巫使魔模型 - 复用原版使魔的3D模型，使用专属纹理
 */
public class WitchFamiliarModel extends GeoModel<WitchFamiliarEntity> {
	private static final Identifier WILD = new Identifier("ssc_addon", "geo/witch_familiar.geo.json");
	private static final Identifier COLLARED = new Identifier("ssc_addon", "geo/bound_familiar.geo.json");
	private static final Identifier WITCH_FUR = new Identifier("ssc_addon", "textures/entity/witch_familiar.png");
	private static final Identifier FOX_FUR = new Identifier("shape-shifter-curse", "textures/form/form_familiar_fox_3/form_familiar_fox_3.png");
	private static final Identifier ANIMATIONS = new Identifier("ssc_addon", "animations/witch_familiar.animation.json");

	@Override
	public Identifier getModelResource(WitchFamiliarEntity entity) {
		// 使用专属Geo模型（带正确骨骼层级的使魔模型）
		return entity.isPlayerOwned() || entity.hasWitchCollar() ? COLLARED : WILD;
	}

	@Override
	public Identifier getTextureResource(WitchFamiliarEntity entity) {
		return entity.isPlayerOwned() ? FOX_FUR : WITCH_FUR;
	}

	@Override
	public Identifier getAnimationResource(WitchFamiliarEntity entity) {
		// 使用附属包女巫使魔专属动画（基于原版使魔四足动作）
		return ANIMATIONS;
	}
}
