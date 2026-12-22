package dev.xkmc.gensokyolegacy.content.item.backpack;

import dev.xkmc.l2library.base.menu.base.PredSlot;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;

import java.util.function.Predicate;

/**
 * Content slot of one backpack page. The per-section insertion rule is the predicate.
 */
public class BackpackSlot extends PredSlot {

	public BackpackSlot(Container container, int index, int x, int y, Predicate<ItemStack> pred) {
		super(container, index, x, y, pred);
	}

}
