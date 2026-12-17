package dev.xkmc.gensokyolegacy.content.block.functional.sewing.recipe;

import dev.xkmc.gensokyolegacy.content.block.functional.sewing.SewingInv;
import dev.xkmc.l2serial.serialization.marker.SerialClass;
import dev.xkmc.l2serial.serialization.marker.SerialField;
import net.minecraft.core.NonNullList;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.ShapedRecipePattern;
import net.minecraft.world.level.Level;

import java.util.List;
import java.util.Optional;

/**
 * Shaped sewing recipe. The pattern is stored as the vanilla pattern so recipe JSON keeps the
 * familiar {@code pattern}/{@code key} form.
 *
 * @see "doc/design/item/sewing_machine.md"
 */
@SerialClass
public abstract class AbstractShapedSewingRecipe<T extends AbstractShapedSewingRecipe<T>> extends AbstractSewingRecipe<T> {

	@SerialField
	public ShapedRecipePattern pattern = emptyPattern();

	public AbstractShapedSewingRecipe(RecType<T, AbstractSewingRecipe<?>, SewingInv> fac) {
		super(fac);
	}

	private static ShapedRecipePattern emptyPattern() {
		return new ShapedRecipePattern(0, 0, NonNullList.create(), Optional.empty());
	}

	@Override
	public boolean matchesGrid(SewingInv inv, Level level) {
		return pattern.matches(CraftingInput.ofPositioned(3, 3, inv.grid()).input());
	}

	@Override
	public List<Ingredient> getGridIngredients() {
		return pattern.ingredients();
	}

}
