package dev.xkmc.gensokyolegacy.content.entity.characters.mystia;

import dev.xkmc.gensokyolegacy.init.GensokyoLegacy;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.DefaultedEntityGeoModel;

public class MystiaModel extends DefaultedEntityGeoModel<MystiaEntity> {

	public MystiaModel() {
		super(GensokyoLegacy.loc("mystia"), "Head");
	}

	private final ResourceLocation model = GensokyoLegacy.loc("geo/mystia.geo.json");
	private final ResourceLocation texture = GensokyoLegacy.loc("textures/geo/mystia.png");
	private final ResourceLocation workTexture = GensokyoLegacy.loc("textures/geo/mystia_work.png");
	private final ResourceLocation animations = GensokyoLegacy.loc("animations/mystia.animation.json");

	@Override
	public ResourceLocation getModelResource(MystiaEntity animatable) {
		return model;
	}

	/**
	 * The work sheet is the same rig in her stall apron; purely cosmetic, and swapped with the trade
	 * state and with the helper activity's catering outfit.
	 */
	@Override
	public ResourceLocation getTextureResource(MystiaEntity animatable) {
		return animatable.isWorking() || animatable.isHelping() ? workTexture : texture;
	}

	@Override
	public ResourceLocation getAnimationResource(MystiaEntity animatable) {
		return animations;
	}

}
