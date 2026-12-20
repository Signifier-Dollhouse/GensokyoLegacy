package dev.xkmc.gensokyolegacy.content.item.tool;

import dev.xkmc.danmakuapi.api.DanmakuUseEvent;
import dev.xkmc.danmakuapi.content.entity.ItemBulletEntity;
import dev.xkmc.danmakuapi.content.spell.item.SpellContainer;
import dev.xkmc.danmakuapi.content.spell.mover.RectMover;
import dev.xkmc.gensokyolegacy.content.entity.misc.WaterDropletBulletEntity;
import dev.xkmc.gensokyolegacy.init.registrate.GLEntities;
import dev.xkmc.l2library.content.raytrace.RayTraceUtil;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Nitori's water pistol, and what it does held as a pair: one stack throws a single droplet, one in each hand
 * throws a fan from both barrels. Both stacks are real, so the pair needs water on both sides and each hand
 * draws its own sheet; nothing here is visual-only.
 *
 * @see "doc/design/item/nitori_water_pistol.md"
 */
public class NitoriWaterPistolItem extends WaterPistolItem {

	/**
	 * Droplets per trigger: one from a single pistol, five from each barrel of the pair.
	 */
	private static final int SINGLE_SHOTS = 1;
	private static final int PAIR_SHOTS = 10;
	/**
	 * Water per trigger, in mB: what a single pistol spends, and what each pistol of the pair spends.
	 */
	private static final int SINGLE_COST = 10;
	private static final int PAIR_COST = 20;
	/**
	 * The cone the pair throws in, in degrees. A single pistol fires straight down the view.
	 */
	private static final float SPREAD_YAW = 20.0F;
	private static final float SPREAD_PITCH = 12.0F;
	/**
	 * Throw speed in blocks per tick, and the fall acceleration in blocks per tick squared: the pair's volley
	 * falls twice as hard as a single pistol's shot.
	 */
	private static final double SPEED = 3.0;
	private static final Vec3 SINGLE_FALL = new Vec3(0, -0.01, 0);
	private static final Vec3 PAIR_FALL = new Vec3(0, -0.02, 0);
	/**
	 * Recovery of the pair, in ticks. The single pistol keeps the base item's five.
	 */
	private static final int PAIR_COOLDOWN = 10;

	public NitoriWaterPistolItem(Properties properties) {
		super(properties);
	}

	@Override
	protected int shotCost(Player player, InteractionHand hand, ItemStack stack) {
		return paired(player) ? PAIR_COST : SINGLE_COST;
	}

	/**
	 * A shot starts the bow-draw use action: while the button is down the arm pose and the first-person pull play
	 * exactly as a bow's do, and the use ends on release.
	 */
	@Override
	protected InteractionResultHolder<ItemStack> shoot(Level level, Player player, InteractionHand hand, int cost) {
		boolean paired = paired(player);
		InteractionResultHolder<ItemStack> result = super.shoot(level, player, hand, cost);
		if (result.getResult().consumesAction()) {
			player.startUsingItem(hand);
			if (paired) {
				consumeShot(player.getItemInHand(hand == InteractionHand.MAIN_HAND
						? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND), cost);
				player.getCooldowns().addCooldown(this, PAIR_COOLDOWN);
			}
		}
		return result;
	}

	@Override
	public int getUseDuration(ItemStack stack, LivingEntity entity) {
		return 72000;
	}

	@Override
	public UseAnim getUseAnimation(ItemStack stack) {
		return UseAnim.BOW;
	}

	/**
	 * True pair: a pistol in each hand, both with enough water to pay their share. A dry second pistol drops
	 * the trigger back to the single shot rather than firing a volley it cannot pay for.
	 */
	private static boolean paired(Player player) {
		ItemStack main = player.getMainHandItem();
		ItemStack off = player.getOffhandItem();
		return main.getItem() instanceof NitoriWaterPistolItem
				&& off.getItem() instanceof NitoriWaterPistolItem
				&& getWater(main) >= PAIR_COST && getWater(off) >= PAIR_COST;
	}

	/**
	 * Replaces the base throw with the volley. The bullet the base class built is left unused: this hook exists
	 * so a shooter can change what a shot is without restating the rest of the throw (the event, the sound,
	 * the tank check and the cooldown all stay in the base item).
	 */
	@Override
	protected void spawnBullet(ItemBulletEntity danmaku, Player player, Level level, DanmakuUseEvent event) {
		ItemStack stack = bulletStack(player, event);
		Vec3 origin = RayTraceUtil.getRayTerm(player.getEyePosition(), player.getXRot(), player.getYRot(), 2);
		int shots = paired(player) ? PAIR_SHOTS : SINGLE_SHOTS;
		Vec3 fall = shots > 1 ? PAIR_FALL : SINGLE_FALL;
		var random = player.getRandom();
		for (int i = 0; i < shots; i++) {
			float pitch = player.getXRot();
			float yaw = player.getYRot();
			if (shots > 1) {
				pitch += (random.nextFloat() - 0.5F) * SPREAD_PITCH;
				yaw += (random.nextFloat() - 0.5F) * SPREAD_YAW;
			}
			Vec3 dir = RayTraceUtil.getRayTerm(Vec3.ZERO, pitch, yaw, SPEED);
			ItemBulletEntity bullet = new WaterDropletBulletEntity(GLEntities.WATER_DROPLET.get(), player, level);
			bullet.setItem(stack);
			// the mover is absolute, so its origin has to be the point the bullet starts from
			bullet.mover = new RectMover(origin, dir, fall);
			bullet.setup(type.damage(), life(), false, type.bypass(), dir);
			bullet.moveTo(origin);
			level.addFreshEntity(bullet);
			if (player instanceof ServerPlayer sp) SpellContainer.track(sp, bullet);
		}
	}

}
