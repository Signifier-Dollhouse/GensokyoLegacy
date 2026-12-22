package dev.xkmc.gensokyolegacy.content.item.backpack;

import net.minecraft.world.level.block.Block;

/**
 * The Kappa backpack: open storage and shared upgrades, two tabs and no supply.
 *
 * @see "doc/design/item/nitori_backpack.md"
 */
public class KappaBackpackItem extends AbstractBackpackItem {

	public KappaBackpackItem(Block block, Properties props) {
		super(block, props, BackpackKind.KAPPA);
	}

}
