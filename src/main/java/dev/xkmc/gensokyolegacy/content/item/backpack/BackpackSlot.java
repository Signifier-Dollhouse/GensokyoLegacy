package dev.xkmc.gensokyolegacy.content.item.backpack;

import dev.xkmc.gensokyolegacy.content.attachment.backpack.BackpackStacking;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.items.IItemHandler;
import dev.xkmc.gensokyolegacy.compat.neoforge.ItemHandlerCopySlot;

import java.util.Optional;
import java.util.function.BooleanSupplier;
import java.util.function.Predicate;

/**
 * Content slot of one backpack page. The per-section insertion rule is the predicate. With the
 * shared stacking upgrade the slot holds 64 of anything, but a click takes only the item's limit.
 * The supplier is queried on each access so installing the upgrade with the menu open takes effect.
 */
public class BackpackSlot extends ItemHandlerCopySlot {

	private final Predicate<ItemStack> pred;
	private final BooleanSupplier stacking;

	public BackpackSlot(IItemHandler handler, int index, int x, int y, Predicate<ItemStack> pred) {
		this(handler, index, x, y, pred, () -> false);
	}

	public BackpackSlot(IItemHandler handler, int index, int x, int y, Predicate<ItemStack> pred,
						BooleanSupplier stacking) {
		super(handler, index, x, y);
		this.pred = pred;
		this.stacking = stacking;
	}

	@Override
	public boolean mayPlace(ItemStack stack) {
		return pred.test(stack) && super.mayPlace(stack);
	}

	@Override
	public int getMaxStackSize(ItemStack stack) {
		return BackpackStacking.slotLimit(stack, stacking.getAsBoolean());
	}

	@Override
	public Optional<ItemStack> tryRemove(int count, int decrement, Player player) {
		if (stacking.getAsBoolean()) count = Math.min(count, getItem().getMaxStackSize());
		return super.tryRemove(count, decrement, player);
	}

}
