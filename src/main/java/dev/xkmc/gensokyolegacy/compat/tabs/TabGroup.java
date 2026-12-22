package dev.xkmc.gensokyolegacy.compat.tabs;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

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

	public final TabType type;
	private final int max;
	private final boolean enableLast;

	public TabGroup(TabType type, int max, boolean enableLast) {
		this.type = type;
		this.max = max;
		this.enableLast = enableLast;
	}

	public synchronized <T extends TabBase<G, T>> TabToken<G, T> registerTab(
			Supplier<TabToken.TabFactory<G, T>> factory, Component title) {
		return registerTab(factory, title, () -> ItemStack.EMPTY);
	}

	public synchronized <T extends TabBase<G, T>> TabToken<G, T> registerTab(
			Supplier<TabToken.TabFactory<G, T>> factory, Component title, Supplier<ItemStack> icon) {
		TabToken<G, T> ans = new TabToken<>(this, factory, title, icon);
		tokens.add(ans);
		return ans;
	}

	public List<TabToken<G, ?>> getTabs(G token) {
		List<TabToken<G, ?>> ans = new ArrayList<>();
		for (TabToken<G, ?> e : tokens) {
			if (token.allows(e)) ans.add(e);
		}
		return ans;
	}

	public TabSprites texture() {
		return type.sprite;
	}

	public int max() {
		return max;
	}

	public boolean enableLast() {
		return enableLast;
	}

}
