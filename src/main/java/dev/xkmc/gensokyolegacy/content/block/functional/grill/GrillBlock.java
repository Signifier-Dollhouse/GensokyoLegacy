package dev.xkmc.gensokyolegacy.content.block.functional.grill;

import dev.xkmc.gensokyolegacy.content.block.functional.grill.GrillBlockEntity.BuyResult;
import dev.xkmc.gensokyolegacy.init.data.GLLang;
import dev.xkmc.gensokyolegacy.init.registrate.block.GLBlocks;
import dev.xkmc.l2modularblock.impl.BlockEntityBlockMethodImpl;
import dev.xkmc.l2modularblock.mult.UseItemOnBlockMethod;
import dev.xkmc.l2modularblock.mult.UseWithoutItemBlockMethod;
import dev.xkmc.l2modularblock.type.BlockMethod;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.BlockHitResult;

/**
 * Grill with three slots on the top: right-click the top with food to add one item to the slot under the
 * cursor when it is empty or holds the same food, right-click with an empty main hand to take a slot
 * back. Mystia can put priced stock in a slot, which is bought instead of taken.
 */
public class GrillBlock implements UseItemOnBlockMethod, UseWithoutItemBlockMethod {

	public static final BlockMethod BE = new BlockEntityBlockMethodImpl<>(GLBlocks.GRILL_BE, GrillBlockEntity.class);

	@Override
	public ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
		if (!isFood(stack) || !(level.getBlockEntity(pos) instanceof GrillBlockEntity be))
			return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
		int slot = slotAt(state, pos, hit);
		// swallow the click when the slot cannot take the food, so it is not eaten against the grill
		if (!level.isClientSide && be.place(slot, stack)) {
			stack.shrink(1);
			level.playSound(null, pos, SoundEvents.ITEM_PICKUP, SoundSource.BLOCKS, 0.5F, 1.2F);
		}
		return ItemInteractionResult.SUCCESS;
	}

	@Override
	public InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
		if (!player.getMainHandItem().isEmpty() || !(level.getBlockEntity(pos) instanceof GrillBlockEntity be))
			return InteractionResult.PASS;
		int slot = be.takeTarget(slotAt(state, pos, hit));
		if (slot < 0) return InteractionResult.PASS;
		if (level.isClientSide) return InteractionResult.SUCCESS;
		var result = be.buy(player, slot);
		if (result == BuyResult.EMPTY) return InteractionResult.PASS;
		if (result == BuyResult.SHORT) {
			player.displayClientMessage(GLLang.Grill.SHORT_STOCK.get(), true);
			return InteractionResult.FAIL;
		}
		if (result == BuyResult.POOR) {
			player.displayClientMessage(GLLang.Grill.NOT_ENOUGH.get(), true);
			return InteractionResult.FAIL;
		}
		level.playSound(null, pos, SoundEvents.ITEM_PICKUP, SoundSource.BLOCKS, 0.5F, 0.8F);
		return InteractionResult.SUCCESS;
	}

	/**
	 * Slot under the click on the top face, or the middle slot for any other face. The rotation is the
	 * inverse of {@link GrillRenderer}'s, so a click lands on the item it looks like it lands on.
	 */
	public static int slotAt(BlockState state, BlockPos pos, BlockHitResult hit) {
		if (hit.getDirection() != Direction.UP) return GrillBlockEntity.SLOTS / 2;
		double dx = hit.getLocation().x - pos.getX() - 0.5;
		double dz = hit.getLocation().z - pos.getZ() - 0.5;
		double yaw = Math.toRadians(180 - state.getValue(BlockStateProperties.HORIZONTAL_FACING).toYRot());
		double lx = Math.cos(yaw) * dx - Math.sin(yaw) * dz;
		int slot = (int) Math.floor((lx + 0.5) * GrillBlockEntity.SLOTS);
		return Math.max(0, Math.min(GrillBlockEntity.SLOTS - 1, slot));
	}

	private static boolean isFood(ItemStack stack) {
		return stack.has(DataComponents.FOOD);
	}

}
