package dev.xkmc.gensokyolegacy.content.block.functional.grill;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/**
 * Draws each served item lying flat on the grill's top, one per slot. The item renderer centres
 * whatever it is handed, so the three sit on the block's upper face and turn with the grill.
 */
public class GrillRenderer implements BlockEntityRenderer<GrillBlockEntity> {

	public GrillRenderer(BlockEntityRendererProvider.Context ctx) {
	}

	@Override
	public void render(GrillBlockEntity be, float pTick, PoseStack ms, MultiBufferSource buffer, int light, int overlay) {
		var level = be.getLevel();
		if (level == null) return;
		var facing = be.getBlockState().getValue(BlockStateProperties.HORIZONTAL_FACING);
		for (int i = 0; i < GrillBlockEntity.SLOTS; i++) {
			ItemStack stack = be.stacks[i];
			if (stack.isEmpty()) continue;
			ms.pushPose();
			ms.translate(0.5, 1.001, 0.5);
			// blockstate y rotates clockwise; JOML's positive y is counter-clockwise
			ms.mulPose(Axis.YP.rotationDegrees(180 - facing.toYRot()));
			ms.translate((i - 1) / 3F, 0, 0);
			ms.mulPose(Axis.XP.rotationDegrees(90));
			ms.scale(0.3F, 0.3F, 0.3F);
			Minecraft.getInstance().getItemRenderer().renderStatic(stack, ItemDisplayContext.FIXED, light, overlay, ms, buffer, level, 0);
			ms.popPose();
		}
	}

}
