package dev.xkmc.gensokyolegacy.content.item.backpack;

import dev.xkmc.gensokyolegacy.content.attachment.backpack.BackpackSectionStorage;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.IItemHandlerModifiable;

/**
 * Menu adapter over one section facade. Slots read copies through {@code ItemHandlerCopySlot}, and
 * every write goes back through the section's placement and stacking rules.
 */
public class BackpackSectionHandler implements IItemHandlerModifiable {

	private final BackpackSectionStorage section;

	public BackpackSectionHandler(BackpackSectionStorage section) {
		this.section = section;
	}

	@Override
	public int getSlots() {
		return section.size();
	}

	@Override
	public ItemStack getStackInSlot(int slot) {
		return section.get(slot);
	}

	@Override
	public void setStackInSlot(int slot, ItemStack stack) {
		ItemStack next = stack == null || stack.isEmpty() ? ItemStack.EMPTY : stack;
		if (ItemStack.matches(section.get(slot), next)) return;
		section.setItem(slot, next);
	}

	@Override
	public int getSlotLimit(int slot) {
		return slot >= 0 && slot < section.size() ? 64 : 0;
	}

	@Override
	public boolean isItemValid(int slot, ItemStack stack) {
		return section.canPlace(slot, stack);
	}

	@Override
	public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
		return section.insert(slot, stack, simulate);
	}

	@Override
	public ItemStack extractItem(int slot, int amount, boolean simulate) {
		if (amount <= 0) return ItemStack.EMPTY;
		ItemStack cur = section.get(slot);
		if (cur.isEmpty()) return ItemStack.EMPTY;
		int take = Math.min(amount, cur.getCount());
		return simulate ? cur.copyWithCount(take) : section.remove(slot, take);
	}

}
