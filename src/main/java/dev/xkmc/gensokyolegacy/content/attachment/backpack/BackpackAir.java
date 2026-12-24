package dev.xkmc.gensokyolegacy.content.attachment.backpack;

import dev.xkmc.gensokyolegacy.content.item.backpack.GLBackpacks;
import dev.xkmc.gensokyolegacy.init.data.GLModConfig;
import dev.xkmc.gensokyolegacy.init.registrate.GLItems;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

import java.util.UUID;

/**
 * Air tank: a worn backpack recharges one unit per tick out of water and spends one unit to add one
 * air tick while its wearer is drowning. The charge travels with the handle, like flight power.
 *
 * @see "doc/design/item/backpack_upgrades.md"
 */
public final class BackpackAir {

	private BackpackAir() {
	}

	public static boolean hasUpgrade(BackpackStorage storage) {
		return BackpackUpgrades.count(storage, GLItems.AIR_TANK.get()) > 0;
	}

	public static void tickWorn(ServerPlayer player, ItemStack backpack) {
		UUID id = GLBackpacks.getUuid(backpack);
		if (id == null || player.server == null) return;
		BackpackStorage storage = BackpackStorage.resolve(player.server, id);
		if (!hasUpgrade(storage)) return;
		long units = GLBackpacks.getAir(backpack);
		long cap = GLModConfig.SERVER.airTankCapacity.get();
		if (player.isInWater()) {
			if (units > 0 && player.getAirSupply() < player.getMaxAirSupply()) {
				player.setAirSupply(Math.min(player.getMaxAirSupply(), player.getAirSupply() + 1));
				GLBackpacks.setAir(backpack, units - 1);
			}
		} else if (units < cap) {
			GLBackpacks.setAir(backpack, units + 1);
		}
	}

}
