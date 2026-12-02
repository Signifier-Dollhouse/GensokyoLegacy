package dev.xkmc.gensokyolegacy.content.item.tool;

import net.minecraft.world.item.FishingRodItem;
import net.minecraft.world.item.Item;

/**
 * A fishing rod that only ever pulls up fish.
 *
 * @see "doc/design/item/mystia_fishing_rod.md"
 */
public class MystiaFishingRodItem extends FishingRodItem {

	public MystiaFishingRodItem(Item.Properties properties) {
		super(properties);
	}

}
