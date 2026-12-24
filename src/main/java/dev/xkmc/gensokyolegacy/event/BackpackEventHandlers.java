package dev.xkmc.gensokyolegacy.event;

import dev.xkmc.gensokyolegacy.content.attachment.backpack.BackpackAccess;
import dev.xkmc.gensokyolegacy.content.attachment.backpack.BackpackFlight;
import dev.xkmc.gensokyolegacy.init.GensokyoLegacy;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ProjectileWeaponItem;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingGetProjectileEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

/**
 * Enforces dragonfly flight on the server and fills a projectile weapon from the worn backpack's
 * open storage when the inventory has no ammo. Only the server acts: the client learns the use from
 * the synced using-item flag.
 *
 * @see "doc/design/item/nitori_backpack.md"
 */
@EventBusSubscriber(modid = GensokyoLegacy.MODID)
public class BackpackEventHandlers {

	@SubscribeEvent
	public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
		if (event.phase != TickEvent.Phase.END) return;
		if (event.player instanceof ServerPlayer sp) BackpackFlight.tickPlayer(sp);
	}

	@SubscribeEvent
	public static void onGetProjectile(LivingGetProjectileEvent event) {
		if (!event.getProjectileItemStack().isEmpty()) return;
		if (!(event.getEntity() instanceof ServerPlayer sp)) return;
		ItemStack weapon = event.getProjectileWeaponItemStack();
		if (!(weapon.getItem() instanceof ProjectileWeaponItem item)) return;
		ItemStack ammo = BackpackAccess.findSupply(sp, item.getAllSupportedProjectiles());
		if (!ammo.isEmpty()) event.setProjectileItemStack(ammo);
	}

}
