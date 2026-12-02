package dev.xkmc.gensokyolegacy.content.ui.trade;

import dev.xkmc.gensokyolegacy.content.entity.behavior.module.TalkModule;
import dev.xkmc.gensokyolegacy.content.entity.youkai.YoukaiEntity;
import dev.xkmc.gensokyolegacy.content.entity.youkai.impl.YoukaiAnim;
import dev.xkmc.gensokyolegacy.content.entity.youkai.impl.YoukaiFlags;
import dev.xkmc.gensokyolegacy.content.rpg.core.CodecRegistry;
import dev.xkmc.gensokyolegacy.content.rpg.core.ServerCharacterDialogManager;
import dev.xkmc.gensokyolegacy.content.rpg.network.TradeFeedbackToClient;
import dev.xkmc.gensokyolegacy.content.rpg.trade.OfferKind;
import dev.xkmc.gensokyolegacy.content.rpg.trade.TradeOffer;
import dev.xkmc.gensokyolegacy.content.rpg.trade.TradeSpeech;
import dev.xkmc.gensokyolegacy.init.GensokyoLegacy;
import dev.xkmc.gensokyolegacy.init.registrate.GLItems;
import dev.xkmc.gensokyolegacy.init.registrate.GLMeta;
import net.minecraft.core.Holder;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayDeque;
import java.util.List;

/**
 * Server-authoritative offer board: filters and paging live here, the client only reads the synced
 * state.
 *
 * @see "doc/design/trade_ui.md"
 */
public class TradeMenu extends AbstractContainerMenu implements TalkModule.ITalkMenu {

	public static final int PAGE_PREV = -1;
	public static final int PAGE_NEXT = -2;
	private static final int FILTER_BASE = -3;

	public static int filterButtonId(OfferKind kind) {
		return FILTER_BASE - kind.ordinal();
	}

	private final SimpleContainer cont = new SimpleContainer(15);

	public final Player player;
	public final @Nullable YoukaiEntity character;

	public static TradeMenu fromNetwork(MenuType<?> menu, int wid, Inventory inv, @Nullable RegistryFriendlyByteBuf buf) {
		YoukaiEntity ch = null;
		var player = inv.player;
		if (buf != null) {
			int uid = buf.readVarInt();
			if (player.level().getEntity(uid) instanceof YoukaiEntity e) {
				ch = e;
			}
		}
		return new TradeMenu(menu, wid, player, ch);
	}

	public static TradeMenu create(MenuType<?> menu, int wid, ServerPlayer sp, YoukaiEntity character) {
		return new TradeMenu(menu, wid, sp, character);
	}

	private final TradeSlot[] slots = new TradeSlot[15];
	private final ArrayDeque<TradeFeedbackToClient> feedback = new ArrayDeque<>();

	private final DataSlot page;
	private final DataSlot maxPage;
	/** Selected {@code OfferKind.ordinal()}. */
	private final DataSlot filter;
	/** One bit per {@code OfferKind.ordinal()}, set when at least one matching offer exists. */
	private final DataSlot available;

	public TradeMenu(@Nullable MenuType<?> type, int wid, Player player, @Nullable YoukaiEntity character) {
		super(type, wid);
		this.player = player;
		this.character = character;
		page = addDataSlot(DataSlot.standalone());
		maxPage = addDataSlot(DataSlot.standalone());
		filter = addDataSlot(DataSlot.standalone());
		filter.set(OfferKind.TRADE.ordinal());
		available = addDataSlot(DataSlot.standalone());
		available.set((1 << OfferKind.values().length) - 1);
		bindPlayerInventory(player.getInventory(), 47, 157);
		for (int i = 0; i < 15; i++) {
			addSlot(slots[i] = new TradeSlot(cont, i, 56 + i % 5 * 32, 39 + i / 5 * 39));
		}
		if (player instanceof ServerPlayer)
			refreshOffers();
	}

	private void refreshOffers() {
		var all = getOffers();
		int avail = 0;
		for (var offer : all) avail |= bit(offer.value().kind());
		available.set(avail);
		OfferKind kind = getFilter();
		var list = all.stream().filter(e -> e.value().kind() == kind).toList();
		maxPage.set(Math.max(1, (list.size() + 14) / 15));
		if (page.get() >= maxPage.get()) page.set(maxPage.get() - 1);
		for (int i = 0; i < 15; i++) {
			int index = page.get() * 15 + i;
			if (index >= list.size()) {
				slots[i].set(ItemStack.EMPTY);
			} else {
				slots[i].set(TradeOffer.toIcon(list.get(index)));
			}
		}
	}

	private List<Holder<TradeOffer>> getOffers() {
		if (character == null || !(player instanceof ServerPlayer sp)) return List.of();
		return ServerCharacterDialogManager.get(sp.serverLevel(), character.getType()).getTradeOffers(sp, character);
	}

	public void bindPlayerInventory(Inventory inv, int invX, int invY) {
		for (int i = 0; i < 3; i++) {
			for (int j = 0; j < 9; j++) {
				this.addSlot(new Slot(inv, j + i * 9 + 9, invX + j * 18, invY + i * 18));
			}
		}
		for (int k = 0; k < 9; k++) {
			this.addSlot(new Slot(inv, k, invX + k * 18, invY + 58));
		}
	}

	@Override
	public ItemStack quickMoveStack(Player player, int slot) {
		return ItemStack.EMPTY;
	}

	@Override
	public boolean stillValid(Player player) {
		return character != null && character.isAlive();
	}

	@Override
	public void removed(Player player) {
		super.removed(player);
		if (player.level().isClientSide() || character == null) return;
		character.setFlag(YoukaiFlags.TRADING, false);
		YoukaiAnim.SHOP_END.play(character);
	}

	@Override
	public boolean clickMenuButton(Player pl, int id) {
		if (id == PAGE_PREV || id == PAGE_NEXT) {
			int target = page.get() + (id == PAGE_PREV ? -1 : 1);
			if (target < 0 || target >= maxPage.get()) return false;
			if (pl instanceof ServerPlayer) {
				page.set(target);
				refreshOffers();
			}
			return true;
		}
		int index = FILTER_BASE - id;
		if (index >= 0 && index < OfferKind.values().length) {
			OfferKind kind = OfferKind.values()[index];
			if (getFilter() == kind || !isAvailable(kind)) return false;
			if (pl instanceof ServerPlayer) {
				filter.set(kind.ordinal());
				page.set(0);
				refreshOffers();
			}
			return true;
		}
		if (id < 0 || id >= 15) return false;
		ItemStack stack = slots[id].getItem();
		if (stack.isEmpty()) return false;
		var offerId = GLItems.DC_OFFER.get(stack);
		if (offerId == null) return false;
		var offer = CodecRegistry.TRADE.get(pl.level().registryAccess(), offerId);
		if (offer == null) return false;
		if (pl.level().isClientSide()) return true;
		if (!(pl instanceof ServerPlayer sp) || character == null) return false;
		var trades = GLMeta.TRADE.type().getOrCreate(sp);
		var outcome = trades.getRemainingTrades(sp, offer) <= 0
				? TradeSpeech.Trigger.OUT_OF_STOCK : offer.value().paymentFailure(sp);
		if (outcome == null) {
			offer.value().doTrade(sp);
			sp.getInventory().placeItemBackInInventory(offer.value().result().copy());
			trades.onTradeAndSync(sp, offer);
			outcome = TradeSpeech.Trigger.SUCCESS;
		}
		GensokyoLegacy.HANDLER.toClientPlayer(new TradeFeedbackToClient(containerId, offerId, outcome), sp);
		return outcome == TradeSpeech.Trigger.SUCCESS;
	}

	public void addFeedback(TradeFeedbackToClient feedback) {
		this.feedback.addLast(feedback);
	}

	public @Nullable TradeFeedbackToClient takeFeedback() {
		return feedback.pollFirst();
	}

	private static int bit(OfferKind kind) {
		return 1 << kind.ordinal();
	}

	public int getPage() {
		return page.get();
	}

	public int getMaxPage() {
		return maxPage.get();
	}

	public OfferKind getFilter() {
		return OfferKind.values()[filter.get()];
	}

	public boolean isAvailable(OfferKind kind) {
		return (available.get() & bit(kind)) != 0;
	}

	public TradeSlot[] getTradeSlots() {
		return slots;
	}

	@Override
	public @Nullable YoukaiEntity getCharacter() {
		return character;
	}

}
