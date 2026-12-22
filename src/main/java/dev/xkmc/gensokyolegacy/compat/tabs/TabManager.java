package dev.xkmc.gensokyolegacy.compat.tabs;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.screens.Screen;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * Builds the tabs of one group on one screen. Unlike the legacy manager it never reads the global
 * {@code TabRegistry}, so the tabs belong to the backpack screen only.
 * Copied from l2tabs 3.x (1.21.1).
 */
public class TabManager<G extends TabGroupData<G>> {

	private final Screen screen;
	private final DelegateTabScreen host;
	private final dev.xkmc.l2tabs.tabs.core.TabManager vanilla;
	private final List<TabBase<G, ?>> list = new ArrayList<>();

	public final G data;
	public TabToken<G, ?> selected;

	public TabManager(DelegateTabScreen host, G data) {
		this.screen = host.asScreen();
		this.vanilla = new dev.xkmc.l2tabs.tabs.core.TabManager(this.screen);
		this.data = data;
		this.host = host;
	}

	public dev.xkmc.l2tabs.tabs.core.TabManager vanilla() {
		return vanilla;
	}

	public void init(Consumer<AbstractWidget> adder, TabToken<G, ?> selected) {
		this.selected = selected;
		list.clear();
		int index = 0;
		for (TabToken<G, ?> token : data.getTabs()) {
			token.prepare(index, this);
			TabBase<G, ?> tab = token.create();
			tab.setXRef(this::guiLeft, dev.xkmc.l2tabs.tabs.core.TabType.ABOVE.getX(screen.width));
			tab.setYRef(this::guiTop, dev.xkmc.l2tabs.tabs.core.TabType.ABOVE.getY(screen.height));
			list.add(tab);
			adder.accept(tab);
			index++;
		}
		vanilla.selected = selected == null ? null : selected.vanilla();
	}

	private int guiLeft() {
		return host.getGuiLeft();
	}

	private int guiTop() {
		return host.getGuiTop();
	}

	public TabBase<G, ?> lastTab() {
		return list.isEmpty() ? null : list.get(list.size() - 1);
	}

	public void onToolTipRender(GuiGraphics g, int mouseX, int mouseY) {
		for (TabBase<G, ?> tab : list) {
			if (tab.visible && tab.isHoveredOrFocused()) tab.onTooltip(g, mouseX, mouseY);
		}
	}

	public Screen getScreen() {
		return screen;
	}

}
