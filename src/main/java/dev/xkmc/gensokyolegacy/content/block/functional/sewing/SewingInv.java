package dev.xkmc.gensokyolegacy.content.block.functional.sewing;

import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

/**
 * Snapshot of the sewing machine inputs handed to recipe matching: nine grid slots, the thread
 * slot, the prototype slot and the hexbrew slot.
 *
 * @see "doc/design/item/sewing_machine.md"
 */
public record SewingInv(Container container) implements Container {

	public static final int GRID_SIZE = 9;
	public static final int THREAD = 9;
	public static final int PROTOTYPE = 10;
	public static final int HEXBREW = 11;
	public static final int SLOT_COUNT = 12;

	@Override public int getContainerSize() { return SLOT_COUNT; }
	@Override public boolean isEmpty() {
		for (int i = 0; i < SLOT_COUNT; i++) if (!container.getItem(i).isEmpty()) return false;
		return true;
	}
	@Override public ItemStack getItem(int i) { return container.getItem(i); }
	@Override public ItemStack removeItem(int i, int count) { return ItemStack.EMPTY; }
	@Override public ItemStack removeItemNoUpdate(int i) { return ItemStack.EMPTY; }
	@Override public void setItem(int i, ItemStack stack) { }
	@Override public void setChanged() { }
	@Override public boolean stillValid(Player player) { return true; }
	@Override public void clearContent() { }

	public ItemStack thread() { return container.getItem(THREAD); }
	public ItemStack prototype() { return container.getItem(PROTOTYPE); }
	public ItemStack hexbrew() { return container.getItem(HEXBREW); }

	public List<ItemStack> grid() {
		List<ItemStack> list = new ArrayList<>(GRID_SIZE);
		for (int i = 0; i < GRID_SIZE; i++) list.add(container.getItem(i));
		return list;
	}

}
