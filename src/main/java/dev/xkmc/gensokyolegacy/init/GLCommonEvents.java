package dev.xkmc.gensokyolegacy.init;

import dev.xkmc.gensokyolegacy.content.block.functional.alchemypot.AlchemyPotBlockEntity;
import dev.xkmc.gensokyolegacy.content.block.functional.backpack.BackpackBlockEntity;
import dev.xkmc.gensokyolegacy.content.block.functional.treasure.TreasureBasketBlockEntity;
import dev.xkmc.gensokyolegacy.content.item.backpack.BackpackFluidHandlerItem;
import dev.xkmc.gensokyolegacy.content.item.backpack.BackpackItemHandler;
import dev.xkmc.gensokyolegacy.content.item.backpack.GLBackpacks;
import dev.xkmc.gensokyolegacy.content.item.backpack.KappaBackpackItemHandler;
import dev.xkmc.gensokyolegacy.content.item.hexbrew.HexBrew;
import dev.xkmc.gensokyolegacy.content.item.tool.NitoriWaterPistolItem;
import dev.xkmc.gensokyolegacy.content.item.tool.WaterPistolFluidHandler;
import dev.xkmc.gensokyolegacy.content.item.hexbrew.HexBrewWrapper;
import net.minecraft.core.Direction;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.capabilities.ICapabilityProvider;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.event.AttachCapabilitiesEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.fluids.capability.IFluidHandlerItem;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.server.ServerLifecycleHooks;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

@EventBusSubscriber(modid = GensokyoLegacy.MODID)
public class GLCommonEvents {

	@SubscribeEvent
	public static void attachChunkCapabilities(AttachCapabilitiesEvent<LevelChunk> event) {
		GensokyoLegacy.attach(event);
	}

	@SubscribeEvent
	public static void attachLevelCapabilities(AttachCapabilitiesEvent<Level> event) {
		GensokyoLegacy.attach(event);
	}

	@SubscribeEvent
	public static void attachBlockEntityCapabilities(AttachCapabilitiesEvent<BlockEntity> event) {
		BlockEntity be = event.getObject();
		if (be instanceof AlchemyPotBlockEntity || be instanceof TreasureBasketBlockEntity
				|| be instanceof BackpackBlockEntity) {
			event.addCapability(GensokyoLegacy.loc("block_capabilities"), new BlockEntityCaps(be));
		}
	}

	@SubscribeEvent
	public static void attachItemCapabilities(AttachCapabilitiesEvent<ItemStack> event) {
		ItemStack stack = event.getObject();
		Item item = stack.getItem();
		if (item == GLBackpacks.NITORI_BACKPACK.asItem() || item == GLBackpacks.KAPPA_BACKPACK.asItem()) {
			event.addCapability(GensokyoLegacy.loc("backpack_capabilities"),
					new BackpackStackCaps(stack, item == GLBackpacks.KAPPA_BACKPACK.asItem()));
		} else if (item == Items.GLASS_BOTTLE || isHexBottle(item)) {
			event.addCapability(GensokyoLegacy.loc("hexbottle_fluid"), new HexBottleCaps(stack));
		} else if (item instanceof NitoriWaterPistolItem) {
			event.addCapability(GensokyoLegacy.loc("water_pistol"), new WaterPistolCaps(stack));
		}
	}

	private static boolean isHexBottle(Item item) {
		for (HexBrew brew : HexBrew.values()) {
			if (brew.bottle.get() == item) return true;
		}
		return false;
	}

	private static final class BlockEntityCaps implements ICapabilityProvider {

		private final BlockEntity be;
		private @Nullable LazyOptional<IItemHandler> item;
		private @Nullable LazyOptional<IFluidHandler> fluid;

		private BlockEntityCaps(BlockEntity be) {
			this.be = be;
		}

		@Override
		public <T> LazyOptional<T> getCapability(Capability<T> cap, @Nullable Direction side) {
			if (cap == ForgeCapabilities.ITEM_HANDLER) {
				if (item == null) {
					IItemHandler handler = itemHandler(side);
					if (handler == null) return LazyOptional.empty();
					item = LazyOptional.of(() -> handler);
				}
				return item.cast();
			}
			if (cap == ForgeCapabilities.FLUID_HANDLER) {
				if (fluid == null) {
					IFluidHandler handler = fluidHandler(side);
					if (handler == null) return LazyOptional.empty();
					fluid = LazyOptional.of(() -> handler);
				}
				return fluid.cast();
			}
			return LazyOptional.empty();
		}

		@Nullable
		private IItemHandler itemHandler(@Nullable Direction side) {
			if (be instanceof AlchemyPotBlockEntity pot) return pot.getItemCap(side);
			if (be instanceof TreasureBasketBlockEntity basket) return basket.getItemCap(side);
			if (be instanceof BackpackBlockEntity backpack) return backpack.getItemCap(side);
			return null;
		}

		@Nullable
		private IFluidHandler fluidHandler(@Nullable Direction side) {
			if (be instanceof AlchemyPotBlockEntity pot) return pot.getTankCap(side);
			if (be instanceof BackpackBlockEntity backpack) return backpack.getFluidCap(side);
			return null;
		}

	}

	private static final class BackpackStackCaps implements ICapabilityProvider {

		private final ItemStack stack;
		private final boolean kappa;
		private @Nullable LazyOptional<IItemHandler> item;
		private @Nullable LazyOptional<IFluidHandlerItem> fluid;

		private BackpackStackCaps(ItemStack stack, boolean kappa) {
			this.stack = stack;
			this.kappa = kappa;
		}

		@Override
		public <T> LazyOptional<T> getCapability(Capability<T> cap, @Nullable Direction side) {
			if (cap != ForgeCapabilities.ITEM_HANDLER && cap != ForgeCapabilities.FLUID_HANDLER_ITEM)
				return LazyOptional.empty();
			MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
			UUID id = GLBackpacks.getUuid(stack);
			if (server == null || id == null) return LazyOptional.empty();
			if (cap == ForgeCapabilities.ITEM_HANDLER) {
				if (item == null) {
					IItemHandler handler = kappa
							? new KappaBackpackItemHandler(server, id) : new BackpackItemHandler(server, id);
					item = LazyOptional.of(() -> handler);
				}
				return item.cast();
			}
			if (fluid == null) fluid = LazyOptional.of(() -> new BackpackFluidHandlerItem(stack, server, id));
			return fluid.cast();
		}

	}

	private static final class WaterPistolCaps implements ICapabilityProvider {

		private final LazyOptional<IFluidHandlerItem> fluid;

		private WaterPistolCaps(ItemStack stack) {
			this.fluid = LazyOptional.of(() -> new WaterPistolFluidHandler(stack));
		}

		@Override
		public <T> LazyOptional<T> getCapability(Capability<T> cap, @Nullable Direction side) {
			return ForgeCapabilities.FLUID_HANDLER_ITEM.orEmpty(cap, fluid);
		}

	}

	private static final class HexBottleCaps implements ICapabilityProvider {

		private final ItemStack stack;
		private @Nullable LazyOptional<IFluidHandlerItem> fluid;

		private HexBottleCaps(ItemStack stack) {
			this.stack = stack;
		}

		@Override
		public <T> LazyOptional<T> getCapability(Capability<T> cap, @Nullable Direction side) {
			if (cap != ForgeCapabilities.FLUID_HANDLER_ITEM) return LazyOptional.empty();
			if (fluid == null) fluid = LazyOptional.of(() -> new HexBrewWrapper(stack));
			return fluid.cast();
		}

	}

}
