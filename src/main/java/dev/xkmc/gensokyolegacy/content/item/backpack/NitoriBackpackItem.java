package dev.xkmc.gensokyolegacy.content.item.backpack;

import net.minecraft.world.level.block.Block;

/**
 * The Nitori backpack: open and secured pages, and a worn chest/Curios supply source.
 *
 * @see "doc/design/item/nitori_backpack.md"
 */
public class NitoriBackpackItem extends AbstractBackpackItem {

	public NitoriBackpackItem(Block block, Properties props) {
		super(block, props, BackpackKind.NITORI);
	}

}
