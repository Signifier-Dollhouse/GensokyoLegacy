package dev.xkmc.gensokyolegacy.content.block.functional.portal;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import dev.xkmc.gensokyolegacy.compat.iris.IrisShaderState;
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
	 * The eye animation, closed to open, in one horizontal atlas; the slots after the open frame are
	 * left empty, reserved for further frames.
	 */
	public static final ResourceLocation EYE_ATLAS = GensokyoLegacy.loc("textures/particle/gap_eye.png");

	/**
	 * A still of the field, baked from the shader, drawn instead when a shader pack is active.
	 */
	public static final ResourceLocation FIELD_TEXTURE = GensokyoLegacy.loc("textures/block/utensil/gap_portal_field.png");

	private static final RenderStateShard.TextureStateShard EYE_TEXTURE =
			new RenderStateShard.TextureStateShard(EYE_ATLAS, false, false);

	/**
	 * The portal surface: opaque cutout, so an eye hides what is behind it instead of adding to it. It
	 * writes depth so the dark back cannot be flushed over it; see gap_portal.md §1.
	 */
	public static final RenderType PORTAL = RenderType.create(GensokyoLegacy.loc("gap_portal").toString(),
			DefaultVertexFormat.POSITION_COLOR, VertexFormat.Mode.QUADS, 256, false, false,
			RenderType.CompositeState.builder()
					.setShaderState(new RenderStateShard.ShaderStateShard(GapPortalShaders::getPortal))
					.setTextureState(EYE_TEXTURE)
					.setTransparencyState(RenderStateShard.NO_TRANSPARENCY)
					.setWriteMaskState(RenderStateShard.COLOR_DEPTH_WRITE)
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
					.setTextureState(EYE_TEXTURE)
					.setTransparencyState(RenderStateShard.NO_TRANSPARENCY)
					.setDepthTestState(RenderStateShard.NO_DEPTH_TEST)
					.setWriteMaskState(RenderStateShard.COLOR_WRITE)
					.setCullState(RenderStateShard.NO_CULL)
					.createCompositeState(false));

	/**
	 * The shader-pack fallback: the same opening, cut out of {@link #FIELD_TEXTURE} by a vanilla render type
	 * Iris knows, because a pack skips unknown core shaders. The texture is linearly filtered so the baked
	 * still does not shimmer when the portal is small on screen.
	 */
	public static final RenderType FIELD = RenderType.create(GensokyoLegacy.loc("gap_field_fallback").toString(),
			DefaultVertexFormat.NEW_ENTITY, VertexFormat.Mode.QUADS, 1536, true, false,
			RenderType.CompositeState.builder()
					.setShaderState(RenderStateShard.RENDERTYPE_ENTITY_CUTOUT_NO_CULL_SHADER)
					.setTextureState(new RenderStateShard.TextureStateShard(FIELD_TEXTURE, true, false))
					.setTransparencyState(RenderStateShard.NO_TRANSPARENCY)
					.setCullState(RenderStateShard.NO_CULL)
					.setLightmapState(RenderStateShard.LIGHTMAP)
					.setOverlayState(RenderStateShard.OVERLAY)
					.createCompositeState(true));

	/**
	 * Registered from {@code GLClient.registerShaders}; the loader hands over the compiled shader once per reload.
	 */
	public static void setPortal(ShaderInstance shader) {
		IrisShaderState.setPortal(shader);
	}

	public static void setSky(ShaderInstance shader) {
		IrisShaderState.setSky(shader);
	}

	private static ShaderInstance getPortal() {
		return IrisShaderState.getPortal();
	}

	private static ShaderInstance getSky() {
		return IrisShaderState.getSky();
	}

}
