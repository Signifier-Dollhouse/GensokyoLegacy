package dev.xkmc.gensokyolegacy.compat.iris;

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
	 * True while a shader pack drives the world, where Iris skips any core shader it does not know.
	 * The portal swaps to its baked texture then; see gap_portal.md §1.
	 */
	public static boolean isShaderPackActive() {
		return LOADED && Api.isShaderPackInUse();
	}

	private static class Api {

		private static boolean isShaderPackInUse() {
			return IrisApi.getInstance().isShaderPackInUse();
		}

	}

}
