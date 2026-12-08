package dev.xkmc.gensokyolegacy.compat.iris;

import net.irisshaders.iris.Iris;
import net.irisshaders.iris.api.v0.IrisApi;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import net.neoforged.fml.ModList;

/**
 * Iris is optional: the guard class never touches its API unless the mod is loaded, so a missing
 * jar cannot fail class verification.
 *
 * @see "doc/design/item/gap_portal.md"
 */
@OnlyIn(Dist.CLIENT)
public class IrisCompat {

	private static final boolean LOADED = ModList.get().isLoaded("iris");

	/**
	 * True while a shader pack drives the world, where Iris masks any core shader it does not know
	 * unless {@link #canUseCustomShader()} says otherwise.
	 */
	public static boolean isShaderPackActive() {
		return LOADED && Api.isShaderPackInUse();
	}

	/**
	 * True when the portal's own shader can draw. A pack normally masks unknown core shaders, but
	 * Iris's {@code allowUnknownShaders} option lets them through.
	 */
	public static boolean canUseCustomShader() {
		if (!LOADED) return true;
		return !Api.isShaderPackInUse() || Api.allowsUnknownShaders();
	}

	private static class Api {

		private static boolean isShaderPackInUse() {
			return IrisApi.getInstance().isShaderPackInUse();
		}

		private static boolean allowsUnknownShaders() {
			return Iris.getIrisConfig().shouldAllowUnknownShaders();
		}

	}

}
