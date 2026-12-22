package dev.xkmc.gensokyolegacy.content.block.functional.backpack;

import dev.xkmc.gensokyolegacy.content.item.backpack.BackpackKind;
import dev.xkmc.gensokyolegacy.content.item.backpack.BackpackMenuProvider;
import dev.xkmc.gensokyolegacy.content.item.backpack.BackpackPage;
import dev.xkmc.gensokyolegacy.content.item.backpack.GLBackpacks;
import dev.xkmc.gensokyolegacy.content.block.deco.misc.MagicTableBlock;
import dev.xkmc.gensokyolegacy.init.registrate.block.GLBlocks;
import dev.xkmc.l2modularblock.core.BlockTemplates;
import dev.xkmc.l2modularblock.core.VoxelBuilder;
import dev.xkmc.l2modularblock.impl.BlockEntityBlockMethodImpl;
import dev.xkmc.l2modularblock.one.GetBlockItemBlockMethod;
import dev.xkmc.l2modularblock.one.ShapeBlockMethod;
import dev.xkmc.l2modularblock.one.SpecialDropBlockMethod;
import dev.xkmc.l2modularblock.mult.PlacementBlockMethod;
import dev.xkmc.l2modularblock.mult.UseItemOnBlockMethod;
import dev.xkmc.l2modularblock.mult.UseWithoutItemBlockMethod;
import dev.xkmc.l2modularblock.type.BlockMethod;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.UUID;

/**
 * Placed form of the backpack: right-click opens the storage, sneak-right-click lets a held item
 * place normally. Breaking drops a stack with the same UUID and name.
 *
 * @see "doc/design/item/nitori_backpack.md"
 */
public class BackpackBlock implements ShapeBlockMethod, UseWithoutItemBlockMethod, UseItemOnBlockMethod,
		SpecialDropBlockMethod, GetBlockItemBlockMethod, PlacementBlockMethod {

	public static final BlockMethod BE = new BlockEntityBlockMethodImpl<>(
			GLBlocks.NITORI_BACKPACK_BE, BackpackBlockEntity.class);
	public static final BlockMethod KAPPA_BE = new BlockEntityBlockMethodImpl<>(
			GLBlocks.KAPPA_BACKPACK_BE, KappaBackpackBlockEntity.class);

	// body plus the lid; the protruding straps are not part of the box
	private static final VoxelShape[] SHAPES =
			MagicTableBlock.allFaces(new VoxelBuilder(0, 0, 0, 16, 13, 11));

	private final BackpackKind kind;

	public BackpackBlock(BackpackKind kind) {
		this.kind = kind;
	}

	@Override
	public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
		return SHAPES[state.getValue(BlockTemplates.HORIZONTAL_FACING).get2DDataValue()];
	}

	/**
	 * Overrides the default horizontal template so the backpack faces the same way as the placer.
	 */
	@Override
	public @Nullable BlockState getStateForPlacement(BlockState def, BlockPlaceContext context) {
		return def.setValue(BlockTemplates.HORIZONTAL_FACING, context.getHorizontalDirection());
	}

	@Override
	public InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
		return open(level, pos, player);
	}

	@Override
	public ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
										   Player player, InteractionHand hand, BlockHitResult hit) {
		if (player.isShiftKeyDown()) return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
		InteractionResult result = open(level, pos, player);
		return result.consumesAction() ? ItemInteractionResult.SUCCESS : ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
	}

	private InteractionResult open(Level level, BlockPos pos, Player player) {
		if (level.isClientSide) return InteractionResult.SUCCESS;
		if (!(player instanceof ServerPlayer sp) || !(level.getBlockEntity(pos) instanceof BackpackBlockEntity be)) {
			return InteractionResult.PASS;
		}
		UUID id = be.getId();
		if (id == null) {
			id = UUID.randomUUID();
			be.setIdentity(id, "");
		}
		BackpackMenuProvider.open(sp, pos, id, BackpackPage.OPEN, kind);
		return InteractionResult.SUCCESS;
	}

	@Override
	public List<ItemStack> getDrops(BlockState state, LootParams.Builder builder) {
		ItemStack stack = new ItemStack(state.getBlock().asItem());
		if (builder.getOptionalParameter(LootContextParams.BLOCK_ENTITY) instanceof BackpackBlockEntity be) {
			GLBackpacks.copyIdentity(stack, be.getId(), be.getName());
			restoreCharge(stack, be);
		}
		return List.of(stack);
	}

	@Override
	public ItemStack getCloneItemStack(BlockGetter world, BlockPos pos, BlockState state) {
		ItemStack stack = new ItemStack(state.getBlock().asItem());
		if (world.getBlockEntity(pos) instanceof BackpackBlockEntity be) {
			GLBackpacks.copyIdentity(stack, be.getId(), be.getName());
			restoreCharge(stack, be);
		}
		return stack;
	}

	private static void restoreCharge(ItemStack stack, BackpackBlockEntity be) {
		GLBackpacks.setPower(stack, be.getPower());
		if (be.isFlightEnabled()) GLBackpacks.ensureFlightMarker(stack);
		else GLBackpacks.clearFlightMarker(stack);
		GLBackpacks.setAir(stack, be.getAir());
	}

}
