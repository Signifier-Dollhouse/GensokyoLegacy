package dev.xkmc.gensokyolegacy.content.item.backpack;

import net.minecraftforge.items.IItemHandlerModifiable;

/**
 * Shared upgrade row adapter with removal cap shared by server and the client mirror.
 */
interface SharedUpgradeHandler extends IItemHandlerModifiable {

	int maxRemovable(int slot);

}
