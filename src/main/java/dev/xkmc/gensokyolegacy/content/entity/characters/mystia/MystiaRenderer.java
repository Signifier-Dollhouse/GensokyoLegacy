package dev.xkmc.gensokyolegacy.content.entity.characters.mystia;

import dev.xkmc.gensokyolegacy.content.entity.youkai.renderer.YoukaiHeldItemLayer;
import dev.xkmc.gensokyolegacy.content.entity.youkai.renderer.YoukaiSpellCircleLayer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

public class MystiaRenderer extends GeoEntityRenderer<MystiaEntity> {

	public MystiaRenderer(EntityRendererProvider.Context context) {
		super(context, new MystiaModel());
		addRenderLayer(new YoukaiHeldItemLayer<>(this));
		addRenderLayer(new YoukaiSpellCircleLayer<>(this));
	}

}
