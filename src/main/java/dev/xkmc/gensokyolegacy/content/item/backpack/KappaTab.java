package dev.xkmc.gensokyolegacy.content.item.backpack;

import dev.xkmc.l2tabs.tabs.core.TabBase;
import dev.xkmc.l2tabs.tabs.core.TabManager;
import dev.xkmc.l2tabs.tabs.core.TabToken;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

/**
 * Kappa tab bound to one of its two pages. Mirrors {@link BackpackTab} for the smaller group.
 */
public class KappaTab extends TabBase<KappaTabData, KappaTab> {

	private final BackpackPage target;

	public KappaTab(int index, TabToken<KappaTabData, KappaTab> token,
					TabManager<KappaTabData> manager, Component title, BackpackPage target) {
		super(index, token, manager, title);
		this.target = target;
	}

	@Override
	public void onTabClicked() {
		if (Minecraft.getInstance().screen instanceof BackpackScreen screen) screen.switchPage(target);
	}

}
