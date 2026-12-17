package dev.xkmc.gensokyolegacy.content.block.functional.sewing.recipe;

import dev.xkmc.gensokyolegacy.content.block.functional.sewing.SewingInv;
import dev.xkmc.gensokyolegacy.content.entity.dolls.BaseDollEntity;
import dev.xkmc.gensokyolegacy.content.entity.foundation.DamageRefactorEntity.CombatData;
import dev.xkmc.gensokyolegacy.content.item.doll.DollItem;
import dev.xkmc.gensokyolegacy.content.item.doll.DollItemData;
import dev.xkmc.gensokyolegacy.init.registrate.GLItems;
import dev.xkmc.gensokyolegacy.init.registrate.GLRecipes;
import dev.xkmc.l2serial.serialization.marker.SerialClass;
import net.minecraft.core.HolderLookup;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * Repairs a damaged doll in the grid for one mystical thread per quarter of missing health, at most four.
 *
 * @see "doc/design/item/sewing_machine.md"
 */
@SerialClass
public class DollRepairRecipe extends AbstractShapelessSewingRecipe<DollRepairRecipe> {

	public DollRepairRecipe() {
		super(GLRecipes.DOLL_REPAIR.get());
	}

	private static ItemStack findDoll(SewingInv inv) {
		for (ItemStack stack : inv.grid()) {
			if (stack.getItem() instanceof DollItem) return stack;
		}
		return ItemStack.EMPTY;
	}

	private static float health(ItemStack stack) {
		DollItemData data = stack.get(GLItems.DOLL_DATA.get());
		return data == null ? BaseDollEntity.DEFAULT_MAX_HEALTH : data.combat().amount();
	}

	@Override
	public int getThreadCount(SewingInv inv) {
		ItemStack doll = findDoll(inv);
		if (doll.isEmpty()) return 1;
		int count = Mth.ceil(4 - 4 * health(doll) / BaseDollEntity.DEFAULT_MAX_HEALTH);
		return Math.max(1, count);
	}

	@Override
	public boolean matchesGrid(SewingInv inv, Level level) {
		if (!super.matchesGrid(inv, level)) return false;
		ItemStack doll = findDoll(inv);
		return !doll.isEmpty() && health(doll) < BaseDollEntity.DEFAULT_MAX_HEALTH;
	}

	@Override
	public ItemStack assemble(SewingInv inv, HolderLookup.Provider provider) {
		ItemStack doll = findDoll(inv);
		if (doll.isEmpty()) return ItemStack.EMPTY;
		ItemStack ans = doll.copy();
		ans.setCount(1);
		ans.set(GLItems.DOLL_DATA.get(), new DollItemData(
				new CombatData(BaseDollEntity.DEFAULT_MAX_HEALTH, 0)));
		return ans;
	}

}
