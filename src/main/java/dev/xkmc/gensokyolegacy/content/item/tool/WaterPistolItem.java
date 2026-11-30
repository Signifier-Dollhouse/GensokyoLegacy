package dev.xkmc.gensokyolegacy.content.item.tool;

import dev.xkmc.danmakuapi.api.DanmakuUseEvent;
import dev.xkmc.danmakuapi.content.item.DanmakuItem;
import dev.xkmc.danmakuapi.init.registrate.DanmakuItems;
import dev.xkmc.gensokyolegacy.init.data.GLLang;
import dev.xkmc.gensokyolegacy.init.registrate.GLItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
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
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.capabilities.ICapabilityProvider;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandlerItem;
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

	private static void consumeShot(ItemStack stack) {
		FluidStack fluid = getFluid(stack);
		int amount = fluid.getAmount() - SHOT_COST;
		FluidStack next = fluid.copy();
		next.setAmount(amount);
		setFluid(stack, amount <= 0 ? FluidStack.EMPTY : next);
	}

	/**
	 * Forge 1.20.1 has no item capability registry; the handler is attached per stack instead.
	 */
	@Override
	public @Nullable ICapabilityProvider initCapabilities(ItemStack stack, @Nullable CompoundTag nbt) {
		return new ICapabilityProvider() {
			private final LazyOptional<IFluidHandlerItem> handler =
					LazyOptional.of(() -> new WaterPistolFluidHandler(stack));

			@Override
			public <T> LazyOptional<T> getCapability(Capability<T> cap, @Nullable Direction side) {
				return ForgeCapabilities.FLUID_HANDLER_ITEM.orEmpty(cap, handler);
			}
		};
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
	public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
		ItemStack stack = player.getItemInHand(hand);
		BlockHitResult water = waterHit(level, player);
		if (water != null) {
			if (!level.isClientSide && getWater(stack) < CAPACITY) {
				setWater(stack, CAPACITY);
				level.playSound(null, water.getBlockPos(), SoundEvents.BUCKET_FILL, SoundSource.PLAYERS, 1.0F, 1.0F);
			}
			return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
		}
		FluidStack fluid = getFluid(stack);
		if (!fluid.getFluid().is(FluidTags.WATER) || fluid.getAmount() < SHOT_COST) {
			return InteractionResultHolder.fail(stack);
		}
		InteractionResultHolder<ItemStack> result = super.use(level, player, hand);
		if (result.getResult().consumesAction()) consumeShot(stack);
		return result;
	}

	@Override
	public InteractionResult useOn(UseOnContext context) {
		Level level = context.getLevel();
		BlockPos pos = context.getClickedPos();
		var fluid = level.getFluidState(pos);
		if (!fluid.is(FluidTags.WATER) || !fluid.isSource()) return InteractionResult.PASS;
		ItemStack stack = context.getItemInHand();
		if (getWater(stack) >= CAPACITY) return InteractionResult.PASS;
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
	public void appendHoverText(ItemStack stack, Level level, List<Component> list, TooltipFlag flag) {
		super.appendHoverText(stack, level, list, flag);
		list.add(GLLang.ItemCommon.WATER_TANK.get(getWater(stack), CAPACITY));
	}

}
