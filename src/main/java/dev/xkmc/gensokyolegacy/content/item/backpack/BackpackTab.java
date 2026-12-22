package dev.xkmc.gensokyolegacy.content.item.backpack;

import dev.xkmc.gensokyolegacy.compat.tabs.TabBase;
import dev.xkmc.gensokyolegacy.compat.tabs.TabManager;
import dev.xkmc.gensokyolegacy.compat.tabs.TabToken;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

/**
 * One l2tabs tab bound to a page; clicking asks the open screen to switch.
 *
 * @see "doc/design/item/nitori_backpack.md"
 */
public class BackpackTab extends TabBase<BackpackTabData, BackpackTab> {

	private final BackpackPage target;

	public BackpackTab(int index, TabToken<BackpackTabData, BackpackTab> token,
			TabManager<BackpackTabData> manager, Component title, BackpackPage target) {
		super(index, token, manager, title);
		this.target = target;
	}

	@Override
	public void onTabClicked() {
		if (Minecraft.getInstance().screen instanceof BackpackScreen screen) screen.switchPage(target);
	}

}
