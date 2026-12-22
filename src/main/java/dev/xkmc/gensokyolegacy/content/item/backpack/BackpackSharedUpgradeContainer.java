package dev.xkmc.gensokyolegacy.content.item.backpack;

import dev.xkmc.gensokyolegacy.content.attachment.backpack.BackpackFluids;
import dev.xkmc.gensokyolegacy.content.attachment.backpack.BackpackStorage;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.ItemStack;


/**
 * Server-side facade over the nine shared upgrade slots. The component-backed gadget row is buffered
 * instead (see {@link BackpackUpgradeContainer}); shared upgrades live one per slot in saved data and
 * are edited in place so two viewers cannot overwrite each other.
 */
public class BackpackSharedUpgradeContainer extends SimpleContainer {

	private final BackpackStorage storage;

	public BackpackSharedUpgradeContainer(BackpackStorage storage) {
		super(BackpackUpgradeData.SIZE);
		this.storage = storage;
	}

	@Override
	public ItemStack getItem(int index) {
		return storage.getUpgrade(index);
	}

	@Override
	public void setItem(int index, ItemStack stack) {
		if (index < 0 || index >= getContainerSize()) return;
		if (!BackpackFluids.canRemoveUpgrade(storage, index)) return;
		ItemStack next = stack == null ? ItemStack.EMPTY : stack;
		storage.setUpgrade(index, next);
		setChanged();
	}

	@Override
	public ItemStack removeItem(int index, int count) {
		if (!BackpackFluids.canRemoveUpgrade(storage, index)) return ItemStack.EMPTY;
		ItemStack stack = getItem(index);
		if (stack.isEmpty()) return ItemStack.EMPTY;
		ItemStack ans = stack.split(Math.min(count, stack.getCount()));
		storage.setUpgrade(index, stack.isEmpty() ? ItemStack.EMPTY : stack);
		setChanged();
		return ans;
	}

	@Override
	public ItemStack removeItemNoUpdate(int index) {
		if (!BackpackFluids.canRemoveUpgrade(storage, index)) return ItemStack.EMPTY;
		ItemStack stack = getItem(index);
		storage.setUpgrade(index, ItemStack.EMPTY);
		return stack;
	}

	@Override
	public boolean isEmpty() {
		for (int i = 0; i < getContainerSize(); i++) {
			if (!getItem(i).isEmpty()) return false;
		}
		return true;
	}

	@Override
	public void clearContent() {
		for (int i = 0; i < getContainerSize(); i++) {
			if (BackpackFluids.canRemoveUpgrade(storage, i)) storage.setUpgrade(i, ItemStack.EMPTY);
		}
		setChanged();
	}

	@Override
	public void setChanged() {
		storage.setDirty();
		super.setChanged();
	}

}
