package dev.xkmc.gensokyolegacy.content.item.backpack;

import dev.xkmc.gensokyolegacy.content.attachment.backpack.BackpackSection;
import dev.xkmc.gensokyolegacy.content.attachment.backpack.BackpackStorage;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/**
 * Server-side slot facade over one storage section, or over the lock targets when {@code section}
 * is null. SimpleContainer mutates its own list in several paths, so every accessor is overridden.
 */
public class BackpackContainer extends SimpleContainer {

	private final BackpackStorage storage;
	private final @Nullable BackpackSection section;

	public BackpackContainer(BackpackStorage storage, @Nullable BackpackSection section) {
		super(section == null ? BackpackSection.CONSUMABLE.size : section.size);
		this.storage = storage;
		this.section = section;
	}

	private ItemStack read(int index) {
		return section == null ? storage.getLock(index) : storage.get(section, index);
	}

	private void write(int index, ItemStack stack) {
		if (section == null) storage.setLock(index, stack);
		else storage.set(section, index, stack);
	}

	@Override
	public ItemStack getItem(int index) {
		return read(index);
	}

	@Override
	public void setItem(int index, ItemStack stack) {
		if (stack == null) stack = ItemStack.EMPTY;
		stack.setCount(Math.min(stack.getCount(), getMaxStackSize()));
		write(index, stack);
		setChanged();
	}

	@Override
	public ItemStack removeItem(int index, int count) {
		ItemStack stack = read(index);
		if (stack.isEmpty()) return ItemStack.EMPTY;
		ItemStack ans = stack.split(Math.min(count, stack.getCount()));
		write(index, stack.isEmpty() ? ItemStack.EMPTY : stack);
		setChanged();
		return ans;
	}

	@Override
	public ItemStack removeItemNoUpdate(int index) {
		ItemStack stack = read(index);
		if (stack.isEmpty()) return ItemStack.EMPTY;
		write(index, ItemStack.EMPTY);
		return stack;
	}

	@Override
	public boolean isEmpty() {
		for (int i = 0; i < getContainerSize(); i++) {
			if (!read(i).isEmpty()) return false;
		}
		return true;
	}

	@Override
	public void clearContent() {
		for (int i = 0; i < getContainerSize(); i++) write(i, ItemStack.EMPTY);
		setChanged();
	}

	@Override
	public void setChanged() {
		storage.setDirty();
		super.setChanged();
	}

}
