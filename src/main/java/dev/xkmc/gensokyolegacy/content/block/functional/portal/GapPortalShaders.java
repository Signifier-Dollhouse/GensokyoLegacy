package dev.xkmc.gensokyolegacy.content.block.functional.portal;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import dev.xkmc.gensokyolegacy.init.GensokyoLegacy;
import net.minecraft.client.renderer.RenderStateShard;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

/**
 * The gap surface is drawn by a custom shader, not a mesh: {@code shaders/core/gap_field} lays copies of the
 * eye animation over the screen, and the portal layer draws them on the hexagon the old end-portal mesh used.
 *
 * @see "doc/design/item/gap_portal.md"
 */
@OnlyIn(Dist.CLIENT)
public class GapPortalShaders {

	/**
	 * The eye animation, closed to open, bound as Sampler0..4 in that order.
	 */
	public static final ResourceLocation[] EYES = {
			GensokyoLegacy.loc("textures/particle/gap_eye_0.png"),
			GensokyoLegacy.loc("textures/particle/gap_eye_1.png"),
			GensokyoLegacy.loc("textures/particle/gap_eye_2.png"),
			GensokyoLegacy.loc("textures/particle/gap_eye_3.png"),
			GensokyoLegacy.loc("textures/particle/gap_eye_4.png"),
	};

	private static final RenderStateShard.MultiTextureStateShard EYE_TEXTURES =
			RenderStateShard.MultiTextureStateShard.builder()
					.add(EYES[0], false, false)
					.add(EYES[1], false, false)
					.add(EYES[2], false, false)
					.add(EYES[3], false, false)
					.add(EYES[4], false, false)
					.build();

	private static ShaderInstance portal;
	private static ShaderInstance field;

	/**
	 * The portal surface: opaque cutout, so an eye hides what is behind it instead of adding to it, and
	 * colour-only, because the layer is a window and must not write depth.
	 */
	public static final RenderType PORTAL = RenderType.create(GensokyoLegacy.loc("gap_portal").toString(),
			DefaultVertexFormat.POSITION_COLOR, VertexFormat.Mode.QUADS, 256, false, false,
			RenderType.CompositeState.builder()
					.setShaderState(new RenderStateShard.ShaderStateShard(GapPortalShaders::getPortal))
					.setTextureState(EYE_TEXTURES)
					.setTransparencyState(RenderStateShard.NO_TRANSPARENCY)
					.setWriteMaskState(RenderStateShard.COLOR_WRITE)
					.setCullState(RenderStateShard.NO_CULL)
					.createCompositeState(false));

	/**
	 * The gap dimension's sky: the same field without the portal's rim, drawn as an opaque backdrop over the
	 * vanilla sky of the void.
	 */
	public static final RenderType SKY = RenderType.create(GensokyoLegacy.loc("gap_sky").toString(),
			DefaultVertexFormat.POSITION_COLOR, VertexFormat.Mode.QUADS, 256, false, false,
			RenderType.CompositeState.builder()
					.setShaderState(new RenderStateShard.ShaderStateShard(GapPortalShaders::getSky))
					.setTextureState(EYE_TEXTURES)
					.setTransparencyState(RenderStateShard.NO_TRANSPARENCY)
					.setDepthTestState(RenderStateShard.NO_DEPTH_TEST)
					.setWriteMaskState(RenderStateShard.COLOR_WRITE)
					.setCullState(RenderStateShard.NO_CULL)
					.createCompositeState(false));

	/**
	 * Registered from {@code GLClient.registerShaders}; the loader hands over the compiled shader once per reload.
	 */
	public static void setPortal(ShaderInstance shader) {
		portal = shader;
	}

	public static void setSky(ShaderInstance shader) {
		field = shader;
	}

	private static ShaderInstance getPortal() {
		return portal;
	}

	private static ShaderInstance getSky() {
		return field;
	}

}
