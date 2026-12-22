package dev.xkmc.gensokyolegacy.content.block.functional.sewing.recipe;

import dev.xkmc.gensokyolegacy.init.registrate.GLRecipes;
import net.minecraft.world.level.ItemLike;

/**
 * Builder for the gap-portal backpack copy.
 *
 * @see "doc/design/item/sewing_machine.md"
 */
public class BackpackCopyRecipeBuilder extends AbstractShapedSewingRecipeBuilder<BackpackCopyRecipe, BackpackCopyRecipeBuilder> {

	public BackpackCopyRecipeBuilder(ItemLike result, int count) {
		super(GLRecipes.BACKPACK_COPY.get(), result, count);
	}

}
