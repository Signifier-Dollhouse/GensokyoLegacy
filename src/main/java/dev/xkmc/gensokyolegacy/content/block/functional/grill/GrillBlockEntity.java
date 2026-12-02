package dev.xkmc.gensokyolegacy.content.block.functional.grill;

import dev.xkmc.gensokyolegacy.content.item.currency.CoinPurse;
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
 * grill, so breaking it cannot void what was on it. A slot priced above zero is Mystia's stock: it only
 * leaves the grill once the player pays for it.
 */
@SerialClass
public class GrillBlockEntity extends BaseBlockEntity implements BlockContainer {

	public static final int SLOTS = 3;

	@SerialField
	public ItemStack[] stacks = emptyStacks();

	@SerialField
	public int[] prices = new int[SLOTS];

	@SerialField
	public int[] offerItems = new int[SLOTS];

	public GrillBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
		super(type, pos, state);
	}

	private static ItemStack[] emptyStacks() {
		ItemStack[] ans = new ItemStack[SLOTS];
		Arrays.fill(ans, ItemStack.EMPTY);
		return ans;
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

	/**
	 * Put one item from {@code stack} in {@code slot}, growing what is already there when it is the same
	 * item. A slot holding a different item, a full stack, or Mystia's stock is left alone.
	 *
	 * @return whether the item was accepted
	 */
	public boolean place(int slot, ItemStack stack) {
		if (prices[slot] > 0) return false;
		ItemStack old = stacks[slot];
		if (old.isEmpty()) {
			stacks[slot] = stack.copyWithCount(1);
		} else {
			if (!ItemStack.isSameItemSameComponents(old, stack) || old.getCount() >= old.getMaxStackSize())
				return false;
			old.grow(1);
		}
		notifyTile();
		return true;
	}

	/**
	 * Put one free item in the first slot that will take it. Used by Mystia's party aid, which must
	 * never overwrite her priced stock.
	 */
	public boolean placeFree(ItemStack stack) {
		for (int i = 0; i < SLOTS; i++) {
			if (place(i, stack)) return true;
		}
		return false;
	}

	/**
	 * Put Mystia's stock in a slot. An occupied slot is left alone. Only {@link #buy} can take it back.
	 *
	 * @return whether the offer was placed
	 */
	public boolean placeOffer(int slot, ItemStack stack, GrillPrice price) {
		if (!stacks[slot].isEmpty()) return false;
		stacks[slot] = stack.copyWithCount(Math.min(price.items(), stack.getMaxStackSize()));
		prices[slot] = price.coins();
		offerItems[slot] = price.items();
		notifyTile();
		return true;
	}

	public ItemStack take(int slot) {
		ItemStack out = stacks[slot];
		stacks[slot] = ItemStack.EMPTY;
		prices[slot] = 0;
		offerItems[slot] = 0;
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

	/**
	 * Take the food at {@code slot}, paying its price first when Mystia put it there. A priced slot that
	 * holds fewer items than it announces is not sold.
	 */
	public BuyResult buy(Player player, int slot) {
		ItemStack stock = stacks[slot];
		if (stock.isEmpty()) return BuyResult.EMPTY;
		if (prices[slot] > 0) {
			if (stock.getCount() < offerItems[slot]) return BuyResult.SHORT;
			if (!CoinPurse.pay(player, prices[slot])) return BuyResult.POOR;
		}
		give(player, slot);
		return BuyResult.BOUGHT;
	}

	/**
	 * Why a purchase did or did not happen. {@code SHORT} is the slot holding less than it advertises.
	 */
	public enum BuyResult {
		BOUGHT, EMPTY, SHORT, POOR
	}

	public void notifyTile() {
		setChanged();
		sync();
	}

	@Override
	public List<Container> getContainers() {
		SimpleContainer c = new SimpleContainer(SLOTS);
		// priced stock is not a drop: breaking the grill must not be a free way past the counter
		for (int i = 0; i < SLOTS; i++)
			if (!stacks[i].isEmpty() && prices[i] <= 0) c.setItem(i, stacks[i].copy());
		return List.of(c);
	}

}
