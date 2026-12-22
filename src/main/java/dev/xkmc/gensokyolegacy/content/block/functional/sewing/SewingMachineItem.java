package dev.xkmc.gensokyolegacy.content.block.functional.sewing;

import dev.xkmc.gensokyolegacy.init.data.GLLang;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;

import java.util.List;

/**
 * The sewing machine item states the placement rule the block cannot show.
 *
 * @see "doc/design/item/sewing_machine.md"
 */
public class SewingMachineItem extends BlockItem {

	public SewingMachineItem(Block block, Properties props) {
		super(block, props);
	}

	@Override
	public void appendHoverText(ItemStack stack, Level ctx, List<Component> list, TooltipFlag flag) {
		list.add(GLLang.ItemCommon.PLACE_ON_MAGIC_TABLE.get());
	}

}
