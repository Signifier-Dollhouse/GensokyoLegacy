package dev.xkmc.gensokyolegacy.content.item.backpack;

import dev.xkmc.gensokyolegacy.content.attachment.backpack.BackpackConsumableStorage;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.IItemHandlerModifiable;

/**
 * Read-only mirror of the consumable lock row for hidden menu slots. Locks are toggled through the
 * menu button; this handler only supplies lock targets for rendering, tooltips and client tests.
 */
public class BackpackLockHandler implements IItemHandlerModifiable {

	private final BackpackConsumableStorage consumable;

	public BackpackLockHandler(BackpackConsumableStorage consumable) {
		this.consumable = consumable;
	}

	@Override
	public int getSlots() {
		return consumable.size();
	}

	@Override
	public ItemStack getStackInSlot(int slot) {
		return consumable.lockTarget(slot);
	}

	@Override
	public void setStackInSlot(int slot, ItemStack stack) {
	}

	@Override
	public int getSlotLimit(int slot) {
		return 0;
	}

	@Override
	public boolean isItemValid(int slot, ItemStack stack) {
		return false;
	}

	@Override
	public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
		return stack;
	}

	@Override
	public ItemStack extractItem(int slot, int amount, boolean simulate) {
		return ItemStack.EMPTY;
	}

}
