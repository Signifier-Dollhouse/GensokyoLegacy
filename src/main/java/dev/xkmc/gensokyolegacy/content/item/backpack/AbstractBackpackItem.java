package dev.xkmc.gensokyolegacy.content.item.backpack;

import dev.xkmc.gensokyolegacy.content.attachment.backpack.BackpackAir;
import dev.xkmc.gensokyolegacy.content.attachment.backpack.BackpackFlight;
import dev.xkmc.gensokyolegacy.content.attachment.backpack.BackpackFluids;
import dev.xkmc.gensokyolegacy.content.attachment.backpack.BackpackMagnet;
import dev.xkmc.gensokyolegacy.content.attachment.backpack.BackpackMechanicalArm;
import dev.xkmc.gensokyolegacy.content.block.functional.backpack.BackpackBlockEntity;
import dev.xkmc.gensokyolegacy.content.item.common.InvClickItem;
import dev.xkmc.gensokyolegacy.init.GensokyoLegacy;
import dev.xkmc.l2screentracker.init.L2ScreenTracker;
import dev.xkmc.l2screentracker.screen.packets.CacheMouseToClient;
import dev.xkmc.l2screentracker.screen.source.PlayerSlot;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Equipable;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;
import top.theillusivec4.curios.api.SlotContext;
import top.theillusivec4.curios.api.type.capability.ICurioItem;

import java.util.List;
import java.util.UUID;

/**
 * Common backpack handle behavior: right-click opens the storage, sneak-right-click a block
 * places it, a click in the inventory opens it, and it equips in the chest slot or Curios back slot.
 * The subclass fixes the {@link BackpackKind}.
 *
 * @see "doc/design/item/nitori_backpack.md"
 */
public abstract class AbstractBackpackItem extends BlockItem
		implements InvClickItem, BackpackItem, ICurioItem, Equipable {

	private final BackpackKind kind;

	protected AbstractBackpackItem(Block block, Properties props, BackpackKind kind) {
		super(block, props.stacksTo(1));
		this.kind = kind;
	}

	public BackpackKind kind() {
		return kind;
	}

	@Override
	public EquipmentSlot getEquipmentSlot() {
		return EquipmentSlot.CHEST;
	}

	@Override
	public SoundEvent getEquipSound() {
		return SoundEvents.ARMOR_EQUIP_LEATHER;
	}

	@Override
	public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
		ItemStack stack = player.getItemInHand(hand);
		if (!level.isClientSide && player instanceof ServerPlayer sp) {
			PlayerSlot<?> slot = GLBackpacks.handSlot(sp, hand);
			if (slot != null) BackpackMenuProvider.open(sp, slot, BackpackPage.OPEN, kind);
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
			if (slot != null) BackpackMenuProvider.open(sp, slot, BackpackPage.OPEN, kind);
			return InteractionResult.SUCCESS;
		}
		return super.useOn(ctx);
	}

	@Override
	public void inventoryTick(ItemStack stack, Level level, Entity entity, int slotId, boolean isSelected) {
		// 38 is the chest armor slot of the player inventory (39 is the head).
		if (entity instanceof ServerPlayer sp && slotId == 38) {
			BackpackMagnet.tickWorn(sp, stack);
			BackpackFlight.tickWorn(sp, stack);
			BackpackAir.tickWorn(sp, stack);
			BackpackFluids.tickWorn(sp, stack);
			BackpackMechanicalArm.tickWorn(sp, stack);
		}
	}

	@Override
	public void curioTick(SlotContext slotContext, ItemStack stack) {
		if (slotContext.entity() instanceof ServerPlayer sp) {
			BackpackMagnet.tickWorn(sp, stack);
			BackpackFlight.tickWorn(sp, stack);
			BackpackAir.tickWorn(sp, stack);
			BackpackFluids.tickWorn(sp, stack);
			BackpackMechanicalArm.tickWorn(sp, stack);
		}
	}

	@Override
	public void handleClick(ServerPlayer sp, PlayerSlot<?> slot) {
		L2ScreenTracker.PACKET_HANDLER.toClientPlayer(new CacheMouseToClient(), sp);
		BackpackMenuProvider.open(sp, slot, BackpackPage.OPEN, kind);
	}

	@Override
	protected boolean updateCustomBlockEntityTag(BlockPos pos, Level level, @Nullable Player player,
												 ItemStack stack, BlockState state) {
		boolean ans = super.updateCustomBlockEntityTag(pos, level, player, stack, state);
		if (level.getBlockEntity(pos) instanceof BackpackBlockEntity be) {
			Component name = stack.getHoverName();
			be.setIdentity(GLBackpacks.ensureUuid(stack), name == null ? "" : name.getString());
			be.setPower(GLBackpacks.getPower(stack));
			be.setFlightEnabled(GLBackpacks.hasFlightMarker(stack));
			be.setAir(GLBackpacks.getAir(stack));
		}
		return ans;
	}

	/**
	 * Shows the first 8 hex digits of the backpack's UUID so aliases (copies sharing storage) read
	 * as the same backpack. Never assigns a UUID on the client.
	 */
	@Override
	public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> list, TooltipFlag flag) {
		UUID id = GLBackpacks.getUuid(stack);
		if (id != null) {
			list.add(Component.literal(id.toString().substring(0, 8)).withStyle(ChatFormatting.DARK_GRAY));
		}
	}

}
