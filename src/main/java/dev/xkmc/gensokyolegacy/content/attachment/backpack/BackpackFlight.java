package dev.xkmc.gensokyolegacy.content.attachment.backpack;

import dev.xkmc.gensokyolegacy.compat.curios.CuriosManager;
import dev.xkmc.gensokyolegacy.content.item.backpack.AbstractBackpackItem;
import dev.xkmc.gensokyolegacy.content.item.backpack.GLBackpacks;
import dev.xkmc.gensokyolegacy.init.registrate.GLItems;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

/**
 * Reads the iron dragonfly out of a worn backpack's upgrade page. The flight itself is an item attribute
 * modifier on that stack, supplied by {@link AbstractBackpackItem} to both equipment and Curios slots.
 *
 * @see "doc/design/item/nitori_backpack.md"
 */
public final class BackpackFlight {

	private BackpackFlight() {
	}

	/**
	 * Either worn slot counts. The render layer uses the same read on the client.
	 */
	public static boolean hasDragonfly(LivingEntity entity) {
		ItemStack chest = entity.getItemBySlot(EquipmentSlot.CHEST);
		if (hasUpgrade(chest)) return true;
		for (ItemStack stack : CuriosManager.findCurios(entity, s -> s.getItem() instanceof AbstractBackpackItem)) {
			if (hasUpgrade(stack)) return true;
		}
		return false;
	}

	public static boolean hasUpgrade(ItemStack backpack) {
		for (ItemStack stack : GLBackpacks.getUpgrades(backpack).active()) {
			if (stack.is(GLItems.IRON_DRAGONFLY.get())) return true;
		}
		return false;
	}

}
