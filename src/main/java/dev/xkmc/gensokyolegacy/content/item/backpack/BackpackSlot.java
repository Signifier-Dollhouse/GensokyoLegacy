package dev.xkmc.gensokyolegacy.content.item.backpack;

import dev.xkmc.l2core.base.menu.base.PredSlot;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import java.util.Optional;
import java.util.function.BooleanSupplier;
import java.util.function.Predicate;

/**
 * Content slot of one backpack page. The per-section insertion rule is the predicate. With the
 * shared stacking upgrade the slot holds 64 of anything, but a click takes only the item's limit.
 * The supplier is queried on each access so installing the upgrade with the menu open takes effect.
 */
public class BackpackSlot extends PredSlot {

	private final BooleanSupplier stacking;

	public BackpackSlot(Container container, int index, int x, int y, Predicate<ItemStack> pred) {
		this(container, index, x, y, pred, () -> false);
	}

	public BackpackSlot(Container container, int index, int x, int y, Predicate<ItemStack> pred,
						BooleanSupplier stacking) {
		super(container, index, x, y, pred);
		this.stacking = stacking;
	}

	@Override
	public int getMaxStackSize(ItemStack stack) {
		return stacking.getAsBoolean() ? container.getMaxStackSize() : super.getMaxStackSize(stack);
	}

	@Override
	public Optional<ItemStack> tryRemove(int count, int decrement, Player player) {
		if (stacking.getAsBoolean()) count = Math.min(count, getItem().getMaxStackSize());
		return super.tryRemove(count, decrement, player);
	}

}
