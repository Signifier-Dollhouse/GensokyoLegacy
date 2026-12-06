package dev.xkmc.gensokyolegacy.content.rpg.trade;

import com.mojang.serialization.Codec;
import net.minecraft.util.StringRepresentable;

import java.util.Locale;

/**
 * What a trade offer does: sell the result for currency, pay currency for ingredients,
 * or process ingredients into the result, in the order of the filter buttons.
 *
 * @see "doc/design/trade_ui.md"
 */
public enum OfferKind implements StringRepresentable {
	TRADE,
	BUYING,
	PROCESSING;

	public static final Codec<OfferKind> CODEC = StringRepresentable.fromEnum(OfferKind::values);

	@Override
	public String getSerializedName() {
		return name().toLowerCase(Locale.ROOT);
	}
}
