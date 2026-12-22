package dev.xkmc.gensokyolegacy.content.block.functional.sewing.recipe;

import dev.xkmc.gensokyolegacy.init.registrate.GLRecipes;
import dev.xkmc.l2serial.serialization.SerialClass;
import net.minecraft.resources.ResourceLocation;

/**
 * Ordinary shaped sewing recipe: the result comes from the JSON, with no prototype-dependent output.
 *
 * @see "doc/design/item/sewing_machine.md"
 */
@SerialClass
public class SimpleShapedSewingRecipe extends AbstractShapedSewingRecipe<SimpleShapedSewingRecipe> {

	public SimpleShapedSewingRecipe(ResourceLocation id) {
		super(id, GLRecipes.SEWING_SHAPED.get());
	}

}
