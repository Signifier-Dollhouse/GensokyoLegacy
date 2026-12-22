package dev.xkmc.gensokyolegacy.compat.tabs;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Items;

import java.util.function.Supplier;

/**
 * Group token. The legacy {@link dev.xkmc.l2tabs.tabs.core.TabToken} is created here rather than
 * through {@code TabRegistry}, so the tab is never added to the player inventory.
 * Copied from l2tabs 3.x (1.21.1).
 */
public class TabToken<G extends TabGroupData<G>, T extends TabBase<G, T>> {

	public interface TabFactory<G extends TabGroupData<G>, T extends TabBase<G, T>> {

		T create(int index, TabToken<G, T> token, TabManager<G> manager, Component title);

	}

	private final TabGroup<G> group;
	private final Supplier<TabFactory<G, T>> factory;
	public final Component title;

	private int index;
	private TabManager<G> manager;
	private dev.xkmc.l2tabs.tabs.core.TabToken<T> vanilla;

	public TabToken(TabGroup<G> group, Supplier<TabFactory<G, T>> factory, Component title) {
		this.group = group;
		this.factory = factory;
		this.title = title;
	}

	public TabGroup<G> getGroup() {
		return group;
	}

	public void prepare(int index, TabManager<G> manager) {
		this.index = index;
		this.manager = manager;
	}

	public T create() {
		return factory.get().create(index, this, manager, title);
	}

	/**
	 * The legacy token used by {@link dev.xkmc.l2tabs.tabs.core.BaseTab} for drawing.
	 */
	public dev.xkmc.l2tabs.tabs.core.TabToken<T> vanilla() {
		if (vanilla == null) {
			vanilla = new dev.xkmc.l2tabs.tabs.core.TabToken<>(
					(token, mgr, stack, text) -> create(), () -> Items.CHEST, title);
		}
		return vanilla;
	}

}
