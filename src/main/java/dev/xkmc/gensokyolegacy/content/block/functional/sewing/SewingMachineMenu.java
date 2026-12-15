package dev.xkmc.gensokyolegacy.content.block.functional.sewing;

import dev.xkmc.gensokyolegacy.content.block.functional.sewing.recipe.AbstractSewingRecipe;
import dev.xkmc.gensokyolegacy.init.GensokyoLegacy;
import dev.xkmc.gensokyolegacy.init.data.GLTagGen;
import dev.xkmc.gensokyolegacy.init.registrate.GLRecipes;
import dev.xkmc.gensokyolegacy.init.registrate.block.GLFurniture;
import dev.xkmc.l2core.base.menu.base.BaseContainerMenu;
import dev.xkmc.l2core.base.menu.base.SpriteManager;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.protocol.game.ClientboundContainerSetSlotPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerListener;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import org.jetbrains.annotations.Nullable;

import java.util.Optional;

/**
 * The sewing machine window: 3x3 grid, thread, optional prototype and the computed result. The
 * result is recalculated on every input change and never persisted with the block.
 *
 * @see "doc/design/item/sewing_machine.md"
 */
public class SewingMachineMenu extends BaseContainerMenu<SewingMachineMenu> {

	public static final SpriteManager MANAGER = new SpriteManager(GensokyoLegacy.MODID, "sewing_machine");

	public static final int PLAYER_SIZE = 36;
	public static final int GRID_START = PLAYER_SIZE;
	public static final int THREAD = GRID_START + SewingInv.GRID_SIZE;
	public static final int PROTOTYPE = THREAD + 1;
	public static final int RESULT = PROTOTYPE + 1;

	private final BlockPos pos;
	private final SimpleContainer input;
	private final SimpleContainer resultSlots = new SimpleContainer(1);
	private final ContainerListener listener = this::slotsChanged;
	private final int resultIndex;

	@Nullable
	private RecipeHolder<AbstractSewingRecipe<?>> current;

	public static SewingMachineMenu fromNetwork(MenuType<?> type, int wid, Inventory inv, @Nullable RegistryFriendlyByteBuf buf) {
		BlockPos pos = buf == null ? BlockPos.ZERO : buf.readBlockPos();
		return new SewingMachineMenu(type, wid, inv, pos);
	}

	public SewingMachineMenu(MenuType<?> type, int wid, Inventory inv, BlockPos pos) {
		super(type, wid, inv, MANAGER, menu -> new SimpleContainer(0), false);
		this.pos = pos;
		this.input = inv.player.level().isClientSide ? new SimpleContainer(SewingInv.SLOT_COUNT)
				: inv.player.level().getBlockEntity(pos) instanceof SewingMachineBlockEntity be
				? be.items : new SimpleContainer(SewingInv.SLOT_COUNT);

		getLayout().getSlot("grid", (x, y) -> new Slot(input, added++, x, y), this::addSlot);
		getLayout().getSlot("thread", (x, y) -> new Slot(input, SewingInv.THREAD, x, y) {
			@Override
			public boolean mayPlace(ItemStack stack) {
				return stack.isEmpty() || stack.is(GLTagGen.SEWING_THREAD);
			}
		}, this::addSlot);
		getLayout().getSlot("prototype", (x, y) -> new Slot(input, SewingInv.PROTOTYPE, x, y), this::addSlot);
		getLayout().getSlot("result", (x, y) -> new SewingResultSlot(resultSlots, 0, x, y), this::addSlot);
		this.resultIndex = slots.size() - 1;

		if (!inv.player.level().isClientSide) {
			input.addListener(listener);
			updateResult();
		}
	}

	@Override
	protected void securedServerSlotChange(Container cont) {
		if (cont == input) updateResult();
	}

	private void updateResult() {
		if (player.level().isClientSide) return;
		SewingInv inv = new SewingInv(input);
		Optional<RecipeHolder<AbstractSewingRecipe<?>>> opt = player.level().getRecipeManager()
				.getRecipeFor(GLRecipes.SEWING_RT.get(), inv, player.level());
		ItemStack out = ItemStack.EMPTY;
		current = opt.orElse(null);
		if (current != null) {
			out = current.value().assemble(inv, player.level().registryAccess());
			if (!out.isItemEnabled(player.level().enabledFeatures())) out = ItemStack.EMPTY;
		}
		resultSlots.setItem(0, out);
		setRemoteSlot(resultIndex, out);
		if (player.containerMenu == this && player instanceof ServerPlayer sp) {
			sp.connection.send(new ClientboundContainerSetSlotPacket(containerId, incrementStateId(), resultIndex, out));
		}
	}

	private void consume() {
		if (current == null) return;
		SewingInv inv = new SewingInv(input);
		int cost = current.value().getThreadCount(inv);
		for (int i = 0; i < SewingInv.GRID_SIZE; i++) {
			if (!input.getItem(i).isEmpty()) input.removeItem(i, 1);
		}
		if (cost > 0) input.removeItem(SewingInv.THREAD, cost);
	}

	@Override
	public void removed(Player player) {
		if (!player.level().isClientSide) input.removeListener(listener);
		super.removed(player);
	}

	@Override
	public ItemStack quickMoveStack(Player player, int index) {
		Slot slot = slots.get(index);
		if (slot == null || !slot.hasItem()) return ItemStack.EMPTY;
		ItemStack stack = slot.getItem();
		ItemStack original = stack.copy();
		if (index == resultIndex || index >= GRID_START) {
			if (!moveItemStackTo(stack, 0, PLAYER_SIZE, true)) return ItemStack.EMPTY;
		} else if (stack.is(GLTagGen.BACKPACK)) {
			// a backpack is only ever a prototype here
			if (!moveItemStackTo(stack, PROTOTYPE, PROTOTYPE + 1, false)) return ItemStack.EMPTY;
		} else if (!stack.is(GLTagGen.SEWING_THREAD) || !moveItemStackTo(stack, THREAD, THREAD + 1, false)) {
			if (!moveItemStackTo(stack, GRID_START, GRID_START + SewingInv.GRID_SIZE, false)) {
				return ItemStack.EMPTY;
			}
		}
		if (stack.isEmpty()) slot.setByPlayer(ItemStack.EMPTY);
		else slot.setChanged();
		if (stack.getCount() == original.getCount()) return ItemStack.EMPTY;
		slot.onTake(player, stack);
		return original;
	}

	@Override
	public boolean canTakeItemForPickAll(ItemStack stack, Slot slot) {
		return slot != slots.get(resultIndex) && super.canTakeItemForPickAll(stack, slot);
	}

	@Override
	public boolean stillValid(Player player) {
		return player.level().getBlockState(pos).is(GLFurniture.SEWING_MACHINE.get())
				&& player.distanceToSqr(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) <= 64.0;
	}

	private class SewingResultSlot extends Slot {

		public SewingResultSlot(Container container, int index, int x, int y) {
			super(container, index, x, y);
		}

		@Override
		public boolean mayPlace(ItemStack stack) {
			return false;
		}

		@Override
		public void onTake(Player player, ItemStack stack) {
			super.onTake(player, stack);
			consume();
		}

	}

}
