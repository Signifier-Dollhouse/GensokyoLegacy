package dev.xkmc.gensokyolegacy.compat.tabs;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.screens.Screen;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * Builds the tabs of one group on one screen. Unlike the 1.20.1 l2tabs manager it never reads the
 * global registry, so the tabs belong to the screen only.
 * Copied from l2tabs 3.x (1.21.1).
 */
public class TabManager<G extends TabGroupData<G>> {

	protected final List<TabBase<G, ?>> list = new ArrayList<>();

	public final ITabScreen screen;
	public final G token;
	public int tabPage;
	public TabToken<G, ?> selected;

	public TabManager(ITabScreen screen, G token) {
		this.screen = screen;
		this.token = token;
	}

	public void init(Consumer<AbstractWidget> adder, TabToken<G, ?> selected) {
		if (!token.shouldRender()) return;
		TabGroup<G> group = token.getGroup();
		List<TabToken<G, ?>> tokenList = new ArrayList<>(token.getTabs());
		tokenList.removeIf(token::shouldHideTab);
		list.clear();
		this.selected = selected;
		tabPage = 0;
		int iw = screen.getXSize();
		int ih = screen.getYSize();
		int index = 0;
		for (TabToken<G, ?> tok : tokenList) {
			if (tok == selected) tabPage = 0;
			TabBase<G, ?> tab = tok.create(index, this);
			tab.setXRef(screen::getGuiLeft, group.type.getX(iw, ih, index, token.split()));
			tab.setYRef(screen::getGuiTop, group.type.getY(iw, ih, index, token.split()));
			list.add(tab);
			adder.accept(tab);
			index++;
		}
	}

	/**
	 * Draws unselected tabs after the screen background and before the panel, which then covers
	 * their inner 4px overlap.
	 */
	public void renderUnselected(GuiGraphics g) {
		for (TabBase<G, ?> tab : list) {
			if (tab.token != selected) tab.renderBackground(g);
		}
	}

	public Screen getScreen() {
		return screen.asScreen();
	}

	public void onToolTipRender(GuiGraphics g, int mouseX, int mouseY) {
		for (TabBase<G, ?> tab : list) {
			if (tab.visible && tab.isHoveredOrFocused()) {
				tab.onTooltip(g, mouseX, mouseY);
			}
		}
	}

}
