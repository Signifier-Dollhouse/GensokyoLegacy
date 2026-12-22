package dev.xkmc.gensokyolegacy.content.block.functional.sewing.recipe;

import dev.xkmc.gensokyolegacy.content.block.functional.sewing.SewingInv;
import dev.xkmc.l2library.serial.recipe.BaseRecipe;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.ItemLike;

/**
 * Builder for shapeless sewing recipes.
 *
 * @see "doc/design/item/sewing_machine.md"
 */
public abstract class AbstractShapelessSewingRecipeBuilder<T extends AbstractShapelessSewingRecipe<T>, B extends AbstractShapelessSewingRecipeBuilder<T, B>>
		extends AbstractSewingRecipeBuilder<T, B> {

	protected AbstractShapelessSewingRecipeBuilder(BaseRecipe.RecType<T, AbstractSewingRecipe<?>, SewingInv> type, ItemLike result, int count) {
		super(type, result, count);
	}

	public B requires(Ingredient ingredient) {
		recipe.ingredients.add(ingredient);
		return getThis();
	}

	public B requires(ItemLike item) {
		return requires(Ingredient.of(item));
	}

	public B requires(TagKey<Item> tag) {
		return requires(Ingredient.of(tag));
	}

}
