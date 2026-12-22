package dev.xkmc.gensokyolegacy.compat.tabs;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/**
 * A tab widget inside a screen-scoped group. Unselected tabs are drawn by the screen before its
 * panel, so the selected tab alone is drawn during the widget pass over the panel.
 * Copied from l2tabs 3.x (1.21.1).
 */
public abstract class TabBase<G extends TabGroupData<G>, T extends TabBase<G, T>> extends FloatingButton {

	public final int index;
	public final TabToken<G, T> token;
	public final TabManager<G> manager;

	public int page;

	@SuppressWarnings("unchecked")
	public TabBase(int index, TabToken<G, T> token, TabManager<G> manager, Component title) {
		super(token.getType().width, token.getType().height,
				title, b -> ((T) b).onTabClicked());
		this.index = index;
		this.token = token;
		this.manager = manager;
	}

	public abstract void onTabClicked();

	public void onTooltip(GuiGraphics g, int x, int y) {
		g.renderTooltip(Minecraft.getInstance().font, getMessage(), x, y);
	}

	public void renderBackground(GuiGraphics g) {
		if (getX() == 0 && getY() == 0) return;
		if (this.visible) {
			token.draw(g, getX(), getY(), manager.selected == token, index);
			renderIcon(g);
		}
	}

	@Override
	public void renderWidget(GuiGraphics g, int mouseX, int mouseY, float partialTicks) {
		if (getX() == 0 && getY() == 0) return;
		if (manager.selected == token) renderBackground(g);
	}

	protected void renderIcon(GuiGraphics g) {
		ItemStack stack = token.icon();
		if (!stack.isEmpty()) token.getType().drawIcon(g, getX(), getY(), stack);
	}

}
