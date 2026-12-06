package dev.xkmc.gensokyolegacy.content.block.functional.grill;

import dev.xkmc.gensokyolegacy.init.registrate.GLMeta;
import net.minecraft.core.RegistryAccess;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/**
 * What Mystia charges for one offer on a grill, from the {@code mystia_grill_price} item data map:
 * {@code coins} coins for {@code items} items, so both "one coin for a bundle" and "a price per item"
 * are expressible. Items without an entry are not sold.
 */
public record GrillPrice(int coins, int items) {

	public GrillPrice {
		coins = Math.max(1, coins);
		items = Math.max(1, items);
	}

	@Nullable
	public static GrillPrice of(RegistryAccess access, ItemStack stack) {
		return GLMeta.MYSTIA_GRILL_PRICE.get(access, stack.getItemHolder());
	}

}
