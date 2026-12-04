package dev.xkmc.gensokyolegacy.content.block.functional.grill;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/**
 * Draws each served item lying flat on the grill's top, one per slot. A stack counts as that many
 * items: every copy gets a stable random yaw and a small lift, so a bundle reads as a pile. The item
 * renderer centres whatever it is handed, so the three sit on the block's upper face and turn with the
 * grill.
 */
public class GrillRenderer implements BlockEntityRenderer<GrillBlockEntity> {

	public GrillRenderer(BlockEntityRendererProvider.Context ctx) {
	}

	@Override
	public void render(GrillBlockEntity be, float pTick, PoseStack ms, MultiBufferSource buffer, int light, int overlay) {
		var level = be.getLevel();
		if (level == null) return;
		// the food sits on the top face, so it is lit by the block above, not the grill itself
		int itemLight = LevelRenderer.getLightColor(level, be.getBlockPos().above());
		var facing = be.getBlockState().getValue(BlockStateProperties.HORIZONTAL_FACING);
		for (int i = 0; i < GrillBlockEntity.SLOTS; i++) {
			ItemStack stack = be.stacks[i];
			if (stack.isEmpty()) continue;
			int count = stack.getCount();
			RandomSource rand = RandomSource.create(be.getBlockPos().asLong() * 31L + i);
			for (int j = 0; j < count; j++) {
				ms.pushPose();
				ms.translate(0.5, 1.001, 0.5);
				// blockstate y rotates clockwise; JOML's positive y is counter-clockwise
				ms.mulPose(Axis.YP.rotationDegrees(180 - facing.toYRot()));
				ms.translate((i - 1) / 3F, 0, 0);
				if (count > 1) {
					// the lift flattens after eight copies, so a full stack stays a pile, not a tower
					float lift = Math.min(j, 8) * 0.006F + rand.nextFloat() * 0.004F;
					ms.translate((rand.nextFloat() - 0.5F) * 0.05F, lift, (rand.nextFloat() - 0.5F) * 0.05F);
					ms.mulPose(Axis.YP.rotationDegrees(rand.nextFloat() * 360));
				}
				ms.mulPose(Axis.XP.rotationDegrees(90));
				ms.scale(0.3F, 0.3F, 0.3F);
				Minecraft.getInstance().getItemRenderer().renderStatic(stack, ItemDisplayContext.FIXED, itemLight, overlay, ms, buffer, level, 0);
				ms.popPose();
			}
		}
	}

}
