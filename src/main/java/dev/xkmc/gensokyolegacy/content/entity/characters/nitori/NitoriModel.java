package dev.xkmc.gensokyolegacy.content.entity.characters.nitori;

import dev.xkmc.gensokyolegacy.init.GensokyoLegacy;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.DefaultedEntityGeoModel;

public class NitoriModel extends DefaultedEntityGeoModel<NitoriEntity> {

	public NitoriModel() {
		super(GensokyoLegacy.loc("nitori"), "Head");
	}

	private final ResourceLocation model = GensokyoLegacy.loc("geo/nitori.geo.json");
	private final ResourceLocation texture = GensokyoLegacy.loc("textures/geo/nitori.png");
	private final ResourceLocation animations = GensokyoLegacy.loc("animations/nitori.animation.json");

	@Override
	public ResourceLocation getModelResource(NitoriEntity animatable) {
		return model;
	}

	@Override
	public ResourceLocation getTextureResource(NitoriEntity animatable) {
		return texture;
	}

	@Override
	public ResourceLocation getAnimationResource(NitoriEntity animatable) {
		return animations;
	}

}
