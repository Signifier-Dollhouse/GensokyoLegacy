package dev.xkmc.gensokyolegacy.content.item.backpack;

import dev.xkmc.gensokyolegacy.content.attachment.backpack.BackpackOpenStorage;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.IItemHandlerModifiable;

import java.util.UUID;

/**
 * Automation view over open storage (0-53). Locked slots are insertion-only and tank/doll cells are
 * disabled; these rules live in {@link BackpackOpenStorage}.
 *
 * @see "doc/design/item/nitori_backpack.md"
 */
public class BackpackItemHandler implements IItemHandlerModifiable {

	private final IItemHandlerModifiable[] parts;
	private final int[] bases;
	private final int count;

	public BackpackItemHandler(MinecraftServer server, UUID id) {
		this(new OpenSectionHandler(server, id));
	}

	protected BackpackItemHandler(IItemHandlerModifiable... parts) {
		this.parts = parts;
		this.bases = new int[parts.length];
		int total = 0;
		for (int i = 0; i < parts.length; i++) {
			bases[i] = total;
			total += parts[i].getSlots();
		}
		this.count = total;
	}

	private int part(int slot) {
		for (int i = 0; i < parts.length; i++) {
			if (slot >= bases[i] && slot - bases[i] < parts[i].getSlots()) return i;
		}
		return -1;
	}

	@Override
	public int getSlots() {
		return count;
	}

	@Override
	public ItemStack getStackInSlot(int slot) {
		int p = part(slot);
		return p < 0 ? ItemStack.EMPTY : parts[p].getStackInSlot(slot - bases[p]);
	}

	@Override
	public void setStackInSlot(int slot, ItemStack stack) {
		int p = part(slot);
		if (p >= 0) parts[p].setStackInSlot(slot - bases[p], stack);
	}

	@Override
	public int getSlotLimit(int slot) {
		int p = part(slot);
		return p < 0 ? 0 : parts[p].getSlotLimit(slot - bases[p]);
	}

	@Override
	public boolean isItemValid(int slot, ItemStack stack) {
		int p = part(slot);
		return p >= 0 && parts[p].isItemValid(slot - bases[p], stack);
	}

	@Override
	public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
		int p = part(slot);
		return p < 0 ? stack : parts[p].insertItem(slot - bases[p], stack, simulate);
	}

	@Override
	public ItemStack extractItem(int slot, int amount, boolean simulate) {
		int p = part(slot);
		return p < 0 ? ItemStack.EMPTY : parts[p].extractItem(slot - bases[p], amount, simulate);
	}

}
