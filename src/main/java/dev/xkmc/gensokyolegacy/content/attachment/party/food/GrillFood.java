package dev.xkmc.gensokyolegacy.content.attachment.party.food;

import dev.xkmc.gensokyolegacy.content.block.functional.grill.GrillBlockEntity;
import dev.xkmc.gensokyolegacy.init.registrate.block.GLBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.CollisionGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * A grill is a party food container, but only the food Mystia put there for free counts: a priced
 * slot is her shop stock and leaves only after the player pays. Free food stacks one serving at a time.
 *
 * @see "doc/design/item/grill.md"
 */
public class GrillFood implements ContainerFoodHandler {

	@Override
	public boolean handles(Block block) {
		return block == GLBlocks.GRILL.get();
	}

	@Override
	public List<FoodResult> contents(CollisionGetter level, BlockPos pos, BlockState state) {
		if (!(level.getBlockEntity(pos) instanceof GrillBlockEntity be)) return List.of();
		Map<ResourceLocation, ItemStack> samples = new LinkedHashMap<>();
		Map<ResourceLocation, Integer> counts = new LinkedHashMap<>();
		for (int i = 0; i < GrillBlockEntity.SLOTS; i++) {
			ItemStack stack = be.stacks[i];
			if (stack.isEmpty() || be.prices[i] > 0) continue;
			if (Servings.of(stack) == null) continue;
			var id = BuiltInRegistries.ITEM.getKey(stack.getItem());
			samples.putIfAbsent(id, stack.copyWithCount(1));
			counts.merge(id, stack.getCount(), Integer::sum);
		}
		List<FoodResult> ans = new ArrayList<>();
		for (var entry : counts.entrySet()) {
			ItemStack serving = samples.get(entry.getKey());
			var props = Servings.of(serving);
			if (props == null) continue;
			ans.add(FoodResult.of(serving, state.getBlock(), entry.getValue(), props, this::consume));
		}
		return ans;
	}

	/**
	 * A grill standing in the party radius is laid out; proximity is the whole rule.
	 */
	@Override
	public boolean isPutOut(Level level, BlockPos pos, BlockState state) {
		return true;
	}

	/**
	 * Takes one free item, from the first slot that has one. Priced stock is left alone.
	 */
	@Override
	public int consume(Level level, BlockPos pos, BlockState state) {
		if (!(level.getBlockEntity(pos) instanceof GrillBlockEntity be)) return 0;
		for (int i = 0; i < GrillBlockEntity.SLOTS; i++) {
			if (be.stacks[i].isEmpty() || be.prices[i] > 0) continue;
			// the same filter as contents, or a guest's plate and the slot that empties disagree
			if (Servings.of(be.stacks[i]) == null) continue;
			be.stacks[i].shrink(1);
			if (be.stacks[i].isEmpty()) be.stacks[i] = ItemStack.EMPTY;
			be.notifyTile();
			break;
		}
		int left = 0;
		for (int i = 0; i < GrillBlockEntity.SLOTS; i++) {
			if (be.stacks[i].isEmpty() || be.prices[i] > 0) continue;
			left += be.stacks[i].getCount();
		}
		return left;
	}

}
