package dev.xkmc.gensokyolegacy.content.block.functional.sewing.recipe;

import dev.xkmc.gensokyolegacy.init.registrate.GLRecipes;
import net.minecraft.world.level.ItemLike;

/**
 * Builder for ordinary shaped sewing recipes.
 *
 * @see "doc/design/item/sewing_machine.md"
 */
public class ShapedSewingRecipeBuilder extends AbstractShapedSewingRecipeBuilder<SimpleShapedSewingRecipe, ShapedSewingRecipeBuilder> {

	public ShapedSewingRecipeBuilder(ItemLike result, int count) {
		super(GLRecipes.SEWING_SHAPED.get(), result, count);
	}

}
