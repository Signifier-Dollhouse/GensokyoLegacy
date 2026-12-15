package dev.xkmc.gensokyolegacy.content.block.functional.portal;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import dev.xkmc.gensokyolegacy.compat.iris.IrisCompat;
import dev.xkmc.gensokyolegacy.content.dimension.GLDimensionGen;
import dev.xkmc.gensokyolegacy.init.data.GLModConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderType;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.joml.Matrix4fStack;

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
		// with the shader off, the dimension type's own end sky is the fallback
		if (!GLModConfig.CLIENT.specialGapRendering.get()) return;
		// the pack owns the sky stage and composites its own sky later, so a quad here would not sit
		// behind the world the way it does without a pack
		if (IrisCompat.isShaderPackActive()) return;

		RenderType type = GapPortalShaders.SKY;
		// at this stage RenderSystem still holds the previous frame's model view; the shader needs the
		// camera rotation to turn a pixel into a view direction
		Matrix4fStack mv = RenderSystem.getModelViewStack();
		mv.pushMatrix();
		mv.mul(event.getModelViewMatrix());
		RenderSystem.applyModelViewMatrix();

		type.setupRenderState();
		BufferBuilder buf = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
		buf.addVertex(-1, -1, 0).setColor(0, 0, 0, 255);
		buf.addVertex(1, -1, 0).setColor(0, 0, 0, 255);
		buf.addVertex(1, 1, 0).setColor(0, 0, 0, 255);
		buf.addVertex(-1, 1, 0).setColor(0, 0, 0, 255);
		BufferUploader.drawWithShader(buf.buildOrThrow());
		type.clearRenderState();

		mv.popMatrix();
		RenderSystem.applyModelViewMatrix();
	}

}
