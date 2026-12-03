package dev.xkmc.gensokyolegacy.content.item.tool;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.item.FishingRodItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * A fishing rod that only ever pulls up fish, and bites in half the time.
 *
 * @see "doc/design/item/mystia_fishing_rod.md"
 */
public class MystiaFishingRodItem extends FishingRodItem {

	private static final String FAST_BITE = "gensokyolegacy:mystia_fast_bite";
	private static final int FAST_BITE_TICKS = 1;

	public MystiaFishingRodItem(Item.Properties properties) {
		super(properties);
	}

	@Override
	public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
		boolean casting = player.fishing == null;
		InteractionResultHolder<ItemStack> result = super.use(level, player, hand);
		if (casting && player.fishing != null) {
			player.fishing.getPersistentData().putInt(FAST_BITE, FAST_BITE_TICKS);
		}
		return result;
	}

	/**
	 * Extra ticks a hook cast by this rod loses per tick while it still has a long wait, or 0 for a
	 * hook from any other rod.
	 */
	public static int fastBiteTicks(FishingHook hook) {
		return hook.getPersistentData().getInt(FAST_BITE);
	}

}
