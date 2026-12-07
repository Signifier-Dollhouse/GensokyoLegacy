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
 * The portal surface is drawn by a custom shader, not a mesh: {@code shaders/core/gap_portal} layers copies of the
 * gap particle frames into the rim's oval hole and animates them.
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

	private static ShaderInstance instance;

	public static final RenderType PORTAL = RenderType.create(GensokyoLegacy.loc("gap_portal").toString(),
			DefaultVertexFormat.POSITION_TEX_COLOR, VertexFormat.Mode.QUADS, 256, false, false,
			RenderType.CompositeState.builder()
					.setShaderState(new RenderStateShard.ShaderStateShard(GapPortalShaders::getInstance))
					.setTextureState(RenderStateShard.MultiTextureStateShard.builder()
							.add(FRAMES[0], true, false)
							.add(FRAMES[1], true, false)
							.add(FRAMES[2], true, false)
							.add(FRAMES[3], true, false)
							.build())
					// additive, so the layers glow over the dark back instead of hiding each other
					.setTransparencyState(RenderStateShard.LIGHTNING_TRANSPARENCY)
					// the quad covers the rim's corners; it must not write depth over the world behind them
					.setWriteMaskState(RenderStateShard.COLOR_WRITE)
					.setCullState(RenderStateShard.NO_CULL)
					.createCompositeState(false));

	/**
	 * Registered from {@code GLClient.registerShaders}; the loader hands over the compiled shader once per reload.
	 */
	public static void setInstance(ShaderInstance shader) {
		instance = shader;
	}

	private static ShaderInstance getInstance() {
		return instance;
	}

}
