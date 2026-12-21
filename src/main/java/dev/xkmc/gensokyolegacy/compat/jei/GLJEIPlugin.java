package dev.xkmc.gensokyolegacy.compat.jei;

import dev.xkmc.gensokyolegacy.content.block.functional.alchemypot.recipe.AlchemyRecipe;
import dev.xkmc.gensokyolegacy.content.block.functional.sewing.recipe.AbstractSewingRecipe;
import dev.xkmc.gensokyolegacy.content.entity.behavior.module.EntityInteractions;
import dev.xkmc.gensokyolegacy.content.item.backpack.BackpackScreen;
import dev.xkmc.gensokyolegacy.content.item.treasure.OreRecipe;
import dev.xkmc.gensokyolegacy.content.item.treasure.TreasureTowerClient;
import dev.xkmc.gensokyolegacy.content.rpg.core.CodecRegistry;
import dev.xkmc.gensokyolegacy.content.rpg.quest.Quest;
import dev.xkmc.gensokyolegacy.content.rpg.trade.TradeOffer;
import dev.xkmc.gensokyolegacy.init.GensokyoLegacy;
import dev.xkmc.gensokyolegacy.init.data.GLTagGen;
import dev.xkmc.gensokyolegacy.init.registrate.GLItems;
import dev.xkmc.gensokyolegacy.init.registrate.GLMeta;
import dev.xkmc.gensokyolegacy.init.registrate.GLMisc;
import dev.xkmc.gensokyolegacy.init.registrate.GLRecipes;
import dev.xkmc.gensokyolegacy.init.registrate.block.GLBlocks;
import dev.xkmc.gensokyolegacy.init.registrate.block.GLFurniture;
import dev.xkmc.l2serial.util.Wrappers;
import dev.xkmc.l2tabs.compat.jei.SideTabProperties;
import dev.xkmc.l2tabs.tabs.core.DelegateTabScreen;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.registration.IGuiHandlerRegistration;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import mezz.jei.api.registration.IRecipeTransferRegistration;
import net.minecraft.client.Minecraft;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeHolder;

@JeiPlugin
public class GLJEIPlugin implements IModPlugin {

	public static final ResourceLocation ID = GensokyoLegacy.loc("main");

	public static final RecipeType<AlchemyRecipe<?>> ALCHEMY =
			RecipeType.create(GensokyoLegacy.MODID, "alchemy", Wrappers.cast(AlchemyRecipe.class));
	public static final RecipeType<Holder<TradeOffer>> TRADE =
			RecipeType.create(GensokyoLegacy.MODID, "trade", Wrappers.cast(Holder.class));
	public static final RecipeType<Holder<Quest>> QUEST =
			RecipeType.create(GensokyoLegacy.MODID, "quest", Wrappers.cast(Holder.class));
	public static final RecipeType<EntityType<?>> GIFT =
			RecipeType.create(GensokyoLegacy.MODID, "gift", Wrappers.cast(EntityType.class));
	public static final RecipeType<EntityType<?>> INTERACTION =
			RecipeType.create(GensokyoLegacy.MODID, "interaction", Wrappers.cast(EntityType.class));
	public static final RecipeType<Holder<Item>> SHELF_OFFER =
			RecipeType.create(GensokyoLegacy.MODID, "shelf_offer", Wrappers.cast(Holder.class));
	public static final RecipeType<OreRecipe> TREASURE_TOWER =
			RecipeType.create(GensokyoLegacy.MODID, "treasure_tower", OreRecipe.class);
	public static final RecipeType<AbstractSewingRecipe<?>> SEWING =
			RecipeType.create(GensokyoLegacy.MODID, "sewing", Wrappers.cast(AbstractSewingRecipe.class));

	@Override
	public ResourceLocation getPluginUid() {
		return ID;
	}

	@Override
	public void registerCategories(IRecipeCategoryRegistration registration) {
		IGuiHelper helper = registration.getJeiHelpers().getGuiHelper();
		registration.addRecipeCategories(
				new AlchemyRecipeCategory().init(helper),
				new TradeRecipeCategory().init(helper),
				new QuestRewardCategory().init(helper),
				new PartyGiftCategory().init(helper),
				new EntityInteractionCategory().init(helper),
				new ShelfOfferCategory().init(helper),
				new TreasureTowerCategory().init(helper),
				new SewingRecipeCategory().init(helper));
	}

	@Override
	public void registerRecipes(IRecipeRegistration registration) {
		var level = Minecraft.getInstance().level;
		if (level == null) return;
		var manager = level.getRecipeManager();
		registration.addRecipes(ALCHEMY, Wrappers.cast(
				manager.getAllRecipesFor(GLRecipes.ALCHEMY_RT.get()).stream()
						.map(RecipeHolder::value)
						.toList()));
		// the rpg registries are datapack registries; they are only complete once the world is
		// loaded, which is what having a level here means
		var access = level.registryAccess();
		registration.addRecipes(TRADE, CodecRegistry.TRADE.getAll(access).toList());
		// a quest paying nothing but experience and reputation has no item to look up, so it would
		// be a page of blank slots; better that it never appears than that it does
		registration.addRecipes(QUEST, CodecRegistry.QUEST.getAll(access)
				.filter(QuestRewardCategory::hasItemReward).toList());
		// a character comes to a party only if she has a taste row, so that is the whole roster of
		// gift givers; one page each, holding her own ladder or the default one she falls back to
		registration.addRecipes(GIFT, GLMeta.PARTY_TASTE.getAll(access)
				.<EntityType<?>>map(pair -> pair.getFirst().value()).toList());
		// what a character answers to is stated in code beside the entity rather than read from
		// here, so only the characters that registered a page have one to draw
		registration.addRecipes(INTERACTION, EntityInteractions.characters());
		// the tag is the whole pool a shelf is stocked from; an item without a datamap entry is
		// still sold, at the default price and stock
		registration.addRecipes(SHELF_OFFER, BuiltInRegistries.ITEM.getTag(GLTagGen.MORICHIKA_OFFERS)
				.stream().flatMap(set -> set.stream()).toList());
		// derived on the server and sent over its own packet; the client copy is all JEI needs to draw
		registration.addRecipes(TREASURE_TOWER, TreasureTowerClient.get().recipes());
		registration.addRecipes(SEWING, Wrappers.cast(
				manager.getAllRecipesFor(GLRecipes.SEWING_RT.get()).stream()
						.map(RecipeHolder::value)
						.toList()));
	}

	@Override
	public void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {
		registration.addRecipeCatalyst(GLBlocks.ALCHEMY_POT.asStack(), ALCHEMY);
		registration.addRecipeCatalyst(GLItems.COIN.asStack(), TRADE);
		registration.addRecipeCatalyst(Items.BOOK, QUEST);
		registration.addRecipeCatalyst(GLItems.INVITATION_LETTER.asStack(), GIFT);
		registration.addRecipeCatalyst(Items.COOKIE.getDefaultInstance(), INTERACTION);
		registration.addRecipeCatalyst(GLFurniture.SHELF.asStack(), SHELF_OFFER);
		registration.addRecipeCatalyst(GLItems.TREASURE_TOWER.asStack(), TREASURE_TOWER);
		registration.addRecipeCatalyst(GLFurniture.SEWING_MACHINE.asStack(), SEWING);
		registration.addRecipeCatalyst(GLFurniture.MAGIC_TABLE.asStack(), SEWING);
	}

	@Override
	public void registerRecipeTransferHandlers(IRecipeTransferRegistration registration) {
		registration.addRecipeTransferHandler(new SewingRecipeTransferInfo());
	}

	@Override
	public void registerGuiHandlers(IGuiHandlerRegistration registration) {
		// l2tabs draws the page tabs outside the panel, so the rect JEI avoids must include them
		registration.addGuiScreenHandler(BackpackScreen.class,
				screen -> new SideTabProperties(GLMisc.BACKPACK_TABS).create(new DelegateTabScreen(screen)));
	}

}
