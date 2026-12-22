package dev.xkmc.gensokyolegacy.init.registrate;

import com.mojang.serialization.MapCodec;
import com.tterrag.registrate.util.entry.MenuEntry;
import dev.xkmc.gensokyolegacy.content.attachment.party.core.AppealConsumedCondition;
import dev.xkmc.gensokyolegacy.content.block.functional.sewing.SewingMachineMenu;
import dev.xkmc.gensokyolegacy.content.block.functional.sewing.SewingMachineScreen;
import dev.xkmc.gensokyolegacy.content.block.functional.treasure.TreasureBasketMenu;
import dev.xkmc.gensokyolegacy.content.block.functional.treasure.TreasureBasketScreen;
import dev.xkmc.gensokyolegacy.content.entity.dolls.menu.DollLoadoutMenu;
import dev.xkmc.gensokyolegacy.content.entity.dolls.menu.DollLoadoutScreen;
import dev.xkmc.gensokyolegacy.content.item.backpack.BackpackMenu;
import dev.xkmc.gensokyolegacy.content.item.backpack.BackpackPage;
import dev.xkmc.gensokyolegacy.content.item.backpack.BackpackScreen;
import dev.xkmc.gensokyolegacy.content.item.backpack.BackpackTab;
import dev.xkmc.gensokyolegacy.content.item.backpack.BackpackTabData;
import dev.xkmc.gensokyolegacy.content.item.backpack.KappaTab;
import dev.xkmc.gensokyolegacy.content.item.backpack.KappaTabData;
import dev.xkmc.gensokyolegacy.content.item.hakkero.HakkeroMenu;
import dev.xkmc.gensokyolegacy.content.item.hakkero.HakkeroScreen;
import dev.xkmc.gensokyolegacy.content.item.talisman.pocket.TalismanPocketMenu;
import dev.xkmc.gensokyolegacy.content.item.talisman.pocket.TalismanPocketScreen;
import dev.xkmc.gensokyolegacy.content.loot.ReplaceItemModifier;
import dev.xkmc.gensokyolegacy.content.ui.quest.QuestTab;
import dev.xkmc.gensokyolegacy.content.ui.trade.TradeMenu;
import dev.xkmc.gensokyolegacy.content.ui.trade.TradeScreen;
import dev.xkmc.gensokyolegacy.init.GensokyoLegacy;
import dev.xkmc.gensokyolegacy.init.data.GLLang;
import dev.xkmc.l2core.init.reg.simple.SR;
import dev.xkmc.l2core.init.reg.simple.Val;
import dev.xkmc.l2tabs.init.L2Tabs;
import dev.xkmc.l2tabs.tabs.core.TabGroup;
import dev.xkmc.l2tabs.tabs.core.TabToken;
import dev.xkmc.l2tabs.tabs.core.TabType;
import dev.xkmc.l2tabs.tabs.inventory.InvTabData;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.storage.loot.predicates.LootItemConditionType;
import net.neoforged.neoforge.common.loot.IGlobalLootModifier;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

public class GLMisc {

	private static final SR<LootItemConditionType> LIC = SR.of(GensokyoLegacy.REG, Registries.LOOT_CONDITION_TYPE);
	/**
	 * {@code gensokyolegacy:appeal_consumed}, the gate every gift table tiers on.
	 */
	public static final Val<LootItemConditionType> APPEAL_CONSUMED =
			LIC.reg("appeal_consumed", () -> new LootItemConditionType(AppealConsumedCondition.CODEC));

	private static final SR<MapCodec<? extends IGlobalLootModifier>> GLM =
			SR.of(GensokyoLegacy.REG, NeoForgeRegistries.Keys.GLOBAL_LOOT_MODIFIER_SERIALIZERS);
	/**
	 * {@code gensokyolegacy:replace_item}, the fishing table's lamprey entry.
	 */
	public static final Val<MapCodec<ReplaceItemModifier>> REPLACE_ITEM =
			GLM.reg("replace_item", () -> ReplaceItemModifier.CODEC);

	public static final MenuEntry<TradeMenu> TRADE = GensokyoLegacy.REGISTRATE.menu("trade",
			TradeMenu::fromNetwork, () -> TradeScreen::new).register();

	public static final MenuEntry<TalismanPocketMenu> TALISMAN_POCKET = GensokyoLegacy.REGISTRATE.menu("talisman_pocket",
			TalismanPocketMenu::fromNetwork, () -> TalismanPocketScreen::new).register();

	public static final MenuEntry<DollLoadoutMenu> DOLL_LOADOUT = GensokyoLegacy.REGISTRATE.menu("doll_loadout",
			DollLoadoutMenu::fromNetwork, () -> DollLoadoutScreen::new).register();

	public static final MenuEntry<HakkeroMenu> MINI_HAKKERO = GensokyoLegacy.REGISTRATE.menu("mini_hakkero",
			HakkeroMenu::fromNetwork, () -> HakkeroScreen::new).register();

	public static final MenuEntry<TreasureBasketMenu> TREASURE_BASKET = GensokyoLegacy.REGISTRATE.menu("treasure_basket",
			TreasureBasketMenu::fromNetwork, () -> TreasureBasketScreen::new).register();

	public static final MenuEntry<SewingMachineMenu> SEWING_MACHINE = GensokyoLegacy.REGISTRATE.menu("sewing_machine",
			SewingMachineMenu::fromNetwork, () -> SewingMachineScreen::new).register();

	public static final MenuEntry<BackpackMenu> NITORI_BACKPACK = GensokyoLegacy.REGISTRATE.menu("nitori_backpack",
			BackpackMenu::fromNetwork, () -> BackpackScreen::new).register();

	public static final ResourceLocation DUMMY = L2Tabs.loc(GensokyoLegacy.MODID);
	public static final SR<TabToken<?, ?>> TAB_REG = SR.of(GensokyoLegacy.REG, L2Tabs.TABS.reg());

	public static final Val<TabToken<InvTabData, QuestTab>> QUEST_TAB =
			TAB_REG.reg("golem", () -> L2Tabs.GROUP.registerTab(
					() -> QuestTab::new, GLLang.Quest.TAB.get()));

	public static final TabGroup<BackpackTabData> BACKPACK_TABS = new TabGroup<>(TabType.RIGHT, 6, false);
	public static final TabGroup<KappaTabData> KAPPA_TABS = new TabGroup<>(TabType.RIGHT, 3, false);

	public static final Val<TabToken<BackpackTabData, BackpackTab>> BACKPACK_TAB_OPEN =
			TAB_REG.reg("backpack_open", () -> BACKPACK_TABS.registerTab(
					() -> (index, token, manager, title) -> new BackpackTab(index, token, manager, title, BackpackPage.OPEN),
					GLLang.Backpack.PAGE_OPEN.get()));

	public static final Val<TabToken<BackpackTabData, BackpackTab>> BACKPACK_TAB_SECURED =
			TAB_REG.reg("backpack_secured", () -> BACKPACK_TABS.registerTab(
					() -> (index, token, manager, title) -> new BackpackTab(index, token, manager, title, BackpackPage.SECURED),
					GLLang.Backpack.PAGE_SECURED.get()));

	public static final Val<TabToken<BackpackTabData, BackpackTab>> BACKPACK_TAB_GADGET =
			TAB_REG.reg("backpack_gadget", () -> BACKPACK_TABS.registerTab(
					() -> (index, token, manager, title) -> new BackpackTab(index, token, manager, title, BackpackPage.GADGET),
					GLLang.Backpack.PAGE_GADGET.get()));

	public static final Val<TabToken<BackpackTabData, BackpackTab>> BACKPACK_TAB_CONSUMABLE =
			TAB_REG.reg("backpack_consumable", () -> BACKPACK_TABS.registerTab(
					() -> (index, token, manager, title) -> new BackpackTab(index, token, manager, title, BackpackPage.CONSUMABLE),
					GLLang.Backpack.PAGE_CONSUMABLE.get()));

	public static final Val<TabToken<BackpackTabData, BackpackTab>> BACKPACK_TAB_UPGRADE =
			TAB_REG.reg("backpack_upgrade", () -> BACKPACK_TABS.registerTab(
					() -> (index, token, manager, title) -> new BackpackTab(index, token, manager, title, BackpackPage.UPGRADE),
					GLLang.Backpack.PAGE_UPGRADE.get()));

	public static final Val<TabToken<KappaTabData, KappaTab>> KAPPA_TAB_OPEN =
			TAB_REG.reg("kappa_open", () -> KAPPA_TABS.registerTab(
					() -> (index, token, manager, title) -> new KappaTab(index, token, manager, title, BackpackPage.OPEN),
					GLLang.Backpack.KAPPA_TITLE.get()));

	public static final Val<TabToken<KappaTabData, KappaTab>> KAPPA_TAB_UPGRADE =
			TAB_REG.reg("kappa_upgrade", () -> KAPPA_TABS.registerTab(
					() -> (index, token, manager, title) -> new KappaTab(index, token, manager, title, BackpackPage.UPGRADE),
					GLLang.Backpack.PAGE_UPGRADE.get()));

	public static void register() {

	}

}
