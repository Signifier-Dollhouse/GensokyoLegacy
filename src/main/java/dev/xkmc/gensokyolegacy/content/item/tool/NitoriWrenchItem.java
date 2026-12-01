package dev.xkmc.gensokyolegacy.content.item.tool;

import dev.xkmc.gensokyolegacy.init.data.GLLang;
import dev.xkmc.gensokyolegacy.init.data.GLTagGen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.AnvilBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LevelEvent;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.Tags;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Repairs dropped gear and damaged anvils.
 *
 * @see "doc/design/item/nitori_wrench.md"
 */
public class NitoriWrenchItem extends Item {

	public static final int DURABILITY = 64;
	public static final int REPAIR_PERCENT = 25;
	public static final int ITEM_COST = 1;
	public static final int ANVIL_COST = 8;

	public NitoriWrenchItem(Properties properties) {
		super(properties.durability(DURABILITY));
	}

	/**
	 * Whether the wrench may repair this stack: a damaged tool or armor piece whose repair material contains an
	 * ingot, or an item listed in the extra repairable tag.
	 */
	public static boolean canRepair(ItemStack stack) {
		if (!stack.isDamageableItem() || !stack.isDamaged()) return false;
		if (stack.is(GLTagGen.WRENCH_REPAIRABLE)) return true;
		return hasIngotRepairMaterial(stack);
	}

	private static boolean hasIngotRepairMaterial(ItemStack stack) {
		var ingots = BuiltInRegistries.ITEM.getTag(Tags.Items.INGOTS);
		if (ingots.isEmpty()) return false;
		for (var holder : ingots.get()) {
			if (stack.getItem().isValidRepairItem(stack, new ItemStack(holder.value()))) return true;
		}
		return false;
	}

	/**
	 * Repairs the item entity under the crosshair. Items are not pickable, so the trace has to include them
	 * itself instead of waiting for an interaction event.
	 */
	@Override
	public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
		ItemStack wrench = player.getItemInHand(hand);
		ItemEntity target = findItemEntity(level, player);
		if (target == null) return InteractionResultHolder.pass(wrench);
		if (player instanceof ServerPlayer sp) {
			repairItemEntity(sp, wrench, target, hand);
		}
		return InteractionResultHolder.success(wrench);
	}

	/**
	 * The repairable item entity under the crosshair, or null: the nearest one not hidden behind a block.
	 */
	@Nullable
	private static ItemEntity findItemEntity(Level level, Player player) {
		double range = player.entityInteractionRange();
		Vec3 from = player.getEyePosition();
		Vec3 to = from.add(player.getViewVector(1.0F).scale(range));
		AABB area = player.getBoundingBox().expandTowards(to.subtract(from)).inflate(1);
		EntityHitResult hit = ProjectileUtil.getEntityHitResult(player, from, to, area,
				e -> e instanceof ItemEntity item && canRepair(item.getItem()), range * range);
		if (hit == null) return null;
		BlockHitResult block = level.clip(new ClipContext(from, to, ClipContext.Block.OUTLINE,
				ClipContext.Fluid.NONE, player));
		if (block.getType() != HitResult.Type.MISS &&
				from.distanceToSqr(block.getLocation()) < from.distanceToSqr(hit.getLocation())) return null;
		return (ItemEntity) hit.getEntity();
	}

	/**
	 * Repairs chipped and damaged anvils before the anvil menu opens; a pristine anvil passes through.
	 */
	@Override
	public InteractionResult onItemUseFirst(ItemStack stack, UseOnContext context) {
		Level level = context.getLevel();
		BlockPos pos = context.getClickedPos();
		BlockState state = level.getBlockState(pos);
		if (!isBrokenAnvil(state) || context.getPlayer() == null) return InteractionResult.PASS;
		if (context.getPlayer() instanceof ServerPlayer sp && level instanceof ServerLevel server) {
			repairAnvil(sp, stack, server, pos, state, context.getHand());
		}
		return InteractionResult.SUCCESS;
	}

	/**
	 * Repairs one quarter of the dropped stack's durability for one point of the wrench.
	 */
	public static void repairItemEntity(ServerPlayer player, ItemStack wrench, ItemEntity entity, InteractionHand hand) {
		ItemStack target = entity.getItem().copy();
		int repair = Math.max(1, target.getMaxDamage() * REPAIR_PERCENT / 100);
		target.setDamageValue(Math.max(0, target.getDamageValue() - repair));
		entity.setItem(target);
		entity.level().playSound(null, entity, SoundEvents.ANVIL_USE, SoundSource.PLAYERS, 0.8F, 1.4F);
		wrench.hurtAndBreak(ITEM_COST, player, LivingEntity.getSlotForHand(hand));
	}

	public static boolean isBrokenAnvil(BlockState state) {
		return state.is(Blocks.CHIPPED_ANVIL) || state.is(Blocks.DAMAGED_ANVIL);
	}

	/**
	 * Moves a chipped or damaged anvil one stage back towards pristine, for eight points of the wrench.
	 */
	public static void repairAnvil(ServerPlayer player, ItemStack wrench, ServerLevel level, BlockPos pos,
								   BlockState state, InteractionHand hand) {
		BlockState fixed = repairedAnvil(state);
		if (fixed == null) return;
		level.setBlock(pos, fixed, Block.UPDATE_CLIENTS);
		level.levelEvent(LevelEvent.SOUND_ANVIL_USED, pos, 0);
		player.swing(hand, true);
		wrench.hurtAndBreak(ANVIL_COST, player, LivingEntity.getSlotForHand(hand));
	}

	@Nullable
	private static BlockState repairedAnvil(BlockState state) {
		if (state.is(Blocks.DAMAGED_ANVIL))
			return Blocks.CHIPPED_ANVIL.defaultBlockState().setValue(AnvilBlock.FACING, state.getValue(AnvilBlock.FACING));
		if (state.is(Blocks.CHIPPED_ANVIL))
			return Blocks.ANVIL.defaultBlockState().setValue(AnvilBlock.FACING, state.getValue(AnvilBlock.FACING));
		return null;
	}

	@Override
	public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> list, TooltipFlag flag) {
		list.add(GLLang.ItemLores.NITORI_WRENCH_LORE.get());
		list.add(GLLang.ItemCommon.WRENCH_REPAIR.get());
		list.add(GLLang.ItemCommon.WRENCH_ANVIL.get());
	}

}
