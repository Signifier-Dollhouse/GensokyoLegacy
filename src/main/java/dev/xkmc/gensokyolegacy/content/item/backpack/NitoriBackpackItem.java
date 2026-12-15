package dev.xkmc.gensokyolegacy.content.item.backpack;

import dev.xkmc.gensokyolegacy.content.block.functional.backpack.BackpackBlockEntity;
import dev.xkmc.gensokyolegacy.content.item.common.InvClickItem;
import dev.xkmc.l2menustacker.init.L2MenuStacker;
import dev.xkmc.l2menustacker.screen.packets.CacheMouseToClient;
import dev.xkmc.l2menustacker.screen.source.PlayerSlot;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Equipable;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/**
 * The backpack handle: right-click opens the storage, sneak-right-click a block places it, and it
 * is worn in the chest slot or a Curios slot to become a supply source.
 */
public class NitoriBackpackItem extends BlockItem implements InvClickItem, Equipable {

	public NitoriBackpackItem(Block block, Properties props) {
		super(block, props.stacksTo(1));
	}

	@Override
	public EquipmentSlot getEquipmentSlot() {
		return EquipmentSlot.CHEST;
	}

	@Override
	public Holder<SoundEvent> getEquipSound() {
		return SoundEvents.ARMOR_EQUIP_LEATHER;
	}

	@Override
	public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
		ItemStack stack = player.getItemInHand(hand);
		if (!level.isClientSide && player instanceof ServerPlayer sp) {
			PlayerSlot<?> slot = GLBackpacks.handSlot(sp, hand);
			if (slot != null) {
				GLBackpacks.ensureUuid(stack);
				BackpackMenuProvider.open(sp, slot, BackpackPage.OPEN);
			}
		}
		return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
	}

	@Override
	public InteractionResult useOn(UseOnContext ctx) {
		Player player = ctx.getPlayer();
		if (player != null && player.isShiftKeyDown()) return super.useOn(ctx);
		if (ctx.getLevel().isClientSide) return InteractionResult.SUCCESS;
		if (player instanceof ServerPlayer sp) {
			PlayerSlot<?> slot = GLBackpacks.handSlot(sp, ctx.getHand());
			if (slot != null) {
				GLBackpacks.ensureUuid(ctx.getItemInHand());
				BackpackMenuProvider.open(sp, slot, BackpackPage.OPEN);
			}
			return InteractionResult.SUCCESS;
		}
		return super.useOn(ctx);
	}

	@Override
	public void handleClick(ServerPlayer sp, PlayerSlot<?> slot) {
		L2MenuStacker.PACKET_HANDLER.toClientPlayer(new CacheMouseToClient(), sp);
		GLBackpacks.ensureUuid(slot.getItem(sp));
		BackpackMenuProvider.open(sp, slot, BackpackPage.OPEN);
	}

	@Override
	protected boolean updateCustomBlockEntityTag(BlockPos pos, Level level, @Nullable Player player,
												 ItemStack stack, BlockState state) {
		boolean ans = super.updateCustomBlockEntityTag(pos, level, player, stack, state);
		if (level.getBlockEntity(pos) instanceof BackpackBlockEntity be) {
			Component name = stack.get(DataComponents.CUSTOM_NAME);
			be.setIdentity(GLBackpacks.ensureUuid(stack), name == null ? "" : name.getString());
		}
		return ans;
	}

}
