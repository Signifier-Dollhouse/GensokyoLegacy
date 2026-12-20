package dev.xkmc.gensokyolegacy.content.item.tool;

import dev.xkmc.danmakuapi.api.DanmakuUseEvent;
import dev.xkmc.danmakuapi.content.entity.ItemBulletEntity;
import dev.xkmc.danmakuapi.content.item.DanmakuItem;
import dev.xkmc.danmakuapi.init.registrate.DanmakuItems;
import dev.xkmc.gensokyolegacy.content.entity.misc.WaterDropletBulletEntity;
import dev.xkmc.gensokyolegacy.init.data.GLLang;
import dev.xkmc.gensokyolegacy.init.registrate.GLEntities;
import dev.xkmc.gensokyolegacy.init.registrate.GLItems;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.SimpleFluidContent;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Water pistol: one droplet per shot from a 100-shot tank, refilled by right-clicking water.
 */
public class WaterPistolItem extends DanmakuItem {

	public static final int CAPACITY = 1000;
	public static final int SHOT_COST = 10;
	public static final int MAX_SHOTS = CAPACITY / SHOT_COST;
	public static final int BAR_COLOR = 0x3F76E4;

	public WaterPistolItem(Properties properties) {
		super(properties, DanmakuItems.Bullet.BALL, DyeColor.BLUE, 0.7F);
	}

	public static FluidStack getFluid(ItemStack stack) {
		SimpleFluidContent content = GLItems.WATER_PISTOL_TANK.get(stack);
		return content == null ? FluidStack.EMPTY : content.copy();
	}

	public static int getWater(ItemStack stack) {
		return getFluid(stack).getAmount();
	}

	public static void setFluid(ItemStack stack, FluidStack fluid) {
		if (fluid.isEmpty()) stack.remove(GLItems.WATER_PISTOL_TANK.get());
		else stack.set(GLItems.WATER_PISTOL_TANK.get(), SimpleFluidContent.copyOf(fluid));
	}

	public static void setWater(ItemStack stack, int amount) {
		amount = Mth.clamp(amount, 0, CAPACITY);
		if (amount == 0) setFluid(stack, FluidStack.EMPTY);
		else setFluid(stack, new FluidStack(Fluids.WATER, amount));
	}

	/**
	 * Spends water for one trigger.
	 */
	protected static void consumeShot(ItemStack stack, int cost) {
		FluidStack fluid = getFluid(stack);
		int amount = fluid.getAmount() - cost;
		setFluid(stack, amount <= 0 ? FluidStack.EMPTY : fluid.copyWithAmount(amount));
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
		if (!fluid.is(FluidTags.WATER) || fluid.getAmount() < cost) {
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
		if (!(other.getItem() instanceof WaterPistolItem) || getWater(other) >= CAPACITY) return null;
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
	 * Water one trigger costs, in mB. A pistol that fires a fan overrides it; the plain one always spends
	 * one droplet's worth.
	 */
	protected int shotCost(Player player, InteractionHand hand, ItemStack stack) {
		return SHOT_COST;
	}

	/**
	 * Posts the throw event, throws, and pays the water. Split out so a subclass changes the cost, the
	 * droplet count and the cooldown without restating the refill and the water check.
	 */
	protected InteractionResultHolder<ItemStack> shoot(Level level, Player player, InteractionHand hand, int cost) {
		InteractionResultHolder<ItemStack> result = super.use(level, player, hand);
		if (result.getResult().consumesAction()) consumeShot(player.getItemInHand(hand), cost);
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
	public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> list, TooltipFlag flag) {
		super.appendHoverText(stack, context, list, flag);
		list.add(GLLang.ItemCommon.WATER_TANK.get(getWater(stack), CAPACITY));
	}

}
