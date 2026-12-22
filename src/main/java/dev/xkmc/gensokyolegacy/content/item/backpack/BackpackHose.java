package dev.xkmc.gensokyolegacy.content.item.backpack;

import dev.xkmc.gensokyolegacy.content.attachment.backpack.BackpackFluids;
import dev.xkmc.gensokyolegacy.content.attachment.backpack.BackpackUpgrades;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.BucketPickup;
import net.minecraft.world.level.block.LiquidBlockContainer;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.neoforged.neoforge.fluids.FluidStack;

import java.util.List;

/**
 * Moves one bucket of fluid between the world and the fluid tanks of a worn backpack. Aiming at a
 * source fills a tank; aiming at a block face empties the selected tank there, both like a bucket.
 * Sneak-right-click cycles the selected tank for cases where more than one fluid is carried.
 *
 * @see "doc/design/item/backpack_upgrades.md"
 */
public class BackpackHose extends Item {

	public BackpackHose(Properties props) {
		super(props.stacksTo(1));
	}

	@Override
	public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
		ItemStack stack = player.getItemInHand(hand);
		BlockHitResult hit = getPlayerPOVHitResult(level, player, ClipContext.Fluid.SOURCE_ONLY);
		if (hit.getType() != HitResult.Type.BLOCK) return InteractionResultHolder.pass(stack);
		BlockPos pos = hit.getBlockPos();
		Direction dir = hit.getDirection();
		BlockPos target = pos.relative(dir);
		if (!level.mayInteract(player, pos) || !player.mayUseItemAt(target, dir, stack)) {
			return InteractionResultHolder.fail(stack);
		}
		if (level.isClientSide) return InteractionResultHolder.sidedSuccess(stack, true);
		ServerPlayer sp = (ServerPlayer) player;
		if (player.isShiftKeyDown()) {
			cycle(sp, stack);
			return InteractionResultHolder.sidedSuccess(stack, false);
		}
		FluidState state = level.getFluidState(pos);
		return state.isSource() && !state.isEmpty()
				? collect(sp, stack, pos, state) : place(sp, stack, pos, target);
	}

	private static void cycle(ServerPlayer player, ItemStack hose) {
		List<BackpackFluids.Tank> tanks = BackpackFluids.worn(player);
		int cur = GLBackpacks.getHoseTank(hose);
		for (int i = 1; i <= BackpackUpgrades.MAX_TANKS; i++) {
			int next = cur + i;
			if (next >= BackpackUpgrades.MAX_TANKS) next = -1;
			boolean found = false;
			for (BackpackFluids.Tank tank : tanks) {
				if (tank.index() == next) found = true;
			}
			if (found || next == -1) {
				GLBackpacks.setHoseTank(hose, next);
				return;
			}
		}
		GLBackpacks.setHoseTank(hose, -1);
	}

	private static InteractionResultHolder<ItemStack> collect(ServerPlayer player, ItemStack hose,
															  BlockPos pos, FluidState state) {
		Level level = player.level();
		FluidStack resource = new FluidStack(state.getType(), BackpackFluids.BUCKET);
		BackpackFluids.Tank tank = BackpackFluids.forFill(BackpackFluids.worn(player), resource);
		if (tank == null || BackpackFluids.fill(tank, resource, true) <= 0) {
			return InteractionResultHolder.fail(hose);
		}
		BackpackFluids.fill(tank, resource, false);
		BlockState block = level.getBlockState(pos);
		if (block.getBlock() instanceof BucketPickup pickup) pickup.pickupBlock(player, level, pos, block);
		else level.setBlock(pos, Blocks.AIR.defaultBlockState(), 11);
		GLBackpacks.setHoseTank(hose, tank.index());
		level.playSound(null, pos, SoundEvents.BUCKET_FILL, SoundSource.PLAYERS, 1.0F, 1.0F);
		level.gameEvent(player, GameEvent.FLUID_PICKUP, pos);
		return InteractionResultHolder.sidedSuccess(hose, false);
	}

	private static InteractionResultHolder<ItemStack> place(ServerPlayer player, ItemStack hose,
														   BlockPos pos, BlockPos target) {
		Level level = player.level();
		BackpackFluids.Tank tank = BackpackFluids.forDrain(BackpackFluids.worn(player), GLBackpacks.getHoseTank(hose));
		if (tank == null) return InteractionResultHolder.fail(hose);
		FluidStack fluid = tank.fluid();
		var bucket = fluid.getFluid();
		BlockState here = level.getBlockState(pos);
		boolean replaceHere = here.canBeReplaced(bucket) || here.getBlock() instanceof LiquidBlockContainer c
				&& c.canPlaceLiquid(player, level, pos, here, bucket);
		BlockPos at = replaceHere ? pos : target;
		BlockState dst = level.getBlockState(at);
		boolean replaceable = dst.canBeReplaced(bucket) || dst.getBlock() instanceof LiquidBlockContainer c
				&& c.canPlaceLiquid(player, level, at, dst, bucket);
		if (!replaceable || BackpackFluids.drain(tank, BackpackFluids.BUCKET, true).isEmpty()) {
			return InteractionResultHolder.fail(hose);
		}
		BackpackFluids.drain(tank, BackpackFluids.BUCKET, false);
		FluidState source = bucket.defaultFluidState();
		if (dst.getBlock() instanceof LiquidBlockContainer c) c.placeLiquid(level, at, dst, source);
		else level.setBlock(at, source.createLegacyBlock(), 11);
		GLBackpacks.setHoseTank(hose, tank.index());
		var sound = fluid.is(FluidTags.LAVA) ? SoundEvents.BUCKET_EMPTY_LAVA : SoundEvents.BUCKET_EMPTY;
		level.playSound(null, at, sound, SoundSource.BLOCKS, 1.0F, 1.0F);
		level.gameEvent(player, GameEvent.FLUID_PLACE, at);
		return InteractionResultHolder.sidedSuccess(hose, false);
	}

}
