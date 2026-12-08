package dev.xkmc.gensokyolegacy.compat.iris;

import net.irisshaders.iris.Iris;
import net.irisshaders.iris.api.v0.IrisApi;
import net.irisshaders.iris.config.IrisConfig;
import net.minecraft.client.renderer.ShaderInstance;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import net.neoforged.fml.ModList;

import java.lang.reflect.Method;

/**
 * Iris is optional: the guard class never touches its API unless the mod is loaded, and both mixin
 * handlers are probed before they are trusted, so a stale or missing mixin keeps the baked
 * fallback.
 *
 * @see "doc/design/item/gap_portal.md"
 */
@OnlyIn(Dist.CLIENT)
public class IrisCompat {

	private static final boolean LOADED = ModList.get().isLoaded("iris");
	private static Boolean hookEffective;

	/**
	 * True while a shader pack drives the world, where Iris masks any core shader it does not know.
	 */
	public static boolean isShaderPackActive() {
		return LOADED && Api.isShaderPackInUse();
	}

	/**
	 * True when the portal's own shader can draw: no pack, a pack that allows unknown shaders, or
	 * the gated mixin proving it can unmask just this shader.
	 */
	public static boolean canUseCustomShader() {
		if (!LOADED) return true;
		if (!Api.isShaderPackInUse()) return true;
		if (Api.allowsUnknownShaders()) return true;
		if (hookEffective == null) hookEffective = Api.probeHook();
		return hookEffective;
	}

	private static class Api {

		private static boolean isShaderPackInUse() {
			return IrisApi.getInstance().isShaderPackInUse();
		}

		private static boolean allowsUnknownShaders() {
			try {
				return Iris.getIrisConfig().shouldAllowUnknownShaders();
			} catch (Throwable t) {
				return false;
			}
		}

		/**
		 * Reflection proves both mixin injectors ran; asking Iris with the window forced open then
		 * proves the override actually reaches its gate.
		 */
		private static boolean probeHook() {
			if (!hasHandler(ShaderInstance.class, "beginCustom")) return false;
			if (!hasHandler(ShaderInstance.class, "endCustom")) return false;
			if (!hasHandler(IrisConfig.class, "allowCustomShader")) return false;
			IrisShaderState.setCustomActive(true);
			try {
				return Iris.getIrisConfig().shouldAllowUnknownShaders();
			} catch (Throwable t) {
				return false;
			} finally {
				IrisShaderState.setCustomActive(false);
			}
		}

		private static boolean hasHandler(Class<?> type, String fragment) {
			try {
				for (Method method : type.getDeclaredMethods()) {
					if (method.getName().contains(fragment)) return true;
				}
			} catch (Throwable ignored) {
			}
			return false;
		}

	}

}
