package dev.xkmc.gensokyolegacy.content.client.model;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.xkmc.gensokyolegacy.compat.curios.CuriosManager;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/**
 * Draws a worn backpack on the wearer's back, from the chest slot or a Curios slot. Vanilla has no
 * renderer for non-armor chest items or the curios back slot, so this layer is swept over every humanoid
 * renderer like {@link TouhouHatLayer}. The geometry comes from the item model's NONE perspective.
 *
 * @see "doc/design/item/nitori_backpack.md"
 */
public class BackpackLayer<T extends LivingEntity, M extends HumanoidModel<T>> extends RenderLayer<T, M> {

	public BackpackLayer(RenderLayerParent<T, M> renderer) {
		super(renderer);
	}

	@Override
	public void render(PoseStack pose, MultiBufferSource buffer, int light, T entity,
					   float swing, float swingAmp, float partial, float age, float yaw, float pitch) {
		ItemStack stack = CuriosManager.getBackpack(entity, true).orElse(null);
		if (stack == null) return;
		if (entity.isInvisible() && !Minecraft.getInstance().shouldEntityAppearGlowing(entity)) return;
		pose.pushPose();
		getParentModel().body.translateAndRotate(pose);
		// the block model's front is its low z; mirror z so it faces away from the wearer's back (+z)
		pose.translate(0, 0.32F, 0.20F);
		float r = 1;
		pose.scale(r, -r, -r);
		Minecraft.getInstance().getItemRenderer().renderStatic(stack, ItemDisplayContext.NONE, light,
				LivingEntityRenderer.getOverlayCoords(entity, 0), pose, buffer, entity.level(), entity.getId());
		pose.popPose();
	}

}
