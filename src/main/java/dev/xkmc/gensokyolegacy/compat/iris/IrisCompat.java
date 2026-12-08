package dev.xkmc.gensokyolegacy.compat.iris;

import net.irisshaders.iris.Iris;
import net.irisshaders.iris.api.v0.IrisApi;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.fml.ModList;

/**
 * Iris is optional: the guard class never touches its API unless the mod is loaded.
 *
 * @see "doc/design/item/gap_portal.md"
 */
@OnlyIn(Dist.CLIENT)
public class IrisCompat {

	public static final String MOD_ID = "iris";
	private static final boolean LOADED = ModList.get().isLoaded(MOD_ID) || ModList.get().isLoaded("oculus");

	public static boolean isLoaded() {
		return LOADED;
	}

	/**
	 * True while a shader pack drives the world, where Iris masks any core shader it does not know.
	 */
	public static boolean isShaderPackActive() {
		return LOADED && Api.isShaderPackInUse();
	}

	/**
	 * True only when the portal's own shader can draw safely. A pack may composite the fallback
	 * target differently, or draw at another scale; enabling unknown shaders in Iris is the
	 * explicit opt-in to that risk, and the baked still is used otherwise.
	 */
	public static boolean canUseCustomShader() {
		if (!LOADED) return true;
		if (!Api.isShaderPackInUse()) return true;
		return Api.allowsUnknownShaders();
	}

	/**
	 * True when a pack masks the portal's own shader, so the field has to be baked to a texture first.
	 */
	public static boolean needsBakedField() {
		return isShaderPackActive() && !canUseCustomShader();
	}

	/**
	 * True while Iris renders its shadow map, where the camera is not the screen and screen-space
	 * coordinates have no meaning.
	 */
	public static boolean isShadowPass() {
		return LOADED && Api.isShadowPass();
	}

	private static class Api {

		private static boolean isShaderPackInUse() {
			return IrisApi.getInstance().isShaderPackInUse();
		}

		private static boolean isShadowPass() {
			return IrisApi.getInstance().isRenderingShadowPass();
		}

		private static boolean allowsUnknownShaders() {
			try {
				// Iris 1.7+ exposes this; Oculus/older builds do not, and then no pack may opt in
				Object config = Iris.getIrisConfig();
				var method = config.getClass().getMethod("shouldAllowUnknownShaders");
				return (boolean) method.invoke(config);
			} catch (Throwable t) {
				return false;
			}
		}

	}

}
