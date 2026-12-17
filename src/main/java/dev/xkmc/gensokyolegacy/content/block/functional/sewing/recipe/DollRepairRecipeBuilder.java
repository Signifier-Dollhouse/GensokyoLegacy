package dev.xkmc.gensokyolegacy.content.block.functional.sewing.recipe;

import dev.xkmc.gensokyolegacy.init.registrate.GLRecipes;
import net.minecraft.world.level.ItemLike;

/**
 * Builder for the doll repair special.
 *
 * @see "doc/design/item/sewing_machine.md"
 */
public class DollRepairRecipeBuilder extends AbstractShapelessSewingRecipeBuilder<DollRepairRecipe, DollRepairRecipeBuilder> {

	public DollRepairRecipeBuilder(ItemLike result, int count) {
		super(GLRecipes.DOLL_REPAIR.get(), result, count);
	}

}
