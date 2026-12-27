package dev.xkmc.gensokyolegacy.init;

import com.github.tartaricacid.touhoulittlemaid.TouhouLittleMaid;
import com.tterrag.registrate.providers.ProviderType;
import dev.xkmc.gensokyolegacy.compat.touhoulittlemaid.TLMCompat;
import dev.xkmc.gensokyolegacy.compat.touhoulittlemaid.TouhouSpellCards;
import dev.xkmc.gensokyolegacy.content.attachment.party.food.BlockFoods;
import dev.xkmc.gensokyolegacy.content.cooldown.CooldownRates;
import dev.xkmc.gensokyolegacy.content.cooldown.LivelySource;
import dev.xkmc.gensokyolegacy.content.dimension.GLDimensionGen;
import dev.xkmc.gensokyolegacy.content.entity.behavior.move.YoukaiNodeEvaluatorRegistry;
import dev.xkmc.gensokyolegacy.content.item.dagger.DaggerGloveSelectionListener;
import dev.xkmc.gensokyolegacy.content.item.debug.InteriorWandSelectionListener;
import dev.xkmc.gensokyolegacy.content.item.anchor.AnchorSelectionListener;
import dev.xkmc.gensokyolegacy.content.item.backpack.BackpackFluidHandlerItem;
import dev.xkmc.gensokyolegacy.content.item.backpack.BackpackItemHandler;
import dev.xkmc.gensokyolegacy.content.item.backpack.GLBackpacks;
import dev.xkmc.gensokyolegacy.content.item.backpack.KappaBackpackItemHandler;
import dev.xkmc.gensokyolegacy.content.item.ghost.YuyukoFanItem;
import dev.xkmc.gensokyolegacy.content.item.ghost.YuyukoFanSelectionListener;
import dev.xkmc.gensokyolegacy.content.item.glove.DollGloveSelectionListener;
import dev.xkmc.gensokyolegacy.content.item.hexbrew.HexBrew;
import dev.xkmc.gensokyolegacy.content.item.hexbrew.HexBrewWrapper;
import dev.xkmc.gensokyolegacy.content.item.tool.WaterPistolFluidHandler;
import dev.xkmc.gensokyolegacy.content.item.umbrella.BorderUmbrellaSelectionListener;
import dev.xkmc.gensokyolegacy.content.rpg.core.CodecRegistry;
import dev.xkmc.gensokyolegacy.event.GLAttackListener;
import dev.xkmc.gensokyolegacy.event.GLClickHandler;
import dev.xkmc.gensokyolegacy.init.data.*;
import dev.xkmc.gensokyolegacy.init.data.biome.GLBiomeGen;
import dev.xkmc.gensokyolegacy.init.data.biome.GLBiomeModifierGen;
import dev.xkmc.gensokyolegacy.init.data.biome.GLOverworldRegion;
import dev.xkmc.gensokyolegacy.init.data.biome.biomes.*;
import dev.xkmc.gensokyolegacy.init.data.loot.GLGLMProvider;
import dev.xkmc.gensokyolegacy.init.data.loot.GiftBoxLootGen;
import dev.xkmc.gensokyolegacy.init.data.loot.GiftLootGen;
import dev.xkmc.gensokyolegacy.init.data.loot.JoonLotteryLootGen;
import dev.xkmc.gensokyolegacy.init.data.rpg.*;
import dev.xkmc.gensokyolegacy.init.data.structure.GLStructureGen;
import dev.xkmc.gensokyolegacy.init.data.structure.GLStructureLootGen;
import dev.xkmc.gensokyolegacy.init.data.structure.GLStructureTagGen;
import dev.xkmc.gensokyolegacy.init.data.structure.ReportBlocksInStructure;
import dev.xkmc.gensokyolegacy.init.registrate.*;
import dev.xkmc.gensokyolegacy.init.registrate.block.GLBlocks;
import dev.xkmc.gensokyolegacy.mixin.accessors.ItemAccessor;
import dev.xkmc.l2core.compat.patchouli.PatchouliHelper;
import dev.xkmc.l2core.init.L2TagGen;
import dev.xkmc.l2core.init.reg.registrate.L2Registrate;
import dev.xkmc.l2core.init.reg.simple.Reg;
import dev.xkmc.l2damagetracker.contents.attack.AttackEventHandler;
import dev.xkmc.l2serial.network.PacketHandler;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.DispenserBlock;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.data.event.GatherDataEvent;
import net.neoforged.neoforge.event.ModifyDefaultComponentsEvent;
import net.neoforged.neoforge.server.ServerLifecycleHooks;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import terrablender.api.Regions;
import vazkii.patchouli.api.PatchouliAPI;

import java.util.Arrays;
import java.util.UUID;

@Mod(GensokyoLegacy.MODID)
@EventBusSubscriber(modid = GensokyoLegacy.MODID)
public class GensokyoLegacy {

	public static final Logger LOGGER = LogManager.getLogger();

	public static final String MODID = "gensokyolegacy";
	public static final Reg REG = new Reg(MODID);
	public static final L2Registrate REGISTRATE = new L2Registrate(MODID);
        	public static final PacketHandler HANDLER = GLPackets.create(8);

	public GensokyoLegacy() {

		GLItems.register();
		GLBackpacks.register();
		GLEntities.register();
		CodecRegistry.register();

		GLRecipes.register();
		GLMeta.register();
		GLMisc.register();
		GLWorldGen.register();
		GLBrains.register();
		YoukaiNodeEvaluatorRegistry.init();
		GLSounds.register();
		GLCriteriaTriggers.register();
		GLModConfig.init();
		TouhouSpellCards.registerSpells();
		if (ModList.get().isLoaded(PatchouliAPI.MOD_ID)) {
			new PatchouliHelper(REGISTRATE, "tools_guide")
					.buildModel("guide_book").buildShapelessRecipe(e -> e
									.requires(Items.BOOK).requires(GLItems.MAGIC_BOOK.get()),
							() -> Items.BOOK)
					.buildBook("Gensokyo Tools Guide",
							"This volume documents the working side of Gensokyo Legacy: brewing in the Alchemy Pot, paper talismans, combat dolls and their glove, special and everyday tools, and the decoration blocks you can sit on, cover and slide.",
							1, GLItems.TAB.key());
		}

		new GLClickHandler(loc("main"));
		AttackEventHandler.register(1765, new GLAttackListener());
		if (ModList.get().isLoaded(TouhouLittleMaid.MOD_ID)) {
			NeoForge.EVENT_BUS.register(TLMCompat.class);
		}
	}

	@SubscribeEvent
	public static void registerCapabilities(RegisterCapabilitiesEvent event) {
		event.registerBlockEntity(
				Capabilities.ItemHandler.BLOCK,
				GLBlocks.ALCHEMY_POT_BE.get(),
				(be, dir) -> be.getItemCap(dir));
		event.registerBlockEntity(
				Capabilities.ItemHandler.BLOCK,
				GLBlocks.TREASURE_BASKET_BE.get(),
				(be, dir) -> be.getItemCap(dir));
		event.registerBlockEntity(
				Capabilities.ItemHandler.BLOCK,
				GLBlocks.NITORI_BACKPACK_BE.get(),
				(be, dir) -> be.getItemCap(dir));
		event.registerBlockEntity(
				Capabilities.ItemHandler.BLOCK,
				GLBlocks.KAPPA_BACKPACK_BE.get(),
				(be, dir) -> be.getItemCap(dir));
		event.registerItem(Capabilities.ItemHandler.ITEM, (stack, ctx) -> {
			MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
			UUID id = GLBackpacks.getUuid(stack);
			return server == null || id == null ? null : new BackpackItemHandler(server, id);
		}, GLBlocks.NITORI_BACKPACK.asItem());
		event.registerItem(Capabilities.ItemHandler.ITEM, (stack, ctx) -> {
			MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
			UUID id = GLBackpacks.getUuid(stack);
			return server == null || id == null ? null : new KappaBackpackItemHandler(server, id);
		}, GLBlocks.KAPPA_BACKPACK.asItem());
		event.registerBlockEntity(
				Capabilities.FluidHandler.BLOCK,
				GLBlocks.ALCHEMY_POT_BE.get(),
				(be, dir) -> be.getTankCap(dir));
		event.registerBlockEntity(
				Capabilities.FluidHandler.BLOCK,
				GLBlocks.NITORI_BACKPACK_BE.get(),
				(be, dir) -> be.getFluidCap(dir));
		event.registerBlockEntity(
				Capabilities.FluidHandler.BLOCK,
				GLBlocks.KAPPA_BACKPACK_BE.get(),
				(be, dir) -> be.getFluidCap(dir));
		event.registerItem(Capabilities.FluidHandler.ITEM, (stack, ctx) -> new HexBrewWrapper(stack),
				Items.GLASS_BOTTLE);
		var hexBottles = Arrays.stream(HexBrew.values()).map(e -> e.bottle.asItem()).toArray(Item[]::new);
		event.registerItem(Capabilities.FluidHandler.ITEM, (stack, ctx) -> new HexBrewWrapper(stack),
				hexBottles);
		event.registerItem(Capabilities.FluidHandler.ITEM, (stack, ctx) -> new WaterPistolFluidHandler(stack),
				GLItems.WATER_PISTOL.get());
		event.registerItem(Capabilities.FluidHandler.ITEM, (stack, ctx) -> {
			MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
			UUID id = GLBackpacks.getUuid(stack);
			return server == null || id == null ? null : new BackpackFluidHandlerItem(stack, server, id);
		}, GLBlocks.NITORI_BACKPACK.asItem(), GLBlocks.KAPPA_BACKPACK.asItem());
	}

	@SubscribeEvent
	public static void commonSetup(FMLCommonSetupEvent event) {
		event.enqueueWork(() -> {
			BlockFoods.register();
			BorderUmbrellaSelectionListener.register();
			DollGloveSelectionListener.register();
			DaggerGloveSelectionListener.register();
			YuyukoFanSelectionListener.register();
			InteriorWandSelectionListener.register();
			AnchorSelectionListener.register();
			CooldownRates.register(new LivelySource());

			DispenserBlock.registerProjectileBehavior(GLItems.FROZEN_FROG_COLD.get());
			DispenserBlock.registerProjectileBehavior(GLItems.FROZEN_FROG_WARM.get());
			DispenserBlock.registerProjectileBehavior(GLItems.FROZEN_FROG_TEMPERATE.get());
			DispenserBlock.registerProjectileBehavior(GLItems.FAIRY_ICE_CRYSTAL.get());
			DispenserBlock.registerProjectileBehavior(HexBrew.EXPLOSIVE_HEXBREW.bottle.get());
			DispenserBlock.registerProjectileBehavior(HexBrew.MIASMA_HEXBREW.bottle.get());
			DispenserBlock.registerProjectileBehavior(HexBrew.REFINED_EXPLOSIVE_HEXBREW.bottle.get());
			DispenserBlock.registerProjectileBehavior(HexBrew.REFINED_MIASMA_HEXBREW.bottle.get());

			((ItemAccessor) Items.POTION).setCraftingRemainingItem(Items.GLASS_BOTTLE);
			((ItemAccessor) Items.DRAGON_BREATH).setCraftingRemainingItem(Items.GLASS_BOTTLE);

			Regions.register(new GLOverworldRegion(GLModConfig.COMMON.regionWeight.get()));
		});
	}

	@SubscribeEvent(priority = EventPriority.HIGH)
	public static void gatherData(GatherDataEvent event) {
		REGISTRATE.addDataGenerator(ProviderType.BLOCK_TAGS, GLTagGen::onBlockTagGen);
		REGISTRATE.addDataGenerator(ProviderType.ITEM_TAGS, GLTagGen::onItemTagGen);
		REGISTRATE.addDataGenerator(ProviderType.ENTITY_TAGS, GLTagGen::onEntityTagGen);
		REGISTRATE.addDataGenerator(L2TagGen.EFF_TAGS, GLTagGen::onEffectTagGen);
		REGISTRATE.addDataGenerator(GLBiomeGen.BIOME_TAG, GLBiomeGen::genBiomeTag);
		REGISTRATE.addDataGenerator(GLStructureTagGen.STRUCTURE_TAG, GLStructureTagGen::genStructureTag);
		REGISTRATE.addDataGenerator(ProviderType.DATA_MAP, GLDataMapGen::dataMapGen);
		REGISTRATE.addDataGenerator(ProviderType.RECIPE, GLRecipeGen::genRecipe);
		REGISTRATE.addDataGenerator(ProviderType.LOOT, GLStructureLootGen::genLoot);
		REGISTRATE.addDataGenerator(ProviderType.LOOT, GiftLootGen::genLoot);
		REGISTRATE.addDataGenerator(ProviderType.LOOT, GiftBoxLootGen::genLoot);
		REGISTRATE.addDataGenerator(ProviderType.LOOT, JoonLotteryLootGen::genLoot);
		REGISTRATE.addDataGenerator(ProviderType.ADVANCEMENT, GLAdvGen::genAdv);
		REGISTRATE.addDataGenerator(ProviderType.LANG, GLLang::genLang);
		var init = REGISTRATE.getDataGenInitializer();
		init.addDependency(GLBiomeGen.BIOME_TAG, ProviderType.DYNAMIC);
		init.addDependency(GLStructureTagGen.STRUCTURE_TAG, ProviderType.DYNAMIC);
		init.addDependency(ProviderType.ADVANCEMENT, ProviderType.DYNAMIC);
		GLDimensionGen.init(init);
		GLBiomeGen.init(init);
		GLBiomeModifierGen.init(init);
		GLStructureGen.init(init);
		TradeSpeechGen.init(REGISTRATE);
		new GLDamageTypes(REGISTRATE).generate();

		var gen = event.getGenerator();
		var out = gen.getPackOutput();
		var helper = event.getExistingFileHelper();
		var pvd = event.getLookupProvider();
		gen.addProvider(event.includeServer(), new GLGLMProvider(out, pvd));
		gen.addProvider(event.includeServer(), new GLSlotGen(out, helper, pvd));

		var reimu = new ReimuQDGen();
		var marisa = new MarisaQDGen();
		var morichika = new MorichikaQDGen();
		var alice = new AliceQDGen();
		var sakuya = new SakuyaQDGen();
		var suika = new SuikaQDGen();
		var cirno = new CirnoQDGen();
		var yuyuko = new YuyukoQDGen();
		var minamitsu = new MinamitsuQDGen();
		var nazrin = new NazrinQDGen();
		var nitori = new NitoriQDGen();
		var mystia = new MystiaQDGen();
		var byakuren = new ByakurenQDGen();
		var nue = new NueQDGen();
		QuestDialogData.build(REGISTRATE, reimu, marisa, morichika, alice, sakuya, suika, cirno, yuyuko,
				minamitsu, nazrin, nitori, mystia, byakuren, nue, new GiftQDGen());

		ReportBlocksInStructure.report();
	}

	public static ResourceLocation loc(String id) {
		return ResourceLocation.fromNamespaceAndPath(MODID, id);
	}
}
