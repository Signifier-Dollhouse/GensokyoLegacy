package dev.xkmc.gensokyolegacy.content.attachment.backpack;

import dev.xkmc.gensokyolegacy.content.item.backpack.GLBackpacks;
import net.minecraft.world.item.ItemStack;

import java.util.function.Predicate;

/**
 * Consumable section facade: locks are insertion rules only, a locked slot accepts only its target,
 * an unlocked slot only fills an existing stack for automation, and nothing can be extracted by a
 * pipe or hopper.
 */
public class BackpackConsumableStorage extends BackpackSectionStorage {

	public BackpackConsumableStorage(BackpackStorage storage) {
		super(storage, BackpackSection.CONSUMABLE);
	}

	public ItemStack lockTarget(int index) {
		if (index < 0 || index >= size()) return ItemStack.EMPTY;
		ItemStack lock = storage.rawLock(index);
		return lock.isEmpty() ? ItemStack.EMPTY : lock.copy();
	}

	public boolean isLocked(int index) {
		return index >= 0 && index < size() && !storage.rawLock(index).isEmpty();
	}

	/**
	 * Reserve the slot for the item currently in it. Locking an empty slot is refused.
	 */
	public void lock(int index) {
		if (index < 0 || index >= size() || isLocked(index)) return;
		ItemStack stack = raw(index);
		if (stack.isEmpty()) return;
		storage.rawLockSet(index, stack);
	}

	public void unlock(int index) {
		if (!isLocked(index)) return;
		storage.rawLockSet(index, ItemStack.EMPTY);
	}

	public void toggleLock(int index) {
		if (isLocked(index)) unlock(index);
		else lock(index);
	}

	@Override
	protected boolean accepts(int index, ItemStack stack) {
		if (!GLBackpacks.isConsumable(stack)) return false;
		ItemStack lock = storage.rawLock(index);
		return lock.isEmpty() || ItemStack.isSameItemSameComponents(lock, stack);
	}

	@Override
	public boolean canInsert(int index, ItemStack stack) {
		if (stack == null || stack.isEmpty() || !accessible(index) || !accepts(index, stack)) return false;
		if (!storage.rawLock(index).isEmpty()) return true;
		ItemStack cur = raw(index);
		return !cur.isEmpty() && ItemStack.isSameItemSameComponents(cur, stack);
	}

	/**
	 * Takes one matching unit; reserved slots are drained like any other.
	 */
	public ItemStack takeMatching(Predicate<ItemStack> match) {
		for (int i = 0; i < size(); i++) {
			ItemStack cur = raw(i);
			if (cur.isEmpty() || !match.test(cur)) continue;
			ItemStack ans = cur.copyWithCount(1);
			ItemStack remain = cur.copy();
			remain.shrink(1);
			rawSet(i, remain.isEmpty() ? ItemStack.EMPTY : remain);
			return ans;
		}
		return ItemStack.EMPTY;
	}

	/**
	 * The live consumable stack a projectile search may use. It is handed over uncopied because the
	 * weapon splits it in place when it draws; the slot is dirtied first so the shrink saves.
	 */
	public ItemStack findLiveMatching(Predicate<ItemStack> match) {
		for (int i = 0; i < size(); i++) {
			ItemStack cur = raw(i);
			if (cur.isEmpty() || !match.test(cur)) continue;
			markDirty();
			return cur;
		}
		return ItemStack.EMPTY;
	}

}
