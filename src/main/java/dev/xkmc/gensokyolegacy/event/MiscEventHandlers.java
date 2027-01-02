package dev.xkmc.gensokyolegacy.event;

import dev.xkmc.danmakuapi.api.DanmakuDamageEvent;
import dev.xkmc.danmakuapi.content.entity.ItemBulletEntity;
import dev.xkmc.gensokyolegacy.content.attachment.misc.FrogGodCapability;
import dev.xkmc.gensokyolegacy.content.attachment.storage.PendingItemStorage;
import dev.xkmc.gensokyolegacy.content.entity.characters.rumia.RumiaEntity;
import dev.xkmc.gensokyolegacy.content.entity.foundation.IDimensionBoundEntity;
import dev.xkmc.gensokyolegacy.content.entity.misc.CoinDanmakuBulletEntity;
import dev.xkmc.gensokyolegacy.content.entity.misc.IronDaggerBulletEntity;
import dev.xkmc.gensokyolegacy.content.item.character.TouhouHatItem;
import dev.xkmc.gensokyolegacy.content.item.hakkero.HakkeroMenu;
import dev.xkmc.gensokyolegacy.content.item.tool.CatBell;
import dev.xkmc.gensokyolegacy.content.rpg.trigger.KillTrigger;
import dev.xkmc.gensokyolegacy.init.GensokyoLegacy;
import dev.xkmc.gensokyolegacy.init.data.GLDamageTypes;
import dev.xkmc.gensokyolegacy.init.registrate.GLItems;
import dev.xkmc.gensokyolegacy.init.registrate.GLMeta;
import dev.xkmc.gensokyolegacy.init.registrate.block.GLDecoBlocks;
import dev.xkmc.gensokyolegacy.init.registrate.block.GLFurniture;
import dev.xkmc.gensokyolegacy.init.registrate.block.GLNaturalBlocks;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.animal.Cat;
import net.minecraft.world.entity.animal.frog.Frog;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityTravelToDimensionEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.living.ShieldBlockEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.furnace.FurnaceFuelBurnTimeEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

@EventBusSubscriber(modid = GensokyoLegacy.MODID)
public class MiscEventHandlers {

	/**
	 * The 1.20.1 stand-in for the 1.21 {@code furnace_fuels} data map.
	 */
	@SubscribeEvent
	public static void onFuel(FurnaceFuelBurnTimeEvent event) {
		Item item = event.getItemStack().getItem();
		int burn = fuelBurnTime(item);
		if (burn > 0) event.setBurnTime(burn);
	}

	private static int fuelBurnTime(Item item) {
		if (item == GLItems.MAGIC_BOOK.get()) return 40000;
		if (item == GLDecoBlocks.STURDY_TEDDY_BEAR.get().asItem()
				|| item == GLDecoBlocks.GLASS.get().asItem()
				|| item == GLDecoBlocks.SHOJI_FRAME.get().asItem()
				|| item == GLDecoBlocks.PAPER_SLIDING_DOOR.get().asItem()
				|| item == GLDecoBlocks.SCROLL_EMPTY.get().asItem()
				|| item == GLDecoBlocks.SCROLL_CLOUD.get().asItem()
				|| item == GLDecoBlocks.SCROLL_BISHAMONTEN.get().asItem()
				|| item == GLDecoBlocks.SCROLL_SUN.get().asItem()
				|| item == GLDecoBlocks.SCROLL_TEMPLE.get().asItem()
				|| item == GLDecoBlocks.SCROLL_TEXT.get().asItem()
				|| item == GLDecoBlocks.SCROLL_PILE.get().asItem()
				|| item == GLDecoBlocks.GREEN_SCROLL_PILE.get().asItem()
				|| item == GLFurniture.PAPER_LANTERN.get().asItem())
			return 100;
		if (item == GLDecoBlocks.GLASS_PANE.get().asItem()
				|| item == GLDecoBlocks.SHOJI_FRAME_PANE.get().asItem())
			return 25;
		if (item == GLDecoBlocks.SCARLET_CHAIR.get().asItem())
			return 400;
		if (item == GLDecoBlocks.CUSHION.get().asItem())
			return 50;
		for (DyeColor col : DyeColor.values()) {
			if (item == BuiltInRegistries.ITEM.get(GensokyoLegacy.loc(col.getName() + "_cushion")))
				return 50;
		}
		for (var e : GLDecoBlocks.WoodType.values()) {
			if (item == e.wall.get().asItem()) return 150;
			if (item == e.largeTable.get().asItem() || item == e.largeChair.get().asItem()
					|| item == e.stool.get().asItem() || item == e.door.get().asItem())
				return 300;
		}
		if (item == GLDecoBlocks.LOCUST_PLAQUE.get().asItem()
				|| item == GLFurniture.SHELF.get().asItem()
				|| item == GLFurniture.DRAWER_CABINET.get().asItem()
				|| item == GLFurniture.DOOR_CABINET.get().asItem()
				|| item == GLFurniture.TEA_TABLE.get().asItem()
				|| item == GLFurniture.BOOK_SHELF.get().asItem()
				|| item == GLFurniture.CRATE.get().asItem()
				|| item == GLFurniture.FLAGPOLE.get().asItem()
				|| item == GLFurniture.MAGIC_TABLE.get().asItem()
				|| item == GLFurniture.SEWING_MACHINE.get().asItem()
				|| item == GLFurniture.DONATION_BOX.get().asItem()
				|| item == GLFurniture.MYOUREN_DONATION_BOX.get().asItem()
				|| item == GLFurniture.RED_LANTERN.get().asItem()
				|| item == GLFurniture.WHITE_LANTERN.get().asItem()
				|| item == GLFurniture.LETTERED_RED_LANTERN.get().asItem()
				|| item == GLFurniture.LETTERED_WHITE_LANTERN.get().asItem()
				|| item == GLFurniture.GREEN_FRAME_LANTERN.get().asItem())
			return 300;
		if (item == GLNaturalBlocks.LOCUST_WALL.get().asItem())
			return 150;
		return 0;
	}

	/** Hakkero, Shelf storage*/
	@SubscribeEvent
	public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
		if (event.phase != TickEvent.Phase.END) return;
		if (!(event.player instanceof ServerPlayer sp)) return;
		if (sp.containerMenu instanceof HakkeroMenu furnace) furnace.tick();
		if (sp.tickCount % 20 != 0) return;
		var storage = PendingItemStorage.get(sp.serverLevel());
		if (!storage.hasPending(sp.getUUID())) return;
		if (storage.deliver(sp) && !storage.hasPending(sp.getUUID()))
			sp.sendSystemMessage(PendingItemStorage.RETURN_MSG);
	}

	/** Koishi, Rumia*/
	@SubscribeEvent
	public static void onShieldBlock(ShieldBlockEvent event) {
		if (event.getDamageSource().is(GLDamageTypes.KOISHI)) {
			if (event.getEntity() instanceof Player player) {
				GLMeta.KOISHI_ATTACK.type().getOrCreate(player).onBlock(player);
			}
		}
		if (event.getDamageSource().getDirectEntity() instanceof RumiaEntity rumia) {
			rumia.state.onBlocked();
		}
	}

	/** Frog sync */
	@SubscribeEvent
	public static void startTracking(PlayerEvent.StartTracking event) {
		if (event.getTarget() instanceof Frog frog) {
			FrogGodCapability.startTracking(frog, event.getEntity());
		}
	}

	/** Hat danmaku effects */
	@SubscribeEvent
	public static void onDanmakuDamageType(DanmakuDamageEvent event) {
		var le = event.getUser();
		for (ItemStack stack : TouhouHatItem.getEquippedHats(le)) {
			if (stack.getItem() instanceof TouhouHatItem hat) {
				event.setSource(hat.modifyDamageType(stack, le, event.getBullet(), event.getSource()));
			}
		}
	}

	/** Physical danmaku: same as danmaku, but without the magic tag. */
	@SubscribeEvent(priority = EventPriority.HIGH)
	public static void onPhysicalDanmakuDamage(DanmakuDamageEvent event) {
		var bullet = event.getBullet();
		boolean physical = bullet instanceof IronDaggerBulletEntity
				|| bullet instanceof CoinDanmakuBulletEntity
				|| (bullet instanceof ItemBulletEntity item && item.getItem().is(GLItems.MECHA_BULLET.get()));
		if (physical) event.setSource(GLDamageTypes.physicalDanmaku(bullet));
	}

	/** Cat bell */
	@SubscribeEvent
	public static void onLivingTick(LivingEvent.LivingTickEvent event) {
		if (event.getEntity() instanceof Cat cat && cat.level() instanceof ServerLevel) {
			if (cat.isPassenger() && cat.getVehicle() instanceof ServerPlayer player) {
				if (cat.getTags().contains("CatBell")) {
					if (player.getXRot() < -45) {
						cat.unRide();
						GensokyoLegacy.HANDLER.toClientPlayer(new CatBell.MountToClient(cat.getId(), player.getId(), false), player);
					}
				}
			}
		}
	}

	/** IDimensionBoundEntity */
	@SubscribeEvent
	public static void onTravelToDimension(EntityTravelToDimensionEvent event) {
		if (event.getEntity() instanceof IDimensionBoundEntity) {
			event.setCanceled(true);
		}
	}

	/** Cat bell */
	@SubscribeEvent
	public static void onLivingInteraction(PlayerInteractEvent.EntityInteract event) {
		if (event.getTarget() instanceof Cat cat && GLItems.CAT_BELL.isIn(event.getItemStack())) {
			event.setCancellationResult(GLItems.CAT_BELL.get().interactLivingEntity(event.getItemStack(), event.getEntity(), cat, event.getHand()));
			event.setCanceled(true);
		}
	}

	/** Quest */
	@SubscribeEvent(priority = EventPriority.LOWEST)
	public static void triggerDeath(LivingDeathEvent event) {
		if (event.getEntity().getKillCredit() instanceof ServerPlayer sp) {
			GLMeta.QUEST.type().getOrCreate(sp).dispatch(sp, new KillTrigger(sp, event.getEntity()));
		}
	}

}
