package dev.xkmc.gensokyolegacy.content.item.backpack;

import dev.xkmc.gensokyolegacy.content.attachment.backpack.BackpackConsumableStorage;
import dev.xkmc.gensokyolegacy.content.attachment.backpack.BackpackSection;
import dev.xkmc.gensokyolegacy.content.attachment.backpack.BackpackStorage;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.IItemHandlerModifiable;

import java.util.UUID;

/**
 * Automation adapter over the 27 consumable slots: rules live in {@link BackpackConsumableStorage},
 * and nothing can be extracted by a pipe or hopper.
 */
public class ConsumableSectionHandler implements IItemHandlerModifiable {

	private final MinecraftServer server;
	private final UUID id;

	public ConsumableSectionHandler(MinecraftServer server, UUID id) {
		this.server = server;
		this.id = id;
	}

	private BackpackConsumableStorage storage() {
		return new BackpackConsumableStorage(BackpackStorage.resolve(server, id));
	}

	@Override
	public int getSlots() {
		return BackpackSection.CONSUMABLE.size;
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
		return 64;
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
		return ItemStack.EMPTY;
	}

}
