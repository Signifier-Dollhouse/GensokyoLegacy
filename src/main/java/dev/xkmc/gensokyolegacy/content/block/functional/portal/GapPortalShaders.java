package dev.xkmc.gensokyolegacy.content.block.functional.portal;

import com.mojang.blaze3d.shaders.Uniform;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import dev.xkmc.gensokyolegacy.init.GensokyoLegacy;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.RenderStateShard;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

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

	private static final RenderStateShard.TransparencyStateShard NO_TRANSPARENCY =
			new RenderStateShard.TransparencyStateShard("no_transparency",
					RenderSystem::disableBlend, RenderSystem::enableBlend);
	private static final RenderStateShard.CullStateShard NO_CULL = new RenderStateShard.CullStateShard(false);
	private static final RenderStateShard.DepthTestStateShard NO_DEPTH_TEST =
			new RenderStateShard.DepthTestStateShard("always", 519);
	private static final RenderStateShard.WriteMaskStateShard COLOR_DEPTH_WRITE =
			new RenderStateShard.WriteMaskStateShard(true, true);
	private static final RenderStateShard.WriteMaskStateShard COLOR_WRITE =
			new RenderStateShard.WriteMaskStateShard(true, false);
	private static final RenderStateShard.LightmapStateShard LIGHTMAP = new RenderStateShard.LightmapStateShard(true);
	private static final RenderStateShard.OverlayStateShard OVERLAY = new RenderStateShard.OverlayStateShard(true);
	private static final RenderStateShard.ShaderStateShard ENTITY_CUTOUT_NO_CULL =
			new RenderStateShard.ShaderStateShard(GameRenderer::getRendertypeEntityCutoutNoCullShader);

	private static final RenderStateShard.TextureStateShard EYE_TEXTURE =
			new RenderStateShard.TextureStateShard(EYE_ATLAS, false, false);

	private static ShaderInstance portal;
	private static ShaderInstance sky;
	private static ShaderInstance bake;

	/**
	 * The portal surface: opaque cutout, so an eye hides what is behind it instead of adding to it. It
	 * writes depth so the dark back cannot be flushed over it; see gap_portal.md §1.
	 */
	public static final RenderType PORTAL = RenderType.create(GensokyoLegacy.loc("gap_portal").toString(),
			DefaultVertexFormat.POSITION_COLOR, VertexFormat.Mode.QUADS, 256, false, false,
			RenderType.CompositeState.builder()
					.setShaderState(new RenderStateShard.ShaderStateShard(GapPortalShaders::getPortal))
					.setTextureState(EYE_TEXTURE)
					.setTransparencyState(NO_TRANSPARENCY)
					.setWriteMaskState(COLOR_DEPTH_WRITE)
					.setCullState(NO_CULL)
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
					.setTransparencyState(NO_TRANSPARENCY)
					.setDepthTestState(NO_DEPTH_TEST)
					.setWriteMaskState(COLOR_WRITE)
					.setCullState(NO_CULL)
					.createCompositeState(false));

	/**
	 * The bake pass: a full-screen quad into the screen-sized field target, with the eye atlas as
	 * {@code Sampler0}. It is drawn from {@link GapFieldBaker} during the GUI phase, outside Iris's mask.
	 */
	public static final RenderType BAKE = RenderType.create(GensokyoLegacy.loc("gap_bake").toString(),
			DefaultVertexFormat.POSITION, VertexFormat.Mode.QUADS, 256, false, false,
			RenderType.CompositeState.builder()
					.setShaderState(new RenderStateShard.ShaderStateShard(GapPortalShaders::getBake))
					.setTextureState(EYE_TEXTURE)
					.setTransparencyState(NO_TRANSPARENCY)
					.setDepthTestState(NO_DEPTH_TEST)
					.setWriteMaskState(COLOR_WRITE)
					.setCullState(NO_CULL)
					.createCompositeState(false));

	/**
	 * The baked field, sampled by the fragment's screen position through a vanilla entity render type the
	 * pack replaces. The texture state binds the baker's current target, which changes on resize.
	 */
	public static final RenderType FIELD_DYNAMIC = RenderType.create(GensokyoLegacy.loc("gap_field_dynamic").toString(),
			DefaultVertexFormat.NEW_ENTITY, VertexFormat.Mode.QUADS, 1536, true, false,
			RenderType.CompositeState.builder()
					.setShaderState(ENTITY_CUTOUT_NO_CULL)
					.setTextureState(new RenderStateShard.EmptyTextureStateShard(
							() -> RenderSystem.setShaderTexture(0, GapFieldBaker.textureId()), () -> {
					}))
					.setTransparencyState(NO_TRANSPARENCY)
					.setCullState(NO_CULL)
					.setLightmapState(LIGHTMAP)
					.setOverlayState(OVERLAY)
					.createCompositeState(true));

	/**
	 * Registered from {@code GLClient.registerShaders}; the loader hands over the compiled shader once per reload.
	 */
	public static void setPortal(ShaderInstance shader) {
		portal = shader;
		logAttributes("gap_portal", shader);
	}

	public static void setSky(ShaderInstance shader) {
		sky = shader;
		logAttributes("gap_field", shader);
	}

	private static void logAttributes(String name, ShaderInstance shader) {
		GensokyoLegacy.LOGGER.debug("Gap shader {} attributes: Position={} Color={}", name,
				Uniform.glGetAttribLocation(shader.getId(), "Position"),
				Uniform.glGetAttribLocation(shader.getId(), "Color"));
	}

	public static void setBake(ShaderInstance shader) {
		bake = shader;
	}

	public static boolean isBakeReady() {
		return bake != null;
	}

	private static ShaderInstance getPortal() {
		return portal;
	}

	private static ShaderInstance getSky() {
		return sky;
	}

	private static ShaderInstance getBake() {
		return bake;
	}

}
