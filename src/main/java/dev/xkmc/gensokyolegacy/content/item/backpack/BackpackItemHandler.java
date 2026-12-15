package dev.xkmc.gensokyolegacy.content.item.backpack;

import dev.xkmc.gensokyolegacy.content.attachment.backpack.BackpackSection;
import dev.xkmc.gensokyolegacy.content.attachment.backpack.BackpackStorage;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.IItemHandlerModifiable;

import java.util.Arrays;
import java.util.UUID;

/**
 * Automation view over consumable (0-26) then open storage (27-80). Consumable slots only fill
 * existing stacks or locked targets; extraction serves open storage only.
 *
 * @see "doc/design/item/nitori_backpack.md"
 */
public class BackpackItemHandler implements IItemHandlerModifiable {

	private static final int CONSUMABLE_SIZE = BackpackSection.CONSUMABLE.size;
	private static final BackpackSection[] DEFAULT_SLOTS = new BackpackSection[81];

	static {
		Arrays.fill(DEFAULT_SLOTS, 0, CONSUMABLE_SIZE, BackpackSection.CONSUMABLE);
		Arrays.fill(DEFAULT_SLOTS, CONSUMABLE_SIZE, DEFAULT_SLOTS.length, BackpackSection.OPEN);
	}

	private final MinecraftServer server;
	private final UUID id;
	private final BackpackSection[] slots;

	public BackpackItemHandler(MinecraftServer server, UUID id) {
		this(server, id, DEFAULT_SLOTS);
	}

	protected BackpackItemHandler(MinecraftServer server, UUID id, BackpackSection[] slots) {
		this.server = server;
		this.id = id;
		this.slots = slots;
	}

	private BackpackStorage storage() {
		return BackpackStorage.resolve(server, id);
	}

	@Override
	public int getSlots() {
		return slots.length;
	}

	@Override
	public ItemStack getStackInSlot(int slot) {
		return storage().get(slots[slot], local(slot));
	}

	@Override
	public void setStackInSlot(int slot, ItemStack stack) {
		BackpackSection section = slots[slot];
		if (stack.isEmpty()) {
			storage().set(section, local(slot), ItemStack.EMPTY);
			return;
		}
		if (!canPlaceIn(section, local(slot), stack)) return;
		ItemStack copy = stack.copy();
		copy.limitSize(getSlotLimit(slot));
		storage().set(section, local(slot), copy);
	}

	@Override
	public int getSlotLimit(int slot) {
		return 64;
	}

	@Override
	public boolean isItemValid(int slot, ItemStack stack) {
		BackpackSection section = slots[slot];
		return canPlaceIn(section, local(slot), stack);
	}

	@Override
	public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
		if (stack.isEmpty()) return ItemStack.EMPTY;
		BackpackSection section = slots[slot];
		int index = local(slot);
		BackpackStorage st = storage();
		ItemStack current = st.get(section, index);
		int limit = Math.min(getSlotLimit(slot), stack.getMaxStackSize());

		if (section == BackpackSection.CONSUMABLE) {
			ItemStack lock = st.getLock(index);
			if (!lock.isEmpty()) {
				if (!ItemStack.isSameItemSameComponents(lock, stack)) return stack;
			} else if (current.isEmpty() || !ItemStack.isSameItemSameComponents(current, stack)) {
				return stack;
			}
		} else if (section == BackpackSection.OPEN) {
			if (current.isEmpty()) {
				if (!GLBackpacks.isValidContent(stack)) return stack;
			} else if (!ItemStack.isSameItemSameComponents(current, stack)) {
				return stack;
			}
		} else {
			return stack;
		}

		int room = limit - current.getCount();
		if (room <= 0) return stack;
		int n = Math.min(room, stack.getCount());
		if (!simulate) {
			ItemStack next = current.isEmpty() ? stack.copyWithCount(n) : current.copy();
			if (!current.isEmpty()) next.grow(n);
			st.set(section, index, next);
		}
		return n >= stack.getCount() ? ItemStack.EMPTY : stack.copyWithCount(stack.getCount() - n);
	}

	@Override
	public ItemStack extractItem(int slot, int amount, boolean simulate) {
		BackpackSection section = slots[slot];
		if (!canExtract(section) || amount <= 0) return ItemStack.EMPTY;
		int index = local(slot);
		BackpackStorage st = storage();
		ItemStack current = st.get(section, index);
		if (current.isEmpty()) return ItemStack.EMPTY;
		int n = Math.min(amount, current.getCount());
		ItemStack ans = current.copyWithCount(n);
		if (!simulate) {
			current.shrink(n);
			st.set(section, index, current.isEmpty() ? ItemStack.EMPTY : current);
		}
		return ans;
	}

	/**
	 * Overridden by a future consumable-extract handler.
	 */
	protected boolean canExtract(BackpackSection section) {
		return section == BackpackSection.OPEN;
	}

	private boolean canPlaceIn(BackpackSection section, int index, ItemStack stack) {
		if (!GLBackpacks.isValidContent(stack)) return false;
		BackpackStorage st = storage();
		ItemStack current = st.get(section, index);
		if (section == BackpackSection.CONSUMABLE) {
			if (!GLBackpacks.isConsumable(stack)) return false;
			ItemStack lock = st.getLock(index);
			if (!lock.isEmpty()) return ItemStack.isSameItemSameComponents(lock, stack);
			return !current.isEmpty() && ItemStack.isSameItemSameComponents(current, stack);
		}
		if (section == BackpackSection.OPEN) {
			return current.isEmpty() || ItemStack.isSameItemSameComponents(current, stack);
		}
		return false;
	}

	private int local(int slot) {
		BackpackSection section = slots[slot];
		int ans = 0;
		for (int i = 0; i < slot; i++) {
			if (slots[i] == section) ans++;
		}
		return ans;
	}

}
