package dev.xkmc.gensokyolegacy.compat.iris;

import net.minecraft.client.renderer.ShaderInstance;

/**
 * Shader handles shared with the renderer. No Iris types here, so this class loads whether or
 * not Iris is installed.
 *
 * @see "doc/design/item/gap_portal.md"
 */
public class IrisShaderState {

	private static ShaderInstance portal;
	private static ShaderInstance sky;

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

}
