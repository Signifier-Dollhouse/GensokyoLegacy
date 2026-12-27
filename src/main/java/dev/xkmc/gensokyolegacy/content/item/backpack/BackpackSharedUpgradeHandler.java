package dev.xkmc.gensokyolegacy.content.item.backpack;

import dev.xkmc.gensokyolegacy.content.attachment.backpack.BackpackUpgrades;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/**
 * Menu adapter over the shared upgrade row. Placement, removal and partial-stack caps all go
 * through {@link BackpackUpgrades}; the actor is forwarded so tank and doll changes can relocate items.
 * Each slot holds one upgrade item; insertion never merges stacks.
 */
public class BackpackSharedUpgradeHandler implements SharedUpgradeHandler {

	private final BackpackUpgrades upgrades;
	private final @Nullable Player actor;

	public BackpackSharedUpgradeHandler(BackpackUpgrades upgrades, @Nullable Player actor) {
		this.upgrades = upgrades;
		this.actor = actor;
	}

	@Override
	public int getSlots() {
		return upgrades.size();
	}

	@Override
	public ItemStack getStackInSlot(int slot) {
		return upgrades.get(slot);
	}

	@Override
	public void setStackInSlot(int slot, ItemStack stack) {
		ItemStack next = stack == null || stack.isEmpty() ? ItemStack.EMPTY : stack;
		if (ItemStack.matches(getStackInSlot(slot), next)) return;
		upgrades.set(slot, next, actor);
	}

	@Override
	public int getSlotLimit(int slot) {
		return slot >= 0 && slot < upgrades.size() ? 1 : 0;
	}

	@Override
	public boolean isItemValid(int slot, ItemStack stack) {
		return upgrades.canPlace(slot, stack);
	}

	@Override
	public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
		if (stack == null || stack.isEmpty() || !isItemValid(slot, stack)) return stack;
		if (!upgrades.get(slot).isEmpty()) return stack;
		ItemStack next = stack.copyWithCount(1);
		if (!upgrades.canSet(slot, next)) return stack;
		if (!simulate && !upgrades.set(slot, next, actor)) return stack;
		return stack.getCount() <= 1 ? ItemStack.EMPTY : stack.copyWithCount(stack.getCount() - 1);
	}

	@Override
	public ItemStack extractItem(int slot, int amount, boolean simulate) {
		if (amount <= 0) return ItemStack.EMPTY;
		ItemStack cur = upgrades.get(slot);
		if (cur.isEmpty()) return ItemStack.EMPTY;
		int take = Math.min(amount, upgrades.maxRemovable(slot));
		if (take <= 0) return ItemStack.EMPTY;
		take = Math.min(take, cur.getCount());
		if (simulate) return cur.copyWithCount(take);
		return upgrades.remove(slot, take, actor);
	}

	@Override
	public int maxRemovable(int slot) {
		return upgrades.maxRemovable(slot);
	}

}
