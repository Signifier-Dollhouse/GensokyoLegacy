package dev.xkmc.gensokyolegacy.content.item.backpack;

import dev.xkmc.gensokyolegacy.init.data.GLLang;
import net.minecraft.network.chat.Component;

/**
 * Which backpack opened the menu. Nitori has five pages; Kappa has only open storage and shared
 * upgrades, with its own two-tab strip.
 *
 * @see "doc/design/item/nitori_backpack.md"
 */
public enum BackpackKind {

	NITORI(true),
	KAPPA(false);

	private final boolean tabbed;

	BackpackKind(boolean tabbed) {
		this.tabbed = tabbed;
	}

	public boolean tabbed() {
		return tabbed;
	}

	public Component openLabel() {
		return this == KAPPA ? GLLang.Backpack.KAPPA_TITLE.get() : GLLang.Backpack.PAGE_OPEN.get();
	}

	public static BackpackKind byNetwork(int ordinal) {
		BackpackKind[] values = values();
		return ordinal >= 0 && ordinal < values.length ? values[ordinal] : NITORI;
	}

}
