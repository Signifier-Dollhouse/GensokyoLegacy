package dev.xkmc.gensokyolegacy.content.item.backpack;

import dev.xkmc.gensokyolegacy.content.attachment.backpack.BackpackOpenStorage;
import dev.xkmc.gensokyolegacy.content.attachment.backpack.BackpackSection;
import dev.xkmc.gensokyolegacy.content.attachment.backpack.BackpackStorage;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.IItemHandlerModifiable;

import java.util.UUID;

/**
 * Automation adapter over the 48 open slots. The rightmost columns belong to fluid tanks, and the
 * bottom left cells belong to the doll overlay when the doll upgrade is installed; all insertion,
 * extraction and stacking rules live in {@link BackpackOpenStorage}.
 */
public class OpenSectionHandler implements IItemHandlerModifiable {

	private final MinecraftServer server;
	private final UUID id;

	public OpenSectionHandler(MinecraftServer server, UUID id) {
		this.server = server;
		this.id = id;
	}

	private BackpackOpenStorage storage() {
		return new BackpackOpenStorage(BackpackStorage.resolve(server, id));
	}

	@Override
	public int getSlots() {
		return BackpackSection.OPEN.size;
	}

	@Override
	public ItemStack getStackInSlot(int slot) {
		return storage().get(slot);
	}

	@Override
	public void setStackInSlot(int slot, ItemStack stack) {
		storage().setInserted(slot, stack);
	}

	@Override
	public int getSlotLimit(int slot) {
		return storage().enabled(slot) ? 64 : 0;
	}

	@Override
	public boolean isItemValid(int slot, ItemStack stack) {
		return storage().canInsert(slot, stack);
	}

	@Override
	public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
		return storage().insert(slot, stack, simulate);
	}

	@Override
	public ItemStack extractItem(int slot, int amount, boolean simulate) {
		return storage().extract(slot, amount, simulate);
	}

}
