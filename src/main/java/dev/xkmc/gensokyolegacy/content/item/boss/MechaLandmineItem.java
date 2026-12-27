package dev.xkmc.gensokyolegacy.content.item.boss;

import dev.xkmc.gensokyolegacy.content.entity.boss.mecha.MechaConst;
import dev.xkmc.gensokyolegacy.content.entity.boss.mecha.projectile.MechaLandmine;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** A picked-up landmine. One item is one mine: the stack cannot be stockpiled. */
public class MechaLandmineItem extends Item {

	public MechaLandmineItem(Properties properties) {
		super(properties);
	}

	@Override
	public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
		ItemStack stack = player.getItemInHand(hand);
		if (!level.isClientSide()) {
			Vec3 look = player.getLookAngle();
			MechaLandmine mine = new MechaLandmine(level, player);
			mine.launch(player, player.getEyePosition()
							.add(look.scale(MechaConst.LANDMINE_PLAYER_OFFSET))
							.add(0, -MechaConst.LANDMINE_PLAYER_DROP, 0),
					look, MechaConst.LANDMINE_PLAYER_SPEED, MechaConst.LANDMINE_PLAYER_UP);
			level.addFreshEntity(mine);
		}
		player.awardStat(Stats.ITEM_USED.get(this));
		if (!player.getAbilities().instabuild) stack.shrink(1);
		return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
	}

}
