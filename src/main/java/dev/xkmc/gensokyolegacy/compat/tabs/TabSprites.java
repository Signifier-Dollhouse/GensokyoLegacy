package dev.xkmc.gensokyolegacy.compat.tabs;

import net.minecraft.resources.ResourceLocation;

/**
 * Texture set for one tab edge: first, middle and last sprites in deselected and selected states.
 * Copied from l2tabs 3.x (1.21.1).
 */
public record TabSprites(
		int w, int h,
		ResourceLocation first,
		ResourceLocation mid,
		ResourceLocation last,
		ResourceLocation firstSel,
		ResourceLocation midSel,
		ResourceLocation lastSel
) {

	ResourceLocation get(int index, boolean sel) {
		return switch (index) {
			case 0 -> sel ? firstSel : first;
			case 2 -> sel ? lastSel : last;
			default -> sel ? midSel : mid;
		};
	}

}
