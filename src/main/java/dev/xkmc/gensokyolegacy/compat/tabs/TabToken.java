package dev.xkmc.gensokyolegacy.compat.tabs;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

import java.util.function.Supplier;

/**
 * Group token. Icons travel with the token because 1.20.1 has no l2tabs data-map registry.
 * Copied from l2tabs 3.x (1.21.1).
 */
public class TabToken<G extends TabGroupData<G>, T extends TabBase<G, T>> {

	public interface TabFactory<G extends TabGroupData<G>, T extends TabBase<G, T>> {

		T create(int index, TabToken<G, T> token, TabManager<G> manager, Component title);

	}

	private final TabGroup<G> group;
	private final Supplier<TabFactory<G, T>> factory;
	public final Component title;
	private final Supplier<ItemStack> icon;

	TabToken(TabGroup<G> group, Supplier<TabFactory<G, T>> factory, Component title, Supplier<ItemStack> icon) {
		this.group = group;
		this.factory = factory;
		this.title = title;
		this.icon = icon;
	}

	public TabType getType() {
		return group.type;
	}

	public T create(int index, TabManager<G> manager) {
		return factory.get().create(index, this, manager, title);
	}

	public ItemStack icon() {
		return icon.get();
	}

	public void draw(GuiGraphics g, int x, int y, boolean selected, int index) {
		int ind = index == 0 ? 0 : group.enableLast() && index == group.max() - 1 ? 2 : 1;
		getType().draw(group.texture(), g, x, y, selected, ind);
	}

}
