package dev.xkmc.gensokyolegacy.compat.tabs;

import net.minecraft.client.gui.screens.Screen;

/**
 * Host of a screen-scoped tab strip. Copied from l2tabs 3.x (1.21.1).
 */
public interface ITabScreen {

	int getGuiLeft();

	int getGuiTop();

	default int screenWidth() {
		return asScreen().width;
	}

	default int screenHeight() {
		return asScreen().height;
	}

	int getXSize();

	int getYSize();

	default Screen asScreen() {
		return (Screen) this;
	}

	default int getLeftExpansion() {
		return 0;
	}

	default int getRightExpansion() {
		return 0;
	}

}
