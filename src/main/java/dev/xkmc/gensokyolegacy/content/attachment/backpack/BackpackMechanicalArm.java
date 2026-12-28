package dev.xkmc.gensokyolegacy.content.attachment.backpack;

import dev.xkmc.gensokyolegacy.compat.curios.CuriosManager;
import dev.xkmc.gensokyolegacy.content.item.backpack.AbstractBackpackItem;
import dev.xkmc.gensokyolegacy.content.item.backpack.GLBackpacks;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Mechanical arms on a worn backpack: each installed arm watches hostile mobs targeting the
 * wearer, swings at them on its cadence, and uses the weapon in its reserved open slot.
 *
 * @see "doc/design/item/backpack_upgrades.md"
 */
public final class BackpackMechanicalArm {

	public static final double RANGE = 3.0;
	public static final int MIN_INTERVAL = 20;
	public static final int PHASE_STEP = 5;
	private static final int SHIFT_HOLD = BackpackUpgrades.SIZE;
	private static final int SHIFT_ACTIVE = SHIFT_HOLD * 2;
	private static final int BIT_MASK = (1 << BackpackUpgrades.SIZE) - 1;

	private record HandModifier(Holder<Attribute> attribute, AttributeModifier modifier) {
	}

	private BackpackMechanicalArm() {
	}

	public static int installedMask(ItemStack backpack) {
		return GLBackpacks.getArmState(backpack) & BIT_MASK;
	}

	public static int holdingMask(ItemStack backpack) {
		return (GLBackpacks.getArmState(backpack) >>> SHIFT_HOLD) & BIT_MASK;
	}

	public static int activeMask(ItemStack backpack) {
		return (GLBackpacks.getArmState(backpack) >>> SHIFT_ACTIVE) & BIT_MASK;
	}

	private static int pack(int installed, int holding, int active) {
		return (installed & BIT_MASK) | ((holding & BIT_MASK) << SHIFT_HOLD)
				| ((active & BIT_MASK) << SHIFT_ACTIVE);
	}

	/**
	 * Worn item-tick entry. Shared upgrades drive the masks kept on each handle for rendering;
	 * only the primary worn handle attacks so duplicate aliases do not swing twice.
	 */
	public static void tickWorn(ServerPlayer player, ItemStack backpack) {
		UUID id = GLBackpacks.getUuid(backpack);
		if (id == null || player.server == null) {
			GLBackpacks.clearArmState(backpack);
			return;
		}
		BackpackStorage storage = BackpackStorage.resolve(player.server, id);
		BackpackOpenStorage open = new BackpackOpenStorage(storage);
		int installed = 0;
		List<Integer> arms = new ArrayList<>();
		for (int i = 0; i < BackpackUpgrades.SIZE; i++) {
			if (!storage.rawUpgrade(i).is(GLBackpacks.MECHANICAL_ARM.get())) continue;
			installed |= 1 << i;
			arms.add(i);
		}
		if (installed == 0) {
			GLBackpacks.clearArmState(backpack);
			return;
		}
		LivingEntity target = player.isAlive() ? findTarget(player) : null;
		int active = target == null ? 0 : installed;
		if (target != null && isPrimaryWorn(player, backpack, id)) {
			long time = player.level().getGameTime();
			for (int ordinal = 0; ordinal < arms.size(); ordinal++) {
				int i = arms.get(ordinal);
				int slot = referenceSlot(storage, open, i);
				ItemStack weapon = slot >= 0 ? open.get(slot) : ItemStack.EMPTY;
				int interval = attackInterval(player, weapon);
				if ((time + (long) ordinal * PHASE_STEP) % interval != 0) continue;
				strike(player, storage, open, i, target);
			}
		}
		int holding = 0;
		for (int i : arms) {
			int slot = referenceSlot(storage, open, i);
			if (slot >= 0 && open.hasItem(slot)) holding |= 1 << i;
		}
		GLBackpacks.setArmState(backpack, pack(installed, holding, active));
	}

	private static boolean isPrimaryWorn(ServerPlayer player, ItemStack backpack, UUID id) {
		ItemStack chest = player.getItemBySlot(EquipmentSlot.CHEST);
		if (chest == backpack) return true;
		if (chest.getItem() instanceof AbstractBackpackItem && id.equals(GLBackpacks.getUuid(chest))) return false;
		for (ItemStack stack : CuriosManager.findCurios(player,
				s -> s.getItem() instanceof AbstractBackpackItem && id.equals(GLBackpacks.getUuid(s)))) {
			return stack == backpack;
		}
		return true;
	}

	private static LivingEntity findTarget(ServerPlayer player) {
		double rangeSq = RANGE * RANGE;
		AABB box = player.getBoundingBox().inflate(RANGE);
		LivingEntity best = null;
		double bestDist = rangeSq;
		for (Mob mob : player.level().getEntitiesOfClass(Mob.class, box,
				m -> m.isAlive() && !m.isRemoved() && m.getTarget() == player)) {
			double dist = mob.distanceToSqr(player);
			if (dist > bestDist || !player.hasLineOfSight(mob)) continue;
			best = mob;
			bestDist = dist;
		}
		return best;
	}

	private static int referenceSlot(BackpackStorage storage, BackpackOpenStorage open, int upgradeIndex) {
		int slot = BackpackUpgrades.appointedSlot(upgradeIndex, storage.rawUpgrade(upgradeIndex));
		return slot >= 0 && open.enabled(slot) ? slot : -1;
	}

	private static int attackInterval(ServerPlayer player, ItemStack weapon) {
		ItemStack current = player.getMainHandItem();
		List<HandModifier> currentMods = mainhandModifiers(current);
		List<HandModifier> weaponMods = mainhandModifiers(weapon);
		removeModifiers(player, currentMods);
		addModifiers(player, weaponMods);
		try {
			return Math.max(MIN_INTERVAL, (int) Math.ceil(player.getCurrentItemAttackStrengthDelay()));
		} finally {
			removeModifiers(player, weaponMods);
			addModifiers(player, currentMods);
		}
	}

	private static void strike(ServerPlayer player, BackpackStorage storage, BackpackOpenStorage open,
							   int upgradeIndex, LivingEntity target) {
		int slot = referenceSlot(storage, open, upgradeIndex);
		ItemStack weapon = slot >= 0 ? open.liveStack(slot) : ItemStack.EMPTY;
		ItemStack original = player.getMainHandItem();
		List<HandModifier> originalMods = mainhandModifiers(original);
		List<HandModifier> weaponMods = mainhandModifiers(weapon);
		int savedTicker = player.attackStrengthTicker;
		removeModifiers(player, originalMods);
		addModifiers(player, weaponMods);
		player.setItemSlot(EquipmentSlot.MAINHAND, weapon);
		try {
			player.attackStrengthTicker = (int) Math.ceil(player.getCurrentItemAttackStrengthDelay());
			player.attack(target);
		} finally {
			player.setItemSlot(EquipmentSlot.MAINHAND, original);
			removeModifiers(player, weaponMods);
			addModifiers(player, originalMods);
			player.attackStrengthTicker = savedTicker;
			// the live slot stack is left count 0 when the weapon breaks; replace it cleanly
			if (slot >= 0 && weapon.isEmpty()) open.setItem(slot, ItemStack.EMPTY);
		}
	}

	private static List<HandModifier> mainhandModifiers(ItemStack stack) {
		if (stack.isEmpty()) return List.of();
		List<HandModifier> list = new ArrayList<>();
		stack.forEachModifier(EquipmentSlot.MAINHAND,
				(attribute, modifier) -> list.add(new HandModifier(attribute, modifier)));
		return list;
	}

	private static void removeModifiers(ServerPlayer player, List<HandModifier> modifiers) {
		for (HandModifier entry : modifiers) {
			AttributeInstance instance = player.getAttributes().getInstance(entry.attribute());
			if (instance != null) instance.removeModifier(entry.modifier());
		}
	}

	private static void addModifiers(ServerPlayer player, List<HandModifier> modifiers) {
		for (HandModifier entry : modifiers) {
			AttributeInstance instance = player.getAttributes().getInstance(entry.attribute());
			if (instance == null) continue;
			instance.removeModifier(entry.modifier().id());
			instance.addTransientModifier(entry.modifier());
		}
	}

}
