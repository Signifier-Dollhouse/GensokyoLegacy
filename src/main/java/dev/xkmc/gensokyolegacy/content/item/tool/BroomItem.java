package dev.xkmc.gensokyolegacy.content.item.tool;

import dev.xkmc.gensokyolegacy.content.entity.broom.BroomEntity;
import dev.xkmc.gensokyolegacy.content.entity.broom.DismountBroomToServer;
import dev.xkmc.gensokyolegacy.init.GensokyoLegacy;
import dev.xkmc.gensokyolegacy.init.data.GLLang;
import dev.xkmc.gensokyolegacy.init.registrate.GLEntities;
import dev.xkmc.gensokyolegacy.init.registrate.GLItems;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import java.util.List;

/**
 * Summons the rideable {@link BroomEntity} on use. The item is never consumed: the entity is the
 * vehicle and the broom in hand only the token keeping it alive, discarded once neither hand holds one.
 */
public class BroomItem extends Item {

	public BroomItem(Properties properties) {
		super(properties.stacksTo(1));
	}

	/**
	 * Right-click to mount, right-click again to get off. Sneaking is read as
	 * "don't use", matching every other interaction item.
	 */
	@Override
	public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
		ItemStack stack = player.getItemInHand(hand);
		if (player.getVehicle() instanceof BroomEntity broom) {
			if (player.getMainHandItem().is(GLItems.MINI_HAKKERO))
				return InteractionResultHolder.pass(stack);
			// use repeats while the button is held and the mount reaches the client late, so
			// it cannot toggle the ride off: the client asks for the dismount explicitly
			if (level.isClientSide && broom.readyForUse())
				GensokyoLegacy.HANDLER.toServer(new DismountBroomToServer());
			return InteractionResultHolder.success(stack);
		}
		if (level.isClientSide) return InteractionResultHolder.success(stack);
		BroomEntity broom = GLEntities.BROOM.get().create(level);
		if (broom == null) return InteractionResultHolder.fail(stack);
		// spawn at the rider's own position: placing it ahead would teleport the rider on mount,
		// possibly through a wall
		broom.moveTo(player.getX(), player.getY(), player.getZ(), player.getYRot(), player.getXRot());
		level.addFreshEntity(broom);
		player.getCooldowns().addCooldown(GLItems.BROOM.get(), 10);
		// force: a previous ride's boarding cooldown must not swallow the summon
		return player.startRiding(broom, true) ? InteractionResultHolder.success(stack)
				: InteractionResultHolder.fail(stack);
	}

	@Override
	public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> list, TooltipFlag flag) {
		list.add(GLLang.ItemLores.BROOM_LORE.get());
	}

}