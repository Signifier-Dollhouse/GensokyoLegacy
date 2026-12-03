package dev.xkmc.gensokyolegacy.content.item.currency;

import dev.xkmc.gensokyolegacy.init.data.GLTagGen;
import dev.xkmc.gensokyolegacy.init.registrate.GLItems;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

/**
 * Coin arithmetic shared by the shelf and the trade menu: a coin stack is worth
 * {@link CoinStackItem#COIN_STACK_VALUE} coins and is split only when loose coins cannot cover a cost.
 */
public final class CoinPurse {

	private CoinPurse() {
	}

	/** Coin value the player can pay with: loose coins plus coin stacks at their coin value. */
	public static int coins(Player player) {
		int ans = 0;
		for (var stack : player.getInventory().items) {
			if (stack.is(GLItems.COIN.get())) ans += stack.getCount();
			else if (stack.is(GLItems.COIN_STACK.get())) ans += stack.getCount() * CoinStackItem.COIN_STACK_VALUE;
		}
		return ans;
	}

	/** Currency the player carries for display; every tagged stack counts 1 except a coin stack. */
	public static int money(Player player) {
		int ans = 0;
		for (var stack : player.getInventory().items) {
			if (stack.is(GLItems.COIN_STACK.get())) ans += stack.getCount() * CoinStackItem.COIN_STACK_VALUE;
			else if (stack.is(GLTagGen.CURRENCY)) ans += stack.getCount();
		}
		return ans;
	}

	/** A read-only view of the main inventory with every coin stack replaced by its coin value. */
	public static List<ItemStack> asCoins(Player player) {
		List<ItemStack> ans = new ArrayList<>();
		for (var stack : player.getInventory().items) {
			if (stack.is(GLItems.COIN_STACK.get()))
				ans.add(new ItemStack(GLItems.COIN.get(), stack.getCount() * CoinStackItem.COIN_STACK_VALUE));
			else ans.add(stack);
		}
		return ans;
	}

	/**
	 * Breaks whole coin stacks into loose coins until the loose coins cover {@code cost}.
	 * The broken stacks' full value is handed back, so the caller spends what it needs and the
	 * rest is change.
	 */
	public static void split(Player player, int cost) {
		if (cost <= 0) return;
		int loose = 0;
		for (var stack : player.getInventory().items)
			if (stack.is(GLItems.COIN.get())) loose += stack.getCount();
		int need = cost - loose;
		if (need <= 0) return;
		int stacks = (need + CoinStackItem.COIN_STACK_VALUE - 1) / CoinStackItem.COIN_STACK_VALUE;
		for (var stack : player.getInventory().items) {
			if (stacks <= 0) break;
			if (stack.is(GLItems.COIN_STACK.get())) {
				int remove = Math.min(stacks, stack.getCount());
				stack.shrink(remove);
				stacks -= remove;
				give(player, remove * CoinStackItem.COIN_STACK_VALUE);
			}
		}
	}

	/**
	 * Pays {@code cost} coins, splitting stacks as needed; the overpaid change stays as coins.
	 *
	 * @return whether the whole cost was collected — never true with coins still owed
	 */
	public static boolean pay(Player player, int cost) {
		if (cost <= 0) return true;
		if (coins(player) < cost) return false;
		var inventory = player.getInventory();
		int left = cost;
		// loose coins first, so a payment never breaks a stack it does not have to
		for (var stack : inventory.items) {
			if (left <= 0) break;
			if (stack.is(GLItems.COIN.get())) {
				int remove = Math.min(left, stack.getCount());
				stack.shrink(remove);
				left -= remove;
			}
		}
		// whole stacks only once the loose coins run out; the last break overpays by less than
		// one stack, and that change is handed back here rather than looked for again
		for (var stack : inventory.items) {
			if (left <= 0) break;
			if (stack.is(GLItems.COIN_STACK.get())) {
				int remove = Math.min((left + CoinStackItem.COIN_STACK_VALUE - 1) / CoinStackItem.COIN_STACK_VALUE,
						stack.getCount());
				stack.shrink(remove);
				int gained = remove * CoinStackItem.COIN_STACK_VALUE;
				int paid = Math.min(left, gained);
				left -= paid;
				give(player, gained - paid);
			}
		}
		return left == 0;
	}

	/**
	 * Hand coins to the player, dropping them when there is no room rather than voiding them.
	 */
	private static void give(Player player, int count) {
		if (count <= 0) return;
		var stack = new ItemStack(GLItems.COIN.get(), count);
		player.getInventory().add(stack);
		if (!stack.isEmpty()) player.drop(stack, false);
	}

}
