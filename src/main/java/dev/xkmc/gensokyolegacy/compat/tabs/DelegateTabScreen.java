package dev.xkmc.gensokyolegacy.compat.tabs;

import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;

/**
 * Adapts a container screen to the tab host. Copied from l2tabs 3.x (1.21.1).
 */
public record DelegateTabScreen(AbstractContainerScreen<?> screen) {

	public int getGuiLeft() {
		return screen.getGuiLeft();
	}

	public int getGuiTop() {
		return screen.getGuiTop();
	}

	public int screenWidth() {
		return screen.width;
	}

	public int screenHeight() {
		return screen.height;
	}

	public int getXSize() {
		return screen.getXSize();
	}

	public int getYSize() {
		return screen.getYSize();
	}

	public int getLeftExpansion() {
		return 0;
	}

	public int getRightExpansion() {
		return 0;
	}

	public Screen asScreen() {
		return screen;
	}

}
