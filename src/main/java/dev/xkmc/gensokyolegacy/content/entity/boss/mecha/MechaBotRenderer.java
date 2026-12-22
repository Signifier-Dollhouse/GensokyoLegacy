package dev.xkmc.gensokyolegacy.content.entity.boss.mecha;

import net.minecraft.client.renderer.entity.EntityRendererProvider;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

public class MechaBotRenderer extends GeoEntityRenderer<MechaBotEntity> {

	public MechaBotRenderer(EntityRendererProvider.Context context) {
		super(context, new MechaBotModel());
	}

}
