package dev.xkmc.gensokyolegacy.content.block.functional.sewing.recipe;

import dev.xkmc.gensokyolegacy.content.block.functional.sewing.SewingInv;
import dev.xkmc.gensokyolegacy.init.registrate.GLItems;
import dev.xkmc.gensokyolegacy.init.registrate.GLRecipes;
import dev.xkmc.l2serial.serialization.SerialClass;
import dev.xkmc.l2serial.serialization.SerialClass.SerialField;
import net.minecraft.core.RegistryAccess;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.Level;
import net.minecraftforge.common.util.RecipeMatcher;

import java.util.ArrayList;
import java.util.List;

/**
 * Sewing recipe that unlocks a border umbrella mode and copies the rest of the stack. 1.20.1 has no
 * data component patch; the unlock flags live in the stack's NBT through {@code DCVal}.
 *
 * @see "doc/design/item/sewing_machine.md"
 */
@SerialClass
public class ComponentUpgradeRecipe extends AbstractShapelessSewingRecipe<ComponentUpgradeRecipe> {

	@SerialField public Ingredient target = Ingredient.EMPTY;
	@SerialField public boolean travelUnlock;
	@SerialField public boolean captureUnlock;

	public ComponentUpgradeRecipe(ResourceLocation id) {
		super(id, GLRecipes.COMPONENT_UPGRADE.get());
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
		if (!travelUnlock && !captureUnlock) return false;
		List<ItemStack> items = new ArrayList<>();
		for (ItemStack stack : inv.grid()) if (!stack.isEmpty()) items.add(stack);
		if (items.isEmpty() || RecipeMatcher.findMatches(items, getGridIngredients()) == null) return false;
		ItemStack stack = findTarget(inv);
		return !stack.isEmpty() && ((travelUnlock && !GLItems.UMBRELLA_TRAVEL_UNLOCK.getOrDefault(stack, false))
				|| (captureUnlock && !GLItems.UMBRELLA_CAPTURE_UNLOCK.getOrDefault(stack, false)));
	}

	private ItemStack findTarget(SewingInv inv) {
		for (ItemStack stack : inv.grid()) if (target.test(stack)) return stack;
		return ItemStack.EMPTY;
	}

	@Override
	public ItemStack assemble(SewingInv inv, RegistryAccess access) {
		ItemStack stack = findTarget(inv);
		if (stack.isEmpty()) return ItemStack.EMPTY;
		ItemStack ans = stack.copy();
		ans.setCount(result.getCount());
		apply(ans);
		return ans;
	}

	@Override
	public ItemStack getResultItem(RegistryAccess access) {
		ItemStack ans = super.getResultItem(access);
		apply(ans);
		return ans;
	}

	private void apply(ItemStack stack) {
		if (travelUnlock) GLItems.UMBRELLA_TRAVEL_UNLOCK.set(stack, true);
		if (captureUnlock) GLItems.UMBRELLA_CAPTURE_UNLOCK.set(stack, true);
	}

}
