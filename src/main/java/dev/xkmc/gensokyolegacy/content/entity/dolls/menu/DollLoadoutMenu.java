package dev.xkmc.gensokyolegacy.content.entity.dolls.menu;

import dev.xkmc.gensokyolegacy.content.entity.dolls.DollEntity;
import dev.xkmc.gensokyolegacy.content.item.doll.DollItem;
import dev.xkmc.gensokyolegacy.init.GensokyoLegacy;
import dev.xkmc.l2library.base.menu.base.BaseContainerMenu;
import dev.xkmc.l2library.base.menu.base.SpriteManager;
import dev.xkmc.l2screentracker.screen.source.PlayerSlot;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import dev.xkmc.gensokyolegacy.compat.neoforge.ItemHandlerCopySlot;
import org.jetbrains.annotations.Nullable;

public class DollLoadoutMenu extends BaseContainerMenu<DollLoadoutMenu> {

	public static final SpriteManager MANAGER = new SpriteManager(GensokyoLegacy.MODID, "doll_loadout");

	@Nullable
	private final DollEntity doll;

	@Nullable
	private final PlayerSlot<?> slot;

	private final DollLoadoutItemHandler handler;

	public static DollLoadoutMenu fromNetwork(MenuType<DollLoadoutMenu> type, int wid, Inventory inv,
											  @Nullable FriendlyByteBuf buf) {
		if (buf != null && buf.isReadable(1) && !buf.readBoolean())
			return new DollLoadoutMenu(type, wid, inv, (PlayerSlot<?>) null);
		Entity entity = buf != null && buf.isReadable(4) ? inv.player.level().getEntity(buf.readInt()) : null;
		return new DollLoadoutMenu(type, wid, inv,
				entity instanceof DollEntity doll ? doll : null);
	}

	public DollLoadoutMenu(@Nullable MenuType<?> type, int wid, Inventory plInv, @Nullable DollEntity doll) {
		super(type, wid, plInv, MANAGER, menu -> new SimpleContainer(0), false);
		this.doll = doll;
		this.slot = null;
		this.handler = new DollLoadoutItemHandler(doll);
		addLoadoutSlots();
	}

	public DollLoadoutMenu(@Nullable MenuType<?> type, int wid, Inventory plInv, @Nullable PlayerSlot<?> slot) {
		super(type, wid, plInv, MANAGER, menu -> new SimpleContainer(0), false);
		this.doll = null;
		this.slot = slot;
		ItemStack backing = slot == null ? ItemStack.EMPTY : slot.getItem(plInv.player);
		this.handler = new DollLoadoutItemHandler(backing);
		addLoadoutSlots();
	}

	@Override
	protected Slot createSlot(Inventory inv, int slot, int x, int y) {
		// panel art keeps the slot grid 8px inside the GUI's left edge
		return super.createSlot(inv, slot, x + 8, y);
	}

	private void addLoadoutSlots() {
		sprite.get().getSlot("main", (x, y) -> new LoadoutSlot(handler, added++, x, y), this::addSlot);
		sprite.get().getSlot("off", (x, y) -> new LoadoutSlot(handler, added++, x, y), this::addSlot);
		sprite.get().getSlot("core", (x, y) -> new LoadoutSlot(handler, added++, x, y), this::addSlot);
		sprite.get().getSlot("cloth", (x, y) -> new LoadoutSlot(handler, added++, x, y), this::addSlot);
	}

	/**
	 * One loadout slot. <b>Which</b> item may go in is the handler's answer; <b>how many</b> is
	 * asked per item here, since {@code IItemHandler.getSlotLimit} cannot see the stack. Vanilla
	 * sizes every transfer with this overload, so the handler never has to truncate a write.
	 */
	private static class LoadoutSlot extends ItemHandlerCopySlot {

		private final DollLoadoutItemHandler handler;
		private final int index;

		LoadoutSlot(DollLoadoutItemHandler handler, int index, int x, int y) {
			super(handler, index, x, y);
			this.handler = handler;
			this.index = index;
		}

		@Override
		public int getMaxStackSize(ItemStack stack) {
			return handler.stackLimit(index, stack);
		}
	}

	public DollLoadoutItemHandler getHandler() {
		return handler;
	}

	@Nullable
	public DollEntity getDoll() {
		return doll;
	}

	public Slot getLoadoutSlot(String name) {
		return getSlot(name, 0, 0);
	}

	@Override
	public ItemStack quickMoveStack(Player pl, int id) {
		ItemStack stack = slots.get(id).getItem();
		int n = handler.getSlots();
		boolean moved;
		if (id >= 36) {
			moved = moveItemStackTo(stack, 0, 36, true);
		} else {
			moved = moveItemStackTo(stack, 36, 36 + n, false);
		}
		if (moved) slots.get(id).setChanged();
		return ItemStack.EMPTY;
	}

	@Override
	public boolean stillValid(Player player) {
		if (slot != null) return slot.getItem(player).getItem() instanceof DollItem;
		if (doll == null || !player.isAlive() || doll.isRemoved()) return false;
		return doll.isOwner(player) || player.getAbilities().instabuild;
	}

}
