package dev.xkmc.gensokyolegacy.compat.tabs;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * A tab inside a screen-scoped group, built on the legacy {@code BaseTab} renderer.
 * Copied from l2tabs 3.x (1.21.1).
 */
public abstract class TabBase<G extends TabGroupData<G>, T extends TabBase<G, T>>
		extends dev.xkmc.l2tabs.tabs.core.BaseTab<T> {

	public final int index;
	public final TabToken<G, T> token;
	public final TabManager<G> manager;

	@SuppressWarnings("unchecked")
	protected TabBase(int index, TabToken<G, T> token, TabManager<G> manager, Component title) {
		super(token.vanilla(), manager.vanilla(), new ItemStack(Items.CHEST), title);
		this.index = index;
		this.token = token;
		this.manager = manager;
	}

	@Override
	public abstract void onTabClicked();

	@Override
	public void renderWidget(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
		super.renderWidget(g, mouseX, mouseY, partialTick);
		if (this == manager.lastTab()) manager.onToolTipRender(g, mouseX, mouseY);
	}

}
