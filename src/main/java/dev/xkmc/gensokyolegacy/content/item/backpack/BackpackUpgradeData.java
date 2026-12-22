package dev.xkmc.gensokyolegacy.content.item.backpack;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

/**
 * The two nine-slot gadget lists of one handle, carried by the item component and copied into a
 * placed block. Read-only, and the hash is cached because {@code ItemStack} hashing is identity
 * based. The reserved list is the fuel row on the gadget page; shared upgrades live in storage.
 *
 * @see "doc/design/item/nitori_backpack.md"
 */
public final class BackpackUpgradeData {

	public static final int SIZE = 9;
	private static final int LIMIT = 64;
	private static final BackpackUpgradeData EMPTY = new BackpackUpgradeData(List.of(), List.of());

	private final List<ItemStack> active;
	private final List<ItemStack> reserved;
	private int hashCode;

	public BackpackUpgradeData(List<ItemStack> active, List<ItemStack> reserved) {
		this.active = normalize(active);
		this.reserved = normalize(reserved);
	}

	public static final Codec<BackpackUpgradeData> CODEC = RecordCodecBuilder.create(i -> i.group(
			ItemStack.OPTIONAL_CODEC.listOf().fieldOf("active").forGetter(BackpackUpgradeData::active),
			ItemStack.OPTIONAL_CODEC.listOf().optionalFieldOf("reserved", List.of())
					.forGetter(BackpackUpgradeData::reserved)
	).apply(i, BackpackUpgradeData::new));

	public static final StreamCodec<RegistryFriendlyByteBuf, BackpackUpgradeData> STREAM =
			StreamCodec.composite(
					ItemStack.OPTIONAL_LIST_STREAM_CODEC, BackpackUpgradeData::active,
					ItemStack.OPTIONAL_LIST_STREAM_CODEC, BackpackUpgradeData::reserved,
					BackpackUpgradeData::new);

	public static BackpackUpgradeData empty() {
		return EMPTY;
	}

	public static ArrayList<ItemStack> blank() {
		ArrayList<ItemStack> ans = new ArrayList<>(SIZE);
		for (int i = 0; i < SIZE; i++) ans.add(ItemStack.EMPTY);
		return ans;
	}

	/**
	 * Read-only: a caller that needs to change a stack must copy it first.
	 */
	public List<ItemStack> active() {
		return active;
	}

	public List<ItemStack> reserved() {
		return reserved;
	}

	public boolean isEmpty() {
		for (ItemStack stack : active) {
			if (!stack.isEmpty()) return false;
		}
		for (ItemStack stack : reserved) {
			if (!stack.isEmpty()) return false;
		}
		return true;
	}

	/**
	 * Lazily cached: the value never changes after construction, so one computation is enough.
	 */
	@Override
	public int hashCode() {
		int h = hashCode;
		if (h == 0) {
			h = 31 + active.hashCode();
			h = 31 * h + reserved.hashCode();
			hashCode = h == 0 ? 1 : h;
		}
		return hashCode;
	}

	@Override
	public boolean equals(Object obj) {
		if (this == obj) return true;
		if (obj instanceof BackpackUpgradeData other && hashCode() == other.hashCode()) {
			return active.equals(other.active) && reserved.equals(other.reserved);
		}
		return false;
	}

	private static List<ItemStack> normalize(List<ItemStack> list) {
		ArrayList<ItemStack> ans = blank();
		for (int i = 0; list != null && i < Math.min(SIZE, list.size()); i++) {
			ans.set(i, capped(list.get(i)));
		}
		return List.copyOf(ans);
	}

	private static ItemStack capped(ItemStack stack) {
		if (stack == null || stack.isEmpty()) return ItemStack.EMPTY;
		ItemStack ans = stack.copy();
		ans.limitSize(LIMIT);
		return ans;
	}

}
