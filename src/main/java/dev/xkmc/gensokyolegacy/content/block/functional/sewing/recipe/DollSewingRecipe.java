package dev.xkmc.gensokyolegacy.content.block.functional.sewing.recipe;

import dev.xkmc.gensokyolegacy.content.block.functional.sewing.SewingInv;
import dev.xkmc.gensokyolegacy.init.registrate.GLItems;
import dev.xkmc.gensokyolegacy.init.registrate.GLRecipes;
import dev.xkmc.l2serial.serialization.marker.SerialClass;
import net.minecraft.core.HolderLookup;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;

/**
 * Doll recipe: the wool in the top grid slot decides the colour of the doll.
 *
 * @see "doc/design/item/sewing_machine.md"
 */
@SerialClass
public class DollSewingRecipe extends AbstractShapedSewingRecipe<DollSewingRecipe> {

	public DollSewingRecipe() {
		super(GLRecipes.DOLL_SEWING.get());
	}

	@Override
	public ItemStack assemble(SewingInv inv, HolderLookup.Provider provider) {
		ItemStack ans = super.assemble(inv, provider);
		ans.set(GLItems.DOLL_COLOR.get(), woolColor(inv.grid().get(1)));
		return ans;
	}

	private static DyeColor woolColor(ItemStack stack) {
		for (DyeColor color : DyeColor.values()) {
			if (stack.is(color.getDyedTag())) return color;
		}
		return DyeColor.RED;
	}

}
