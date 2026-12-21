package dev.xkmc.gensokyolegacy.compat.jei;

import dev.xkmc.gensokyolegacy.content.block.functional.sewing.SewingMachineMenu;
import dev.xkmc.gensokyolegacy.content.block.functional.sewing.recipe.AbstractSewingRecipe;
import dev.xkmc.gensokyolegacy.content.block.functional.sewing.recipe.AbstractShapedSewingRecipe;
import dev.xkmc.gensokyolegacy.init.registrate.GLMisc;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.transfer.IRecipeTransferInfo;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.crafting.Ingredient;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Returns sewing slots in the order {@link SewingRecipeCategory} adds inputs, which JEI pairs positionally.
 *
 * @see "doc/design/item/sewing_machine.md"
 */
public class SewingRecipeTransferInfo implements IRecipeTransferInfo<SewingMachineMenu, AbstractSewingRecipe<?>> {

	@Override
	public Class<? extends SewingMachineMenu> getContainerClass() {
		return SewingMachineMenu.class;
	}

	@Override
	public Optional<MenuType<SewingMachineMenu>> getMenuType() {
		return Optional.of(GLMisc.SEWING_MACHINE.get());
	}

	@Override
	public RecipeType<AbstractSewingRecipe<?>> getRecipeType() {
		return GLJEIPlugin.SEWING;
	}

	@Override
	public boolean canHandle(SewingMachineMenu container, AbstractSewingRecipe<?> recipe) {
		return true;
	}

	@Override
	public List<Slot> getRecipeSlots(SewingMachineMenu container, AbstractSewingRecipe<?> recipe) {
		List<Slot> slots = new ArrayList<>();
		if (recipe instanceof AbstractShapedSewingRecipe<?> shaped) {
			int width = shaped.pattern.width();
			int height = shaped.pattern.height();
			for (int row = 0; row < height; row++) {
				for (int col = 0; col < width; col++) {
					if (shaped.pattern.ingredients().get(col + row * width).isEmpty()) continue;
					slots.add(container.getSlot(SewingMachineMenu.GRID_START + col + row * 3));
				}
			}
		} else {
			int i = 0;
			for (Ingredient ingredient : recipe.getGridIngredients()) {
				if (!ingredient.isEmpty()) slots.add(container.getSlot(SewingMachineMenu.GRID_START + i));
				i++;
			}
		}
		if (recipe.threadCount > 0 && !recipe.thread.isEmpty())
			slots.add(container.getSlot(SewingMachineMenu.THREAD));
		if (!recipe.prototype.isEmpty())
			slots.add(container.getSlot(SewingMachineMenu.PROTOTYPE));
		if (!recipe.hexbrew.isEmpty())
			slots.add(container.getSlot(SewingMachineMenu.HEXBREW));
		return slots;
	}

	@Override
	public List<Slot> getInventorySlots(SewingMachineMenu container, AbstractSewingRecipe<?> recipe) {
		return new ArrayList<>(container.slots.subList(0, SewingMachineMenu.PLAYER_SIZE));
	}

}
