package dev.xkmc.gensokyolegacy.content.entity.characters.nitori;

import dev.xkmc.gensokyolegacy.content.entity.youkai.renderer.YoukaiHeldItemLayer;
import dev.xkmc.gensokyolegacy.content.entity.youkai.renderer.YoukaiSpellCircleLayer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

public class NitoriRenderer extends GeoEntityRenderer<NitoriEntity> {

	public NitoriRenderer(EntityRendererProvider.Context context) {
		super(context, new NitoriModel());
		addRenderLayer(new YoukaiHeldItemLayer<>(this));
		addRenderLayer(new YoukaiSpellCircleLayer<>(this));
	}

}
