package dev.xkmc.gensokyolegacy.content.block.functional.grill;

import dev.xkmc.l2core.base.tile.BaseBlockEntity;
import dev.xkmc.l2modularblock.tile_api.BlockContainer;
import dev.xkmc.l2serial.serialization.marker.SerialClass;
import dev.xkmc.l2serial.serialization.marker.SerialField;
import net.minecraft.core.BlockPos;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

import java.util.Arrays;
import java.util.List;

/**
 * The three food items a grill is displaying. {@link BlockContainer} is what makes them drop with the
 * grill, so breaking it cannot void what was on it.
 */
@SerialClass
public class GrillBlockEntity extends BaseBlockEntity implements BlockContainer {

	public static final int SLOTS = 3;

	@SerialField
	public ItemStack[] stacks = emptyStacks();

	public GrillBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
		super(type, pos, state);
	}

	private static ItemStack[] emptyStacks() {
		ItemStack[] ans = new ItemStack[SLOTS];
		Arrays.fill(ans, ItemStack.EMPTY);
		return ans;
	}

	/**
	 * Preferred slot if it is free, otherwise the free one nearest to it; {@code -1} when all are full.
	 */
	public int placeTarget(int preferred) {
		if (stacks[preferred].isEmpty()) return preferred;
		for (int d = 1; d < SLOTS; d++) {
			int left = preferred - d, right = preferred + d;
			if (left >= 0 && stacks[left].isEmpty()) return left;
			if (right < SLOTS && stacks[right].isEmpty()) return right;
		}
		return -1;
	}

	/**
	 * Preferred slot if it holds something, otherwise the occupied one nearest to it; {@code -1} when empty.
	 */
	public int takeTarget(int preferred) {
		if (!stacks[preferred].isEmpty()) return preferred;
		for (int d = 1; d < SLOTS; d++) {
			int left = preferred - d, right = preferred + d;
			if (left >= 0 && !stacks[left].isEmpty()) return left;
			if (right < SLOTS && !stacks[right].isEmpty()) return right;
		}
		return -1;
	}

	public void place(int slot, ItemStack stack) {
		stacks[slot] = stack.copyWithCount(1);
		notifyTile();
	}

	public ItemStack take(int slot) {
		ItemStack out = stacks[slot];
		stacks[slot] = ItemStack.EMPTY;
		notifyTile();
		return out;
	}

	/**
	 * Hand the food at {@code slot} to the player, dropping it at the grill's feet if there is no room.
	 */
	public void give(Player player, int slot) {
		ItemStack out = take(slot);
		if (!out.isEmpty() && !player.getInventory().add(out)) player.drop(out, false);
	}

	public void notifyTile() {
		setChanged();
		sync();
	}

	@Override
	public List<Container> getContainers() {
		SimpleContainer c = new SimpleContainer(SLOTS);
		for (int i = 0; i < SLOTS; i++)
			if (!stacks[i].isEmpty()) c.setItem(i, stacks[i].copy());
		return List.of(c);
	}

}
