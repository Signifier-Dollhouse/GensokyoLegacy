package dev.xkmc.gensokyolegacy.event;

import dev.xkmc.gensokyolegacy.content.attachment.backpack.BackpackAccess;
import dev.xkmc.gensokyolegacy.init.GensokyoLegacy;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ProjectileWeaponItem;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingGetProjectileEvent;

/**
 * Fills a projectile weapon from the carried backpack's consumable section when the inventory has
 * no ammo. Only the server acts: the client learns the use from the synced using-item flag.
 *
 * @see "doc/design/item/nitori_backpack.md"
 */
@EventBusSubscriber(modid = GensokyoLegacy.MODID)
public class BackpackEventHandlers {

	@SubscribeEvent
	public static void onGetProjectile(LivingGetProjectileEvent event) {
		if (!event.getProjectileItemStack().isEmpty()) return;
		if (!(event.getEntity() instanceof ServerPlayer sp)) return;
		ItemStack weapon = event.getProjectileWeaponItemStack();
		if (!(weapon.getItem() instanceof ProjectileWeaponItem item)) return;
		ItemStack ammo = BackpackAccess.findConsumable(sp, item.getAllSupportedProjectiles(weapon));
		if (!ammo.isEmpty()) event.setProjectileItemStack(ammo);
	}

}
