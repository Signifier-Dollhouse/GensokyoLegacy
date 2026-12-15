package dev.xkmc.gensokyolegacy.content.block.functional.sewing.recipe;

import dev.xkmc.gensokyolegacy.init.registrate.GLRecipes;
import dev.xkmc.l2serial.serialization.marker.SerialClass;

/**
 * Ordinary shapeless sewing recipe: the result comes from the JSON, with no prototype-dependent output.
 *
 * @see "doc/design/item/sewing_machine.md"
 */
@SerialClass
public class SimpleShapelessSewingRecipe extends AbstractShapelessSewingRecipe<SimpleShapelessSewingRecipe> {

	public SimpleShapelessSewingRecipe() {
		super(GLRecipes.SEWING_SHAPELESS.get());
	}

}
