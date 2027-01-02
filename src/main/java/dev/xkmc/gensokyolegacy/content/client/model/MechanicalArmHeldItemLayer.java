package dev.xkmc.gensokyolegacy.content.client.model;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.renderer.GeoRenderer;
import software.bernie.geckolib.renderer.layer.BlockAndItemGeoLayer;

import static dev.xkmc.gensokyolegacy.content.entity.youkai.renderer.YoukaiHeldItemLayer.itemBuffer;

/**
 * Draws the reference item on the palm bone of the currently rendered mechanical arm. The layer
 * reads the stack the outer renderer sets on the shared animatable before each arm's render pass.
 *
 * @see "doc/design/item/backpack_upgrades.md"
 */
public class MechanicalArmHeldItemLayer extends BlockAndItemGeoLayer<MechanicalArmAnimatable> {

	private static final String HAND_BONE = "Hand_02";

	public MechanicalArmHeldItemLayer(GeoRenderer<MechanicalArmAnimatable> renderer) {
		super(renderer);
	}

	@Override
	@Nullable
	protected ItemStack getStackForBone(GeoBone bone, MechanicalArmAnimatable animatable) {
		if (!HAND_BONE.equals(bone.getName())) return null;
		ItemStack stack = animatable.getHeldItem();
		return stack.isEmpty() ? null : stack;
	}

	@Override
	protected ItemDisplayContext getTransformTypeForStack(GeoBone bone, ItemStack stack,
														 MechanicalArmAnimatable animatable) {
		return ItemDisplayContext.THIRD_PERSON_RIGHT_HAND;
	}

	@Override
	protected void renderStackForBone(PoseStack poseStack, GeoBone bone, ItemStack stack,
									  MechanicalArmAnimatable animatable, MultiBufferSource bufferSource,
									  float partialTick, int packedLight, int packedOverlay) {
		poseStack.pushPose();
		poseStack.translate(0F, 0.0625F, -0.125F);
		poseStack.scale(0.8F, 0.8F, 0.8F);
		if (animatable.isFirstPerson()) poseStack.mulPose(Axis.ZP.rotationDegrees(180));
		Minecraft.getInstance().getItemRenderer().renderStatic(stack,
				getTransformTypeForStack(bone, stack, animatable), packedLight, packedOverlay, poseStack,
				itemBuffer(bufferSource), Minecraft.getInstance().level, 0);
		poseStack.popPose();
	}

}
