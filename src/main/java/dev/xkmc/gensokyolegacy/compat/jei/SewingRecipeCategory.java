package dev.xkmc.gensokyolegacy.compat.jei;

import dev.xkmc.gensokyolegacy.content.block.functional.sewing.recipe.AbstractSewingRecipe;
import dev.xkmc.gensokyolegacy.content.block.functional.sewing.recipe.AbstractShapedSewingRecipe;
import dev.xkmc.gensokyolegacy.content.block.functional.sewing.recipe.BackpackCopyRecipe;
import dev.xkmc.gensokyolegacy.content.block.functional.sewing.recipe.DollRepairRecipe;
import dev.xkmc.gensokyolegacy.init.GensokyoLegacy;
import dev.xkmc.gensokyolegacy.init.data.GLLang;
import dev.xkmc.gensokyolegacy.init.registrate.block.GLFurniture;
import dev.xkmc.l2core.compat.jei.BaseRecipeCategory;
import dev.xkmc.l2serial.util.Wrappers;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.builder.ITooltipBuilder;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.gui.widgets.IRecipeExtrasBuilder;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;

import java.util.ArrayList;
import java.util.List;

/**
 * A sewing recipe: the 3x3 grid with the optional thread, prototype and hexbrew, then the result.
 * The prototype is a sample and is not consumed.
 *
 * @see "doc/design/item/sewing_machine.md"
 */
public class SewingRecipeCategory extends BaseRecipeCategory<AbstractSewingRecipe<?>, SewingRecipeCategory> {

	private static final int PAD = GLJeiUtil.PAD;
	private static final int SLOT = GLJeiUtil.SLOT;
	private static final int THREAD_X = PAD;
	private static final int THREAD_Y = PAD;
	private static final int GRID_X = PAD + SLOT + GLJeiUtil.GAP;
	private static final int GRID_Y = PAD;
	private static final int PROTOTYPE_X = PAD;
	private static final int PROTOTYPE_Y = THREAD_Y + SLOT;
	private static final int HEXBREW_X = PAD;
	private static final int HEXBREW_Y = PROTOTYPE_Y + SLOT;
	private static final int ARROW_X = GRID_X + SLOT * 3 + GLJeiUtil.GAP;
	private static final int ARROW_Y = GRID_Y + SLOT;
	private static final int OUT_X = ARROW_X + GLJeiUtil.ARROW + GLJeiUtil.GAP;
	private static final int OUT_Y = GRID_Y + SLOT;
	private static final int WIDTH = OUT_X + SLOT + PAD;
	private static final int HEIGHT = Math.max(GRID_Y + SLOT * 3, HEXBREW_Y + SLOT) + PAD;

	public SewingRecipeCategory() {
		super(GensokyoLegacy.loc("sewing"), Wrappers.cast(AbstractSewingRecipe.class));
	}

	public SewingRecipeCategory init(IGuiHelper helper) {
		this.background = helper.createBlankDrawable(WIDTH, HEIGHT);
		this.icon = helper.createDrawableItemStack(GLFurniture.SEWING_MACHINE.asStack());
		return this;
	}

	@Override
	public Component getTitle() {
		return GLLang.Jei.SEWING.get();
	}

	@Override
	public void setRecipe(IRecipeLayoutBuilder builder, AbstractSewingRecipe<?> recipe, IFocusGroup focuses) {
		placeGrid(builder, recipe);
		if (recipe.threadCount > 0 && !recipe.thread.isEmpty()) {
			List<ItemStack> stacks = new ArrayList<>();
			for (ItemStack stack : recipe.thread.getItems())
				stacks.add(stack.copyWithCount(Math.max(1, recipe.threadCount)));
			GLJeiUtil.slot(builder, RecipeIngredientRole.INPUT, THREAD_X, THREAD_Y).addItemStacks(stacks);
		}
		if (!recipe.prototype.isEmpty()) {
			GLJeiUtil.slot(builder, RecipeIngredientRole.INPUT, PROTOTYPE_X, PROTOTYPE_Y)
					.addIngredients(recipe.prototype);
		}
		if (!recipe.hexbrew.isEmpty()) {
			GLJeiUtil.slot(builder, RecipeIngredientRole.INPUT, HEXBREW_X, HEXBREW_Y)
					.addIngredients(recipe.hexbrew);
		}
		var level = Minecraft.getInstance().level;
		if (level != null) {
			GLJeiUtil.slot(builder, RecipeIngredientRole.OUTPUT, OUT_X, OUT_Y)
					.addItemStack(recipe.getResultItem(level.registryAccess()));
		}
	}

	@Override
	public void createRecipeExtras(IRecipeExtrasBuilder builder, AbstractSewingRecipe<?> recipe, IFocusGroup focuses) {
		builder.addRecipeArrowWidget().setPosition(ARROW_X, ARROW_Y);
	}

	@Override
	public void getTooltip(ITooltipBuilder tooltip, AbstractSewingRecipe<?> recipe, IRecipeSlotsView slots, double x, double y) {
		if (recipe instanceof DollRepairRecipe) tooltip.add(GLLang.JeiExtra.SEWING_REPAIR_NOTE.get());
		else if (recipe instanceof BackpackCopyRecipe) tooltip.add(GLLang.JeiExtra.SEWING_COPY_NOTE.get());
	}

	/**
	 * Shaped patterns keep their own columns and rows; shapeless ingredients fill the grid in order.
	 */
	private static void placeGrid(IRecipeLayoutBuilder builder, AbstractSewingRecipe<?> recipe) {
		if (recipe instanceof AbstractShapedSewingRecipe<?> shaped) {
			int width = shaped.pattern.width();
			int height = shaped.pattern.height();
			for (int row = 0; row < height; row++) {
				for (int col = 0; col < width; col++) {
					addGridSlot(builder, shaped.pattern.ingredients().get(col + row * width), col, row);
				}
			}
		} else {
			int i = 0;
			for (Ingredient ingredient : recipe.getGridIngredients()) {
				addGridSlot(builder, ingredient, i % 3, i / 3);
				i++;
			}
		}
	}

	private static void addGridSlot(IRecipeLayoutBuilder builder, Ingredient ingredient, int col, int row) {
		if (ingredient.isEmpty()) return;
		GLJeiUtil.slot(builder, RecipeIngredientRole.INPUT, GRID_X + col * SLOT, GRID_Y + row * SLOT)
				.addIngredients(ingredient);
	}

}
