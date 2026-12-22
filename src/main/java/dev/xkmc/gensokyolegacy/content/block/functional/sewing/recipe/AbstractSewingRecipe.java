package dev.xkmc.gensokyolegacy.content.block.functional.sewing.recipe;

import dev.xkmc.gensokyolegacy.content.block.functional.sewing.SewingInv;
import dev.xkmc.l2library.serial.recipe.BaseRecipe;
import dev.xkmc.l2serial.serialization.SerialClass;
import dev.xkmc.l2serial.serialization.SerialClass.SerialField;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.NonNullList;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.Level;

import java.util.List;

/**
 * Base recipe of the sewing machine: a 3x3 grid plus thread, optional prototype and hexbrew slots.
 *
 * @see "doc/design/item/sewing_machine.md"
 */
@SerialClass
public abstract class AbstractSewingRecipe<T extends AbstractSewingRecipe<T>> extends BaseRecipe<T, AbstractSewingRecipe<?>, SewingInv> {

	@SerialField
	public Ingredient thread = Ingredient.EMPTY;
	@SerialField
	public int threadCount;
	@SerialField
	public Ingredient prototype = Ingredient.EMPTY;
	@SerialField
	public Ingredient hexbrew = Ingredient.EMPTY;
	@SerialField
	public ItemStack result = ItemStack.EMPTY;

	public AbstractSewingRecipe(ResourceLocation id, RecType<T, AbstractSewingRecipe<?>, SewingInv> fac) {
		super(id, fac);
	}

	/**
	 * Grid-only matching: thread, prototype and hexbrew are checked by {@link #matches}.
	 */
	public abstract boolean matchesGrid(SewingInv inv, Level level);

	public abstract List<Ingredient> getGridIngredients();

	/**
	 * Thread consumed by one craft. Dynamic recipes, like doll repair, override this.
	 */
	public int getThreadCount(SewingInv inv) {
		return threadCount;
	}

	@Override
	public boolean matches(SewingInv inv, Level level) {
		int cost = getThreadCount(inv);
		if (cost > 0) {
			ItemStack stack = inv.thread();
			if (!thread.test(stack) || stack.getCount() < cost) return false;
		}
		if (!prototype.isEmpty() && !prototype.test(inv.prototype())) return false;
		if (!hexbrew.isEmpty() && !hexbrew.test(inv.hexbrew())) return false;
		return matchesGrid(inv, level);
	}

	@Override
	public ItemStack assemble(SewingInv inv, RegistryAccess provider) {
		return getResultItem(provider).copy();
	}

	@Override
	public ItemStack getResultItem(RegistryAccess provider) {
		return result.copy();
	}

	@Override
	public boolean canCraftInDimensions(int width, int height) {
		return width >= 3 && height >= 3;
	}

	@Override
	public NonNullList<Ingredient> getIngredients() {
		NonNullList<Ingredient> list = NonNullList.create();
		list.addAll(getGridIngredients());
		if (threadCount > 0 && !thread.isEmpty()) list.add(thread);
		if (!prototype.isEmpty()) list.add(prototype);
		if (!hexbrew.isEmpty()) list.add(hexbrew);
		return list;
	}

}
