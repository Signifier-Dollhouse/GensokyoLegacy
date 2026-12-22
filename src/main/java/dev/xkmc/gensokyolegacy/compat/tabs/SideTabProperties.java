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
		DelegateTabScreen host = new DelegateTabScreen(screen);
		if (host.screenWidth() <= 0 || host.screenHeight() <= 0 || host.getXSize() <= 0) return null;
		int x0 = host.getGuiLeft();
		int y0 = host.getGuiTop();
		int w = host.getXSize();
		int h = host.getYSize();
		int tx = dev.xkmc.l2tabs.tabs.core.TabType.ABOVE.getX(w);
		int ty = dev.xkmc.l2tabs.tabs.core.TabType.ABOVE.getY(h);
		int left = Math.min(x0 + tx, x0 - host.getLeftExpansion());
		int top = Math.min(y0 + ty, y0);
		int right = Math.max(x0 + w, left + 28);
		int bottom = Math.max(y0 + h, top + 28);
		return new GuiProperties(host.asScreen().getClass(), left, top,
				right - left, bottom - top, host.screenWidth(), host.screenHeight());
	}

}
