package dev.xkmc.gensokyolegacy.content.rpg.condition;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.xkmc.gensokyolegacy.content.entity.youkai.YoukaiEntity;
import dev.xkmc.gensokyolegacy.content.item.currency.CoinPurse;
import dev.xkmc.gensokyolegacy.content.rpg.quest.QuestCondition;
import net.minecraft.server.level.ServerPlayer;

/**
 * Gates content on what the player can actually pay: loose coins plus coin stacks. Used to hide a
 * paid offer until it is affordable, while the action that takes the money checks again.
 */
public record HasCoinsCondition(int coins) implements QuestCondition<HasCoinsCondition> {

	public static final MapCodec<HasCoinsCondition> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
			Codec.INT.optionalFieldOf("coins", 1).forGetter(HasCoinsCondition::coins)
	).apply(i, HasCoinsCondition::new));

	@Override
	public MapCodec<HasCoinsCondition> codec() {
		return CODEC;
	}

	@Override
	public boolean test(ServerPlayer pl, YoukaiEntity ch) {
		return CoinPurse.coins(pl) >= coins;
	}

}
