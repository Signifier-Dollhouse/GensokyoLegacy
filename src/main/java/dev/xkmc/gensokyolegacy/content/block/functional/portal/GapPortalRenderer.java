package dev.xkmc.gensokyolegacy.content.block.functional.portal;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import dev.xkmc.gensokyolegacy.compat.iris.IrisCompat;
import dev.xkmc.gensokyolegacy.init.GensokyoLegacy;
import dev.xkmc.gensokyolegacy.init.data.GLModConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Vector4f;

import java.util.function.Consumer;

/**
 * The rim is two textures on a billboarded quad; the opening between them is filled by {@link GapPortalShaders}.
 *
 * @see "doc/design/item/gap_portal.md"
 */
@OnlyIn(Dist.CLIENT)
public class GapPortalRenderer implements BlockEntityRenderer<GapPortalBlockEntity> {

	public static final ResourceLocation FRAME = GensokyoLegacy.loc("textures/block/utensil/gap_portal.png");
	public static final ResourceLocation FRAME_BACK = GensokyoLegacy.loc("textures/block/utensil/gap_portal_back.png");

	public GapPortalRenderer(BlockEntityRendererProvider.Context ctx) {
	}

	private static float yawToPlayer(GapPortalBlockEntity e, float pTick) {
		var player = Minecraft.getInstance().player;
		if (player == null) return 0;
		double px = Mth.lerp(pTick, player.xo, player.getX());
		double pz = Mth.lerp(pTick, player.zo, player.getZ());
		double dx = px - (e.getBlockPos().getX() + 0.5);
		double dz = (e.getBlockPos().getZ() + 0.5) - pz;
		return (float) Math.toDegrees(Math.atan2(dx, dz));
	}

	/**
	 * The animation loops over one in-game day, so the phase only has to be stable for the block.
	 */
	private static float phase(BlockPos pos) {
		return Mth.frac(pos.getX() * 0.618f + pos.getZ() * 0.414f);
	}

	public void render(GapPortalBlockEntity e, float pTick, PoseStack pose, MultiBufferSource source, int light, int overlay) {
		// the shadow map renders from the sun, so screen-space field coordinates mean nothing there
		if (IrisCompat.isShadowPass()) return;
		if (e.getBlockState().getValue(BlockStateProperties.HALF) == Half.TOP) return;
		pose.pushPose();
		pose.translate(0.5f, 0, 0.5f);
		// face the player, not the camera: the yaw is the horizontal block-to-player direction
		pose.mulPose(Axis.YP.rotationDegrees(180 - yawToPlayer(e, pTick)));
		var mat = pose.last().pose();
		var normal = pose.last().normal();
		float seed = phase(e.getBlockPos());
		if (e.pending) {
			drawBack(mat, normal, light, overlay, 0.01f, -0.01f);
		} else if (!GLModConfig.CLIENT.specialGapRendering.get()) {
			renderEndPortal(mat, normal, light, overlay);
		} else {
			// the closed back is the dark backdrop the shader glows over; both faces are emitted so the
			// interior is visible from the front instead of showing the world through the opening
			drawBack(mat, normal, light, overlay, -0.01f, -0.01f);
			if (IrisCompat.canUseCustomShader()) {
				// the opening is the two quads the old end-portal mesh drew: they meet on the centre line,
				// and the rim art at a closer z hides their outer edge
				drawNow(GapPortalShaders.PORTAL, vc -> {
					vc.vertex(mat, -6 / 16f, 9 / 16f, 0).color(seed, 0, 0, 1).endVertex();
					vc.vertex(mat, 0, 0, 0).color(seed, 0, 0, 1).endVertex();
					vc.vertex(mat, 0, 2, 0).color(seed, 0, 0, 1).endVertex();
					vc.vertex(mat, -6 / 16f, 23 / 16f, 0).color(seed, 0, 0, 1).endVertex();
					vc.vertex(mat, 6 / 16f, 23 / 16f, 0).color(seed, 0, 0, 1).endVertex();
					vc.vertex(mat, 0, 2, 0).color(seed, 0, 0, 1).endVertex();
					vc.vertex(mat, 0, 0, 0).color(seed, 0, 0, 1).endVertex();
					vc.vertex(mat, 6 / 16f, 9 / 16f, 0).color(seed, 0, 0, 1).endVertex();
				});
			} else {
				GapFieldBaker.markSeen();
				if (GapFieldBaker.isReady()) {
					// the baked screen texture is sampled at this fragment's own screen position, so the
					// opening is still a window; the cells keep the perspective interpolation near-affine
					var mv = new Matrix4f(RenderSystem.getModelViewMatrix()).mul(mat);
					var proj = RenderSystem.getProjectionMatrix();
					drawNow(GapPortalShaders.FIELD_DYNAMIC, vc -> emitField(vc, mat, normal, mv, proj, overlay));
				}
			}
			drawNow(RenderType.entityCutout(FRAME), vc -> {
				vc.vertex(mat, -0.5f, 0, 0.01f).color(-1).uv(0, 0).overlayCoords(overlay).uv2(light).normal(normal, 0, 0, 1).endVertex();
				vc.vertex(mat, 0.5f, 0, 0.01f).color(-1).uv(1, 0).overlayCoords(overlay).uv2(light).normal(normal, 0, 0, 1).endVertex();
				vc.vertex(mat, 0.5f, 2, 0.01f).color(-1).uv(1, 1).overlayCoords(overlay).uv2(light).normal(normal, 0, 0, 1).endVertex();
				vc.vertex(mat, -0.5f, 2, 0.01f).color(-1).uv(0, 1).overlayCoords(overlay).uv2(light).normal(normal, 0, 0, 1).endVertex();
			});
		}
		pose.popPose();
	}

	/**
	 * 1.20.1 flushes only a fixed list of block-entity render types after the pass, so a custom type
	 * buffered through the source would be drawn late; draw the layer here instead.
	 */
	private static void drawNow(RenderType type, Consumer<VertexConsumer> emitter) {
		type.setupRenderState();
		BufferBuilder buf = Tesselator.getInstance().getBuilder();
		buf.begin(type.mode(), type.format());
		emitter.accept(buf);
		BufferUploader.drawWithShader(buf.end());
		type.clearRenderState();
	}

	private static void drawBack(Matrix4f mat, Matrix3f normal, int light, int overlay, float front, float back) {
		drawNow(RenderType.entityCutout(FRAME_BACK), vc -> {
			vc.vertex(mat, -0.5f, 0, front).color(-1).uv(0, 0).overlayCoords(overlay).uv2(light).normal(normal, 0, 0, 1).endVertex();
			vc.vertex(mat, 0.5f, 0, front).color(-1).uv(1, 0).overlayCoords(overlay).uv2(light).normal(normal, 0, 0, 1).endVertex();
			vc.vertex(mat, 0.5f, 2, front).color(-1).uv(1, 1).overlayCoords(overlay).uv2(light).normal(normal, 0, 0, 1).endVertex();
			vc.vertex(mat, -0.5f, 2, front).color(-1).uv(0, 1).overlayCoords(overlay).uv2(light).normal(normal, 0, 0, 1).endVertex();
			vc.vertex(mat, -0.5f, 2, back).color(-1).uv(0, 1).overlayCoords(overlay).uv2(light).normal(normal, 0, 0, -1).endVertex();
			vc.vertex(mat, 0.5f, 2, back).color(-1).uv(1, 1).overlayCoords(overlay).uv2(light).normal(normal, 0, 0, -1).endVertex();
			vc.vertex(mat, 0.5f, 0, back).color(-1).uv(1, 0).overlayCoords(overlay).uv2(light).normal(normal, 0, 0, -1).endVertex();
			vc.vertex(mat, -0.5f, 0, back).color(-1).uv(0, 0).overlayCoords(overlay).uv2(light).normal(normal, 0, 0, -1).endVertex();
		});
	}

	/**
	 * The pre-shader portal: rim and dark back around the vanilla end-portal swirl.
	 */
	private static void renderEndPortal(Matrix4f mat, Matrix3f normal, int light, int overlay) {
		drawNow(RenderType.entityCutout(FRAME), vc -> {
			vc.vertex(mat, -0.5f, 0, 0.01f).color(-1).uv(0, 0).overlayCoords(overlay).uv2(light).normal(normal, 0, 0, 1).endVertex();
			vc.vertex(mat, 0.5f, 0, 0.01f).color(-1).uv(1, 0).overlayCoords(overlay).uv2(light).normal(normal, 0, 0, 1).endVertex();
			vc.vertex(mat, 0.5f, 2, 0.01f).color(-1).uv(1, 1).overlayCoords(overlay).uv2(light).normal(normal, 0, 0, 1).endVertex();
			vc.vertex(mat, -0.5f, 2, 0.01f).color(-1).uv(0, 1).overlayCoords(overlay).uv2(light).normal(normal, 0, 0, 1).endVertex();
		});
		drawNow(RenderType.entityCutout(FRAME_BACK), vc -> {
			vc.vertex(mat, -0.5f, 2, -0.01f).color(-1).uv(0, 1).overlayCoords(overlay).uv2(light).normal(normal, 0, 0, -1).endVertex();
			vc.vertex(mat, 0.5f, 2, -0.01f).color(-1).uv(1, 1).overlayCoords(overlay).uv2(light).normal(normal, 0, 0, -1).endVertex();
			vc.vertex(mat, 0.5f, 0, -0.01f).color(-1).uv(1, 0).overlayCoords(overlay).uv2(light).normal(normal, 0, 0, -1).endVertex();
			vc.vertex(mat, -0.5f, 0, -0.01f).color(-1).uv(0, 0).overlayCoords(overlay).uv2(light).normal(normal, 0, 0, -1).endVertex();
		});
		drawNow(RenderType.endPortal(), vc -> {
			vc.vertex(mat, -6 / 16f, 9 / 16f, 0).endVertex();
			vc.vertex(mat, 0, 0, 0).endVertex();
			vc.vertex(mat, 0, 2, 0).endVertex();
			vc.vertex(mat, -6 / 16f, 23 / 16f, 0).endVertex();
			vc.vertex(mat, 6 / 16f, 23 / 16f, 0).endVertex();
			vc.vertex(mat, 0, 2, 0).endVertex();
			vc.vertex(mat, 0, 0, 0).endVertex();
			vc.vertex(mat, 6 / 16f, 9 / 16f, 0).endVertex();
		});
	}

	/**
	 * The two quads the old end-portal mesh drew, split so a small cell keeps the perspective-correct
	 * interpolation of the screen UV near-affine inside it.
	 */
	private static void emitField(VertexConsumer vc, Matrix4f mat, Matrix3f normal, Matrix4f mv,
								  Matrix4f proj, int overlay) {
		for (int side = -1; side <= 1; side += 2) {
			// outer low, inner low, inner high, outer high; the inner edge is the shared centre line
			float ox = side * 6 / 16f;
			float[] xs = {ox, 0, 0, ox};
			float[] ys = {9 / 16f, 0, 2, 23 / 16f};
			for (int i = 0; i < 6; i++) {
				float u0 = i / 6f;
				float u1 = (i + 1) / 6f;
				for (int j = 0; j < 12; j++) {
					float v0 = j / 12f;
					float v1 = (j + 1) / 12f;
					addFieldVertex(vc, mat, normal, mv, proj, overlay, xs, ys, u0, v0);
					addFieldVertex(vc, mat, normal, mv, proj, overlay, xs, ys, u1, v0);
					addFieldVertex(vc, mat, normal, mv, proj, overlay, xs, ys, u1, v1);
					addFieldVertex(vc, mat, normal, mv, proj, overlay, xs, ys, u0, v1);
				}
			}
		}
	}

	private static void addFieldVertex(VertexConsumer vc, Matrix4f mat, Matrix3f normal, Matrix4f mv, Matrix4f proj,
									   int overlay, float[] xs, float[] ys, float u, float v) {
		float x0 = (1 - u) * xs[0] + u * xs[1];
		float y0 = (1 - u) * ys[0] + u * ys[1];
		float x1 = (1 - u) * xs[3] + u * xs[2];
		float y1 = (1 - u) * ys[3] + u * ys[2];
		float x = (1 - v) * x0 + v * x1;
		float y = (1 - v) * y0 + v * y1;
		Vector4f p = new Vector4f(x, y, 0, 1).mul(mv).mul(proj);
		float inv = 1 / p.w;
		vc.vertex(mat, x, y, 0).color(-1)
				.uv((p.x * inv + 1) * 0.5f, (p.y * inv + 1) * 0.5f)
				.overlayCoords(overlay).uv2(LightTexture.FULL_BRIGHT).normal(normal, 0, 0, 1).endVertex();
	}

}
