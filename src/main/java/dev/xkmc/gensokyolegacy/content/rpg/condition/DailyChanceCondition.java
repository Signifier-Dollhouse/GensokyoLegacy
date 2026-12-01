package dev.xkmc.gensokyolegacy.content.rpg.condition;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.xkmc.gensokyolegacy.content.entity.youkai.YoukaiEntity;
import dev.xkmc.gensokyolegacy.content.rpg.quest.QuestCondition;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;

/**
 * Passes on a fraction of game days. The roll is seeded from the day and {@code salt}, so it is stable
 * for the whole day and independent per entry; a shop's daily stock therefore refreshes at dawn.
 *
 * @see "doc/design/trade_ui.md"
 */
public record DailyChanceCondition(
		String salt,
		double chance
) implements QuestCondition<DailyChanceCondition> {

	public static final MapCodec<DailyChanceCondition> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
			Codec.STRING.fieldOf("salt").forGetter(DailyChanceCondition::salt),
			Codec.doubleRange(0, 1).fieldOf("chance").forGetter(DailyChanceCondition::chance)
	).apply(i, DailyChanceCondition::new));

	@Override
	public MapCodec<DailyChanceCondition> codec() {
		return CODEC;
	}

	@Override
	public boolean test(ServerPlayer pl, YoukaiEntity ch) {
		long day = pl.level().getGameTime() / 24000L;
		RandomSource random = RandomSource.create(day * 0x9E3779B97F4A7C15L + salt.hashCode());
		return random.nextDouble() < chance;
	}

}
