package dev.xkmc.gensokyolegacy.content.block.functional.sewing.recipe;

import dev.xkmc.gensokyolegacy.content.block.functional.sewing.SewingInv;
import dev.xkmc.gensokyolegacy.init.registrate.GLItems;
import dev.xkmc.gensokyolegacy.init.registrate.GLRecipes;
import dev.xkmc.l2serial.serialization.SerialClass;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;

/**
 * Doll recipe: the wool in the top grid slot decides the colour of the doll.
 *
 * @see "doc/design/item/sewing_machine.md"
 */
@SerialClass
public class DollSewingRecipe extends AbstractShapedSewingRecipe<DollSewingRecipe> {

	public DollSewingRecipe(ResourceLocation id) {
		super(id, GLRecipes.DOLL_SEWING.get());
	}

	@Override
	public ItemStack assemble(SewingInv inv, RegistryAccess provider) {
		ItemStack ans = super.assemble(inv, provider);
		GLItems.DOLL_COLOR.set(ans, woolColor(inv.grid().get(1)));
		return ans;
	}

	private static DyeColor woolColor(ItemStack stack) {
		for (DyeColor color : DyeColor.values()) {
			var wool = BuiltInRegistries.ITEM.get(
					ResourceLocation.fromNamespaceAndPath("minecraft", color.getName() + "_wool"));
			if (stack.is(wool)) return color;
		}
		return DyeColor.RED;
	}

}
