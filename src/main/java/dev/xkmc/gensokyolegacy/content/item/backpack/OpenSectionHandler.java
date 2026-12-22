package dev.xkmc.gensokyolegacy.content.item.backpack;

import dev.xkmc.gensokyolegacy.content.attachment.backpack.BackpackFluids;
import dev.xkmc.gensokyolegacy.content.attachment.backpack.BackpackSection;
import dev.xkmc.gensokyolegacy.content.attachment.backpack.BackpackStacking;
import dev.xkmc.gensokyolegacy.content.attachment.backpack.BackpackStorage;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.IItemHandlerModifiable;

import java.util.UUID;

/**
 * Automation over the 54 open slots. The rightmost column of each row belongs to a fluid tank and
 * accepts or exposes nothing, matching the open page. This is the only section with extraction.
 */
public class OpenSectionHandler implements IItemHandlerModifiable {

	private final MinecraftServer server;
	private final UUID id;

	public OpenSectionHandler(MinecraftServer server, UUID id) {
		this.server = server;
		this.id = id;
	}

	private BackpackStorage storage() {
		return BackpackStorage.resolve(server, id);
	}

	private boolean disabled(int index, BackpackStorage st) {
		return index >= 0 && index % 9 >= 9 - BackpackFluids.tankCount(st);
	}

	@Override
	public int getSlots() {
		return BackpackSection.OPEN.size;
	}

	@Override
	public ItemStack getStackInSlot(int slot) {
		BackpackStorage st = storage();
		return disabled(slot, st) ? ItemStack.EMPTY : st.get(BackpackSection.OPEN, slot);
	}

	@Override
	public void setStackInSlot(int slot, ItemStack stack) {
		BackpackStorage st = storage();
		if (disabled(slot, st) || slot < 0 || slot >= getSlots()) return;
		if (stack.isEmpty()) {
			st.set(BackpackSection.OPEN, slot, ItemStack.EMPTY);
			return;
		}
		if (!canPlaceIn(slot, stack, st)) return;
		ItemStack copy = stack.copy();
		copy.limitSize(getSlotLimit(slot));
		st.set(BackpackSection.OPEN, slot, copy);
	}

	@Override
	public int getSlotLimit(int slot) {
		return disabled(slot, storage()) ? 0 : 64;
	}

	@Override
	public boolean isItemValid(int slot, ItemStack stack) {
		return canPlaceIn(slot, stack, storage());
	}

	@Override
	public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
		if (stack.isEmpty() || slot < 0 || slot >= getSlots()) return stack;
		BackpackStorage st = storage();
		if (disabled(slot, st) || !canPlaceIn(slot, stack, st)) return stack;
		ItemStack current = st.get(BackpackSection.OPEN, slot);
		int limit = BackpackStacking.hasUpgrade(st) ? 64 : Math.min(64, stack.getMaxStackSize());
		int room = limit - current.getCount();
		if (room <= 0) return stack;
		int n = Math.min(room, stack.getCount());
		if (!simulate) {
			ItemStack next = current.isEmpty() ? stack.copyWithCount(n) : current.copy();
			if (!current.isEmpty()) next.grow(n);
			st.set(BackpackSection.OPEN, slot, next);
		}
		return n >= stack.getCount() ? ItemStack.EMPTY : stack.copyWithCount(stack.getCount() - n);
	}

	@Override
	public ItemStack extractItem(int slot, int amount, boolean simulate) {
		if (amount <= 0 || slot < 0 || slot >= getSlots()) return ItemStack.EMPTY;
		BackpackStorage st = storage();
		if (disabled(slot, st)) return ItemStack.EMPTY;
		ItemStack current = st.get(BackpackSection.OPEN, slot);
		if (current.isEmpty()) return ItemStack.EMPTY;
		int n = Math.min(amount, current.getCount());
		// an oversized stack leaves the backpack at the item's own limit, like a manual take
		if (BackpackStacking.hasUpgrade(st)) n = Math.min(n, current.getMaxStackSize());
		ItemStack ans = current.copyWithCount(n);
		if (!simulate) {
			current.shrink(n);
			st.set(BackpackSection.OPEN, slot, current.isEmpty() ? ItemStack.EMPTY : current);
		}
		return ans;
	}

	private boolean canPlaceIn(int slot, ItemStack stack, BackpackStorage st) {
		if (slot < 0 || slot >= getSlots() || disabled(slot, st) || !GLBackpacks.isValidContent(stack)) return false;
		ItemStack current = st.get(BackpackSection.OPEN, slot);
		return current.isEmpty() || ItemStack.isSameItemSameComponents(current, stack);
	}

}
