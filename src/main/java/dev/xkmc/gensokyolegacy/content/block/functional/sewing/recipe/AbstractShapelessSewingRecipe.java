package dev.xkmc.gensokyolegacy.content.block.functional.sewing.recipe;

import dev.xkmc.gensokyolegacy.content.block.functional.sewing.SewingInv;
import dev.xkmc.l2serial.serialization.marker.SerialClass;
import dev.xkmc.l2serial.serialization.marker.SerialField;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.common.util.RecipeMatcher;

import java.util.ArrayList;
import java.util.List;

/**
 * Shapeless sewing recipe: the non-empty grid stacks must match the ingredient list one to one.
 *
 * @see "doc/design/item/sewing_machine.md"
 */
@SerialClass
public abstract class AbstractShapelessSewingRecipe<T extends AbstractShapelessSewingRecipe<T>> extends AbstractSewingRecipe<T> {

	@SerialField
	public ArrayList<Ingredient> ingredients = new ArrayList<>();

	public AbstractShapelessSewingRecipe(RecType<T, AbstractSewingRecipe<?>, SewingInv> fac) {
		super(fac);
	}

	@Override
	public boolean matchesGrid(SewingInv inv, Level level) {
		List<ItemStack> items = new ArrayList<>();
		for (ItemStack stack : inv.grid()) {
			if (!stack.isEmpty()) items.add(stack);
		}
		return !items.isEmpty() && RecipeMatcher.findMatches(items, ingredients) != null;
	}

	@Override
	public List<Ingredient> getGridIngredients() {
		return ingredients;
	}

}
