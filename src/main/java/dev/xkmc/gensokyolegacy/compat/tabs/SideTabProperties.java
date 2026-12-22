package dev.xkmc.gensokyolegacy.compat.tabs;

import mezz.jei.api.gui.handlers.IGuiProperties;
import mezz.jei.api.registration.IGuiHandlerRegistration;
import mezz.jei.gui.GuiProperties;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import org.jetbrains.annotations.Nullable;

/**
 * JEI gui rect that includes the side tab strip. Copied from l2tabs 3.x (1.21.1).
 */
public record SideTabProperties(TabGroup<?> group) {

	@SafeVarargs
	public final void register(IGuiHandlerRegistration event, Class<? extends AbstractContainerScreen<?>>... cls) {
		for (var c : cls) event.addGuiScreenHandler(c, this::create);
	}

	@Nullable
	public IGuiProperties create(AbstractContainerScreen<?> screen) {
		ITabScreen host = new DelegateTabScreen(screen);
		if (host.screenWidth() <= 0 || host.screenHeight() <= 0 || host.getXSize() <= 0) return null;
		int x0 = host.getGuiLeft();
		int y0 = host.getGuiTop();
		int w = host.getXSize();
		int h = host.getYSize();
		int left = x0 - host.getLeftExpansion();
		int top = y0;
		int right = x0 + w + host.getRightExpansion();
		int bottom = y0 + h;
		switch (group.type) {
			case LEFT -> left -= group.type.width - 4;
			case RIGHT -> right += group.type.width - 4;
			case ABOVE -> top -= group.type.height - 4;
			case BELOW -> bottom += group.type.height - 4;
		}
		return new GuiProperties(host.asScreen().getClass(), left, top,
				right - left, bottom - top, host.screenWidth(), host.screenHeight());
	}

}
