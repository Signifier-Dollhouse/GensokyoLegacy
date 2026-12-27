package dev.xkmc.gensokyolegacy.content.entity.boss.mecha.projectile;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemDisplayContext;

/**
 * Draws the landmine flat in world space rather than camera-facing like vanilla thrown items.
 *
 * @see "doc/design/boss/mecha_bot.md"
 */
public class MechaLandmineRenderer extends EntityRenderer<MechaLandmine> {

	private final ItemRenderer itemRenderer;

	public MechaLandmineRenderer(EntityRendererProvider.Context context) {
		super(context);
		this.itemRenderer = context.getItemRenderer();
	}

	@Override
	public void render(MechaLandmine entity, float yaw, float partialTick, PoseStack pose,
					   MultiBufferSource buffer, int packedLight) {
		pose.pushPose();
		// ground display keeps block units; ItemRenderer centers the model at -0.5, so lift it onto the base
		pose.translate(0, 0.5F, 0);
		itemRenderer.renderStatic(entity.getItem(), ItemDisplayContext.GROUND, packedLight,
				OverlayTexture.NO_OVERLAY, pose, buffer, entity.level(), entity.getId());
		pose.popPose();
		super.render(entity, yaw, partialTick, pose, buffer, packedLight);
	}

	@Override
	public ResourceLocation getTextureLocation(MechaLandmine entity) {
		return TextureAtlas.LOCATION_BLOCKS;
	}

}
