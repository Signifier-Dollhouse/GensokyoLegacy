package dev.xkmc.gensokyolegacy.content.item.backpack;

import dev.xkmc.gensokyolegacy.content.block.functional.backpack.BackpackBlockEntity;
import dev.xkmc.l2library.base.tile.BaseContainer;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.function.Consumer;

/**
 * Upgrade page slots of one handle: buffered over the item component, live over a placed block.
 * The {@code reserved} flag selects the fuel list on the block side.
 *
 * @see "doc/design/item/nitori_backpack.md"
 */
public class BackpackUpgradeContainer extends BaseContainer<BackpackUpgradeContainer> {

	private final @Nullable BackpackBlockEntity be;
	private final @Nullable Consumer<List<ItemStack>> save;
	private final boolean reserved;

	public BackpackUpgradeContainer(BackpackBlockEntity be) {
		this(be, false);
	}

	public BackpackUpgradeContainer(BackpackBlockEntity be, boolean reserved) {
		super(BackpackUpgradeData.SIZE);
		this.be = be;
		this.save = null;
		this.reserved = reserved;
	}

	public BackpackUpgradeContainer(List<ItemStack> stacks, Consumer<List<ItemStack>> save, boolean reserved) {
		super(BackpackUpgradeData.SIZE);
		this.be = null;
		this.save = save;
		this.reserved = reserved;
		for (int i = 0; i < BackpackUpgradeData.SIZE; i++) {
			getAsList().set(i, i < stacks.size() ? stacks.get(i).copy() : ItemStack.EMPTY);
		}
	}

	private ItemStack get(int index) {
		return reserved ? be.getReserved(index) : be.getUpgrade(index);
	}

	private void set(int index, ItemStack stack) {
		if (reserved) be.setReserved(index, stack);
		else be.setUpgrade(index, stack);
	}

	@Override
	public ItemStack getItem(int index) {
		return be != null ? get(index) : super.getItem(index);
	}

	@Override
	public void setItem(int index, ItemStack stack) {
		if (be != null) {
			set(index, stack);
			return;
		}
		super.setItem(index, stack);
	}

	@Override
	public ItemStack removeItem(int index, int count) {
		if (be == null) return super.removeItem(index, count);
		return reserved ? be.removeReserved(index, count) : be.removeUpgrade(index, count);
	}

	@Override
	public ItemStack removeItemNoUpdate(int index) {
		if (be == null) return super.removeItemNoUpdate(index);
		return reserved ? be.removeReservedNoUpdate(index) : be.removeUpgradeNoUpdate(index);
	}

	@Override
	public boolean isEmpty() {
		if (be != null) {
			for (int i = 0; i < BackpackUpgradeData.SIZE; i++) {
				if (!get(i).isEmpty()) return false;
			}
			return true;
		}
		return super.isEmpty();
	}

	@Override
	public void clearContent() {
		if (be != null) {
			for (int i = 0; i < BackpackUpgradeData.SIZE; i++) set(i, ItemStack.EMPTY);
			return;
		}
		for (int i = 0; i < getContainerSize(); i++) getAsList().set(i, ItemStack.EMPTY);
		setChanged();
	}

	@Override
	public void setChanged() {
		if (be != null) {
			be.setChanged();
			return;
		}
		super.setChanged();
		if (save != null) save.accept(getAsList().stream().map(ItemStack::copy).toList());
	}

}
