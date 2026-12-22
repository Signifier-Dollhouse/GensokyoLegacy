package dev.xkmc.gensokyolegacy.content.item.backpack;

import dev.xkmc.gensokyolegacy.init.GensokyoLegacy;
import dev.xkmc.l2core.init.reg.simple.DCReg;
import dev.xkmc.l2core.init.reg.simple.DCVal;
import dev.xkmc.l2menustacker.screen.source.PlayerSlot;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

/**
 * The UUID component and the content rules shared by the item, the handler and the menus.
 */
public class GLBackpacks {

	private static final DCReg DC = DCReg.of(GensokyoLegacy.REG);

	public static final DCVal<UUID> DC_BACKPACK_ID = DC.uuid("backpack_id");
	public static final DCVal<BackpackUpgradeData> DC_BACKPACK_UPGRADES =
			DC.reg("backpack_upgrades", BackpackUpgradeData.CODEC, BackpackUpgradeData.STREAM, false);
	public static final DCVal<Long> DC_FLIGHT_POWER = DC.longVal("flight_power");
	public static final DCVal<Long> DC_AIR_UNITS = DC.longVal("air_units");
	public static final DCVal<Integer> DC_HOSE_TANK = DC.intVal("hose_tank");

	public static void register() {
	}

	/**
	 * Server side only; tooltips and client code must never assign a UUID.
	 */
	public static UUID ensureUuid(ItemStack stack) {
		UUID id = DC_BACKPACK_ID.get(stack);
		if (id == null) {
			id = UUID.randomUUID();
			DC_BACKPACK_ID.set(stack, id);
		}
		return id;
	}

	@Nullable
	public static UUID getUuid(ItemStack stack) {
		return DC_BACKPACK_ID.get(stack);
	}

	/**
	 * Gadget upgrade rows travel with the handle, not with the shared storage: two stacks on one
	 * UUID keep their own gadget rows. Removing the component when both lists are empty keeps dropped
	 * backpacks clean.
	 */
	public static BackpackUpgradeData getUpgrades(ItemStack stack) {
		BackpackUpgradeData ans = DC_BACKPACK_UPGRADES.get(stack);
		return ans == null ? BackpackUpgradeData.empty() : ans;
	}

	public static void setUpgrades(ItemStack stack, BackpackUpgradeData data) {
		if (data.isEmpty()) stack.remove(DC_BACKPACK_UPGRADES.get());
		else DC_BACKPACK_UPGRADES.set(stack, data);
	}

	/**
	 * Remaining iron dragonfly flight ticks. A component rather than saved data so the stack itself can
	 * gate its own flight attribute modifier; zero has no component at all.
	 */
	public static long getPower(ItemStack stack) {
		Long val = DC_FLIGHT_POWER.get(stack);
		return val == null ? 0 : val;
	}

	public static void setPower(ItemStack stack, long val) {
		if (val <= 0) stack.remove(DC_FLIGHT_POWER.get());
		else DC_FLIGHT_POWER.set(stack, val);
	}

	/**
	 * Air tank charge, kept on the handle so two worn aliases cannot refill the same reserve twice.
	 */
	public static long getAir(ItemStack stack) {
		Long val = DC_AIR_UNITS.get(stack);
		return val == null ? 0 : val;
	}

	public static void setAir(ItemStack stack, long val) {
		if (val <= 0) stack.remove(DC_AIR_UNITS.get());
		else DC_AIR_UNITS.set(stack, val);
	}

	/**
	 * The tank a hose last used, so it keeps emptying the same fluid when more than one is carried.
	 */
	public static int getHoseTank(ItemStack stack) {
		Integer val = DC_HOSE_TANK.get(stack);
		return val == null ? -1 : val;
	}

	public static void setHoseTank(ItemStack stack, int val) {
		if (val < 0) stack.remove(DC_HOSE_TANK.get());
		else DC_HOSE_TANK.set(stack, val);
	}

	public static ItemStack copyIdentity(ItemStack stack, @Nullable UUID id, String name) {
		if (id != null) DC_BACKPACK_ID.set(stack, id);
		if (!name.isEmpty()) stack.set(DataComponents.CUSTOM_NAME, Component.literal(name));
		return stack;
	}

	public static boolean isValidContent(ItemStack stack) {
		return !stack.isEmpty() && !(stack.getItem() instanceof BackpackItem)
				&& stack.getItem().canFitInsideContainerItems();
	}

	public static boolean isConsumable(ItemStack stack) {
		return isValidContent(stack) && stack.getMaxStackSize() > 1;
	}

	@Nullable
	public static PlayerSlot<?> handSlot(ServerPlayer sp, InteractionHand hand) {
		ItemStack held = sp.getItemInHand(hand);
		if (hand == InteractionHand.OFF_HAND) {
			return sp.getInventory().offhand.getFirst() == held
					? PlayerSlot.ofInventory(sp.getInventory().getContainerSize() - 1) : null;
		}
		for (int i = 0; i < 9; i++) {
			if (sp.getInventory().items.get(i) == held) return PlayerSlot.ofInventory(i);
		}
		return null;
	}

}
