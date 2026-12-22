package dev.xkmc.gensokyolegacy.content.item.backpack;

import dev.xkmc.gensokyolegacy.content.attachment.backpack.BackpackSection;
import dev.xkmc.gensokyolegacy.content.attachment.backpack.BackpackStorage;
import dev.xkmc.gensokyolegacy.content.block.functional.backpack.BackpackBlockEntity;
import dev.xkmc.gensokyolegacy.content.item.doll.DollItem;
import dev.xkmc.gensokyolegacy.init.data.GLTagGen;
import dev.xkmc.gensokyolegacy.init.registrate.GLItems;
import dev.xkmc.l2library.base.menu.base.BaseContainerMenu;
import dev.xkmc.l2library.base.menu.base.MenuLayoutConfig;
import dev.xkmc.l2screentracker.init.L2ScreenTracker;
import dev.xkmc.l2screentracker.screen.packets.CacheMouseToClient;
import dev.xkmc.l2screentracker.screen.source.PlayerSlot;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;
import java.util.function.Predicate;

/**
 * One menu per page. Server slots read the saved data through live {@link BackpackContainer}s;
 * client slots read a {@link SimpleContainer} filled by the ordinary container sync.
 *
 * @see "doc/design/item/nitori_backpack.md"
 */
public class BackpackMenu extends BaseContainerMenu<BackpackMenu> {

	public static final int PLAYER_SIZE = 36;
	public static final int CONTENT_START = 36;
	public static final int UPGRADE_SIZE = BackpackUpgradeData.SIZE;
	public static final int RESERVED_START = CONTENT_START + UPGRADE_SIZE;
	public static final int DOLL_SIZE = BackpackSection.DOLL.size;
	public static final int CONSUMABLE_START = CONTENT_START + DOLL_SIZE;
	public static final int CONSUMABLE_SIZE = BackpackSection.CONSUMABLE.size;
	public static final int MIRROR_START = CONSUMABLE_START + CONSUMABLE_SIZE;

	public static final int PAGE_BUTTON = 100;
	private static final int MIRROR_X = -1000;

	private final BackpackKind kind;
	private final BackpackPage page;
	private final @Nullable PlayerSlot<?> slot;
	private final @Nullable BlockPos pos;
	private final @Nullable UUID id;
	private final @Nullable BackpackStorage storage;

	private @Nullable SimpleContainer lockMirror;

	public static BackpackMenu fromNetwork(MenuType<?> type, int wid, Inventory inv,
										   @Nullable FriendlyByteBuf buf) {
		BackpackKind kind = buf == null || !buf.isReadable(1) ? BackpackKind.NITORI : BackpackKind.byNetwork(buf.readByte());
		BackpackPage page = buf == null || !buf.isReadable(1) ? BackpackPage.OPEN : BackpackPage.byNetwork(buf.readByte());
		return new BackpackMenu(type, wid, inv, null, null, null, kind, page);
	}

	public BackpackMenu(@Nullable MenuType<?> type, int wid, Inventory plInv,
						@Nullable PlayerSlot<?> slot, @Nullable BlockPos pos,
						@Nullable UUID id, BackpackKind kind, BackpackPage page) {
		super(type, wid, plInv, page.sprite(), menu -> new SimpleContainer(0), false);
		this.kind = kind;
		this.page = page;
		this.slot = slot;
		this.pos = pos;
		this.id = id;
		MinecraftServer server = plInv.player.getServer();
		this.storage = id != null && server != null && !plInv.player.level().isClientSide()
				? BackpackStorage.resolve(server, id) : null;
		if (storage != null) storage.onOpen(plInv.player);
		switch (page) {
			case OPEN -> addSection(BackpackSection.OPEN, page.comp(BackpackSection.OPEN),
					stack -> GLBackpacks.isValidContent(stack));
			case SECURED -> addSection(BackpackSection.SECURED, page.comp(BackpackSection.SECURED),
					stack -> GLBackpacks.isValidContent(stack));
			case UPGRADE -> addUpgrade(plInv.player);
			case CONSUMABLE -> addConsumable();
		}
	}

	private SimpleContainer container(BackpackSection section) {
		return storage != null ? new BackpackContainer(storage, section) : new SimpleContainer(section.size);
	}

	private void addSection(BackpackSection section, String comp, Predicate<ItemStack> pred) {
		SimpleContainer cont = container(section);
		MenuLayoutConfig.Rect r = page.sprite().get().getComp(comp);
		for (int row = 0; row < r.ry; row++) {
			for (int col = 0; col < r.rx; col++) {
				int i = col + row * r.rx;
				int x = r.x + col * r.w;
				int y = r.y + row * r.h;
				addSlot(new BackpackSlot(cont, i, x, y, pred));
			}
		}
	}

	private void addUpgrade(Player player) {
		SimpleContainer cont = upgradeContainer(player);
		MenuLayoutConfig.Rect r = page.sprite().get().getComp(page.comp(BackpackSection.UPGRADE));
		for (int row = 0; row < r.ry; row++) {
			for (int col = 0; col < r.rx; col++) {
				int i = col + row * r.rx;
				int x = r.x + col * r.w;
				int y = r.y + row * r.h;
				addSlot(new BackpackSlot(cont, i, x, y, stack -> stack.is(GLTagGen.BACKPACK_UPGRADE)));
			}
		}
		SimpleContainer fuel = reservedContainer(player);
		MenuLayoutConfig.Rect rr = page.sprite().get().getComp("reserved");
		for (int row = 0; row < rr.ry; row++) {
			for (int col = 0; col < rr.rx; col++) {
				int i = col + row * rr.rx;
				int x = rr.x + col * rr.w;
				int y = rr.y + row * rr.h;
				// inactive slots are skipped by rendering, hit-testing and tooltips, so a locked fuel
				// slot is absent from the page until its matching upgrade is in place
				BackpackSlot slot = new BackpackSlot(fuel, i, x, y, stack -> mayPlaceReserved(i, stack)) {
					@Override
					public boolean isActive() {
						return isSlotUnlocked(i);
					}
				};
				slot.setPickup(() -> isSlotUnlocked(i));
				addSlot(slot);
			}
		}
	}

	private boolean mayPlaceReserved(int index, ItemStack stack) {
		return isSlotUnlocked(index) && stack.getBurnTime(null) > 0;
	}

	/**
	 * Reserved slot i belongs to the upgrade in active slot i; without it the slot cannot be filled or emptied.
	 */
	public boolean isSlotUnlocked(int index) {
		if (page != BackpackPage.UPGRADE || index < 0 || index >= UPGRADE_SIZE) return false;
		return getSlot(CONTENT_START + index).getItem().is(GLItems.IRON_DRAGONFLY.get());
	}

	/**
	 * Upgrades belong to the handle, so the server edits the item component or the placed block.
	 * The client keeps the synced copy that vanilla fills from these slots.
	 */
	private SimpleContainer upgradeContainer(Player player) {
		if (player.level().isClientSide()) return new SimpleContainer(BackpackSection.UPGRADE.size);
		if (slot != null) {
			ItemStack stack = slot.getItem(player);
			if (!(stack.getItem() instanceof AbstractBackpackItem)) {
				return new SimpleContainer(BackpackSection.UPGRADE.size);
			}
			return new BackpackUpgradeContainer(GLBackpacks.getUpgrades(stack).active(), active -> {
				ItemStack cur = slot.getItem(player);
				if (cur.getItem() instanceof AbstractBackpackItem && id != null
						&& id.equals(GLBackpacks.getUuid(cur))) {
					GLBackpacks.setUpgrades(cur, new BackpackUpgradeData(active,
							GLBackpacks.getUpgrades(cur).reserved()));
				}
			}, false);
		}
		if (pos != null && player.level().getBlockEntity(pos) instanceof BackpackBlockEntity be) {
			return new BackpackUpgradeContainer(be);
		}
		return new SimpleContainer(BackpackSection.UPGRADE.size);
	}

	/**
	 * Fuel sits in the reserved list beside the upgrades, edited live on a block and buffered on an item.
	 * Only the matching upgrade slot unlocks it; the predicate and the fuel tick agree on that gate.
	 */
	private SimpleContainer reservedContainer(Player player) {
		if (player.level().isClientSide()) return new SimpleContainer(UPGRADE_SIZE);
		if (slot != null) {
			ItemStack stack = slot.getItem(player);
			if (!(stack.getItem() instanceof AbstractBackpackItem)) return new SimpleContainer(UPGRADE_SIZE);
			return new BackpackUpgradeContainer(GLBackpacks.getUpgrades(stack).reserved(), reserved -> {
				ItemStack cur = slot.getItem(player);
				if (cur.getItem() instanceof AbstractBackpackItem && id != null
						&& id.equals(GLBackpacks.getUuid(cur))) {
					GLBackpacks.setUpgrades(cur, new BackpackUpgradeData(
							GLBackpacks.getUpgrades(cur).active(), reserved));
				}
			}, true);
		}
		if (pos != null && player.level().getBlockEntity(pos) instanceof BackpackBlockEntity be) {
			return new BackpackUpgradeContainer(be, true);
		}
		return new SimpleContainer(UPGRADE_SIZE);
	}

	private void addConsumable() {
		SimpleContainer doll = container(BackpackSection.DOLL);
		MenuLayoutConfig.Rect dollRect = page.sprite().get().getComp(page.comp(BackpackSection.DOLL));
		for (int col = 0; col < dollRect.rx; col++) {
			int x = dollRect.x + col * dollRect.w;
			addSlot(new BackpackSlot(doll, col, x, dollRect.y, stack -> stack.getItem() instanceof DollItem));
		}

		SimpleContainer consumable = container(BackpackSection.CONSUMABLE);
		lockMirror = storage != null ? new BackpackContainer(storage, null) : new SimpleContainer(CONSUMABLE_SIZE);
		MenuLayoutConfig.Rect rect = page.sprite().get().getComp(page.comp(BackpackSection.CONSUMABLE));
		for (int row = 0; row < rect.ry; row++) {
			for (int col = 0; col < rect.rx; col++) {
				int i = col + row * rect.rx;
				int x = rect.x + col * rect.w;
				int y = rect.y + row * rect.h;
				addSlot(new BackpackSlot(consumable, i, x, y, stack -> mayPlaceConsumable(i, stack)));
			}
		}

		for (int i = 0; i < CONSUMABLE_SIZE; i++) {
			addSlot(new LockSlot(lockMirror, i, MIRROR_X, MIRROR_X));
		}
	}

	private boolean mayPlaceConsumable(int index, ItemStack stack) {
		if (!GLBackpacks.isConsumable(stack)) return false;
		ItemStack lock = lockMirror == null ? ItemStack.EMPTY : lockMirror.getItem(index);
		return lock.isEmpty() || ItemStack.isSameItemSameTags(lock, stack);
	}

	public BackpackKind getKind() {
		return kind;
	}

	public BackpackPage getPage() {
		return page;
	}

	private int contentEnd() {
		return switch (page) {
			case OPEN, SECURED -> CONTENT_START + BackpackSection.OPEN.size;
			case UPGRADE -> RESERVED_START + UPGRADE_SIZE;
			case CONSUMABLE -> MIRROR_START;
		};
	}

	@Override
	public ItemStack quickMoveStack(Player player, int index) {
		Slot slot = slots.get(index);
		if (!slot.hasItem()) return ItemStack.EMPTY;
		ItemStack stack = slot.getItem();
		boolean moved;
		if (index < PLAYER_SIZE) {
			if (page == BackpackPage.CONSUMABLE) {
				if (stack.getItem() instanceof DollItem) {
					moved = moveItemStackTo(stack, CONTENT_START, CONSUMABLE_START, false);
				} else if (GLBackpacks.isConsumable(stack)) {
					moved = moveItemStackTo(stack, CONSUMABLE_START, MIRROR_START, false);
				} else {
					moved = false;
				}
			} else {
				moved = moveItemStackTo(stack, CONTENT_START, contentEnd(), false);
			}
		} else if (index < contentEnd()) {
			moved = moveItemStackTo(stack, 0, PLAYER_SIZE, true);
		} else {
			return ItemStack.EMPTY;
		}
		if (moved) slot.setChanged();
		return ItemStack.EMPTY;
	}

	@Override
	public boolean stillValid(Player player) {
		if (player.level().isClientSide() || id == null) return true;
		if (slot != null) {
			ItemStack stack = slot.getItem(player);
			return !stack.isEmpty() && id.equals(GLBackpacks.getUuid(stack));
		}
		if (pos != null) {
			return player.distanceToSqr(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) <= 64
					&& player.level().getBlockEntity(pos) instanceof BackpackBlockEntity be
					&& id.equals(be.getId());
		}
		return true;
	}

	@Override
	public boolean clickMenuButton(Player player, int button) {
		if (button >= PAGE_BUTTON && button < PAGE_BUTTON + BackpackPage.values().length) {
			BackpackPage target = BackpackPage.byNetwork(button - PAGE_BUTTON);
			if (!kind.tabbed() || player.level().isClientSide()) return true;
			if (target == page || id == null || !(player instanceof ServerPlayer sp)) return false;
			BackpackMenuProvider provider = slot != null
					? BackpackMenuProvider.item(slot, id, kind)
					: pos != null ? BackpackMenuProvider.block(pos, id, kind) : null;
			if (provider == null) return false;
			ItemStack carried = getCarried();
			setCarried(ItemStack.EMPTY);
			L2ScreenTracker.PACKET_HANDLER.toClientPlayer(new CacheMouseToClient(), sp);
			BackpackMenuProvider.open(sp, provider.withPage(target));
			sp.containerMenu.setCarried(carried);
			return true;
		}
		if (button >= 0 && button < CONSUMABLE_SIZE) {
			if (player.level().isClientSide()) return true;
			if (page != BackpackPage.CONSUMABLE || storage == null) return false;
			if (storage.isLocked(button)) storage.unlock(button);
			else storage.lock(button);
			broadcastChanges();
			return true;
		}
		return false;
	}

	/**
	 * Inactive lock mirror: never drawn, never hit-tested, and a max size of zero keeps
	 * {@code moveItemStackTo}'s merge branch from writing into it.
	 */
	private static class LockSlot extends Slot {

		private LockSlot(SimpleContainer cont, int index, int x, int y) {
			super(cont, index, x, y);
		}

		@Override
		public boolean mayPlace(ItemStack stack) {
			return false;
		}

		@Override
		public boolean mayPickup(Player player) {
			return false;
		}

		@Override
		public boolean isActive() {
			return false;
		}

		@Override
		public int getMaxStackSize() {
			return 0;
		}

	}

}
