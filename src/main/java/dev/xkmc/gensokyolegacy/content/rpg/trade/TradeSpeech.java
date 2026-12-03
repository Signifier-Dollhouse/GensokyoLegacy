package dev.xkmc.gensokyolegacy.content.rpg.trade;

import com.mojang.serialization.Codec;
import com.mojang.serialization.Dynamic;
import com.mojang.serialization.JsonOps;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.xkmc.gensokyolegacy.content.rpg.core.CodecRegistry;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.crafting.Ingredient;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

/**
 * Datapack speech selected by merchant, offer, displayed item and event.
 * @see "doc/design/trade_speech.md"
 */
public record TradeSpeech(Trigger trigger, List<ResourceLocation> characters, List<ResourceLocation> offers,
		Optional<Ingredient> items, Optional<OfferKind> kind, int priority, List<Component> lines) {

	// 1.20.1 ingredients and components carry no codec, so both are read through the vanilla JSON form
	private static final Codec<Ingredient> INGREDIENT = Codec.PASSTHROUGH.xmap(
			dyn -> Ingredient.fromJson(dyn.convert(JsonOps.INSTANCE).getValue()),
			ing -> new Dynamic<>(JsonOps.INSTANCE, ing.toJson()));

	private static final Codec<Component> COMPONENT = Codec.PASSTHROUGH.xmap(
			dyn -> Component.Serializer.fromJson(dyn.convert(JsonOps.INSTANCE).getValue()),
			comp -> new Dynamic<>(JsonOps.INSTANCE, Component.Serializer.toJsonTree(comp)));

	public static final Codec<TradeSpeech> CODEC = RecordCodecBuilder.create(i -> i.group(
			Trigger.CODEC.fieldOf("trigger").forGetter(TradeSpeech::trigger),
			ResourceLocation.CODEC.listOf().optionalFieldOf("characters", List.of()).forGetter(TradeSpeech::characters),
			ResourceLocation.CODEC.listOf().optionalFieldOf("offers", List.of()).forGetter(TradeSpeech::offers),
			INGREDIENT.optionalFieldOf("items").forGetter(TradeSpeech::items),
			OfferKind.CODEC.optionalFieldOf("kind").forGetter(TradeSpeech::kind),
			Codec.INT.optionalFieldOf("priority", 0).forGetter(TradeSpeech::priority),
			COMPONENT.listOf().fieldOf("lines").forGetter(TradeSpeech::lines)
	).apply(i, TradeSpeech::new));

	public enum Trigger implements StringRepresentable {
		HOVER, SUCCESS, INSUFFICIENT_MONEY, INSUFFICIENT_MATERIALS, OUT_OF_STOCK;

		public static final Codec<Trigger> CODEC = StringRepresentable.fromEnum(Trigger::values);

		@Override
		public String getSerializedName() {
			return name().toLowerCase(Locale.ROOT);
		}
	}

	public boolean matches(ResourceLocation offerId, TradeOffer offer, Trigger event) {
		if (trigger != event || lines.isEmpty()) return false;
		if (!characters.isEmpty() && !characters.contains(BuiltInRegistries.ENTITY_TYPE.getKey(offer.character())))
			return false;
		if (!offers.isEmpty() && !offers.contains(offerId)) return false;
		if (kind.isPresent() && kind.get() != offer.kind()) return false;
		return items.isEmpty() || items.get().test(TradeOffer.toIcon(offer));
	}

	public int specificity() {
		return (characters.isEmpty() ? 0 : 2) + (offers.isEmpty() ? 0 : 2)
				+ (items.isPresent() ? 2 : 0) + (kind.isPresent() ? 1 : 0);
	}

	public static Optional<Component> choose(RegistryAccess access, ResourceLocation offerId, TradeOffer offer,
			Trigger event, RandomSource random) {
		List<Component> candidates = new ArrayList<>();
		int priority = Integer.MIN_VALUE;
		int specificity = -1;
		for (var holder : CodecRegistry.TRADE_SPEECH.getAll(access).toList()) {
			var speech = holder.value();
			if (!speech.matches(offerId, offer, event)) continue;
			int score = speech.specificity();
			if (speech.priority < priority || speech.priority == priority && score < specificity) continue;
			if (speech.priority > priority || score > specificity) {
				candidates.clear();
				priority = speech.priority;
				specificity = score;
			}
			candidates.addAll(speech.lines);
		}
		return candidates.isEmpty() ? Optional.empty() : Optional.of(candidates.get(random.nextInt(candidates.size())));
	}

}
