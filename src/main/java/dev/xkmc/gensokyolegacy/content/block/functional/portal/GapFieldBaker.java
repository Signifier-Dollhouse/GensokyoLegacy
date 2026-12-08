package dev.xkmc.gensokyolegacy.content.block.functional.portal;

import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.platform.Window;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import dev.xkmc.gensokyolegacy.compat.iris.IrisCompat;
import dev.xkmc.gensokyolegacy.compat.iris.IrisShaderState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderType;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import org.jetbrains.annotations.Nullable;
import org.lwjgl.opengl.GL11;

/**
 * Bakes {@link GapPortalShaders#BAKE} to a screen-sized texture for packs that mask the portal's own
 * shader. The GUI phase runs after Iris finalises the level, so the bake is not masked itself.
 *
 * @see "doc/design/item/gap_portal.md"
 */
@OnlyIn(Dist.CLIENT)
public class GapFieldBaker {

	@Nullable
	private static TextureTarget target;
	private static boolean seen;

	/**
	 * Called by the portal renderer when a complete portal is drawn; one bake serves every portal.
	 */
	public static void markSeen() {
		seen = true;
	}

	public static boolean isReady() {
		return target != null && IrisShaderState.getBake() != null;
	}

	public static int textureId() {
		return target == null ? 0 : target.getColorTextureId();
	}

	public static void onRenderGui() {
		if (!IrisCompat.needsBakedField()) {
			destroy();
			return;
		}
		if (!seen) return;
		seen = false;
		bake();
	}

	public static void reset() {
		destroy();
	}

	private static void bake() {
		if (IrisShaderState.getBake() == null) return;
		Minecraft mc = Minecraft.getInstance();
		Window window = mc.getWindow();
		int w = window.getWidth();
		int h = window.getHeight();
		if (w <= 0 || h <= 0) return;
		if (target == null) {
			target = new TextureTarget(w, h, false, false);
		} else if (target.width != w || target.height != h) {
			target.resize(w, h, false);
		}
		target.setFilterMode(GL11.GL_LINEAR);
		// empty pixels are discarded by the shader, so the clear colour is only seen at the eye edges
		target.setClearColor(0, 0, 0, 0);
		target.clear(false);
		target.bindWrite(true);

		// the bake runs inside Gui.render, so leave the state it set up exactly as it was
		boolean depthTest = GL11.glIsEnabled(GL11.GL_DEPTH_TEST);
		boolean cull = GL11.glIsEnabled(GL11.GL_CULL_FACE);
		boolean blend = GL11.glIsEnabled(GL11.GL_BLEND);
		int shaderTexture = RenderSystem.getShaderTexture(0);

		RenderType type = GapPortalShaders.BAKE;
		type.setupRenderState();
		BufferBuilder buf = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION);
		buf.addVertex(-1, -1, 0);
		buf.addVertex(1, -1, 0);
		buf.addVertex(1, 1, 0);
		buf.addVertex(-1, 1, 0);
		BufferUploader.drawWithShader(buf.buildOrThrow());
		type.clearRenderState();

		if (depthTest) RenderSystem.enableDepthTest();
		else RenderSystem.disableDepthTest();
		if (cull) RenderSystem.enableCull();
		else RenderSystem.disableCull();
		if (blend) RenderSystem.enableBlend();
		else RenderSystem.disableBlend();
		RenderSystem.setShaderTexture(0, shaderTexture);

		// the GUI continues on the main target, and the bake must leave it bound and scaled
		mc.getMainRenderTarget().bindWrite(true);
	}

	private static void destroy() {
		seen = false;
		if (target == null) return;
		target.destroyBuffers();
		target = null;
	}

}
