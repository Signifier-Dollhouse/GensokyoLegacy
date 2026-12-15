package dev.xkmc.gensokyolegacy.init.registrate.block;

import com.tterrag.registrate.util.entry.BlockEntityEntry;
import com.tterrag.registrate.util.entry.BlockEntry;
import dev.xkmc.gensokyolegacy.content.block.deco.cabinet.CabinetBlock;
import dev.xkmc.gensokyolegacy.content.block.deco.cabinet.CabinetBlockEntity;
import dev.xkmc.gensokyolegacy.content.block.deco.donation.DonationBoxBlock;
import dev.xkmc.gensokyolegacy.content.block.deco.donation.DonationBoxBlockEntity;
import dev.xkmc.gensokyolegacy.content.block.deco.donation.DonationBoxRenderer;
import dev.xkmc.gensokyolegacy.content.block.deco.donation.DonationBoxShape;
import dev.xkmc.gensokyolegacy.content.block.deco.misc.*;
import dev.xkmc.gensokyolegacy.content.block.deco.shelf.ShelfBlock;
import dev.xkmc.gensokyolegacy.content.block.deco.shelf.ShelfBlockEntity;
import dev.xkmc.gensokyolegacy.content.block.deco.shelf.ShelfRenderer;
import dev.xkmc.gensokyolegacy.content.block.functional.sewing.SewingMachineBlock;
import dev.xkmc.gensokyolegacy.content.block.functional.sewing.SewingMachineBlockEntity;
import dev.xkmc.gensokyolegacy.content.block.functional.sewing.SewingMachineItem;
import dev.xkmc.gensokyolegacy.init.GensokyoLegacy;
import dev.xkmc.gensokyolegacy.init.data.GLRecipeGen;
import dev.xkmc.gensokyolegacy.init.data.GLTagGen;
import dev.xkmc.l2core.init.reg.registrate.L2Registrate;
import dev.xkmc.l2modularblock.core.BlockTemplates;
import dev.xkmc.l2modularblock.core.DelegateBlock;
import dev.xkmc.l2modularblock.core.VoxelBuilder;
import dev.xkmc.l2modularblock.impl.DoubleBlockImpl;
import net.minecraft.core.Direction;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.ShapedRecipeBuilder;
import net.minecraft.data.recipes.ShapelessRecipeBuilder;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.client.model.generators.ConfiguredModel;
import net.neoforged.neoforge.client.model.generators.ModelFile;
import net.neoforged.neoforge.registries.datamaps.builtin.FurnaceFuel;
import net.neoforged.neoforge.registries.datamaps.builtin.NeoForgeDataMaps;

public class GLFurniture {

	public static final BlockEntry<DelegateBlock> DONATION_BOX, MYOUREN_DONATION_BOX;
	public static final BlockEntityEntry<DonationBoxBlockEntity> DONATION_BOX_BE;

	public static final BlockEntry<DelegateBlock> SHELF;
	public static final BlockEntityEntry<ShelfBlockEntity> SHELF_BE;

	public static final BlockEntry<DelegateBlock> DRAWER_CABINET, DOOR_CABINET;
	public static final BlockEntityEntry<CabinetBlockEntity> CABINET_BE;

	public static final BlockEntry<DelegateBlock> CARTON, CARTON_WHITE, CARTON_BLUE;
	public static final BlockEntry<DelegateBlock> TEA_TABLE;
	public static final BlockEntry<DelegateBlock> BOOK_SHELF;

	public static final BlockEntry<Block> CRATE;
	public static final BlockEntry<DelegateBlock> BOOK_PILE, BOOK_STACK;

	public static final BlockEntry<LanternBlock> RED_LANTERN, WHITE_LANTERN, LETTERED_RED_LANTERN, LETTERED_WHITE_LANTERN;
	public static final BlockEntry<LanternBlock> GREEN_FRAME_LANTERN;
	public static final BlockEntry<SimpleDecoBlock> PAPER_LANTERN;
	public static final BlockEntry<DelegateBlock> CENSER;
	public static final BlockEntry<FlagpoleBlock> FLAGPOLE;
	public static final BlockEntry<DelegateBlock> MYOUREN_FLAG;

	public static final BlockEntry<DelegateBlock> STONE_LANTERN;

	public static final BlockEntry<DelegateBlock> MAGIC_TABLE, SEWING_MACHINE, MAGIC_POTION_BOTTLE, CANDLESTICK;
	public static final BlockEntityEntry<SewingMachineBlockEntity> SEWING_MACHINE_BE;

	public static final BlockEntry<DelegateBlock> JIZO, JIZO_STRAW_HAT, JIZO_MYOUREN, JIZO_NARUMI,
			GRAVESTONE;
	public static final BlockEntityEntry<GravestoneBlockEntity> GRAVESTONE_BE;

	static {

		var reg = GensokyoLegacy.REGISTRATE;

		// donation box, shelf, drawer cabinet
		{

			// 赛钱箱
			DONATION_BOX = registerDonationBox(reg, "donation_box", new DonationBoxShape());
			MYOUREN_DONATION_BOX = registerDonationBox(reg, "myouren_donation_box", DonationBoxShape.myouren());

			DONATION_BOX_BE = reg.blockEntity("donation_box", DonationBoxBlockEntity::new)
					.validBlocks(DONATION_BOX, MYOUREN_DONATION_BOX)
					.renderer(() -> DonationBoxRenderer::new)
					.register();

			SHELF = reg.block("oak_shelf", p -> DelegateBlock.newBaseBlock(p,
							BlockTemplates.HORIZONTAL, new ShelfBlock(), ShelfBlock.BE))
					.initialProperties(() -> Blocks.BIRCH_TRAPDOOR)
					.blockstate(ShelfBlock::buildStates)
					.tag(BlockTags.MINEABLE_WITH_AXE)
					.item().dataMap(NeoForgeDataMaps.FURNACE_FUELS, new FurnaceFuel(300)).build().register();

			SHELF_BE = reg.blockEntity("shelf", ShelfBlockEntity::new)
					.validBlock(SHELF)
					.renderer(() -> ShelfRenderer::new)
					.register();

			DRAWER_CABINET = reg.block("drawer_cabinet",
							p -> DelegateBlock.newBaseBlock(p, BlockTemplates.HORIZONTAL, new CabinetBlock(), CabinetBlock.BE))
					.initialProperties(() -> Blocks.OAK_PLANKS)
					.properties(BlockBehaviour.Properties::noOcclusion)
					.blockstate((ctx, pvd) -> CabinetBlock.buildStates(ctx, pvd, "cabinet_top"))
					.tag(BlockTags.MINEABLE_WITH_AXE)
					.item().tab(GLDecoBlocks.TAB.key())
					.dataMap(NeoForgeDataMaps.FURNACE_FUELS, new FurnaceFuel(300)).build()
					.register();

			DOOR_CABINET = reg.block("door_cabinet",
							p -> DelegateBlock.newBaseBlock(p, BlockTemplates.HORIZONTAL, new CabinetBlock(), CabinetBlock.BE))
					.initialProperties(() -> Blocks.OAK_PLANKS)
					.properties(BlockBehaviour.Properties::noOcclusion)
					.blockstate((ctx, pvd) -> CabinetBlock.buildStates(ctx, pvd, "cabinet_side"))
					.tag(BlockTags.MINEABLE_WITH_AXE)
					.item().tab(GLDecoBlocks.TAB.key())
					.dataMap(NeoForgeDataMaps.FURNACE_FUELS, new FurnaceFuel(300)).build()
					.register();

			CABINET_BE = reg.blockEntity("cabinet", CabinetBlockEntity::new)
					.validBlocks(DRAWER_CABINET, DOOR_CABINET)
					.register();

		}

		// table, deco shelf
		{

			// 茶几
			TEA_TABLE = reg.block("tea_table", p -> DelegateBlock.newBaseBlock(p,
							BlockTemplates.HORIZONTAL, new TeaTableBlock()))
					.initialProperties(() -> Blocks.OAK_PLANKS)
					.properties(BlockBehaviour.Properties::noOcclusion)
					.blockstate((ctx, pvd) -> {
						var originModel = pvd.models().getBuilder(ctx.getName())
								.parent(new ModelFile.UncheckedModelFile(pvd.modLoc("custom/furniture/tea_table")))
								.texture("all", pvd.modLoc("block/deco/tea_table"))
								.renderType("cutout");
						var emptyModel = pvd.models().getBuilder(ctx.getName() + "_empty")
								.texture("particle", pvd.modLoc("block/deco/tea_table"));
						var builder = pvd.getVariantBuilder(ctx.get());
						for (Direction dir : Direction.Plane.HORIZONTAL) {
							int yRot = (int) dir.toYRot() % 360;
							builder.partialState()
									.with(TeaTableBlock.ORIGIN, true)
									.with(BlockTemplates.HORIZONTAL_FACING, dir)
									.modelForState().modelFile(originModel).rotationY(yRot).addModel();
							builder.partialState()
									.with(TeaTableBlock.ORIGIN, false)
									.with(BlockTemplates.HORIZONTAL_FACING, dir)
									.modelForState().modelFile(emptyModel).addModel();
						}
					})
					.tag(GLTagGen.TABLE, BlockTags.MINEABLE_WITH_AXE)
					.item().model((ctx, pvd) -> pvd.getBuilder(ctx.getName())
							.parent(new ModelFile.UncheckedModelFile(pvd.modLoc("custom/furniture/tea_table_item")))
							.texture("all", pvd.modLoc("block/deco/tea_table"))
							.renderType("cutout"))
					.tag(GLTagGen.TABLE_ITEM)
					.dataMap(NeoForgeDataMaps.FURNACE_FUELS, new FurnaceFuel(300))
					.build()
					.register();

			// 书架：空架可放书，最多 4 本，潜行右键取书
			BOOK_SHELF = reg.block("book_shelf", p -> DelegateBlock.newBaseBlock(p,
							BlockTemplates.HORIZONTAL, new BookShelfBlock()))
					.initialProperties(() -> Blocks.BIRCH_TRAPDOOR)
					.blockstate(BookShelfBlock::buildStates)
					.tag(BlockTags.MINEABLE_WITH_AXE)
					.item().dataMap(NeoForgeDataMaps.FURNACE_FUELS, new FurnaceFuel(300)).build()
					.register();

		}

		// 纸盒
		{

			CARTON = reg.block("carton_default", p -> DelegateBlock.newBaseBlock(p, BlockTemplates.HORIZONTAL, new CartonShape()))
					.properties(p -> p.mapColor(MapColor.NONE).strength(1.0F).sound(SoundType.WOOD).noOcclusion())
					.blockstate((ctx, pvd) -> pvd.horizontalBlock(ctx.get(),
							pvd.models().getBuilder("block/" + ctx.getName())
									.parent(new ModelFile.UncheckedModelFile(pvd.modLoc("custom/utensil/carton")))
									.texture("all", pvd.modLoc("block/utensil/carton_default"))
									.renderType("cutout")))
					.tag(BlockTags.MINEABLE_WITH_AXE)
					.item().tag(GLTagGen.CARTONS).build()
					.register();

			CARTON_WHITE = reg.block("carton_white", p -> DelegateBlock.newBaseBlock(p, BlockTemplates.HORIZONTAL, new CartonShape()))
					.properties(p -> p.mapColor(MapColor.NONE).strength(1.0F).sound(SoundType.WOOD).noOcclusion())
					.blockstate((ctx, pvd) -> pvd.horizontalBlock(ctx.get(),
							pvd.models().getBuilder("block/" + ctx.getName())
									.parent(new ModelFile.UncheckedModelFile(pvd.modLoc("custom/utensil/carton")))
									.texture("all", pvd.modLoc("block/utensil/carton_white"))
									.renderType("cutout")))
					.tag(BlockTags.MINEABLE_WITH_AXE)
					.item().tag(GLTagGen.CARTONS).build()
					.recipe((ctx, pvd) -> GLRecipeGen.unlock(pvd, ShapelessRecipeBuilder.shapeless(
									RecipeCategory.DECORATIONS, ctx.get())::unlockedBy, Items.WHITE_DYE)
							.requires(GLTagGen.CARTONS).requires(DyeColor.WHITE.getTag()).save(pvd))
					.register();

			CARTON_BLUE = reg.block("carton_blue", p -> DelegateBlock.newBaseBlock(p, BlockTemplates.HORIZONTAL, new CartonShape()))
					.properties(p -> p.mapColor(MapColor.NONE).strength(1.0F).sound(SoundType.WOOD).noOcclusion())
					.blockstate((ctx, pvd) -> pvd.horizontalBlock(ctx.get(),
							pvd.models().getBuilder("block/" + ctx.getName())
									.parent(new ModelFile.UncheckedModelFile(pvd.modLoc("custom/utensil/carton")))
									.texture("all", pvd.modLoc("block/utensil/carton_blue"))
									.renderType("cutout")))
					.tag(BlockTags.MINEABLE_WITH_AXE)
					.item().tag(GLTagGen.CARTONS).build()
					.recipe((ctx, pvd) -> GLRecipeGen.unlock(pvd, ShapelessRecipeBuilder.shapeless(
									RecipeCategory.DECORATIONS, ctx.get())::unlockedBy, Items.BLUE_DYE)
							.requires(GLTagGen.CARTONS).requires(DyeColor.BLUE.getTag()).save(pvd))
					.register();

		}

		// crate, book stack
		{

			// 板条箱
			CRATE = reg.block("crate", Block::new)
					.properties(p -> p.mapColor(MapColor.WOOD).strength(2.0F).sound(SoundType.WOOD))
					.blockstate((ctx, pvd) ->
							pvd.simpleBlock(ctx.get(), pvd.models().cubeAll(ctx.getName(), pvd.modLoc("block/utensil/" + ctx.getName()))))
					.tag(BlockTags.MINEABLE_WITH_AXE)
					.item().dataMap(NeoForgeDataMaps.FURNACE_FUELS, new FurnaceFuel(300)).build().register();

			BOOK_PILE = reg.block("book_pile", BookPile::create)
					.properties(p -> p.noOcclusion().strength(0F).offsetType(BlockBehaviour.OffsetType.XZ)
							.mapColor(MapColor.WOOD).sound(SoundType.WOOD).pushReaction(PushReaction.DESTROY).dynamicShape())
					.blockstate(BookPile::buildStates).loot(BookPile::buildLoot).simpleItem()
					.recipe((ctx, pvd) -> GLRecipeGen.unlock(pvd, ShapelessRecipeBuilder.shapeless(
							RecipeCategory.DECORATIONS, ctx.get(), 1)::unlockedBy, Items.BOOK).requires(Items.BOOK, 5).save(pvd))
					.register();

			BOOK_STACK = reg.block("book_stack", BookStack::create)
					.properties(p -> p.noOcclusion().strength(0F).offsetType(BlockBehaviour.OffsetType.XZ)
							.mapColor(MapColor.WOOD).sound(SoundType.WOOD).pushReaction(PushReaction.DESTROY).dynamicShape())
					.blockstate(BookStack::buildStates).loot(BookStack::buildLoot).simpleItem()
					.recipe((ctx, pvd) -> GLRecipeGen.unlock(pvd, ShapelessRecipeBuilder.shapeless(
							RecipeCategory.DECORATIONS, ctx.get(), 1)::unlockedBy, Items.BOOK).requires(Items.BOOK, 5).save(pvd))
					.register();


		}

		// 灯笼：四种共用同一模型，下方有任意灯笼时使用连接材质
		{
			RED_LANTERN = registerLantern(reg, "red_lantern", MapColor.COLOR_RED, true);
			WHITE_LANTERN = registerLantern(reg, "white_lantern", MapColor.SNOW, true);
			LETTERED_RED_LANTERN = registerLantern(reg, "lettered_red_lantern", MapColor.COLOR_RED, true);
			LETTERED_WHITE_LANTERN = registerLantern(reg, "lettered_white_lantern", MapColor.SNOW, true);
			GREEN_FRAME_LANTERN = registerLantern(reg, "green_frame_lantern", MapColor.COLOR_GREEN, false);
		}

		// 纸灯笼与香炉:单格摆件
		{
			PAPER_LANTERN = reg.block("paper_lantern", p -> new SimpleDecoBlock(p,
							Block.box(2, 0, 2, 14, 16, 14)))
					.properties(p -> p.mapColor(MapColor.SAND).strength(0.3F).sound(SoundType.WOOD)
							.noOcclusion().lightLevel(s -> 15))
					.blockstate((ctx, pvd) -> pvd.simpleBlock(ctx.get(),
							pvd.models().getBuilder("block/furniture/" + ctx.getName())
									.parent(new ModelFile.UncheckedModelFile(pvd.modLoc("custom/furniture/paper_lantern")))
									.texture("all", pvd.modLoc("block/furniture/paper_lantern"))
									.renderType("cutout")))
					.tag(BlockTags.MINEABLE_WITH_AXE)
					.item().tab(GLDecoBlocks.TAB.key())
					.dataMap(NeoForgeDataMaps.FURNACE_FUELS, new FurnaceFuel(100))
					.build()
					.register();

			CENSER = reg.block("censer", p -> DelegateBlock.newBaseBlock(p,
							BlockTemplates.HORIZONTAL, new CenserBlock()))
					.properties(p -> p.mapColor(MapColor.COLOR_BROWN).strength(1.5F).sound(SoundType.STONE)
							.noOcclusion().randomTicks())
					.blockstate(CenserBlock::buildStates)
					.tag(BlockTags.MINEABLE_WITH_PICKAXE)
					.item().model((ctx, pvd) -> pvd.withExistingParent(ctx.getName(),
							pvd.modLoc("block/utensil/" + ctx.getName())))
					.tab(GLDecoBlocks.TAB.key())
					.build()
					.register();
		}

		{
			FLAGPOLE = reg.block("flagpole", FlagpoleBlock::new)
					.properties(p -> p.mapColor(MapColor.WOOD).strength(1.0F).sound(SoundType.WOOD).noOcclusion())
					.blockstate((ctx, pvd) -> {
						var pole = pvd.models().getBuilder("block/flagpole")
								.parent(new ModelFile.UncheckedModelFile(pvd.modLoc("custom/deco/flagpole")))
								.renderType("cutout");
						var base = pvd.models().getBuilder("block/flagpole_base")
								.parent(new ModelFile.UncheckedModelFile(pvd.modLoc("custom/deco/flagpole_base")))
								.renderType("cutout");
						pvd.getVariantBuilder(ctx.get()).forAllStates(state -> ConfiguredModel.builder()
								.modelFile(state.getValue(FlagpoleBlock.BASE) ? base : pole).build());
					})
					.tag(BlockTags.MINEABLE_WITH_AXE)
					.item().model((ctx, pvd) -> pvd.getBuilder(ctx.getName())
							.parent(new ModelFile.UncheckedModelFile(pvd.modLoc("block/flagpole_base"))))
					.dataMap(NeoForgeDataMaps.FURNACE_FUELS, new FurnaceFuel(300))
					.build().register();

			MYOUREN_FLAG = reg.block("myouren_flag", p -> DelegateBlock.newBaseBlock(p,
							BlockTemplates.HORIZONTAL, new DoubleBlockImpl(), new MyourenFlagBlock()))
					.properties(p -> p.mapColor(MapColor.COLOR_PURPLE).strength(1.0F).sound(SoundType.WOOD).noOcclusion())
					.blockstate((ctx, pvd) -> {
						var whole = pvd.models().getBuilder("block/" + ctx.getName())
								.parent(new ModelFile.UncheckedModelFile(pvd.modLoc("custom/deco/myouren_flag")))
								.renderType("cutout");
						var top = pvd.models().getBuilder("block/" + ctx.getName() + "_top")
								.texture("particle", pvd.modLoc("block/deco/myouren_flag"));
						pvd.horizontalBlock(ctx.get(), state ->
								state.getValue(BlockStateProperties.HALF) == Half.TOP ? top : whole);
					})
					.tag(BlockTags.MINEABLE_WITH_AXE)
					.simpleItem()
					.loot(StoneLanternBlock::genLoot)
					.register();
		}

		// 石灯笼：两格高的石头摆件，笠上只是块石头，不发光
		{
			STONE_LANTERN = reg.block("stone_lantern", p -> DelegateBlock.newBaseBlock(p,
							new StoneLanternBlock(), new DoubleBlockImpl()))
					.properties(p -> p.mapColor(MapColor.STONE).strength(1.5F).sound(SoundType.STONE).noOcclusion())
					.blockstate((ctx, pvd) -> StoneLanternBlock.buildStates(ctx.get(), pvd, ctx.getName()))
					.tag(BlockTags.MINEABLE_WITH_PICKAXE)
					.recipe((ctx, pvd) -> GLRecipeGen.unlock(pvd, ShapedRecipeBuilder.shaped(
									RecipeCategory.DECORATIONS, ctx.get())::unlockedBy, Items.STONE_BRICKS)
							.pattern("C").pattern("S").pattern("S")
							.define('C', Items.CHISELED_STONE_BRICKS).define('S', Items.STONE_BRICKS)
							.save(pvd))
					.item().model((ctx, pvd) -> pvd.getBuilder(ctx.getName())
							.parent(new ModelFile.UncheckedModelFile(pvd.modLoc("custom/deco/stone_lantern_item")))
							.texture("all", pvd.modLoc("block/deco/stone_lantern"))
							.renderType("cutout"))
					.tab(GLDecoBlocks.TAB.key())
					.build()
					.loot(StoneLanternBlock::genLoot)
					.register();
		}

		// 魔法道具工作台：横向两格长的一整块，放下时右手边自动补出另一半
		{
			MAGIC_TABLE = reg.block("magic_table", p -> DelegateBlock.newBaseBlock(p,
							BlockTemplates.HORIZONTAL, new MagicTableBlock()))
					.properties(p -> p.mapColor(MapColor.WOOD).strength(1.5F).sound(SoundType.WOOD).noOcclusion())
					.blockstate((ctx, pvd) -> MagicTableBlock.buildStates(ctx.get(), pvd, ctx.getName()))
					.tag(GLTagGen.TABLE, BlockTags.MINEABLE_WITH_AXE)
					.item().model((ctx, pvd) -> MagicTableBlock.genItemModel(pvd, ctx.getName()))
					.tag(GLTagGen.TABLE_ITEM)
					.tab(GLDecoBlocks.TAB.key())
					.dataMap(NeoForgeDataMaps.FURNACE_FUELS, new FurnaceFuel(300))
					.build()
					.register();

			// 桌面装饰：只能摆在工作台正上方的那一格。碰撞盒写成朝北的 VoxelBuilder，四个朝向由
			// allFaces 转出来，x 和 z 取成不一样，朝向转了才看得出来。
			SEWING_MACHINE = reg.block("sewing_machine", p -> DelegateBlock.newBaseBlock(p,
							BlockTemplates.HORIZONTAL,
							// x 顶到格边（模型伸到 x18 的悬臂被裁掉），z 比 x 窄一圈
							new SewingMachineBlock(MagicTableBlock.allFaces(
									new VoxelBuilder(0, 0, 6, 18, 15, 12)), 0), SewingMachineBlockEntity.BE))
					.properties(p -> p.mapColor(MapColor.NONE).strength(1.0F).sound(SoundType.WOOD)
							.noOcclusion().pushReaction(PushReaction.DESTROY))
					.blockstate((ctx, pvd) -> TableDecoBlock.buildStates(ctx.get(), pvd, ctx.getName(),
							"custom/deco/sewing_machine"))
					.tag(BlockTags.MINEABLE_WITH_AXE)
					.item(SewingMachineItem::new).dataMap(NeoForgeDataMaps.FURNACE_FUELS, new FurnaceFuel(300))
					.tab(GLDecoBlocks.TAB.key())
					.build()
					.register();

			SEWING_MACHINE_BE = reg.blockEntity("sewing_machine", SewingMachineBlockEntity::new)
					.validBlock(SEWING_MACHINE)
					.register();

			MAGIC_POTION_BOTTLE = reg.block("magic_potion_bottle", p -> DelegateBlock.newBaseBlock(p,
							BlockTemplates.HORIZONTAL,
							// 只占桌面中间偏北的一小块；摆放时比默认朝向再顺时针转 90 度
							new TableDecoBlock(MagicTableBlock.allFaces(
									new VoxelBuilder(7, 0, 3, 15, 9, 14)), 90)))
					.properties(p -> p.mapColor(MapColor.NONE).strength(0.5F).sound(SoundType.GLASS)
							.noOcclusion().pushReaction(PushReaction.DESTROY))
					.blockstate((ctx, pvd) -> TableDecoBlock.buildStates(ctx.get(), pvd, ctx.getName(),
							"custom/deco/magic_potion_bottle"))
					.tag(BlockTags.MINEABLE_WITH_PICKAXE)
					.item().tab(GLDecoBlocks.TAB.key()).build()
					.register();

			// 烛台：落地摆件，点着的时候才发光
			CANDLESTICK = reg.block("candlestick", p -> DelegateBlock.newBaseBlock(p,
							BlockTemplates.HORIZONTAL, new CandlestickBlock()))
					.properties(p -> p.mapColor(MapColor.WOOD).strength(0.5F).sound(SoundType.WOOD)
							.noOcclusion().pushReaction(PushReaction.DESTROY)
							.lightLevel(s -> s.getValue(CandlestickBlock.LIT) ? 15 : 0))
					.blockstate((ctx, pvd) -> CandlestickBlock.buildStates(ctx.get(), pvd, ctx.getName()))
					.tag(BlockTags.MINEABLE_WITH_AXE)
					.item().tab(GLDecoBlocks.TAB.key()).build()
					.register();
		}

		// 道旁的石像和墓碑:模型都高过 y16,各占两格
		{
			// 地藏：四种配色共用一个模型，只有围兜和木牌换贴图。戴斗笠的两款上半格大一些
			JIZO = registerJizo(reg, "jizo", JizoBlock.HEAD_TOP_SHAPE);
			JIZO_STRAW_HAT = registerJizo(reg, "jizo_straw_hat", JizoBlock.HAT_TOP_SHAPE);
			JIZO_MYOUREN = registerJizo(reg, "jizo_myouren", JizoBlock.HEAD_TOP_SHAPE);
			JIZO_NARUMI = registerJizo(reg, "jizo_narumi", JizoBlock.HAT_TOP_SHAPE);

			GRAVESTONE = reg.block("gravestone", p -> DelegateBlock.newBaseBlock(p,
							BlockTemplates.HORIZONTAL, new GravestoneBlock(), new DoubleBlockImpl(),
							GravestoneBlockEntity.BE))
					.properties(p -> p.mapColor(MapColor.STONE).strength(1.5F).sound(SoundType.STONE).noOcclusion())
					.blockstate((ctx, pvd) -> GravestoneBlock.buildStates(ctx.get(), pvd, ctx.getName()))
					.tag(BlockTags.MINEABLE_WITH_PICKAXE)
					.simpleItem()
					.loot(GravestoneBlock::genLoot)
					.register();

			GRAVESTONE_BE = reg.blockEntity("gravestone", GravestoneBlockEntity::new)
					.validBlock(GRAVESTONE)
					.renderer(() -> GravestoneRenderer::new)
					.register();
		}
	}

	private static BlockEntry<DelegateBlock> registerJizo(L2Registrate reg, String id, VoxelShape topShape) {
		return reg.block(id, p -> DelegateBlock.newBaseBlock(p,
						BlockTemplates.HORIZONTAL, new JizoBlock(topShape), new DoubleBlockImpl()))
				.properties(p -> p.mapColor(MapColor.STONE).strength(1.5F).sound(SoundType.STONE).noOcclusion())
				.blockstate((ctx, pvd) -> JizoBlock.buildStates(ctx.get(), pvd, ctx.getName()))
				.tag(BlockTags.MINEABLE_WITH_PICKAXE)
				.simpleItem()
				.loot(JizoBlock::genLoot)
				.register();
	}

	private static BlockEntry<DelegateBlock> registerDonationBox(L2Registrate reg, String id, DonationBoxShape shape) {
		return reg.block(id, p -> DelegateBlock.newBaseBlock(p, BlockTemplates.HORIZONTAL, shape, new DonationBoxBlock(), DonationBoxBlockEntity.TE))
				.properties(p -> p.mapColor(MapColor.DIRT).strength(2.0F).sound(SoundType.WOOD).noOcclusion())
				.blockstate((ctx, pvd) -> {
					var model = pvd.models().getBuilder("block/" + ctx.getName())
							.parent(new ModelFile.UncheckedModelFile(pvd.modLoc("custom/utensil/" + ctx.getName())))
							.texture("all", pvd.modLoc("block/utensil/" + ctx.getName()))
							.renderType("cutout");
					// the middle model already spans both side cells, so the side states draw nothing
					var side = pvd.models().getBuilder("block/" + ctx.getName() + "_side")
							.texture("particle", pvd.modLoc("block/utensil/" + ctx.getName()));
					pvd.horizontalBlock(ctx.get(), state ->
							state.getValue(DonationBoxBlock.PART) == DonationBoxBlock.Part.MIDDLE ? model : side);
				})
				.loot(DonationBoxBlock::genLoot)
				.tag(BlockTags.MINEABLE_WITH_AXE)
				.item().dataMap(NeoForgeDataMaps.FURNACE_FUELS, new FurnaceFuel(300)).build()
				.register();
	}

	private static BlockEntry<LanternBlock> registerLantern(L2Registrate reg, String id, MapColor color,
														 boolean hasConnectedTexture) {
		return reg.block(id, LanternBlock::new)
				.properties(p -> p.mapColor(color).strength(0.5F).sound(SoundType.WOOD).noOcclusion()
						.lightLevel(s -> 15))
				.blockstate((ctx, pvd) -> {
					var normal = hasConnectedTexture ? GLBlockDatagenHelper.buildLanternModel(pvd, ctx.getName(), false)
							: pvd.models().getBuilder("block/furniture/" + ctx.getName())
									.parent(new ModelFile.UncheckedModelFile(pvd.modLoc("custom/furniture/" + ctx.getName())))
									.renderType("cutout");
					var connected = hasConnectedTexture
							? GLBlockDatagenHelper.buildLanternModel(pvd, ctx.getName(), true) : normal;
					var builder = pvd.getVariantBuilder(ctx.get());
					for (Direction dir : Direction.Plane.HORIZONTAL) {
						// 文字面在模型北面：north 不旋转，south 180，west 90，east 270
						int yRot = ((int) dir.toYRot() + 180) % 360;
						builder.partialState()
								.with(LanternBlock.FACING, dir)
								.with(LanternBlock.CONNECTED, false)
								.modelForState().modelFile(normal).rotationY(yRot).addModel();
						builder.partialState()
								.with(LanternBlock.FACING, dir)
								.with(LanternBlock.CONNECTED, true)
								.modelForState().modelFile(connected).rotationY(yRot).addModel();
					}
				})
				.tag(BlockTags.MINEABLE_WITH_AXE)
				.item()
				.model((ctx, pvd) -> pvd.getBuilder(ctx.getName())
						.parent(new ModelFile.UncheckedModelFile(pvd.modLoc("block/furniture/" + ctx.getName())))
						.renderType("cutout")
						// 文字面在北面，使用标准方块 GUI 视角使其朝向玩家可见
						.transforms()
						.transform(ItemDisplayContext.GUI).rotation(30, 225, 0).scale(0.625f).end()
						.transform(ItemDisplayContext.FIXED).scale(0.5f).end()
						.transform(ItemDisplayContext.GROUND).translation(0, 3, 0).scale(0.25f).end()
						.transform(ItemDisplayContext.THIRD_PERSON_RIGHT_HAND).rotation(75, 45, 0).translation(0, 2.5f, 0).scale(0.375f).end()
						.transform(ItemDisplayContext.THIRD_PERSON_LEFT_HAND).rotation(75, 45, 0).translation(0, 2.5f, 0).scale(0.375f).end()
						.transform(ItemDisplayContext.FIRST_PERSON_RIGHT_HAND).rotation(0, 225, 0).scale(0.4f).end()
						.transform(ItemDisplayContext.FIRST_PERSON_LEFT_HAND).rotation(0, 225, 0).scale(0.4f).end()
						.end())
				.tab(GLDecoBlocks.TAB.key())
				.dataMap(NeoForgeDataMaps.FURNACE_FUELS, new FurnaceFuel(300))
				.build()
				.register();
	}

	public static void register() {

	}

}
