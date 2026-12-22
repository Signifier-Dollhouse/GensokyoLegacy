package dev.xkmc.gensokyolegacy.compat.curios;

import dev.xkmc.gensokyolegacy.content.item.backpack.AbstractBackpackItem;
import dev.xkmc.gensokyolegacy.content.item.character.TouhouHatItem;
import dev.xkmc.gensokyolegacy.content.item.character.WingItem;
import dev.xkmc.gensokyolegacy.content.item.talisman.core.TalismanCurioItem;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.fml.ModList;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.SlotResult;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;

public class CuriosManager {

	public static boolean hasItem(LivingEntity le, Item item, boolean checkRender) {
		return CuriosApi.getCuriosInventory(le).resolve()
				.flatMap(e -> e.findFirstCurio(item))
				.map(e -> !checkRender || e.slotContext().visible())
				.orElse(false);
	}

	/**
	 * The pair of wings a wearer has on, whichever of the two slots it is in. Both wing items draw the same
	 * rig, so the draw asks for the stack rather than for a yes/no: which item it is picks the texture.
	 */
	public static Optional<ItemStack> getWings(LivingEntity le, boolean checkRender) {
		ItemStack chest = le.getItemBySlot(EquipmentSlot.CHEST);
		if (chest.getItem() instanceof WingItem) return Optional.of(chest);
		if (ModList.get().isLoaded("curios")) {
			return CuriosApi.getCuriosInventory(le).resolve()
					.flatMap(e -> e.findFirstCurio(s -> s.getItem() instanceof WingItem))
					.filter(e -> !checkRender || e.slotContext().visible())
					.map(SlotResult::stack);
		}
		return Optional.empty();
	}

	/**
	 * The worn backpack, chest slot first, then a visible Curios slot. Tooltips and rendering must
	 * never assign a UUID, so this only reads the stack.
	 */
	public static Optional<ItemStack> getBackpack(LivingEntity le, boolean checkRender) {
		ItemStack chest = le.getItemBySlot(EquipmentSlot.CHEST);
		if (chest.getItem() instanceof AbstractBackpackItem) return Optional.of(chest);
		if (ModList.get().isLoaded("curios")) {
			var ans = new java.util.ArrayList<ItemStack>();
			CuriosApi.getCuriosInventory(le).ifPresent(inv -> {
				for (var e : inv.findCurios(s -> s.getItem() instanceof AbstractBackpackItem)) {
					if (!checkRender || e.slotContext().visible()) ans.add(e.stack());
				}
			});
			return ans.stream().findFirst();
		}
		return Optional.empty();
	}

	public static List<ItemStack> getCurioHats(LivingEntity le) {
		List<ItemStack> ans = new ArrayList<>();
		if (ModList.get().isLoaded("curios")) {
			CuriosApi.getCuriosInventory(le).ifPresent(inv -> {
				var list = inv.findCurios(e -> e.getItem() instanceof TouhouHatItem);
				for (var e : list) {
					ans.add(e.stack());
				}
			});
		}
		return ans;
	}

	/**
	 * Every curio stack matching {@code filter}, across all curio slots. Empty when curios is absent.
	 */
	public static List<ItemStack> findCurios(LivingEntity le, Predicate<ItemStack> filter) {
		List<ItemStack> ans = new ArrayList<>();
		if (ModList.get().isLoaded("curios")) {
			CuriosApi.getCuriosInventory(le)
					.ifPresent(inv -> inv.findCurios(filter).forEach(e -> ans.add(e.stack())));
		}
		return ans;
	}

	public static List<ItemStack> getEquippedTalismans(LivingEntity le) {
		List<ItemStack> ans = new ArrayList<>();
		if (ModList.get().isLoaded("curios")) {
			CuriosApi.getCuriosInventory(le).ifPresent(inv ->
					inv.getStacksHandler("charm").ifPresent(handler -> {
						var stacks = handler.getStacks();
						for (int i = 0; i < stacks.getSlots(); i++) {
							ItemStack curio = stacks.getStackInSlot(i);
							if (curio.getItem() instanceof TalismanCurioItem) {
								ans.add(curio);
							}
						}
					}));
		}
		return ans;
	}

}