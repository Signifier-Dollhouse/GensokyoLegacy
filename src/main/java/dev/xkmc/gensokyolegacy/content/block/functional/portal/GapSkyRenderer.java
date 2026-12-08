package dev.xkmc.gensokyolegacy.content.block.functional.portal;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import dev.xkmc.gensokyolegacy.compat.iris.IrisCompat;
import dev.xkmc.gensokyolegacy.content.dimension.GLDimensionGen;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderType;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.client.event.RenderLevelStageEvent;

/**
 * Replaces the gap dimension's sky with the shader field: one quad in clip space, so the gaps stay at
 * infinity and never slide as the camera moves.
 *
 * @see "doc/design/item/gap_portal.md"
 */
@OnlyIn(Dist.CLIENT)
public class GapSkyRenderer {

	public static void render(RenderLevelStageEvent event) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.level == null || !mc.level.dimension().location().equals(GLDimensionGen.GAP.location())) return;
		// the pack owns the sky stage and composites its own sky later, so a quad here would not sit
		// behind the world the way it does without a pack
		if (IrisCompat.isShaderPackActive()) return;

		RenderType type = GapPortalShaders.SKY;
		// at this stage RenderSystem still holds the previous frame's model view; the shader needs the
		// camera rotation to turn a pixel into a view direction
		PoseStack mv = RenderSystem.getModelViewStack();
		mv.pushPose();
		mv.last().pose().mul(event.getPoseStack().last().pose());
		RenderSystem.applyModelViewMatrix();

		type.setupRenderState();
		BufferBuilder buf = Tesselator.getInstance().getBuilder();
		buf.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
		buf.vertex(-1, -1, 0).color(0, 0, 0, 255).endVertex();
		buf.vertex(1, -1, 0).color(0, 0, 0, 255).endVertex();
		buf.vertex(1, 1, 0).color(0, 0, 0, 255).endVertex();
		buf.vertex(-1, 1, 0).color(0, 0, 0, 255).endVertex();
		BufferUploader.drawWithShader(buf.end());
		type.clearRenderState();

		mv.popPose();
		RenderSystem.applyModelViewMatrix();
	}

}
