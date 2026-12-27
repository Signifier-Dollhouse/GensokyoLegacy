package dev.xkmc.gensokyolegacy.content.item.tool;

import dev.xkmc.danmakuapi.api.DanmakuUseEvent;
import dev.xkmc.danmakuapi.content.entity.ItemBulletEntity;
import dev.xkmc.danmakuapi.content.item.DanmakuItem;
import dev.xkmc.danmakuapi.content.spell.item.SpellContainer;
import dev.xkmc.danmakuapi.content.spell.mover.RectMover;
import dev.xkmc.danmakuapi.init.registrate.DanmakuItems;
import dev.xkmc.gensokyolegacy.content.client.render.WaterPistolArmPose;
import dev.xkmc.gensokyolegacy.content.entity.misc.WaterDropletBulletEntity;
import dev.xkmc.gensokyolegacy.init.data.GLLang;
import dev.xkmc.gensokyolegacy.init.registrate.GLEntities;
import dev.xkmc.gensokyolegacy.init.registrate.GLParticles;
import dev.xkmc.gensokyolegacy.init.registrate.GLItems;
import dev.xkmc.gensokyolegacy.init.registrate.GLSounds;
import dev.xkmc.l2library.util.raytrace.RayTraceUtil;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;
import net.minecraftforge.fluids.FluidStack;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.function.Consumer;

/**
 * Nitori's water pistol: one stack throws a single droplet, one in each hand throws a fan from both barrels.
 * Both stacks are real, so the pair needs water on both sides and each hand draws its own sheet; nothing here is
 * visual-only. One droplet per shot from a 100-shot tank, refilled by right-clicking water.
 *
 * @see "doc/design/item/nitori_water_pistol.md"
 */
public class NitoriWaterPistolItem extends DanmakuItem {

	/**
	 * Droplets per trigger: one from a single pistol, five from each barrel of the pair.
	 */
	private static final int SINGLE_SHOTS = 1;
	private static final int PAIR_SHOTS = 10;
	/**
	 * Tank size, and the water per trigger in mB: what a single pistol spends, and what each pistol of the pair
	 * spends.
	 */
	public static final int CAPACITY = 1000;
	private static final int SINGLE_COST = 10;
	private static final int PAIR_COST = 20;
	public static final int BAR_COLOR = 0x3F76E4;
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
	/**
	 * How far along the view the muzzle flash sits, in blocks.
	 */
	private static final double MUZZLE_OFFSET = 0.9;

	public NitoriWaterPistolItem(Properties properties) {
		super(properties, DanmakuItems.Bullet.BALL, DyeColor.BLUE, 0.7F);
	}

	public static FluidStack getFluid(ItemStack stack) {
		FluidStack content = GLItems.WATER_PISTOL_TANK.get(stack);
		return content == null ? FluidStack.EMPTY : content.copy();
	}

	public static int getWater(ItemStack stack) {
		return getFluid(stack).getAmount();
	}

	public static void setFluid(ItemStack stack, FluidStack fluid) {
		if (fluid.isEmpty()) GLItems.WATER_PISTOL_TANK.remove(stack);
		else GLItems.WATER_PISTOL_TANK.set(stack, fluid.copy());
	}

	public static void setWater(ItemStack stack, int amount) {
		amount = Mth.clamp(amount, 0, CAPACITY);
		if (amount == 0) setFluid(stack, FluidStack.EMPTY);
		else setFluid(stack, new FluidStack(Fluids.WATER, amount));
	}

	/**
	 * Model-override value for {@code gensokyolegacy:nitori_water_pistol_hand}: 1 in the main hand,
	 * 2 in the off hand, 0 otherwise.
	 */
	public static float handPredicate(ItemStack stack, Level level, LivingEntity entity, int seed) {
		if (entity == null) return 0;
		if (entity.getMainHandItem() == stack) return 1;
		return entity.getOffhandItem() == stack ? 2 : 0;
	}

	/**
	 * Spends water for one trigger.
	 */
	protected static void consumeShot(ItemStack stack, int cost) {
		FluidStack fluid = getFluid(stack);
		int amount = fluid.getAmount() - cost;
		if (amount <= 0) {
			setFluid(stack, FluidStack.EMPTY);
		} else {
			FluidStack next = fluid.copy();
			next.setAmount(amount);
			setFluid(stack, next);
		}
	}

	@Override
	protected int cooldown() {
		return 5;
	}

	@Override
	protected boolean consume() {
		return false;
	}

	@Override
	protected ItemStack bulletStack(Player player, DanmakuUseEvent event) {
		return GLItems.DROPLET.asStack();
	}

	@Override
	protected ItemBulletEntity newBullet(Player player, Level level) {
		return new WaterDropletBulletEntity(GLEntities.WATER_DROPLET.get(), player, level);
	}

	/**
	 * The gunshot replaces the shared danmaku throw sound; the server plays it so every client hears one shot, not
	 * the client's prediction plus the server's broadcast.
	 */
	@Override
	protected void playThrowSound(Level level, Player player) {
		if (level.isClientSide) return;
		level.playSound(null, player, GLSounds.GUN_SHOT.get(), SoundSource.PLAYERS, 1.0F, 1.0F);
	}

	@Override
	public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
		ItemStack stack = player.getItemInHand(hand);
		BlockHitResult water = waterHit(level, player);
		if (water != null) {
			if (!level.isClientSide) {
				if (getWater(stack) < CAPACITY) {
					setWater(stack, CAPACITY);
					level.playSound(null, water.getBlockPos(), SoundEvents.BUCKET_FILL, SoundSource.PLAYERS, 1.0F, 1.0F);
				} else {
					refillOther(level, player, hand, water.getBlockPos());
				}
			}
			return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
		}
		int cost = shotCost(player, hand, stack);
		FluidStack fluid = getFluid(stack);
		if (!fluid.getFluid().is(FluidTags.WATER) || fluid.getAmount() < cost) {
			return InteractionResultHolder.fail(stack);
		}
		return shoot(level, player, hand, cost);
	}

	/**
	 * The other hand's stack when it is a water pistol that still has room, else null. Both sides ask this so
	 * the client predicts exactly the refill the server performs.
	 */
	@Nullable
	private static ItemStack otherPistolWithRoom(Player player, InteractionHand hand) {
		ItemStack other = player.getItemInHand(hand == InteractionHand.MAIN_HAND
				? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND);
		if (!(other.getItem() instanceof NitoriWaterPistolItem) || getWater(other) >= CAPACITY) return null;
		return other;
	}

	/**
	 * The other hand's pistol takes the click when the used one is already full, so a pair fills one barrel per
	 * click without the full one hiding the empty one. Returns whether it filled anything.
	 */
	private static boolean refillOther(Level level, Player player, InteractionHand hand, BlockPos pos) {
		ItemStack other = otherPistolWithRoom(player, hand);
		if (other == null) return false;
		setWater(other, CAPACITY);
		level.playSound(null, pos, SoundEvents.BUCKET_FILL, SoundSource.PLAYERS, 1.0F, 1.0F);
		return true;
	}

	/**
	 * Water one trigger costs, in mB: one droplet's worth for a single pistol, the pair's share per barrel.
	 */
	private int shotCost(Player player, InteractionHand hand, ItemStack stack) {
		return paired(player) ? PAIR_COST : SINGLE_COST;
	}

	/**
	 * Posts the throw event, throws, and pays the water; the pair also pays its second stack and stamps its own
	 * recovery.
	 */
	private InteractionResultHolder<ItemStack> shoot(Level level, Player player, InteractionHand hand, int cost) {
		boolean paired = paired(player);
		InteractionResultHolder<ItemStack> result = super.use(level, player, hand);
		if (result.getResult().consumesAction()) {
			consumeShot(player.getItemInHand(hand), cost);
			// a shot starts the bow-draw use action: the arm pose and the first-person pull, ended on release
			player.startUsingItem(hand);
			if (level.isClientSide) {
				// the flash is drawn client-side so the shooter sees it at once, without a server round trip
				Vec3 muzzle = RayTraceUtil.getRayTerm(player.getEyePosition(), player.getXRot(), player.getYRot(), MUZZLE_OFFSET);
				Minecraft.getInstance().levelRenderer.addParticle(GLParticles.GUN_SHOT.get(), false,
						muzzle.x, muzzle.y, muzzle.z, 0.0, 0.0, 0.0);
			}
			if (paired) {
				consumeShot(player.getItemInHand(hand == InteractionHand.MAIN_HAND
						? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND), cost);
				player.getCooldowns().addCooldown(this, PAIR_COOLDOWN);
			}
		}
		return result;
	}

	@Override
	public InteractionResult useOn(UseOnContext context) {
		Level level = context.getLevel();
		BlockPos pos = context.getClickedPos();
		var fluid = level.getFluidState(pos);
		if (!fluid.is(FluidTags.WATER) || !fluid.isSource()) return InteractionResult.PASS;
		ItemStack stack = context.getItemInHand();
		if (getWater(stack) >= CAPACITY) {
			Player player = context.getPlayer();
			if (player == null || otherPistolWithRoom(player, context.getHand()) == null) return InteractionResult.PASS;
			if (!level.isClientSide) refillOther(level, player, context.getHand(), pos);
			return InteractionResult.sidedSuccess(level.isClientSide);
		}
		if (!level.isClientSide) {
			setWater(stack, CAPACITY);
			level.playSound(null, pos, SoundEvents.BUCKET_FILL, SoundSource.PLAYERS, 1.0F, 1.0F);
		}
		return InteractionResult.sidedSuccess(level.isClientSide);
	}

	/**
	 * The still water source the player aims at, or null when the aim is not at one.
	 */
	private static @Nullable BlockHitResult waterHit(Level level, Player player) {
		BlockHitResult hit = getPlayerPOVHitResult(level, player, ClipContext.Fluid.SOURCE_ONLY);
		if (hit.getType() != HitResult.Type.BLOCK) return null;
		var fluid = level.getFluidState(hit.getBlockPos());
		return fluid.is(FluidTags.WATER) && fluid.isSource() ? hit : null;
	}

	@Override
	public int getUseDuration(ItemStack stack) {
		return 72000;
	}

	@Override
	public UseAnim getUseAnimation(ItemStack stack) {
		return UseAnim.BOW;
	}

	/**
	 * Keeps firing while the button is held: once the cooldown runs out, each use tick throws the next shot at
	 * the same 5/10-tick pace as clicking again. The use action stays alive so the bow pose holds.
	 */
	@Override
	public void onUseTick(Level level, LivingEntity livingEntity, ItemStack stack, int remainingUseDuration) {
		if (!(livingEntity instanceof Player player)) return;
		if (player.getCooldowns().isOnCooldown(this)) return;
		InteractionHand hand = livingEntity.getUsedItemHand();
		int cost = shotCost(player, hand, stack);
		FluidStack fluid = getFluid(stack);
		if (!fluid.getFluid().is(FluidTags.WATER) || fluid.getAmount() < cost) return;
		shoot(level, player, hand, cost);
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

	@Override
	public void initializeClient(Consumer<IClientItemExtensions> consumer) {
		consumer.accept(WaterPistolArmPose.INSTANCE);
	}

	@Override
	public boolean isBarVisible(ItemStack stack) {
		return true;
	}

	@Override
	public int getBarWidth(ItemStack stack) {
		return Mth.clamp(Math.round(13.0F * getWater(stack) / CAPACITY), 0, 13);
	}

	@Override
	public int getBarColor(ItemStack stack) {
		return BAR_COLOR;
	}

	@Override
	public void appendHoverText(ItemStack stack, Level level, List<Component> list, TooltipFlag flag) {
		super.appendHoverText(stack, level, list, flag);
		list.add(GLLang.ItemCommon.WATER_TANK.get(getWater(stack), CAPACITY));
	}

}
