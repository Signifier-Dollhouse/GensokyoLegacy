package dev.xkmc.gensokyolegacy.content.item.backpack;

import com.tterrag.registrate.util.entry.BlockEntityEntry;
import com.tterrag.registrate.util.entry.BlockEntry;
import com.tterrag.registrate.util.entry.ItemEntry;
import dev.xkmc.gensokyolegacy.content.block.functional.backpack.BackpackBlock;
import dev.xkmc.gensokyolegacy.content.block.functional.backpack.BackpackBlockEntity;
import dev.xkmc.gensokyolegacy.content.block.functional.backpack.KappaBackpackBlockEntity;
import dev.xkmc.gensokyolegacy.init.GensokyoLegacy;
import dev.xkmc.gensokyolegacy.compat.l2lib.DCReg;
import dev.xkmc.gensokyolegacy.compat.l2lib.DCVal;
import dev.xkmc.gensokyolegacy.init.registrate.GLItems;
import dev.xkmc.l2modularblock.BlockTemplates;
import dev.xkmc.l2modularblock.DelegateBlock;
import dev.xkmc.l2screentracker.screen.source.PlayerSlot;
import net.minecraft.client.renderer.block.model.BlockModel;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.IntTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.Unit;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.material.MapColor;
import net.minecraftforge.client.model.generators.ModelFile;
import net.minecraftforge.client.model.generators.loaders.SeparateTransformsModelBuilder;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * The UUID component and the content rules shared by the item, the handler and the menus.
 */
public class GLBackpacks {

	public static final ItemEntry<Item> EMPTY_UPGRADE, KAPPA_MAGNET, IRON_DRAGONFLY, AIR_TANK,
			FLUID_TANK, STACKING_UPGRADE, FLUID_STACKING_UPGRADE, DOLL_UPGRADE,
			MECHANICAL_ARM;
	public static final ItemEntry<BackpackHose> BACKPACK_HOSE;

	public static final BlockEntry<DelegateBlock> NITORI_BACKPACK;
	public static final BlockEntityEntry<BackpackBlockEntity> NITORI_BACKPACK_BE;
	public static final BlockEntry<DelegateBlock> KAPPA_BACKPACK;
	public static final BlockEntityEntry<KappaBackpackBlockEntity> KAPPA_BACKPACK_BE;

	private static final DCReg DC = DCReg.of(GensokyoLegacy.REG);

	public static final DCVal<UUID> DC_BACKPACK_ID = DC.uuid("backpack_id");
	public static final DCVal<Long> DC_FLIGHT_POWER = DC.longVal("flight_power");
	public static final DCVal<Unit> DC_FLIGHT_ENABLED = DC.unit("flight_enabled");
	public static final DCVal<Long> DC_AIR_UNITS = DC.longVal("air_units");
	public static final DCVal<Integer> DC_HOSE_TANK = DC.intVal("hose_tank");
	public static final DCVal<Integer> DC_ARM_STATE = DC.intVal("arm_state");
	public static final DCVal<List<ItemStack>> DC_ARM_ITEMS = new DCVal<>("arm_items", new DCVal.Ser<>() {
		@Override
		public List<ItemStack> read(Tag tag) {
			if (!(tag instanceof ListTag list)) return List.of();
			List<ItemStack> ans = new ArrayList<>(list.size());
			for (int i = 0; i < list.size(); i++) ans.add(ItemStack.of(list.getCompound(i)));
			return ans;
		}

		@Override
		public Tag write(List<ItemStack> val) {
			ListTag list = new ListTag();
			for (ItemStack stack : val)
				list.add(stack.isEmpty() ? new CompoundTag() : stack.save(new CompoundTag()));
			return list;
		}
	});
	public static final DCVal<List<Integer>> DC_ARM_TARGETS = new DCVal<>("arm_targets", new DCVal.Ser<>() {
		@Override
		public List<Integer> read(Tag tag) {
			if (!(tag instanceof ListTag list)) return List.of();
			List<Integer> ans = new ArrayList<>(list.size());
			for (int i = 0; i < list.size(); i++) ans.add(list.getInt(i));
			return ans;
		}

		@Override
		public Tag write(List<Integer> val) {
			ListTag list = new ListTag();
			for (int target : val) list.add(IntTag.valueOf(target));
			return list;
		}
	});

	static {
		var reg = GensokyoLegacy.REGISTRATE;

		EMPTY_UPGRADE = reg.item("empty_upgrade", Item::new)
				.model((ctx, pvd) -> pvd.generated(ctx, pvd.modLoc("item/backpack/" + ctx.getName())))
				.lang("Empty Upgrade").tab(GLItems.TAB.key())
				.register();

		KAPPA_MAGNET = reg.item("kappa_magnet", Item::new)
				.model((ctx, pvd) -> pvd.generated(ctx, pvd.modLoc("item/backpack/" + ctx.getName())))
				.lang("Kappa Magnet").tab(GLItems.TAB.key())
				.register();

		IRON_DRAGONFLY = reg.item("iron_dragonfly", Item::new)
				.model((ctx, pvd) -> pvd.generated(ctx, pvd.modLoc("item/backpack/" + ctx.getName())))
				.lang("Iron Dragonfly").tab(GLItems.TAB.key())
				.register();

		// air tank and hose still borrow textures
		AIR_TANK = reg.item("air_tank", Item::new)
				.model((ctx, pvd) -> pvd.generated(ctx, pvd.modLoc("item/backpack/kappa_magnet")))
				.lang("Air Tank").removeTab(GLItems.TAB.key())//TODO
				.register();

		FLUID_TANK = reg.item("fluid_tank", Item::new)
				.model((ctx, pvd) -> pvd.generated(ctx, pvd.modLoc("item/backpack/fluid_tank_upgrade")))
				.lang("Fluid Tank").tab(GLItems.TAB.key())
				.register();

		STACKING_UPGRADE = reg.item("stacking_upgrade", Item::new)
				.model((ctx, pvd) -> pvd.generated(ctx, pvd.modLoc("item/backpack/" + ctx.getName())))
				.lang("Stacking Upgrade").tab(GLItems.TAB.key())
				.register();

		FLUID_STACKING_UPGRADE = reg.item("fluid_stacking_upgrade", Item::new)
				.model((ctx, pvd) -> pvd.generated(ctx, pvd.modLoc("item/backpack/" + ctx.getName())))
				.lang("Fluid Stacking Upgrade").tab(GLItems.TAB.key())
				.register();

		DOLL_UPGRADE = reg.item("doll_upgrade", Item::new)
				.model((ctx, pvd) -> pvd.generated(ctx, pvd.modLoc("item/backpack/" + ctx.getName())))
				.lang("Doll Upgrade").tab(GLItems.TAB.key())
				.register();

		MECHANICAL_ARM = reg.item("mechanical_arm", Item::new)
				.model((ctx, pvd) -> pvd.generated(ctx, pvd.modLoc("item/backpack/" + ctx.getName())))
				.lang("Mechanical Arm").tab(GLItems.TAB.key())
				.register();

		BACKPACK_HOSE = reg.item("backpack_hose", BackpackHose::new)
				.model((ctx, pvd) -> pvd.generated(ctx, pvd.modLoc("item/debug/debug_wand")))
				.lang("Backpack Hose").tab(GLItems.TAB.key())
				.register();

		// 荷取背包：物品与放置的方块共享同一份存档
		NITORI_BACKPACK = reg.block("nitori_backpack",
						p -> DelegateBlock.newBaseBlock(p, BlockTemplates.HORIZONTAL,
								new BackpackBlock(BackpackKind.NITORI), BackpackBlock.BE))
				.properties(p -> p.mapColor(MapColor.COLOR_BROWN).strength(1.0F)
						.sound(SoundType.WOOL).noOcclusion())
				.tag(BlockTags.MINEABLE_WITH_AXE)
				.blockstate((ctx, pvd) -> pvd.horizontalBlock(ctx.get(),
						new ModelFile.UncheckedModelFile(pvd.modLoc("block/nitori_backpack"))))
				.lang("Nitori's Backpack")
				.item(NitoriBackpackItem::new)
				.tag(ItemTags.create(ResourceLocation.fromNamespaceAndPath("curios", "back")))
				.model((ctx, pvd) -> {
					var icon = pvd.nested()
							.parent(new ModelFile.UncheckedModelFile("item/generated"))
							.texture("layer0", pvd.modLoc("item/backpack/" + ctx.getName()));
					var worn = pvd.nested()
							.parent(new ModelFile.UncheckedModelFile(pvd.modLoc("block/" + ctx.getName())));
					pvd.getBuilder(ctx.getName())
							.customLoader(SeparateTransformsModelBuilder::begin)
							.base(icon)
							.perspective(ItemDisplayContext.NONE, worn)
							.end().guiLight(BlockModel.GuiLight.FRONT);
				})
				.tab(GLItems.TAB.key())
				.build()
				.register();
		NITORI_BACKPACK_BE = reg.blockEntity("nitori_backpack", BackpackBlockEntity::new)
				.validBlock(NITORI_BACKPACK)
				.register();

		// 河童背包：只有开放存储，无分页
		KAPPA_BACKPACK = reg.block("kappa_backpack",
						p -> DelegateBlock.newBaseBlock(p, BlockTemplates.HORIZONTAL,
								new BackpackBlock(BackpackKind.KAPPA), BackpackBlock.KAPPA_BE))
				.properties(p -> p.mapColor(MapColor.COLOR_GREEN).strength(1.0F)
						.sound(SoundType.WOOL).noOcclusion())
				.tag(BlockTags.MINEABLE_WITH_AXE)
				.blockstate((ctx, pvd) -> pvd.horizontalBlock(ctx.get(),
						new ModelFile.UncheckedModelFile(pvd.modLoc("block/kappa_backpack"))))
				.lang("Kappa's Backpack")
				.item(KappaBackpackItem::new)
				.tag(ItemTags.create(ResourceLocation.fromNamespaceAndPath("curios", "back")))
				.model((ctx, pvd) -> {
					var icon = pvd.nested()
							.parent(new ModelFile.UncheckedModelFile("item/generated"))
							.texture("layer0", pvd.modLoc("item/backpack/" + ctx.getName()));
					var worn = pvd.nested()
							.parent(new ModelFile.UncheckedModelFile(pvd.modLoc("block/" + ctx.getName())));
					pvd.getBuilder(ctx.getName())
							.customLoader(SeparateTransformsModelBuilder::begin)
							.base(icon)
							.perspective(ItemDisplayContext.NONE, worn)
							.end().guiLight(BlockModel.GuiLight.FRONT);
				})
				.build()
				.register();
		KAPPA_BACKPACK_BE = reg.blockEntity("kappa_backpack", KappaBackpackBlockEntity::new)
				.validBlock(KAPPA_BACKPACK)
				.register();
	}

	public static void register() {
	}

	/**
	 * Server side only; tooltips and client code must never assign a UUID.
	 */
	public static UUID ensureUuid(ItemStack stack) {
		UUID id = DC_BACKPACK_ID.get(stack);
		if (id == null) {
			id = UUID.randomUUID();
			DC_BACKPACK_ID.set(stack, id);
		}
		return id;
	}

	@Nullable
	public static UUID getUuid(ItemStack stack) {
		return DC_BACKPACK_ID.get(stack);
	}

	/**
	 * Whether a dragonfly is installed on this handle. Shared upgrades live server-side, so
	 * {@code tickWorn} keeps this client-visible marker in step with storage.
	 */
	public static boolean hasFlightMarker(ItemStack stack) {
		return DC_FLIGHT_ENABLED.get(stack) != null;
	}

	/**
	 * Remaining flight power ticks, shared across features that may draw on it.
	 */
	public static long getPower(ItemStack stack) {
		Long val = DC_FLIGHT_POWER.get(stack);
		return val == null ? 0 : val;
	}

	public static void setPower(ItemStack stack, long val) {
		long next = Math.max(0, val);
		if (next <= 0) {
			if (DC_FLIGHT_POWER.get(stack) != null) DC_FLIGHT_POWER.remove(stack);
			return;
		}
		Long cur = DC_FLIGHT_POWER.get(stack);
		if (cur != null && cur == next) return;
		DC_FLIGHT_POWER.set(stack, next);
	}

	public static void ensureFlightMarker(ItemStack stack) {
		if (DC_FLIGHT_ENABLED.get(stack) == null) DC_FLIGHT_ENABLED.set(stack, Unit.INSTANCE);
	}

	public static void clearFlightMarker(ItemStack stack) {
		if (DC_FLIGHT_ENABLED.get(stack) != null) DC_FLIGHT_ENABLED.remove(stack);
	}

	/**
	 * Air tank charge, kept on the handle so two worn aliases cannot refill the same reserve twice.
	 */
	public static long getAir(ItemStack stack) {
		Long val = DC_AIR_UNITS.get(stack);
		return val == null ? 0 : val;
	}

	public static void setAir(ItemStack stack, long val) {
		if (val <= 0) DC_AIR_UNITS.remove(stack);
		else DC_AIR_UNITS.set(stack, val);
	}

	/**
	 * The tank a hose last used, so it keeps emptying the same fluid when more than one is carried.
	 */
	public static int getHoseTank(ItemStack stack) {
		Integer val = DC_HOSE_TANK.get(stack);
		return val == null ? -1 : val;
	}

	public static void setHoseTank(ItemStack stack, int val) {
		if (val < 0) DC_HOSE_TANK.remove(stack);
		else DC_HOSE_TANK.set(stack, val);
	}

	/**
	 * Packed mechanical arm masks: installed, holding and active bits per upgrade slot. Server-written,
	 * client-read for the render layer; no arm state means the component is absent.
	 */
	public static int getArmState(ItemStack stack) {
		Integer val = DC_ARM_STATE.get(stack);
		return val == null ? 0 : val;
	}

	public static void setArmState(ItemStack stack, int val) {
		if (val == getArmState(stack)) return;
		if (val == 0) DC_ARM_STATE.remove(stack);
		else DC_ARM_STATE.set(stack, val);
	}

	public static void clearArmState(ItemStack stack) {
		DC_ARM_STATE.remove(stack);
	}

	/**
	 * Reference weapon shown on one arm, keyed by upgrade slot index like the state bits. Synced
	 * copies keep the client render independent of server-side storage.
	 */
	public static ItemStack getArmItem(ItemStack stack, int index) {
		List<ItemStack> list = DC_ARM_ITEMS.get(stack);
		if (list == null || index < 0 || index >= list.size()) return ItemStack.EMPTY;
		return list.get(index);
	}

	public static void setArmItems(ItemStack stack, List<ItemStack> items) {
		boolean empty = true;
		for (ItemStack item : items) {
			if (!item.isEmpty()) {
				empty = false;
				break;
			}
		}
		if (empty) {
			clearArmItems(stack);
			return;
		}
		List<ItemStack> cur = DC_ARM_ITEMS.get(stack);
		if (cur != null && cur.size() == items.size()) {
			boolean same = true;
			for (int i = 0; i < items.size(); i++) {
				if (!ItemStack.matches(cur.get(i), items.get(i))) {
					same = false;
					break;
				}
			}
			if (same) return;
		}
		DC_ARM_ITEMS.set(stack, List.copyOf(items));
	}

	public static void clearArmItems(ItemStack stack) {
		DC_ARM_ITEMS.remove(stack);
	}

	/**
	 * Client-visible target entity id for one arm, or -1 when idle. The layer aims the arm at the
	 * live entity each frame so rotation follows movement without resending angles.
	 */
	public static int getArmTarget(ItemStack stack, int index) {
		List<Integer> list = DC_ARM_TARGETS.get(stack);
		if (list == null || index < 0 || index >= list.size()) return -1;
		Integer val = list.get(index);
		return val == null ? -1 : val;
	}

	public static void setArmTargets(ItemStack stack, List<Integer> targets) {
		boolean empty = true;
		for (int target : targets) {
			if (target >= 0) {
				empty = false;
				break;
			}
		}
		if (empty) {
			clearArmTargets(stack);
			return;
		}
		List<Integer> cur = DC_ARM_TARGETS.get(stack);
		if (cur != null && cur.equals(targets)) return;
		DC_ARM_TARGETS.set(stack, List.copyOf(targets));
	}

	public static void clearArmTargets(ItemStack stack) {
		DC_ARM_TARGETS.remove(stack);
	}

	public static ItemStack copyIdentity(ItemStack stack, @Nullable UUID id, String name) {
		if (id != null) DC_BACKPACK_ID.set(stack, id);
		if (!name.isEmpty()) stack.setHoverName(Component.literal(name));
		return stack;
	}

	public static boolean isValidContent(ItemStack stack) {
		return !stack.isEmpty() && !(stack.getItem() instanceof BackpackItem)
				&& stack.getItem().canFitInsideContainerItems();
	}

	@Nullable
	public static PlayerSlot<?> handSlot(ServerPlayer sp, InteractionHand hand) {
		ItemStack held = sp.getItemInHand(hand);
		if (hand == InteractionHand.OFF_HAND) {
			return sp.getInventory().offhand.get(0) == held
					? PlayerSlot.ofInventory(sp.getInventory().getContainerSize() - 1) : null;
		}
		for (int i = 0; i < 9; i++) {
			if (sp.getInventory().items.get(i) == held) return PlayerSlot.ofInventory(i);
		}
		return null;
	}

}
