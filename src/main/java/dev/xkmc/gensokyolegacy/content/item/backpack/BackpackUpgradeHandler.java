package dev.xkmc.gensokyolegacy.content.item.backpack;

import dev.xkmc.gensokyolegacy.content.block.functional.backpack.BackpackBlockEntity;
import dev.xkmc.gensokyolegacy.init.data.GLTagGen;
import dev.xkmc.gensokyolegacy.init.registrate.GLItems;
import dev.xkmc.l2menustacker.screen.source.PlayerSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.IItemHandlerModifiable;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Menu adapter for the gadget active or reserved row. Item handles replace the whole upgrade
 * component on each write; a placed block reads and writes its own copy slot by slot.
 *
 * @see "doc/design/item/nitori_backpack.md"
 */
public class BackpackUpgradeHandler implements IItemHandlerModifiable {

	private final @Nullable PlayerSlot<?> slot;
	private final @Nullable Player player;
	private final @Nullable UUID id;
	private final @Nullable BackpackBlockEntity be;
	private final boolean reserved;

	public BackpackUpgradeHandler(PlayerSlot<?> slot, Player player, @Nullable UUID id, boolean reserved) {
		this.slot = slot;
		this.player = player;
		this.id = id;
		this.be = null;
		this.reserved = reserved;
	}

	public BackpackUpgradeHandler(BackpackBlockEntity be, boolean reserved) {
		this.slot = null;
		this.player = null;
		this.id = null;
		this.be = be;
		this.reserved = reserved;
	}

	@Nullable
	private ItemStack target() {
		if (slot == null || player == null) return null;
		ItemStack stack = slot.getItem(player);
		if (!(stack.getItem() instanceof AbstractBackpackItem)) return null;
		return id != null && id.equals(GLBackpacks.getUuid(stack)) ? stack : null;
	}

	private BackpackUpgradeData itemData() {
		ItemStack stack = target();
		return stack == null ? BackpackUpgradeData.empty() : GLBackpacks.getUpgrades(stack);
	}

	private ItemStack activeAt(int index) {
		if (be != null) return be.getUpgrade(index);
		List<ItemStack> list = itemData().active();
		return index >= 0 && index < list.size() ? list.get(index) : ItemStack.EMPTY;
	}

	private ItemStack read(int index) {
		if (index < 0 || index >= BackpackUpgradeData.SIZE) return ItemStack.EMPTY;
		if (be != null) {
			ItemStack stack = reserved ? be.getReserved(index) : be.getUpgrade(index);
			return stack.isEmpty() ? ItemStack.EMPTY : stack.copy();
		}
		List<ItemStack> list = reserved ? itemData().reserved() : itemData().active();
		ItemStack stack = index < list.size() ? list.get(index) : ItemStack.EMPTY;
		return stack.isEmpty() ? ItemStack.EMPTY : stack.copy();
	}

	@Override
	public int getSlots() {
		return BackpackUpgradeData.SIZE;
	}

	@Override
	public ItemStack getStackInSlot(int slot) {
		return read(slot);
	}

	@Override
	public void setStackInSlot(int slot, ItemStack stack) {
		if (slot < 0 || slot >= BackpackUpgradeData.SIZE) return;
		ItemStack next = stack == null || stack.isEmpty() ? ItemStack.EMPTY : stack.copy();
		if (!next.isEmpty()) next.limitSize(64);
		if (ItemStack.matches(read(slot), next)) return;
		if (be != null) {
			if (reserved) be.setReserved(slot, next);
			else be.setUpgrade(slot, next);
			return;
		}
		ItemStack cur = target();
		if (cur == null) return;
		BackpackUpgradeData data = GLBackpacks.getUpgrades(cur);
		List<ItemStack> active = new ArrayList<>(data.active());
		List<ItemStack> fuel = new ArrayList<>(data.reserved());
		while (active.size() < BackpackUpgradeData.SIZE) active.add(ItemStack.EMPTY);
		while (fuel.size() < BackpackUpgradeData.SIZE) fuel.add(ItemStack.EMPTY);
		if (reserved) fuel.set(slot, next);
		else active.set(slot, next);
		GLBackpacks.setUpgrades(cur, new BackpackUpgradeData(active, fuel));
	}

	@Override
	public int getSlotLimit(int slot) {
		return slot >= 0 && slot < BackpackUpgradeData.SIZE ? 64 : 0;
	}

	@Override
	public boolean isItemValid(int slot, ItemStack stack) {
		if (stack == null || stack.isEmpty() || slot < 0 || slot >= BackpackUpgradeData.SIZE) return false;
		if (be == null && target() == null) return false;
		if (reserved) {
			return activeAt(slot).is(GLItems.IRON_DRAGONFLY.get()) && stack.getBurnTime(null) > 0;
		}
		return stack.is(GLTagGen.BACKPACK_GADGET);
	}

	@Override
	public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
		if (stack == null || stack.isEmpty() || !isItemValid(slot, stack)) return stack;
		ItemStack cur = read(slot);
		if (!cur.isEmpty() && !ItemStack.isSameItemSameComponents(cur, stack)) return stack;
		int limit = Math.min(64, stack.getMaxStackSize());
		int room = limit - cur.getCount();
		if (room <= 0) return stack;
		int n = Math.min(room, stack.getCount());
		ItemStack next = cur.isEmpty() ? stack.copyWithCount(n) : cur.copyWithCount(cur.getCount() + n);
		if (!simulate) setStackInSlot(slot, next);
		return n >= stack.getCount() ? ItemStack.EMPTY : stack.copyWithCount(stack.getCount() - n);
	}

	@Override
	public ItemStack extractItem(int slot, int amount, boolean simulate) {
		if (slot < 0 || slot >= BackpackUpgradeData.SIZE || amount <= 0) return ItemStack.EMPTY;
		ItemStack cur = read(slot);
		if (cur.isEmpty()) return ItemStack.EMPTY;
		int take = Math.min(amount, cur.getCount());
		if (simulate) return cur.copyWithCount(take);
		ItemStack left = cur.copyWithCount(cur.getCount() - take);
		setStackInSlot(slot, left.isEmpty() ? ItemStack.EMPTY : left);
		return cur.copyWithCount(take);
	}

}
