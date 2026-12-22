package dev.xkmc.gensokyolegacy.compat.tabs;

import dev.xkmc.l2serial.util.Wrappers;

import java.util.List;

/**
 * Per-screen data for a {@link TabGroup}: which tabs are allowed on this screen.
 * Copied from l2tabs 3.x (1.21.1).
 */
public class TabGroupData<G extends TabGroupData<G>> {

	private final TabGroup<G> group;

	public TabGroupData(TabGroup<G> group) {
		this.group = group;
	}

	public int split() {
		return -1;
	}

	public TabGroup<G> getGroup() {
		return group;
	}

	public boolean shouldRender() {
		return true;
	}

	public boolean allows(TabToken<G, ?> tab) {
		return true;
	}

	public G getThis() {
		return Wrappers.cast(this);
	}

	public List<TabToken<G, ?>> getTabs() {
		return group.getTabs(getThis());
	}

	public <X extends TabGroupData<X>> boolean shouldHideTab(TabToken<X, ?> e) {
		return false;
	}

}
