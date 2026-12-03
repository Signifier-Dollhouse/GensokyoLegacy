package dev.xkmc.gensokyolegacy.init.data.rpg;

import dev.xkmc.gensokyolegacy.compat.datagen.DataProviderInitializer;
import dev.xkmc.gensokyolegacy.content.rpg.core.CodecRegistry;
import dev.xkmc.gensokyolegacy.content.rpg.trade.OfferKind;
import dev.xkmc.gensokyolegacy.content.rpg.trade.TradeSpeech;
import dev.xkmc.gensokyolegacy.init.GensokyoLegacy;
import dev.xkmc.gensokyolegacy.init.data.GLLang;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;

public class TradeSpeechGen {

	public static void init(DataProviderInitializer init) {
		init.add(CodecRegistry.Keys.TRADE_SPEECH, ctx -> {
			ctx.register(key("trade"), success(OfferKind.TRADE,
					GLLang.Trade.BUBBLE_TRADE_1, GLLang.Trade.BUBBLE_TRADE_2, GLLang.Trade.BUBBLE_TRADE_3));
			ctx.register(key("buying"), success(OfferKind.BUYING,
					GLLang.Trade.BUBBLE_BUYING_1, GLLang.Trade.BUBBLE_BUYING_2, GLLang.Trade.BUBBLE_BUYING_3));
			ctx.register(key("processing"), success(OfferKind.PROCESSING,
					GLLang.Trade.BUBBLE_PROCESSING_1, GLLang.Trade.BUBBLE_PROCESSING_2,
					GLLang.Trade.BUBBLE_PROCESSING_3));
			ctx.register(key("insufficient_money"), speech(TradeSpeech.Trigger.INSUFFICIENT_MONEY, Optional.empty(),
					GLLang.Trade.BUBBLE_MONEY_1, GLLang.Trade.BUBBLE_MONEY_2,
					GLLang.Trade.BUBBLE_MONEY_3, GLLang.Trade.BUBBLE_MONEY_4));
			ctx.register(key("insufficient_materials"), speech(TradeSpeech.Trigger.INSUFFICIENT_MATERIALS,
					Optional.empty(), GLLang.Trade.BUBBLE_MATERIALS_1, GLLang.Trade.BUBBLE_MATERIALS_2,
					GLLang.Trade.BUBBLE_MATERIALS_3));
		});
	}

	private static ResourceKey<TradeSpeech> key(String name) {
		return ResourceKey.create(CodecRegistry.Keys.TRADE_SPEECH, GensokyoLegacy.loc("common/" + name));
	}

	private static TradeSpeech success(OfferKind kind, GLLang.Trade... lines) {
		return speech(TradeSpeech.Trigger.SUCCESS, Optional.of(kind), lines);
	}

	private static TradeSpeech speech(TradeSpeech.Trigger trigger, Optional<OfferKind> kind, GLLang.Trade... lines) {
		return new TradeSpeech(trigger, List.of(), List.of(), Optional.empty(), kind, 0,
				Arrays.stream(lines).<Component>map(line -> line.get()).toList());
	}

}
