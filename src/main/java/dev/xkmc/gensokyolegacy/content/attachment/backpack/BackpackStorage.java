package dev.xkmc.gensokyolegacy.content.attachment.backpack;

import dev.xkmc.gensokyolegacy.content.item.backpack.GLBackpacks;
import dev.xkmc.gensokyolegacy.init.GensokyoLegacy;
import dev.xkmc.l2serial.serialization.codec.TagCodec;
import dev.xkmc.l2serial.serialization.marker.OnInject;
import dev.xkmc.l2serial.serialization.marker.SerialClass;
import dev.xkmc.l2serial.serialization.marker.SerialField;
import net.minecraft.Util;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.storage.LevelResource;
import net.neoforged.neoforge.fluids.FluidStack;
import org.jetbrains.annotations.Nullable;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * One saved data file per backpack UUID at {@code world/data/nitori_backpack/<uuid>.dat}. The item
 * and the placed block both resolve the same object through the UUID on the handle.
 *
 * @see "doc/design/item/nitori_backpack.md"
 */
@SerialClass
public class BackpackStorage extends SavedData {

	public static final int TANK_SLOTS = BackpackSection.UPGRADE.size;

	private static final SavedData.Factory<BackpackStorage> FACTORY =
			new SavedData.Factory<>(BackpackStorage::new, BackpackStorage::new);

	private static final long ACCESS_INTERVAL = 24000L;

	private static MinecraftServer folderServer;

	@SerialField
	ArrayList<ItemStack> open = filled(BackpackSection.OPEN);
	@SerialField
	ArrayList<ItemStack> secured = filled(BackpackSection.SECURED);
	@SerialField
	ArrayList<ItemStack> doll = filled(BackpackSection.DOLL);
	@SerialField
	ArrayList<ItemStack> consumable = filled(BackpackSection.CONSUMABLE);
	@SerialField
	ArrayList<ItemStack> locks = filled(BackpackSection.CONSUMABLE);
	// Shared upgrades and their tanks: unlike gadgets these live with the contents, so every handle sees them.
	@SerialField
	ArrayList<ItemStack> upgrades = filled(BackpackSection.UPGRADE);
	@SerialField
	ArrayList<FluidStack> tanks = filledFluids();
	// A lock target survives emptying, so the tank keeps accepting only that fluid.
	@SerialField
	ArrayList<FluidStack> tankLocks = filledFluids();
	@SerialField
	UUID owner = Util.NIL_UUID;
	@SerialField
	String ownerName = "";
	@SerialField
	long lastAccess;

	public BackpackStorage() {
	}

	private BackpackStorage(CompoundTag tag, HolderLookup.Provider pvd) {
		new TagCodec(pvd).fromTag(tag, BackpackStorage.class, this);
	}

	@OnInject
	public void onInject() {
		open = normalize(open, BackpackSection.OPEN.size);
		secured = normalize(secured, BackpackSection.SECURED.size);
		doll = normalize(doll, BackpackSection.DOLL.size);
		consumable = normalize(consumable, BackpackSection.CONSUMABLE.size);
		locks = normalize(locks, BackpackSection.CONSUMABLE.size);
		upgrades = normalize(upgrades, BackpackSection.UPGRADE.size);
		tanks = normalizeTanks(tanks);
		tankLocks = normalizeTanks(tankLocks);
		for (int i = 0; i < tankLocks.size(); i++) {
			FluidStack lock = tankLocks.get(i);
			if (!lock.isEmpty()) tankLocks.set(i, lock.copyWithAmount(1));
		}
		for (int i = 0; i < locks.size(); i++) {
			ItemStack stack = locks.get(i);
			if (!stack.isEmpty()) locks.set(i, stack.copyWithCount(1));
		}
		if (owner == null) owner = Util.NIL_UUID;
		if (ownerName == null) ownerName = "";
	}

	private static ArrayList<ItemStack> filled(BackpackSection section) {
		return filled(section.size);
	}

	private static ArrayList<ItemStack> filled(int size) {
		ArrayList<ItemStack> ans = new ArrayList<>(size);
		for (int i = 0; i < size; i++) ans.add(ItemStack.EMPTY);
		return ans;
	}

	private static ArrayList<ItemStack> normalize(@Nullable ArrayList<ItemStack> data, int size) {
		ArrayList<ItemStack> ans = filled(size);
		if (data == null) return ans;
		for (int i = 0; i < Math.min(size, data.size()); i++) {
			ItemStack stack = data.get(i);
			if (stack != null) ans.set(i, stack);
		}
		return ans;
	}

	private static ArrayList<FluidStack> filledFluids() {
		ArrayList<FluidStack> ans = new ArrayList<>(BackpackSection.UPGRADE.size);
		for (int i = 0; i < BackpackSection.UPGRADE.size; i++) ans.add(FluidStack.EMPTY);
		return ans;
	}

	private static ArrayList<FluidStack> normalizeTanks(@Nullable ArrayList<FluidStack> data) {
		ArrayList<FluidStack> ans = filledFluids();
		if (data == null) return ans;
		for (int i = 0; i < Math.min(ans.size(), data.size()); i++) {
			FluidStack stack = data.get(i);
			if (stack != null && !stack.isEmpty()) ans.set(i, stack);
		}
		return ans;
	}

	private ArrayList<ItemStack> list(BackpackSection section) {
		return switch (section) {
			case OPEN -> open;
			case SECURED -> secured;
			case DOLL -> doll;
			case CONSUMABLE -> consumable;
			// Upgrade slots belong to one item or placed block, never to the shared storage.
			case UPGRADE -> throw new IllegalArgumentException("upgrade slots are item-backed");
		};
	}

	public ItemStack get(BackpackSection section, int index) {
		ArrayList<ItemStack> list = list(section);
		return index >= 0 && index < list.size() ? list.get(index) : ItemStack.EMPTY;
	}

	public void set(BackpackSection section, int index, ItemStack stack) {
		ArrayList<ItemStack> list = list(section);
		if (index < 0 || index >= list.size()) return;
		list.set(index, stack == null ? ItemStack.EMPTY : stack);
		setDirty();
	}

	public List<ItemStack> getUpgrades() {
		return upgrades;
	}

	public ItemStack getUpgrade(int index) {
		return index >= 0 && index < upgrades.size() ? upgrades.get(index) : ItemStack.EMPTY;
	}

	public void setUpgrade(int index, ItemStack stack) {
		if (index < 0 || index >= upgrades.size()) return;
		upgrades.set(index, stack == null || stack.isEmpty() ? ItemStack.EMPTY : stack);
		setDirty();
	}

	public FluidStack getTank(int index) {
		return index >= 0 && index < tanks.size() ? tanks.get(index) : FluidStack.EMPTY;
	}

	public FluidStack getTankLock(int index) {
		return index >= 0 && index < tankLocks.size() ? tankLocks.get(index) : FluidStack.EMPTY;
	}

	public void setTankLock(int index, FluidStack stack) {
		if (index < 0 || index >= tankLocks.size()) return;
		tankLocks.set(index, stack == null || stack.isEmpty()
				? FluidStack.EMPTY : stack.copyWithAmount(1));
		setDirty();
	}

	public void setTank(int index, FluidStack stack) {
		if (index < 0 || index >= tanks.size()) return;
		tanks.set(index, stack == null || stack.isEmpty() ? FluidStack.EMPTY : stack);
		setDirty();
	}

	/**
	 * Inserts stackable-content into open storage, merging first then filling empty slots.
	 * Returns the remainder without mutating the input stack.
	 */
	public ItemStack insertOpen(ItemStack stack) {
		return insertOpen(stack, false);
	}

	public ItemStack insertOpen(ItemStack stack, boolean stackAll) {
		if (!GLBackpacks.isValidContent(stack)) return stack;
		ItemStack remain = stack.copy();
		int limit = stackAll ? 64 : Math.min(64, remain.getMaxStackSize());
		for (int i = 0; i < open.size() && !remain.isEmpty(); i++) {
			ItemStack cur = open.get(i);
			if (cur.isEmpty()) {
				int n = Math.min(limit, remain.getCount());
				open.set(i, remain.copyWithCount(n));
				remain.shrink(n);
				setDirty();
			} else if (ItemStack.isSameItemSameComponents(cur, remain)) {
				int room = limit - cur.getCount();
				if (room <= 0) continue;
				int n = Math.min(room, remain.getCount());
				open.set(i, cur.copyWithCount(cur.getCount() + n));
				remain.shrink(n);
				setDirty();
			}
		}
		return remain;
	}

	public ItemStack getLock(int index) {
		return index >= 0 && index < locks.size() ? locks.get(index) : ItemStack.EMPTY;
	}

	public void setLock(int index, ItemStack stack) {
		if (index < 0 || index >= locks.size()) return;
		locks.set(index, stack == null ? ItemStack.EMPTY : stack);
		setDirty();
	}

	public boolean isLocked(int index) {
		return !getLock(index).isEmpty();
	}

	/**
	 * Reserve the slot for the item currently in it. Locking an empty slot is refused.
	 */
	public void lock(int index) {
		ItemStack stack = get(BackpackSection.CONSUMABLE, index);
		if (stack.isEmpty()) return;
		setLock(index, stack.copyWithCount(1));
	}

	public void unlock(int index) {
		if (!isLocked(index)) return;
		setLock(index, ItemStack.EMPTY);
	}

	public UUID getOwner() {
		return owner;
	}

	public String getOwnerName() {
		return ownerName;
	}

	/**
	 * The first player to open the backpack owns the entry; later players never transfer it.
	 */
	public void onOpen(Player player) {
		if (!owner.equals(Util.NIL_UUID)) return;
		owner = player.getUUID();
		ownerName = player.getGameProfile().getName();
		setDirty();
	}

	private void touchAccess(long now) {
		if (lastAccess != 0 && now - lastAccess < ACCESS_INTERVAL) return;
		lastAccess = now;
		setDirty();
	}

	public static String name(UUID id) {
		return "nitori_backpack/" + id;
	}

	public static BackpackStorage resolve(MinecraftServer server, UUID id) {
		ensureFolder(server);
		BackpackStorage ans = server.overworld().getDataStorage().computeIfAbsent(FACTORY, name(id));
		ans.touchAccess(server.overworld().getGameTime());
		return ans;
	}

	/**
	 * Written for a future orphan prune; v1 never calls it.
	 */
	public static void delete(MinecraftServer server, UUID id) {
		server.overworld().getDataStorage().set(name(id), null);
		try {
			Files.deleteIfExists(folder(server).resolve(id + ".dat"));
		} catch (IOException e) {
			GensokyoLegacy.LOGGER.error("Could not delete backpack storage {}", id, e);
		}
	}

	private static Path folder(MinecraftServer server) {
		return server.getWorldPath(LevelResource.ROOT).resolve("data/nitori_backpack");
	}

	/**
	 * {@code atomicWrite} creates its temp file inside the folder, so the folder must exist first.
	 */
	private static void ensureFolder(MinecraftServer server) {
		if (server == folderServer) return;
		try {
			Files.createDirectories(folder(server));
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
		folderServer = server;
	}

	@Override
	public CompoundTag save(CompoundTag tag, HolderLookup.Provider pvd) {
		new TagCodec(pvd).toTag(tag, BackpackStorage.class, this);
		return tag;
	}

}
