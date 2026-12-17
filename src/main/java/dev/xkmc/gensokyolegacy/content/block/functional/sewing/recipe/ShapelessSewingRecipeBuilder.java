package dev.xkmc.gensokyolegacy.content.block.functional.sewing.recipe;

import dev.xkmc.gensokyolegacy.init.registrate.GLRecipes;
import net.minecraft.world.level.ItemLike;

/**
 * Builder for ordinary shapeless sewing recipes.
 *
 * @see "doc/design/item/sewing_machine.md"
 */
public class ShapelessSewingRecipeBuilder extends AbstractShapelessSewingRecipeBuilder<SimpleShapelessSewingRecipe, ShapelessSewingRecipeBuilder> {

	public ShapelessSewingRecipeBuilder(ItemLike result, int count) {
		super(GLRecipes.SEWING_SHAPELESS.get(), result, count);
	}

}
