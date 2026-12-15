package dev.xkmc.gensokyolegacy.content.block.functional.sewing.recipe;

import dev.xkmc.gensokyolegacy.content.block.functional.sewing.SewingInv;
import dev.xkmc.l2core.serial.recipe.BaseRecipe;
import dev.xkmc.l2core.serial.recipe.BaseRecipeBuilder;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.ItemLike;

/**
 * Common thread and prototype fields for every sewing recipe builder.
 *
 * @see "doc/design/item/sewing_machine.md"
 */
public abstract class AbstractSewingRecipeBuilder<T extends AbstractSewingRecipe<T>, B extends AbstractSewingRecipeBuilder<T, B>>
		extends BaseRecipeBuilder<B, T, AbstractSewingRecipe<?>, SewingInv> {

	protected AbstractSewingRecipeBuilder(BaseRecipe.RecType<T, AbstractSewingRecipe<?>, SewingInv> type, ItemLike result, int count) {
		super(type, result.asItem());
		recipe.result = new ItemStack(result, count);
	}

	public B thread(Ingredient ingredient, int count) {
		recipe.thread = ingredient;
		recipe.threadCount = count;
		return getThis();
	}

	public B thread(ItemLike item, int count) {
		return thread(Ingredient.of(item), count);
	}

	public B thread(TagKey<Item> tag, int count) {
		return thread(Ingredient.of(tag), count);
	}

	public B prototype(Ingredient ingredient) {
		recipe.prototype = ingredient;
		return getThis();
	}

	public B prototype(ItemLike item) {
		return prototype(Ingredient.of(item));
	}

	public B prototype(TagKey<Item> tag) {
		return prototype(Ingredient.of(tag));
	}

}
