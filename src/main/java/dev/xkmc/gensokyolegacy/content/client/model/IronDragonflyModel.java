package dev.xkmc.gensokyolegacy.content.client.model;

import dev.xkmc.gensokyolegacy.init.GensokyoLegacy;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;

/**
 * The iron dragonfly rig, drawn on the wearer's back by {@link IronDragonflyLayer}. The supplied
 * two-bone geo and its {@code spin} clip are used unchanged; only the mount and scale differ here.
 */
public class IronDragonflyModel extends GeoModel<IronDragonflyAnimatable> {

	@Override
	public ResourceLocation getModelResource(IronDragonflyAnimatable animatable) {
		return GensokyoLegacy.loc("geo/iron_dragonfly.geo.json");
	}

	@Override
	public ResourceLocation getTextureResource(IronDragonflyAnimatable animatable) {
		return GensokyoLegacy.loc("textures/geo/iron_dragonfly.png");
	}

	@Override
	public ResourceLocation getAnimationResource(IronDragonflyAnimatable animatable) {
		return GensokyoLegacy.loc("animations/iron_dragonfly.animation.json");
	}

}
