package dev.xkmc.gensokyolegacy.content.entity.boss.mecha.projectile;

import dev.xkmc.gensokyolegacy.init.GensokyoLegacy;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;

/** The missile's own rig; the projectile has no animations to play. */
public class MechaMissileModel extends GeoModel<MechaMissile> {

	private final ResourceLocation model = GensokyoLegacy.loc("geo/mecha_missile.geo.json");
	private final ResourceLocation texture = GensokyoLegacy.loc("textures/geo/mecha_missile.png");
	private final ResourceLocation animation = GensokyoLegacy.loc("animations/mecha_projectile.animation.json");

	@Override
	public ResourceLocation getModelResource(MechaMissile animatable) {
		return model;
	}

	@Override
	public ResourceLocation getTextureResource(MechaMissile animatable) {
		return texture;
	}

	@Override
	public ResourceLocation getAnimationResource(MechaMissile animatable) {
		return animation;
	}

}
