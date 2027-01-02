package dev.xkmc.gensokyolegacy.content.attachment.backpack;

import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/**
 * Base facade over one item section of a backpack. Subclasses own that section's content rules;
 * every read and write to the section goes through here.
 */
public abstract class BackpackSectionStorage {

	protected final BackpackStorage storage;
	private final BackpackSection section;

	protected BackpackSectionStorage(BackpackStorage storage, BackpackSection section) {
		this.storage = storage;
		this.section = section;
	}

	public static BackpackSectionStorage of(BackpackStorage storage, BackpackSection section) {
		return switch (section) {
			case OPEN -> new BackpackOpenStorage(storage);
			case SECURED -> new BackpackSecuredStorage(storage);
			case DOLL -> new BackpackDollStorage(storage);
			case UPGRADE -> throw new IllegalArgumentException("shared upgrades use BackpackUpgrades");
		};
	}

	public final BackpackSection section() {
		return section;
	}

	public final int size() {
		return section.size;
	}

	protected boolean accessible(int index) {
		return index >= 0 && index < size();
	}

	public ItemStack get(int index) {
		if (!accessible(index)) return ItemStack.EMPTY;
		ItemStack stack = raw(index);
		return stack.isEmpty() ? ItemStack.EMPTY : stack.copy();
	}

	protected final ItemStack raw(int index) {
		return storage.rawGet(section, index);
	}

	protected final void rawSet(int index, ItemStack stack) {
		storage.rawSet(section, index, stack);
	}

	protected boolean stackingApplies() {
		return section != BackpackSection.DOLL;
	}

	public final boolean hasStacking() {
		return BackpackUpgrades.hasStacking(storage);
	}

	protected final int slotLimit(ItemStack stack) {
		return BackpackStacking.slotLimit(stack, stackingApplies() && hasStacking());
	}

	protected abstract boolean accepts(int index, ItemStack stack);

	public final boolean canPlace(int index, ItemStack stack) {
		return stack != null && !stack.isEmpty() && accessible(index) && accepts(index, stack);
	}

	/**
	 * Menu-style slot replace: the caller already validated a swap, so only the content predicate
	 * and stack limit apply.
	 */
	public boolean setItem(int index, @Nullable ItemStack stack) {
		if (!accessible(index)) return false;
		if (stack == null || stack.isEmpty()) {
			rawSet(index, ItemStack.EMPTY);
			return true;
		}
		if (!accepts(index, stack)) return false;
		ItemStack next = stack.copy();
		next.setCount(Math.min(next.getCount(), slotLimit(next)));
		rawSet(index, next);
		return true;
	}

	public ItemStack remove(int index, int count) {
		if (!accessible(index) || count <= 0) return ItemStack.EMPTY;
		ItemStack cur = raw(index);
		if (cur.isEmpty()) return ItemStack.EMPTY;
		ItemStack remain = cur.copy();
		ItemStack ans = remain.split(Math.min(count, remain.getCount()));
		rawSet(index, remain.isEmpty() ? ItemStack.EMPTY : remain);
		return ans;
	}

	public void clearSlot(int index) {
		if (accessible(index) && !raw(index).isEmpty()) rawSet(index, ItemStack.EMPTY);
	}

	public void clear() {
		for (int i = 0; i < size(); i++) {
			if (accessible(i) && !raw(i).isEmpty()) rawSet(i, ItemStack.EMPTY);
		}
	}

	public boolean hasOversizedWithoutStacking() {
		for (int i = 0; i < size(); i++) {
			ItemStack stack = raw(i);
			if (!stack.isEmpty() && stack.getCount() > BackpackStacking.slotLimit(stack, false)) return true;
		}
		return false;
	}

	/**
	 * Automation insertion rule: a slot takes an empty stack or merges the same item up to its
	 * limit. Subclasses tighten this where they need to.
	 */
	public boolean canInsert(int index, ItemStack stack) {
		if (stack == null || stack.isEmpty() || !accessible(index) || !accepts(index, stack)) return false;
		ItemStack cur = raw(index);
		return cur.isEmpty() || ItemStack.isSameItemSameTags(cur, stack);
	}

	public ItemStack insert(int index, ItemStack stack, boolean simulate) {
		if (stack == null || stack.isEmpty() || !canInsert(index, stack)) return stack;
		ItemStack cur = raw(index);
		int room = slotLimit(stack) - cur.getCount();
		if (room <= 0) return stack;
		int n = Math.min(room, stack.getCount());
		if (!simulate) {
			ItemStack next = cur.isEmpty() ? stack.copyWithCount(n) : cur.copy();
			if (!cur.isEmpty()) next.grow(n);
			rawSet(index, next);
		}
		return n >= stack.getCount() ? ItemStack.EMPTY : stack.copyWithCount(stack.getCount() - n);
	}

	public boolean setInserted(int index, @Nullable ItemStack stack) {
		if (!accessible(index)) return false;
		if (stack == null || stack.isEmpty()) {
			rawSet(index, ItemStack.EMPTY);
			return true;
		}
		if (!canInsert(index, stack)) return false;
		ItemStack next = stack.copy();
		next.setCount(Math.min(next.getCount(), slotLimit(next)));
		rawSet(index, next);
		return true;
	}

	public ItemStack extract(int index, int amount, boolean simulate) {
		return ItemStack.EMPTY;
	}

	public void markDirty() {
		storage.setDirty();
	}

}
