package dev.xkmc.gensokyolegacy.content.block.functional.portal;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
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
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import org.joml.Matrix4f;
import org.joml.Vector4f;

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
		var normal = pose.last();
		if (e.pending) {
			var vc = source.getBuffer(RenderType.entityCutout(FRAME_BACK));
			vc.addVertex(mat, -0.5f, 0, 0.01f).setColor(-1).setUv(0, 0).setLight(light).setOverlay(overlay).setNormal(normal, 0, 0, 1);
			vc.addVertex(mat, 0.5f, 0, 0.01f).setColor(-1).setUv(1, 0).setLight(light).setOverlay(overlay).setNormal(normal, 0, 0, 1);
			vc.addVertex(mat, 0.5f, 2, 0.01f).setColor(-1).setUv(1, 1).setLight(light).setOverlay(overlay).setNormal(normal, 0, 0, 1);
			vc.addVertex(mat, -0.5f, 2, 0.01f).setColor(-1).setUv(0, 1).setLight(light).setOverlay(overlay).setNormal(normal, 0, 0, 1);
			vc.addVertex(mat, -0.5f, 2, -0.01f).setColor(-1).setUv(0, 1).setLight(light).setOverlay(overlay).setNormal(normal, 0, 0, -1);
			vc.addVertex(mat, 0.5f, 2, -0.01f).setColor(-1).setUv(1, 1).setLight(light).setOverlay(overlay).setNormal(normal, 0, 0, -1);
			vc.addVertex(mat, 0.5f, 0, -0.01f).setColor(-1).setUv(1, 0).setLight(light).setOverlay(overlay).setNormal(normal, 0, 0, -1);
			vc.addVertex(mat, -0.5f, 0, -0.01f).setColor(-1).setUv(0, 0).setLight(light).setOverlay(overlay).setNormal(normal, 0, 0, -1);
		} else if (!GLModConfig.CLIENT.specialGapRendering.get()) {
			renderEndPortal(pose, source, light, overlay);
		} else {
			// the closed back is the dark backdrop the shader glows over; both faces are emitted so the
			// interior is visible from the front instead of showing the world through the opening
			{
				var vc = source.getBuffer(RenderType.entityCutout(FRAME_BACK));
				vc.addVertex(mat, -0.5f, 0, -0.01f).setColor(-1).setUv(0, 0).setLight(light).setOverlay(overlay).setNormal(normal, 0, 0, 1);
				vc.addVertex(mat, 0.5f, 0, -0.01f).setColor(-1).setUv(1, 0).setLight(light).setOverlay(overlay).setNormal(normal, 0, 0, 1);
				vc.addVertex(mat, 0.5f, 2, -0.01f).setColor(-1).setUv(1, 1).setLight(light).setOverlay(overlay).setNormal(normal, 0, 0, 1);
				vc.addVertex(mat, -0.5f, 2, -0.01f).setColor(-1).setUv(0, 1).setLight(light).setOverlay(overlay).setNormal(normal, 0, 0, 1);
				vc.addVertex(mat, -0.5f, 2, -0.01f).setColor(-1).setUv(0, 1).setLight(light).setOverlay(overlay).setNormal(normal, 0, 0, -1);
				vc.addVertex(mat, 0.5f, 2, -0.01f).setColor(-1).setUv(1, 1).setLight(light).setOverlay(overlay).setNormal(normal, 0, 0, -1);
				vc.addVertex(mat, 0.5f, 0, -0.01f).setColor(-1).setUv(1, 0).setLight(light).setOverlay(overlay).setNormal(normal, 0, 0, -1);
				vc.addVertex(mat, -0.5f, 0, -0.01f).setColor(-1).setUv(0, 0).setLight(light).setOverlay(overlay).setNormal(normal, 0, 0, -1);
			}
			{
				if (IrisCompat.canUseCustomShader()) {
					// the opening is the two quads the old end-portal mesh drew: they meet on the centre line,
					// and the rim art at a closer z hides their outer edge
					float seed = phase(e.getBlockPos());
					var vc = source.getBuffer(GapPortalShaders.PORTAL);
					vc.addVertex(mat, -6 / 16f, 9 / 16f, 0).setColor(seed, 0, 0, 1);
					vc.addVertex(mat, 0, 0, 0).setColor(seed, 0, 0, 1);
					vc.addVertex(mat, 0, 2, 0).setColor(seed, 0, 0, 1);
					vc.addVertex(mat, -6 / 16f, 23 / 16f, 0).setColor(seed, 0, 0, 1);
					vc.addVertex(mat, 6 / 16f, 23 / 16f, 0).setColor(seed, 0, 0, 1);
					vc.addVertex(mat, 0, 2, 0).setColor(seed, 0, 0, 1);
					vc.addVertex(mat, 0, 0, 0).setColor(seed, 0, 0, 1);
					vc.addVertex(mat, 6 / 16f, 9 / 16f, 0).setColor(seed, 0, 0, 1);
				} else {
					GapFieldBaker.markSeen();
					if (GapFieldBaker.isReady()) {
						// the baked screen texture is sampled at this fragment's own screen position, so the
						// opening is still a window; the cells keep the perspective interpolation near-affine
						var mv = new Matrix4f(RenderSystem.getModelViewMatrix()).mul(mat);
						var proj = RenderSystem.getProjectionMatrix();
						var vc = source.getBuffer(GapPortalShaders.FIELD_DYNAMIC);
						emitField(vc, mat, normal, mv, proj, overlay);
					}
				}
			}
			{
				var vc = source.getBuffer(RenderType.entityCutout(FRAME));
				vc.addVertex(mat, -0.5f, 0, 0.01f).setColor(-1).setUv(0, 0).setLight(light).setOverlay(overlay).setNormal(normal, 0, 0, 1);
				vc.addVertex(mat, 0.5f, 0, 0.01f).setColor(-1).setUv(1, 0).setLight(light).setOverlay(overlay).setNormal(normal, 0, 0, 1);
				vc.addVertex(mat, 0.5f, 2, 0.01f).setColor(-1).setUv(1, 1).setLight(light).setOverlay(overlay).setNormal(normal, 0, 0, 1);
				vc.addVertex(mat, -0.5f, 2, 0.01f).setColor(-1).setUv(0, 1).setLight(light).setOverlay(overlay).setNormal(normal, 0, 0, 1);
			}
		}
		pose.popPose();
	}

	/**
	 * The pre-shader portal: rim and dark back around the vanilla end-portal swirl.
	 */
	private static void renderEndPortal(PoseStack pose, MultiBufferSource source, int light, int overlay) {
		var mat = pose.last().pose();
		var normal = pose.last();
		var vc = source.getBuffer(RenderType.entityCutout(FRAME));
		vc.addVertex(mat, -0.5f, 0, 0.01f).setColor(-1).setUv(0, 0).setLight(light).setOverlay(overlay).setNormal(normal, 0, 0, 1);
		vc.addVertex(mat, 0.5f, 0, 0.01f).setColor(-1).setUv(1, 0).setLight(light).setOverlay(overlay).setNormal(normal, 0, 0, 1);
		vc.addVertex(mat, 0.5f, 2, 0.01f).setColor(-1).setUv(1, 1).setLight(light).setOverlay(overlay).setNormal(normal, 0, 0, 1);
		vc.addVertex(mat, -0.5f, 2, 0.01f).setColor(-1).setUv(0, 1).setLight(light).setOverlay(overlay).setNormal(normal, 0, 0, 1);
		vc = source.getBuffer(RenderType.entityCutout(FRAME_BACK));
		vc.addVertex(mat, -0.5f, 2, -0.01f).setColor(-1).setUv(0, 1).setLight(light).setOverlay(overlay).setNormal(normal, 0, 0, -1);
		vc.addVertex(mat, 0.5f, 2, -0.01f).setColor(-1).setUv(1, 1).setLight(light).setOverlay(overlay).setNormal(normal, 0, 0, -1);
		vc.addVertex(mat, 0.5f, 0, -0.01f).setColor(-1).setUv(1, 0).setLight(light).setOverlay(overlay).setNormal(normal, 0, 0, -1);
		vc.addVertex(mat, -0.5f, 0, -0.01f).setColor(-1).setUv(0, 0).setLight(light).setOverlay(overlay).setNormal(normal, 0, 0, -1);
		vc = source.getBuffer(RenderType.endPortal());
		vc.addVertex(mat, -6 / 16f, 9 / 16f, 0);
		vc.addVertex(mat, 0, 0, 0);
		vc.addVertex(mat, 0, 2, 0);
		vc.addVertex(mat, -6 / 16f, 23 / 16f, 0);
		vc.addVertex(mat, 6 / 16f, 23 / 16f, 0);
		vc.addVertex(mat, 0, 2, 0);
		vc.addVertex(mat, 0, 0, 0);
		vc.addVertex(mat, 6 / 16f, 9 / 16f, 0);
	}

	/**
	 * The two quads the old end-portal mesh drew, split so a small cell keeps the perspective-correct
	 * interpolation of the screen UV near-affine inside it.
	 */
	private static void emitField(VertexConsumer vc, Matrix4f mat, PoseStack.Pose normal, Matrix4f mv,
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

	private static void addFieldVertex(VertexConsumer vc, Matrix4f mat, PoseStack.Pose normal, Matrix4f mv, Matrix4f proj,
									   int overlay, float[] xs, float[] ys, float u, float v) {
		float x0 = (1 - u) * xs[0] + u * xs[1];
		float y0 = (1 - u) * ys[0] + u * ys[1];
		float x1 = (1 - u) * xs[3] + u * xs[2];
		float y1 = (1 - u) * ys[3] + u * ys[2];
		float x = (1 - v) * x0 + v * x1;
		float y = (1 - v) * y0 + v * y1;
		Vector4f p = new Vector4f(x, y, 0, 1).mul(mv).mul(proj);
		float inv = 1 / p.w;
		vc.addVertex(mat, x, y, 0).setColor(-1)
				.setUv((p.x * inv + 1) * 0.5f, (p.y * inv + 1) * 0.5f)
				.setLight(LightTexture.FULL_BRIGHT).setOverlay(overlay).setNormal(normal, 0, 0, 1);
	}

}
