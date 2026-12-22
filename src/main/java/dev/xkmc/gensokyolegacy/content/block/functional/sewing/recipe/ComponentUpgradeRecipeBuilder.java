package dev.xkmc.gensokyolegacy.content.block.functional.sewing.recipe;

import dev.xkmc.gensokyolegacy.init.registrate.GLRecipes;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.ItemLike;

/**
 * Builder for sewing recipes that unlock border umbrella modes.
 *
 * @see "doc/design/item/sewing_machine.md"
 */
public class ComponentUpgradeRecipeBuilder
		extends AbstractShapelessSewingRecipeBuilder<ComponentUpgradeRecipe, ComponentUpgradeRecipeBuilder> {

	public ComponentUpgradeRecipeBuilder(ItemLike target, boolean travel, boolean capture) {
		super(GLRecipes.COMPONENT_UPGRADE.get(), target, 1);
		recipe.target = Ingredient.of(target);
		recipe.travelUnlock = travel;
		recipe.captureUnlock = capture;
	}

}
