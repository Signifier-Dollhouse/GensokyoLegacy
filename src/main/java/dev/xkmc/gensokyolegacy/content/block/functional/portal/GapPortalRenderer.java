package dev.xkmc.gensokyolegacy.content.block.functional.portal;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.xkmc.gensokyolegacy.compat.iris.IrisCompat;
import dev.xkmc.gensokyolegacy.init.GensokyoLegacy;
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
					// the pack masks unknown core shaders, so draw the baked still instead; the cutout keeps
					// the hexagon silhouette and the transparent gaps show the dark back
					var vc = source.getBuffer(GapPortalShaders.FIELD);
					float[] xs = {-6 / 16f, 6 / 16f, 6 / 16f, -6 / 16f};
					float[] ys = {0, 0, 2, 2};
					float[] us = {0, 1, 1, 0};
					float[] vs = {1, 1, 0, 0};
					for (int i = 0; i < 4; i++) {
						vc.addVertex(mat, xs[i], ys[i], 0).setColor(-1).setUv(us[i], vs[i])
								.setLight(LightTexture.FULL_BRIGHT).setOverlay(overlay).setNormal(normal, 0, 0, 1);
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

}
