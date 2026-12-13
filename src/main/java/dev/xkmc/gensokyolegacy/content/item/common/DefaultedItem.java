package dev.xkmc.gensokyolegacy.content.item.common;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * An item whose default stack carries data the item alone cannot, such as built-in enchantments.
 * Anything that mints a stack from the registry entry must ask here instead.
 */
public interface DefaultedItem {

	ItemStack getDefaultInstance();

	static ItemStack of(Item item) {
		return item instanceof DefaultedItem def ? def.getDefaultInstance() : item.getDefaultInstance();
	}

}
