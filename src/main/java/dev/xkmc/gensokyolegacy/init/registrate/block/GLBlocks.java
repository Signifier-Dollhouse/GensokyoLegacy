package dev.xkmc.gensokyolegacy.init.registrate.block;

import com.tterrag.registrate.util.entry.BlockEntityEntry;
import com.tterrag.registrate.util.entry.BlockEntry;
import dev.xkmc.gensokyolegacy.content.block.deco.bed.*;
import dev.xkmc.gensokyolegacy.content.block.functional.alchemypot.AlchemyPotBlock;
import dev.xkmc.gensokyolegacy.content.block.functional.alchemypot.AlchemyPotBlockEntity;
import dev.xkmc.gensokyolegacy.content.block.functional.alchemypot.AlchemyPotRenderer;
import dev.xkmc.gensokyolegacy.content.block.functional.backpack.BackpackBlock;
import dev.xkmc.gensokyolegacy.content.block.functional.backpack.BackpackBlockEntity;
import dev.xkmc.gensokyolegacy.content.block.functional.backpack.KappaBackpackBlockEntity;
import dev.xkmc.gensokyolegacy.content.block.functional.barriers.SealingPotBlock;
import dev.xkmc.gensokyolegacy.content.block.functional.barriers.SealingPotShape;
import dev.xkmc.gensokyolegacy.content.block.functional.grill.GrillBlock;
import dev.xkmc.gensokyolegacy.content.block.functional.grill.GrillBlockEntity;
import dev.xkmc.gensokyolegacy.content.block.functional.grill.GrillRenderer;
import dev.xkmc.gensokyolegacy.content.block.functional.plate.PlateBlock;
import dev.xkmc.gensokyolegacy.content.block.functional.plate.PlateBlockEntity;
import dev.xkmc.gensokyolegacy.content.block.functional.plate.PlateRenderer;
import dev.xkmc.gensokyolegacy.content.block.functional.portal.*;
import dev.xkmc.gensokyolegacy.content.block.functional.treasure.TreasureBasketBlock;
import dev.xkmc.gensokyolegacy.content.block.functional.treasure.TreasureBasketBlockEntity;
import dev.xkmc.gensokyolegacy.content.block.functional.treasure.TreasureBasketShape;
import dev.xkmc.gensokyolegacy.content.item.backpack.BackpackKind;
import dev.xkmc.gensokyolegacy.content.item.backpack.KappaBackpackItem;
import dev.xkmc.gensokyolegacy.content.item.backpack.NitoriBackpackItem;
import dev.xkmc.gensokyolegacy.init.GensokyoLegacy;
import dev.xkmc.gensokyolegacy.init.registrate.GLItems;
import dev.xkmc.l2modularblock.BlockTemplates;
import dev.xkmc.l2modularblock.DelegateBlock;
import net.minecraft.client.renderer.block.model.BlockModel;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.BedItem;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraftforge.client.model.generators.ModelFile;
import net.minecraftforge.client.model.generators.loaders.SeparateTransformsModelBuilder;
import org.jetbrains.annotations.Nullable;

import java.util.Locale;

public class GLBlocks {

	public enum Beds {
		CIRNO(Blocks.BLUE_BED, new WesternBedShape(), SoundType.GLASS),
		REIMU(Blocks.RED_BED, new FlatBedShape()),
		MORICHIKA(Blocks.LIGHT_BLUE_BED, new FlatBedShape()),
		MARISA(Blocks.BLACK_BED, new WesternBedShape()),
		ALICE(Blocks.WHITE_BED, new WesternBedShape()),
		MINAMITSU(Blocks.CYAN_BED, new FlatBedShape()),
		MYSTIA(Blocks.PINK_BED, new FlatBedShape()),
		NUE(Blocks.BLACK_BED, new FlatBedShape()),
		BYAKUREN(Blocks.PURPLE_BED, new FlatBedShape()),
		KYOUKO(Blocks.GREEN_BED, new FlatBedShape()),
		ICHIRIN(Blocks.BLUE_BED, new FlatBedShape()),
		NAZRIN(Blocks.GRAY_BED, new FlatBedShape()),
		SHOU(Blocks.YELLOW_BED, new FlatBedShape());

		private final BedBlock template;
		private final BedShape shape;
		private final DyeColor wool;
		@Nullable
		private final SoundType sound;

		Beds(Block template, BedShape shape) {
			this(template, shape, null);
		}

		/**
		 * @param sound sound type for this one bed, or {@code null} to keep whatever the builder
		 *              copies from {@link #template}
		 */
		Beds(Block template, BedShape shape, @Nullable SoundType sound) {
			this.template = (BedBlock) template;
			this.shape = shape;
			this.wool = this.template.getColor();
			this.sound = sound;
		}

		/**
		 * Applies {@link #sound} through {@code BlockBuilder#properties}, which runs after the copy
		 * made by {@code initialProperties} and therefore wins over the template's sound type.
		 */
		public BlockBehaviour.Properties applySound(BlockBehaviour.Properties props) {
			return sound == null ? props : props.sound(sound);
		}

		public YoukaiBedBlock get() {
			return BEDS[ordinal()].get();
		}

		public Holder<Block> holder() {
			return BEDS[ordinal()].get().builtInRegistryHolder();
		}
	}

	public static final BlockEntry<BasePortalBlock> GAP_PORTAL;
	public static final BlockEntityEntry<GapPortalBlockEntity> GAP_BE;

	public static final BlockEntry<DelegateBlock> ALCHEMY_POT;
	public static final BlockEntityEntry<AlchemyPotBlockEntity> ALCHEMY_POT_BE;

	public static final BlockEntry<DelegateBlock> SEALING_POT;

	public static final BlockEntry<DelegateBlock> TREASURE_BASKET;
	public static final BlockEntityEntry<TreasureBasketBlockEntity> TREASURE_BASKET_BE;

	public static final BlockEntry<DelegateBlock> NITORI_BACKPACK;
	public static final BlockEntityEntry<BackpackBlockEntity> NITORI_BACKPACK_BE;
	public static final BlockEntry<DelegateBlock> KAPPA_BACKPACK;
	public static final BlockEntityEntry<KappaBackpackBlockEntity> KAPPA_BACKPACK_BE;

	public static final BlockEntry<DelegateBlock> PLATE;
	public static final BlockEntityEntry<PlateBlockEntity> PLATE_BE;

	public static final BlockEntry<DelegateBlock> GRILL;
	public static final BlockEntityEntry<GrillBlockEntity> GRILL_BE;

	public static final BlockEntry<YoukaiBedBlock>[] BEDS;
	public static final BlockEntityEntry<YoukaiBedBlockEntity> BE_BED;

	static {

		// gap
		{
			GAP_PORTAL = GensokyoLegacy.REGISTRATE.block("gap_portal", GapPortalBlock::of)
					.initialProperties(() -> Blocks.END_PORTAL)
					.properties(BlockBehaviour.Properties::noLootTable)
					.blockstate((ctx, pvd) -> pvd.simpleBlock(ctx.get(),
							pvd.models().getBuilder(ctx.getName()).parent(new ModelFile.UncheckedModelFile("builtin/entity"))
									.texture("particle", pvd.mcLoc("block/obsidian"))))
					.item(GapPortalItem::new).model((ctx, pvd) ->
							pvd.generated(ctx, pvd.modLoc("item/gap"))).build()
					.register();

			GAP_BE = GensokyoLegacy.REGISTRATE.blockEntity("gap_portal", GapPortalBlockEntity::new)
					.validBlock(GAP_PORTAL)
					.renderer(() -> GapPortalRenderer::new)
					.register();
		}

		// pots
		{
			ALCHEMY_POT = GensokyoLegacy.REGISTRATE.block("alchemy_pot", p -> DelegateBlock.newBaseBlock(p,
							new AlchemyPotBlock(), AlchemyPotBlock.BE))
					.initialProperties(() -> Blocks.COPPER_BLOCK)
					.properties(BlockBehaviour.Properties::noOcclusion)
					.tag(BlockTags.MINEABLE_WITH_PICKAXE)
					.blockstate((ctx, pvd) -> pvd.simpleBlock(ctx.get(),
							pvd.models().getBuilder(ctx.getName())
									.parent(new ModelFile.UncheckedModelFile(pvd.modLoc("custom/utensil/" + ctx.getName())))
									.texture("all", pvd.modLoc("block/utensil/" + ctx.getName()))
									.renderType("cutout")
					))
					.simpleItem()
					.register();
			ALCHEMY_POT_BE = GensokyoLegacy.REGISTRATE.blockEntity("alchemy_pot", AlchemyPotBlockEntity::new)
					.validBlock(ALCHEMY_POT)
					.renderer(() -> AlchemyPotRenderer::new)
					.register();

			// 封魔之壶
			SEALING_POT = GensokyoLegacy.REGISTRATE.block("sealing_pot", p -> DelegateBlock.newBaseBlock(p, BlockTemplates.HORIZONTAL, new SealingPotShape(), new SealingPotBlock()))
					.properties(p -> p.mapColor(MapColor.NONE).strength(2.0F).sound(SoundType.STONE).noOcclusion())
					.tag(BlockTags.MINEABLE_WITH_PICKAXE)
					.blockstate((ctx, pvd) -> pvd.horizontalBlock(ctx.get(),
							pvd.models().getBuilder("block/" + ctx.getName())
									.parent(new ModelFile.UncheckedModelFile(pvd.modLoc("custom/utensil/" + ctx.getName())))
									.texture("all", pvd.modLoc("block/utensil/" + ctx.getName()))
									.renderType("cutout")))
					.item().model((ctx, pvd) -> pvd.withExistingParent(ctx.getName(), "item/generated")
							.texture("layer0", pvd.modLoc("item/utensil/sealing_pot")))
					.build()
					.register();

			// 百宝篮：截留范围内超时消失的物品
			TREASURE_BASKET = GensokyoLegacy.REGISTRATE.block("treasure_basket",
					p -> DelegateBlock.newBaseBlock(p, BlockTemplates.HORIZONTAL, new TreasureBasketShape(),
							new TreasureBasketBlock(), TreasureBasketBlock.BE))
					.properties(p -> p.mapColor(MapColor.WOOD).strength(2.0F).sound(SoundType.WOOD).noOcclusion())
					.tag(BlockTags.MINEABLE_WITH_AXE)
					.blockstate((ctx, pvd) -> pvd.horizontalBlock(ctx.get(), state -> {
						int fill = state.getValue(TreasureBasketBlock.FILL);
						String id = fill == 0 ? ctx.getName() : ctx.getName() + "_" + fill;
						return pvd.models().getBuilder("block/" + id)
								.parent(new ModelFile.UncheckedModelFile(pvd.modLoc("custom/utensil/treasure_basket")))
								.texture("all", pvd.modLoc("block/utensil/treasure_basket_" + fill))
								.renderType("cutout");
					}))
					.item().model((ctx, pvd) -> pvd.withExistingParent(ctx.getName(), "item/generated")
							.texture("layer0", pvd.modLoc("item/utensil/" + ctx.getName())))
					.build()
					.register();
			TREASURE_BASKET_BE = GensokyoLegacy.REGISTRATE.blockEntity("treasure_basket", TreasureBasketBlockEntity::new)
					.validBlock(TREASURE_BASKET)
					.register();

			// 荷取背包：物品与放置的方块共享同一份存档
			NITORI_BACKPACK = GensokyoLegacy.REGISTRATE.block("nitori_backpack",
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
			NITORI_BACKPACK_BE = GensokyoLegacy.REGISTRATE.blockEntity("nitori_backpack", BackpackBlockEntity::new)
					.validBlock(NITORI_BACKPACK)
					.register();

			// 河童背包：只有开放存储，无分页
			KAPPA_BACKPACK = GensokyoLegacy.REGISTRATE.block("kappa_backpack",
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
			KAPPA_BACKPACK_BE = GensokyoLegacy.REGISTRATE.blockEntity("kappa_backpack", KappaBackpackBlockEntity::new)
					.validBlock(KAPPA_BACKPACK)
					.register();

			// 盘子：放一份不带容器的食物，右键取回
			PLATE = GensokyoLegacy.REGISTRATE.block("plate", p -> DelegateBlock.newBaseBlock(p,
							BlockTemplates.HORIZONTAL, new PlateBlock(), PlateBlock.BE))
					.properties(p -> p.mapColor(DyeColor.WHITE).strength(1.4F).sound(SoundType.STONE).noOcclusion())
					.tag(BlockTags.MINEABLE_WITH_PICKAXE)
					.blockstate((ctx, pvd) -> pvd.horizontalBlock(ctx.get(),
							pvd.models().getBuilder(ctx.getName())
									.parent(new ModelFile.UncheckedModelFile(pvd.modLoc("custom/utensil/plate")))
									.texture("all", pvd.modLoc("block/utensil/plate"))
									.renderType("cutout")))
					// the block model in the world, the flat 16x16 icon in the gui — the same split as the doll lance
					.item().model((ctx, pvd) -> {
						var base = pvd.nested()
								.parent(new ModelFile.UncheckedModelFile(pvd.modLoc("block/" + ctx.getName())));
						var guiModel = pvd.nested()
								.parent(new ModelFile.UncheckedModelFile("item/generated"))
								.texture("layer0", pvd.modLoc("item/utensil/" + ctx.getName()));
						pvd.getBuilder(ctx.getName())
								.customLoader(SeparateTransformsModelBuilder::begin)
								.base(base)
								.perspective(ItemDisplayContext.GUI, guiModel)
								.end().guiLight(BlockModel.GuiLight.FRONT);
					})
					.build()
					.register();
			PLATE_BE = GensokyoLegacy.REGISTRATE.blockEntity("plate", PlateBlockEntity::new)
					.validBlock(PLATE)
					.renderer(() -> PlateRenderer::new)
					.register();

			// 烤架：装饰，顶面三格各放一份食物
			GRILL = GensokyoLegacy.REGISTRATE.block("grill", p -> DelegateBlock.newBaseBlock(p,
							BlockTemplates.HORIZONTAL, new GrillBlock(), GrillBlock.BE))
					.properties(p -> p.mapColor(MapColor.STONE).strength(3.5F)
							.sound(SoundType.STONE).lightLevel(s -> s.getValue(GrillBlock.LIT) ? 12 : 0))
					.tag(BlockTags.MINEABLE_WITH_PICKAXE)
					.blockstate(GrillBlock::buildGrillModel)
					.simpleItem()
					.register();
			GRILL_BE = GensokyoLegacy.REGISTRATE.blockEntity("grill", GrillBlockEntity::new)
					.validBlock(GRILL)
					.renderer(() -> GrillRenderer::new)
					.register();

		}

		GensokyoLegacy.REGISTRATE.defaultCreativeTab(GLDecoBlocks.TAB.key());
		BEDS = new BlockEntry[Beds.values().length];
		for (var e : Beds.values()) {
			String name = e.name().toLowerCase(Locale.ROOT);
			BEDS[e.ordinal()] = GensokyoLegacy.REGISTRATE.block(name + "_bed", p -> new YoukaiBedBlock(p, e.shape))
					.initialProperties(() -> e.template)
					.properties(e::applySound)
					.blockstate(e.shape::buildStates)
					.tag(BlockTags.MINEABLE_WITH_AXE)
					.item(BedItem::new)
					.model(e.shape::buildItemModel)
					.build()
					.loot(YoukaiBedBlock::buildLoot)
					.register();
		}
		BE_BED = GensokyoLegacy.REGISTRATE.blockEntity("youkai_bed", YoukaiBedBlockEntity::new)
				//.validBlock(MARISA_BED)
				.validBlocks(BEDS)
				.register();
	}

	public static void register() {

	}

}
