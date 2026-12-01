package dev.xkmc.gensokyolegacy.content.rpg.handle;

import dev.xkmc.gensokyolegacy.content.entity.behavior.module.TalkModule;
import dev.xkmc.gensokyolegacy.content.entity.youkai.YoukaiEntity;
import dev.xkmc.gensokyolegacy.content.entity.youkai.impl.GeoYoukaiAnim;
import dev.xkmc.gensokyolegacy.content.entity.youkai.impl.YoukaiAnim;
import dev.xkmc.gensokyolegacy.content.entity.youkai.impl.YoukaiFlags;
import dev.xkmc.gensokyolegacy.content.rpg.core.DialogConfig;
import dev.xkmc.gensokyolegacy.content.rpg.quest.Quest;
import dev.xkmc.gensokyolegacy.content.ui.trade.TradeProvider;
import dev.xkmc.gensokyolegacy.init.data.GLLang;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;

import java.util.Optional;

public record TradeHandle(EntityType<?> type) implements IDialogHandle {

	@Override
	public Component display() {
		var cfg = DialogConfig.of(type);
		if (cfg != null && !cfg.trade().isEmpty())
			return Component.translatable(cfg.trade());
		return GLLang.Trade.OPTION.get();
	}

	@Override
	public void open(ServerPlayer sp, YoukaiEntity character) {
		character.setFlag(YoukaiFlags.TRADING, true);
		YoukaiAnim.SHOP_START.play(character);
		int delay = character instanceof GeoYoukaiAnim anim ? anim.tradeIntroTicks() : 0;
		var talk = character.getModule(TalkModule.class).orElse(null);
		if (delay > 0 && talk != null && talk.delayTrade(sp, delay)) {
			// close the dialog now so the intro reads; the countdown keeps the conversation alive
			talk.closeDialog();
			return;
		}
		// the trade screen is a real container menu, so it keeps the conversation alive on its
		// own; the dialog session standing down is handled by the client's close packet
		TradeProvider.open(sp, character);
	}

	@Override
	public Optional<Holder<Quest>> getQuest() {
		return Optional.empty();
	}

}
