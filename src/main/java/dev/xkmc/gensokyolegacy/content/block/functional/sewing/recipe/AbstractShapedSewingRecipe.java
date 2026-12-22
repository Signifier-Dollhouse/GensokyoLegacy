package dev.xkmc.gensokyolegacy.content.block.functional.sewing.recipe;

import dev.xkmc.gensokyolegacy.content.block.functional.sewing.SewingInv;
import dev.xkmc.l2serial.serialization.SerialClass;
import dev.xkmc.l2serial.serialization.SerialClass.SerialField;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.Level;

import java.util.ArrayList;
import java.util.List;

/**
 * Shaped sewing recipe. 1.20.1 has no {@code ShapedRecipePattern}, so the 3x3 pattern is kept as a
 * flat ingredient grid with its width and height. Ingredients must be an {@link ArrayList} so
 * l2serial's list codec can instantiate it on decode.
 *
 * @see "doc/design/item/sewing_machine.md"
 */
@SerialClass
public abstract class AbstractShapedSewingRecipe<T extends AbstractShapedSewingRecipe<T>> extends AbstractSewingRecipe<T> {

	@SerialField public int width;
	@SerialField public int height;
	@SerialField public ArrayList<Ingredient> ingredients = new ArrayList<>();

	public AbstractShapedSewingRecipe(ResourceLocation id, RecType<T, AbstractSewingRecipe<?>, SewingInv> fac) {
		super(id, fac);
	}

	@Override
	public boolean matchesGrid(SewingInv inv, Level level) {
		List<ItemStack> grid = inv.grid();
		for (int dy = 0; dy <= 3 - height; dy++) {
			for (int dx = 0; dx <= 3 - width; dx++) {
				boolean ok = true;
				for (int y = 0; y < height && ok; y++) {
					for (int x = 0; x < width; x++) {
						if (!ingredients.get(y * width + x).test(grid.get((y + dy) * 3 + x + dx))) {
							ok = false;
							break;
						}
					}
				}
				if (ok) return true;
			}
		}
		return false;
	}

	@Override
	public List<Ingredient> getGridIngredients() {
		return ingredients;
	}

}
