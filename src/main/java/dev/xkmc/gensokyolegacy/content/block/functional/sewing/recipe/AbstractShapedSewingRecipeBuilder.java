package dev.xkmc.gensokyolegacy.content.block.functional.sewing.recipe;

import dev.xkmc.gensokyolegacy.content.block.functional.sewing.SewingInv;
import dev.xkmc.l2library.serial.recipe.BaseRecipe;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.core.NonNullList;
import net.minecraft.data.recipes.FinishedRecipe;
import net.minecraft.resources.ResourceLocation;
import java.util.function.Consumer;
import net.minecraft.world.level.ItemLike;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Builder for shaped sewing recipes; rows and keys are folded into a vanilla pattern on save.
 *
 * @see "doc/design/item/sewing_machine.md"
 */
public abstract class AbstractShapedSewingRecipeBuilder<T extends AbstractShapedSewingRecipe<T>, B extends AbstractShapedSewingRecipeBuilder<T, B>>
		extends AbstractSewingRecipeBuilder<T, B> {

	private final Map<Character, Ingredient> key = new LinkedHashMap<>();
	private final List<String> pattern = new ArrayList<>();

	protected AbstractShapedSewingRecipeBuilder(BaseRecipe.RecType<T, AbstractSewingRecipe<?>, SewingInv> type, ItemLike result, int count) {
		super(type, result, count);
	}

	public B pattern(String... rows) {
		pattern.addAll(List.of(rows));
		return getThis();
	}

	public B define(char c, Ingredient ingredient) {
		key.put(c, ingredient);
		return getThis();
	}

	public B define(char c, ItemLike item) {
		return define(c, Ingredient.of(item));
	}

	public B define(char c, TagKey<Item> tag) {
		return define(c, Ingredient.of(tag));
	}

	@Override
	public void save(Consumer<FinishedRecipe> out, ResourceLocation id) {
		int w = pattern.stream().mapToInt(String::length).max().orElse(0);
		int h = pattern.size();
		recipe.width = w;
		recipe.height = h;
		recipe.ingredients = NonNullList.withSize(9, Ingredient.EMPTY);
		for (int y = 0; y < h; y++) {
			for (int x = 0; x < w; x++) {
				char c = pattern.get(y).charAt(x);
				recipe.ingredients.set(y * w + x, c == ' ' ? Ingredient.EMPTY : key.getOrDefault(c, Ingredient.EMPTY));
			}
		}
		super.save(out, id);
	}

}
