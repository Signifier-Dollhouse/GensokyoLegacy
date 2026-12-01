package dev.xkmc.gensokyolegacy.content.item.tool;

import dev.xkmc.gensokyolegacy.init.data.GLLang;
import dev.xkmc.gensokyolegacy.init.data.GLTagGen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TieredItem;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.block.AnvilBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LevelEvent;
import net.minecraft.world.level.block.state.BlockState;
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
	 * Repairs one quarter of the dropped stack's durability for one point of the wrench.
	 */
	public static void repairItemEntity(ServerPlayer player, ItemStack wrench, ItemEntity entity, InteractionHand hand) {
		ItemStack target = entity.getItem().copy();
		int repair = Math.max(1, target.getMaxDamage() * REPAIR_PERCENT / 100);
		target.setDamageValue(Math.max(0, target.getDamageValue() - repair));
		entity.setItem(target);
		entity.level().playSound(null, entity, SoundEvents.ANVIL_USE, SoundSource.PLAYERS, 0.8F, 1.4F);
		player.swing(hand, true);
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
