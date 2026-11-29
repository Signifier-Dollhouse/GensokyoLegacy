package dev.xkmc.gensokyolegacy.content.entity.dolls.render;

import dev.xkmc.gensokyolegacy.content.entity.dolls.DollEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;

public class DollRenderer extends SpearFlashRenderer<DollEntity> {

	public DollRenderer(EntityRendererProvider.Context context) {
		super(context, new DollModel());
		addRenderLayer(new DollHeldItemLayer(this));
	}

}
