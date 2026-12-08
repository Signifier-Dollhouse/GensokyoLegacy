package dev.xkmc.gensokyolegacy.compat.iris;

import net.minecraft.client.renderer.ShaderInstance;

/**
 * Shader handles and the apply window shared by the Iris mixins and the renderer. No Iris types
 * here, so this class loads whether or not Iris is installed.
 *
 * @see "doc/design/item/gap_portal.md"
 */
public class IrisShaderState {

	private static ShaderInstance portal;
	private static ShaderInstance sky;
	private static volatile boolean customActive;

	public static ShaderInstance getPortal() {
		return portal;
	}

	public static void setPortal(ShaderInstance shader) {
		portal = shader;
	}

	public static ShaderInstance getSky() {
		return sky;
	}

	public static void setSky(ShaderInstance shader) {
		sky = shader;
	}

	public static boolean isCustom(ShaderInstance shader) {
		return shader != null && (shader == portal || shader == sky);
	}

	public static boolean isCustomActive() {
		return customActive;
	}

	public static void setCustomActive(boolean active) {
		customActive = active;
	}

}
