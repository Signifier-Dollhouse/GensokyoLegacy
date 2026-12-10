package dev.xkmc.gensokyolegacy.content.entity.boss.mecha;

import net.minecraft.client.renderer.entity.EntityRendererProvider;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

public class MechaMissileRenderer extends GeoEntityRenderer<MechaMissile> {

	public MechaMissileRenderer(EntityRendererProvider.Context context) {
		super(context, new MechaMissileModel());
	}

}
