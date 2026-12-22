package dev.xkmc.gensokyolegacy.compat.tabs;

import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/**
 * A screen-scoped tab group. 1.20.1 l2tabs only has a global registry, which would put these tabs
 * on the player inventory; this group keeps them on the screen that creates the {@link TabManager}.
 * Copied from l2tabs 3.x (1.21.1).
 */
public class TabGroup<G extends TabGroupData<G>> {

	private final List<TabToken<G, ?>> tokens = new ArrayList<>();

	public final int max;
	public final boolean enableLast;

	public TabGroup(int max, boolean enableLast) {
		this.max = max;
		this.enableLast = enableLast;
	}

	public synchronized <T extends TabBase<G, T>> TabToken<G, T> registerTab(
			Supplier<TabToken.TabFactory<G, T>> factory, Component title) {
		TabToken<G, T> ans = new TabToken<>(this, factory, title);
		tokens.add(ans);
		return ans;
	}

	public List<TabToken<G, ?>> getTabs(G data) {
		List<TabToken<G, ?>> ans = new ArrayList<>();
		for (TabToken<G, ?> token : tokens) {
			if (data.allows(token)) ans.add(token);
		}
		return ans;
	}

}
