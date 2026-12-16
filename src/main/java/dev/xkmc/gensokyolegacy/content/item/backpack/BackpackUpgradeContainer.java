package dev.xkmc.gensokyolegacy.content.item.backpack;

import dev.xkmc.gensokyolegacy.content.block.functional.backpack.BackpackBlockEntity;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.function.Consumer;

/**
 * Upgrade page slots of one handle: buffered over the item component, live over a placed block.
 *
 * @see "doc/design/item/nitori_backpack.md"
 */
public class BackpackUpgradeContainer extends SimpleContainer {

	private final @Nullable BackpackBlockEntity be;
	private final @Nullable Consumer<List<ItemStack>> save;

	public BackpackUpgradeContainer(BackpackBlockEntity be) {
		super(BackpackUpgradeData.SIZE);
		this.be = be;
		this.save = null;
	}

	public BackpackUpgradeContainer(List<ItemStack> active, Consumer<List<ItemStack>> save) {
		super(BackpackUpgradeData.SIZE);
		this.be = null;
		this.save = save;
		for (int i = 0; i < BackpackUpgradeData.SIZE; i++) {
			getItems().set(i, i < active.size() ? active.get(i).copy() : ItemStack.EMPTY);
		}
	}

	@Override
	public ItemStack getItem(int index) {
		return be != null ? be.getUpgrade(index) : super.getItem(index);
	}

	@Override
	public void setItem(int index, ItemStack stack) {
		if (be != null) {
			be.setUpgrade(index, stack);
			return;
		}
		super.setItem(index, stack);
	}

	@Override
	public ItemStack removeItem(int index, int count) {
		return be != null ? be.removeUpgrade(index, count) : super.removeItem(index, count);
	}

	@Override
	public ItemStack removeItemNoUpdate(int index) {
		return be != null ? be.removeUpgradeNoUpdate(index) : super.removeItemNoUpdate(index);
	}

	@Override
	public boolean isEmpty() {
		if (be != null) {
			for (int i = 0; i < BackpackUpgradeData.SIZE; i++) {
				if (!be.getUpgrade(i).isEmpty()) return false;
			}
			return true;
		}
		return super.isEmpty();
	}

	@Override
	public void clearContent() {
		if (be != null) {
			for (int i = 0; i < BackpackUpgradeData.SIZE; i++) be.setUpgrade(i, ItemStack.EMPTY);
			return;
		}
		for (int i = 0; i < getContainerSize(); i++) getItems().set(i, ItemStack.EMPTY);
		setChanged();
	}

	@Override
	public void setChanged() {
		if (be != null) {
			be.setChanged();
			return;
		}
		super.setChanged();
		if (save != null) save.accept(getItems().stream().map(ItemStack::copy).toList());
	}

}
