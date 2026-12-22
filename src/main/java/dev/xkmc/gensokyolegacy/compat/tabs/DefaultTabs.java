package dev.xkmc.gensokyolegacy.compat.tabs;

import dev.xkmc.gensokyolegacy.init.GensokyoLegacy;

/**
 * Tab texture sets for the four panel edges. The sprites are copied from l2tabs 1.21.1 into this
 * mod's assets, because 1.20.1 has no GUI sprite atlas.
 */
public class DefaultTabs {

	public static final TabSprites UP = new TabSprites(24, 28,
			GensokyoLegacy.loc("up/des_0"),
			GensokyoLegacy.loc("up/des_1"),
			GensokyoLegacy.loc("up/des_2"),
			GensokyoLegacy.loc("up/sel_0"),
			GensokyoLegacy.loc("up/sel_1"),
			GensokyoLegacy.loc("up/sel_2")
	);

	public static final TabSprites BOTTOM = new TabSprites(24, 28,
			GensokyoLegacy.loc("bottom/des_0"),
			GensokyoLegacy.loc("bottom/des_1"),
			GensokyoLegacy.loc("bottom/des_2"),
			GensokyoLegacy.loc("bottom/sel_0"),
			GensokyoLegacy.loc("bottom/sel_1"),
			GensokyoLegacy.loc("bottom/sel_2")
	);

	public static final TabSprites LEFT = new TabSprites(28, 24,
			GensokyoLegacy.loc("left/des_0"),
			GensokyoLegacy.loc("left/des_1"),
			GensokyoLegacy.loc("left/des_2"),
			GensokyoLegacy.loc("left/sel_0"),
			GensokyoLegacy.loc("left/sel_1"),
			GensokyoLegacy.loc("left/sel_2")
	);

	public static final TabSprites RIGHT = new TabSprites(28, 24,
			GensokyoLegacy.loc("right/des_0"),
			GensokyoLegacy.loc("right/des_1"),
			GensokyoLegacy.loc("right/des_2"),
			GensokyoLegacy.loc("right/sel_0"),
			GensokyoLegacy.loc("right/sel_1"),
			GensokyoLegacy.loc("right/sel_2")
	);

}
