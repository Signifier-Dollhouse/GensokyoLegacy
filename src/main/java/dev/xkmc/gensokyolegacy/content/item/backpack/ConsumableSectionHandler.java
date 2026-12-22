package dev.xkmc.gensokyolegacy.content.item.backpack;

import dev.xkmc.gensokyolegacy.content.attachment.backpack.BackpackSection;
import dev.xkmc.gensokyolegacy.content.attachment.backpack.BackpackStacking;
import dev.xkmc.gensokyolegacy.content.attachment.backpack.BackpackStorage;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.IItemHandlerModifiable;

import java.util.UUID;

/**
 * Automation over the 27 consumable slots: a locked slot accepts only its target, an unlocked slot
 * only fills an existing stack, and nothing can be extracted by a pipe or hopper.
 */
public class ConsumableSectionHandler implements IItemHandlerModifiable {

	private final MinecraftServer server;
	private final UUID id;

	public ConsumableSectionHandler(MinecraftServer server, UUID id) {
		this.server = server;
		this.id = id;
	}

	private BackpackStorage storage() {
		return BackpackStorage.resolve(server, id);
	}

	@Override
	public int getSlots() {
		return BackpackSection.CONSUMABLE.size;
	}

	@Override
	public ItemStack getStackInSlot(int slot) {
		return storage().get(BackpackSection.CONSUMABLE, slot);
	}

	@Override
	public void setStackInSlot(int slot, ItemStack stack) {
		BackpackStorage st = storage();
		if (slot < 0 || slot >= getSlots()) return;
		if (stack.isEmpty()) {
			st.set(BackpackSection.CONSUMABLE, slot, ItemStack.EMPTY);
			return;
		}
		if (!canPlaceIn(slot, stack, st)) return;
		ItemStack copy = stack.copy();
		copy.limitSize(getSlotLimit(slot));
		st.set(BackpackSection.CONSUMABLE, slot, copy);
	}

	@Override
	public int getSlotLimit(int slot) {
		return 64;
	}

	@Override
	public boolean isItemValid(int slot, ItemStack stack) {
		return canPlaceIn(slot, stack, storage());
	}

	@Override
	public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
		if (stack.isEmpty() || slot < 0 || slot >= getSlots()) return stack;
		BackpackStorage st = storage();
		if (!canPlaceIn(slot, stack, st)) return stack;
		ItemStack current = st.get(BackpackSection.CONSUMABLE, slot);
		int limit = BackpackStacking.hasUpgrade(st) ? 64 : Math.min(64, stack.getMaxStackSize());
		int room = limit - current.getCount();
		if (room <= 0) return stack;
		int n = Math.min(room, stack.getCount());
		if (!simulate) {
			ItemStack next = current.isEmpty() ? stack.copyWithCount(n) : current.copy();
			if (!current.isEmpty()) next.grow(n);
			st.set(BackpackSection.CONSUMABLE, slot, next);
		}
		return n >= stack.getCount() ? ItemStack.EMPTY : stack.copyWithCount(stack.getCount() - n);
	}

	@Override
	public ItemStack extractItem(int slot, int amount, boolean simulate) {
		return ItemStack.EMPTY;
	}

	private boolean canPlaceIn(int slot, ItemStack stack, BackpackStorage st) {
		if (slot < 0 || slot >= getSlots() || !GLBackpacks.isConsumable(stack)) return false;
		ItemStack lock = st.getLock(slot);
		if (!lock.isEmpty()) return ItemStack.isSameItemSameComponents(lock, stack);
		ItemStack current = st.get(BackpackSection.CONSUMABLE, slot);
		return !current.isEmpty() && ItemStack.isSameItemSameComponents(current, stack);
	}

}
