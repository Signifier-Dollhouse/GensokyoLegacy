package dev.xkmc.gensokyolegacy.content.block.functional.sewing.recipe;

import dev.xkmc.gensokyolegacy.init.registrate.GLRecipes;
import net.minecraft.world.level.ItemLike;

/**
 * Builder for the doll recipe.
 *
 * @see "doc/design/item/sewing_machine.md"
 */
public class DollSewingRecipeBuilder extends AbstractShapedSewingRecipeBuilder<DollSewingRecipe, DollSewingRecipeBuilder> {

	public DollSewingRecipeBuilder(ItemLike result, int count) {
		super(GLRecipes.DOLL_SEWING.get(), result, count);
	}

}
