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
 * gap particle frames over the screen, and the portal layer draws them on the hexagon the old end-portal mesh used.
 *
 * @see "doc/design/item/gap_portal.md"
 */
@OnlyIn(Dist.CLIENT)
public class GapPortalShaders {

	/**
	 * The four frames of {@code particles/gap.json}, bound as Sampler0..3 in that order.
	 */
	public static final ResourceLocation[] FRAMES = {
			GensokyoLegacy.loc("textures/particle/gap_01.png"),
			GensokyoLegacy.loc("textures/particle/gap_02.png"),
			GensokyoLegacy.loc("textures/particle/gap_03.png"),
			GensokyoLegacy.loc("textures/particle/gap_04.png"),
	};

	private static final RenderStateShard.MultiTextureStateShard FRAME_TEXTURES = RenderStateShard.MultiTextureStateShard.builder()
			.add(FRAMES[0], true, false)
			.add(FRAMES[1], true, false)
			.add(FRAMES[2], true, false)
			.add(FRAMES[3], true, false)
			.build();

	private static ShaderInstance portal;
	private static ShaderInstance field;

	/**
	 * The portal surface: additive, so the gaps glow over the dark back instead of hiding each other, and
	 * colour-only, because the layer is a window and must not write depth.
	 */
	public static final RenderType PORTAL = RenderType.create(GensokyoLegacy.loc("gap_portal").toString(),
			DefaultVertexFormat.POSITION_COLOR, VertexFormat.Mode.QUADS, 256, false, false,
			RenderType.CompositeState.builder()
					.setShaderState(new RenderStateShard.ShaderStateShard(GapPortalShaders::getPortal))
					.setTextureState(FRAME_TEXTURES)
					.setTransparencyState(RenderStateShard.LIGHTNING_TRANSPARENCY)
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
					.setTextureState(FRAME_TEXTURES)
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
