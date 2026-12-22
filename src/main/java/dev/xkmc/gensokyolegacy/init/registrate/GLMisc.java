package dev.xkmc.gensokyolegacy.init.registrate;

import com.tterrag.registrate.util.entry.MenuEntry;
import dev.xkmc.gensokyolegacy.compat.l2lib.*;
import dev.xkmc.gensokyolegacy.init.data.GLLang;
import dev.xkmc.gensokyolegacy.content.item.backpack.BackpackPage;
import dev.xkmc.gensokyolegacy.content.attachment.party.core.AppealConsumedCondition;
import dev.xkmc.gensokyolegacy.content.block.functional.sewing.SewingMachineMenu;
import dev.xkmc.gensokyolegacy.content.block.functional.sewing.SewingMachineScreen;
import dev.xkmc.gensokyolegacy.content.block.functional.treasure.TreasureBasketMenu;
import dev.xkmc.gensokyolegacy.content.block.functional.treasure.TreasureBasketScreen;
import dev.xkmc.gensokyolegacy.content.entity.dolls.menu.DollLoadoutMenu;
import dev.xkmc.gensokyolegacy.content.entity.dolls.menu.DollLoadoutScreen;
import dev.xkmc.gensokyolegacy.content.item.backpack.BackpackMenu;
import dev.xkmc.gensokyolegacy.content.item.backpack.BackpackScreen;
import dev.xkmc.gensokyolegacy.content.item.backpack.BackpackTab;
import dev.xkmc.gensokyolegacy.content.item.backpack.BackpackTabData;
import dev.xkmc.gensokyolegacy.content.item.hakkero.HakkeroMenu;
import dev.xkmc.gensokyolegacy.content.item.hakkero.HakkeroScreen;
import dev.xkmc.gensokyolegacy.content.item.talisman.pocket.TalismanPocketMenu;
import dev.xkmc.gensokyolegacy.content.item.talisman.pocket.TalismanPocketScreen;
import dev.xkmc.gensokyolegacy.content.loot.ModAbsentCondition;
import dev.xkmc.gensokyolegacy.content.loot.ReplaceItemModifier;
import dev.xkmc.gensokyolegacy.content.ui.trade.TradeMenu;
import dev.xkmc.gensokyolegacy.content.ui.trade.TradeScreen;
import dev.xkmc.gensokyolegacy.init.GensokyoLegacy;
import dev.xkmc.gensokyolegacy.compat.tabs.TabGroup;
import dev.xkmc.gensokyolegacy.compat.tabs.TabToken;
import dev.xkmc.gensokyolegacy.compat.tabs.TabType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.storage.loot.predicates.LootItemConditionType;
import net.minecraftforge.common.loot.IGlobalLootModifier;
import net.minecraftforge.registries.ForgeRegistries;

public class GLMisc {

	private static final CdcReg<IGlobalLootModifier> RM = CdcReg.of(GensokyoLegacy.REG, ForgeRegistries.Keys.GLOBAL_LOOT_MODIFIER_SERIALIZERS);

	private static final CdcVal<AddItemModifier> ADD_ITEM = RM.reg("add_item", AddItemModifier.CODEC);

	private static final SR<LootItemConditionType> LIC = SR.of(GensokyoLegacy.REG, Registries.LOOT_CONDITION_TYPE);
	/**
	 * {@code gensokyolegacy:appeal_consumed}, the gate every gift table tiers on.
	 */
	public static final Val<LootItemConditionType> APPEAL_CONSUMED =
			LIC.reg("appeal_consumed", () -> new LootItemConditionType(AppealConsumedCondition.SERIALIZER));
	/**
	 * {@code gensokyolegacy:mod_absent}, used to skip a loot injection another mod already makes.
	 */
	public static final Val<LootItemConditionType> MOD_ABSENT =
			LIC.reg("mod_absent", () -> new LootItemConditionType(ModAbsentCondition.SERIALIZER));

	/**
	 * {@code gensokyolegacy:replace_item}, the fishing table's lamprey entry.
	 */
	public static final CdcVal<ReplaceItemModifier> REPLACE_ITEM =
			RM.reg("replace_item", ReplaceItemModifier.CODEC);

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

	public static final TabGroup<BackpackTabData> BACKPACK_TABS = new TabGroup<>(TabType.RIGHT, 5, false);

	public static final TabToken<BackpackTabData, BackpackTab> BACKPACK_TAB_OPEN = BACKPACK_TABS.registerTab(
			() -> (index, token, manager, title) -> new BackpackTab(index, token, manager, title, BackpackPage.OPEN),
			GLLang.Backpack.PAGE_OPEN.get(), () -> Items.BARREL.getDefaultInstance());
	public static final TabToken<BackpackTabData, BackpackTab> BACKPACK_TAB_SECURED = BACKPACK_TABS.registerTab(
			() -> (index, token, manager, title) -> new BackpackTab(index, token, manager, title, BackpackPage.SECURED),
			GLLang.Backpack.PAGE_SECURED.get(), () -> Items.SHULKER_BOX.getDefaultInstance());
	public static final TabToken<BackpackTabData, BackpackTab> BACKPACK_TAB_UPGRADE = BACKPACK_TABS.registerTab(
			() -> (index, token, manager, title) -> new BackpackTab(index, token, manager, title, BackpackPage.UPGRADE),
			GLLang.Backpack.PAGE_UPGRADE.get(), () -> Items.ANVIL.getDefaultInstance());
	public static final TabToken<BackpackTabData, BackpackTab> BACKPACK_TAB_CONSUMABLE = BACKPACK_TABS.registerTab(
			() -> (index, token, manager, title) -> new BackpackTab(index, token, manager, title, BackpackPage.CONSUMABLE),
			GLLang.Backpack.PAGE_CONSUMABLE.get(), GLItems.DOLL::asStack);

	public static void register() {

	}

}
