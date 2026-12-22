package dev.xkmc.gensokyolegacy.compat.tabs;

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

	public TabGroup<G> getGroup() {
		return group;
	}

	public boolean allows(TabToken<G, ?> tab) {
		return true;
	}

	@SuppressWarnings("unchecked")
	public List<TabToken<G, ?>> getTabs() {
		return group.getTabs((G) this);
	}

}
