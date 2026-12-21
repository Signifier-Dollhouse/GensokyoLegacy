package dev.xkmc.gensokyolegacy.content.block.functional.sewing.recipe;

import dev.xkmc.gensokyolegacy.content.block.functional.sewing.SewingInv;
import dev.xkmc.gensokyolegacy.init.registrate.GLRecipes;
import dev.xkmc.l2serial.serialization.marker.SerialClass;
import dev.xkmc.l2serial.serialization.marker.SerialField;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.common.util.RecipeMatcher;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Sewing recipe that adds data components to a target item and copies the rest of its stack.
 *
 * @see "doc/design/item/sewing_machine.md"
 */
@SerialClass
public class ComponentUpgradeRecipe extends AbstractShapelessSewingRecipe<ComponentUpgradeRecipe> {

	@SerialField
	public Ingredient target = Ingredient.EMPTY;
	@SerialField
	public DataComponentPatch components = DataComponentPatch.EMPTY;

	public ComponentUpgradeRecipe() {
		super(GLRecipes.COMPONENT_UPGRADE.get());
	}

	@Override
	public List<Ingredient> getGridIngredients() {
		List<Ingredient> list = new ArrayList<>();
		list.add(target);
		list.addAll(ingredients);
		return list;
	}

	@Override
	public boolean matchesGrid(SewingInv inv, Level level) {
		if (components.isEmpty()) return false;
		List<ItemStack> items = new ArrayList<>();
		for (ItemStack stack : inv.grid()) {
			if (!stack.isEmpty()) items.add(stack);
		}
		if (items.isEmpty() || RecipeMatcher.findMatches(items, getGridIngredients()) == null) return false;
		ItemStack stack = findTarget(inv);
		return !stack.isEmpty() && changes(stack);
	}

	private static ItemStack findTarget(SewingInv inv, Ingredient target) {
		for (ItemStack stack : inv.grid()) {
			if (target.test(stack)) return stack;
		}
		return ItemStack.EMPTY;
	}

	private ItemStack findTarget(SewingInv inv) {
		return findTarget(inv, target);
	}

	private boolean changes(ItemStack stack) {
		for (var entry : components.entrySet()) {
			Optional<?> value = entry.getValue();
			if (value.isPresent()) {
				if (!Objects.equals(stack.get(entry.getKey()), value.get())) return true;
			} else if (stack.has(entry.getKey())) {
				return true;
			}
		}
		return false;
	}

	@Override
	public ItemStack assemble(SewingInv inv, HolderLookup.Provider provider) {
		ItemStack stack = findTarget(inv);
		if (stack.isEmpty()) return ItemStack.EMPTY;
		ItemStack ans = stack.copy();
		ans.setCount(result.getCount());
		ans.applyComponents(components);
		return ans;
	}

	@Override
	public ItemStack getResultItem(HolderLookup.Provider provider) {
		ItemStack ans = super.getResultItem(provider);
		ans.applyComponents(components);
		return ans;
	}

}
