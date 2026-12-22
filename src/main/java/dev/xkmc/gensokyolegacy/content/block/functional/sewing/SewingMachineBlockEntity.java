package dev.xkmc.gensokyolegacy.content.block.functional.sewing;

import dev.xkmc.gensokyolegacy.init.registrate.GLMisc;
import dev.xkmc.gensokyolegacy.init.registrate.block.GLFurniture;
import dev.xkmc.l2library.base.tile.BaseBlockEntity;
import dev.xkmc.l2library.base.tile.BaseContainer;
import dev.xkmc.l2modularblock.impl.BlockEntityBlockMethodImpl;
import dev.xkmc.l2modularblock.type.BlockMethod;
import dev.xkmc.l2serial.serialization.SerialClass;
import dev.xkmc.l2serial.serialization.SerialClass.SerialField;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.Container;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/**
 * Holds the nine grid slots, the thread slot, the prototype slot and the hexbrew slot. The result
 * is computed by the open menu and is not persisted.
 *
 * @see "doc/design/item/sewing_machine.md"
 */
@SerialClass
public class SewingMachineBlockEntity extends BaseBlockEntity implements Container, MenuProvider {

	public static final BlockMethod BE = new BlockEntityBlockMethodImpl<>(GLFurniture.SEWING_MACHINE_BE, SewingMachineBlockEntity.class);

	@SerialField
	public final SewingItemContainer items = new SewingItemContainer();

	public SewingMachineBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
		super(type, pos, state);
		// the menu mutates the container directly, so the tile listens to it to stay dirty
		items.addListener(cont -> setChanged());
	}

	@Override
	public Component getDisplayName() {
		return getBlockState().getBlock().getName();
	}

	@Nullable
	@Override
	public AbstractContainerMenu createMenu(int id, Inventory inv, Player player) {
		return new SewingMachineMenu(GLMisc.SEWING_MACHINE.get(), id, inv, getBlockPos());
	}

	@Override
	public int getContainerSize() {
		return items.getContainerSize();
	}

	@Override
	public boolean isEmpty() {
		return items.isEmpty();
	}

	@Override
	public ItemStack getItem(int slot) {
		return items.getItem(slot);
	}

	@Override
	public ItemStack removeItem(int slot, int count) {
		return items.removeItem(slot, count);
	}

	@Override
	public ItemStack removeItemNoUpdate(int slot) {
		return items.removeItemNoUpdate(slot);
	}

	@Override
	public void setItem(int slot, ItemStack stack) {
		items.setItem(slot, stack);
	}

	@Override
	public void clearContent() {
		items.clearContent();
	}

	@Override
	public boolean stillValid(Player player) {
		return player.distanceToSqr(getBlockPos().getX() + 0.5, getBlockPos().getY() + 0.5,
				getBlockPos().getZ() + 0.5) <= 64.0;
	}

	@SerialClass
	public static class SewingItemContainer extends BaseContainer<SewingItemContainer> {

		public SewingItemContainer() {
			super(SewingInv.SLOT_COUNT);
		}

	}

}
