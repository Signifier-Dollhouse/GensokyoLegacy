package dev.xkmc.gensokyolegacy.content.trigger;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.xkmc.l2core.init.reg.simple.Val;
import net.minecraft.advancements.Criterion;
import net.minecraft.advancements.critereon.ContextAwarePredicate;
import net.minecraft.advancements.critereon.EntityPredicate;
import net.minecraft.advancements.critereon.MinMaxBounds;
import net.minecraft.advancements.critereon.SimpleCriterionTrigger;
import net.minecraft.server.level.ServerPlayer;

import java.util.Optional;

/**
 * Fires with the number of coins a lottery ticket paid out.
 */
public class JoonLotteryTrigger extends SimpleCriterionTrigger<JoonLotteryTrigger.TriggerInstance> {

	@Override
	public Codec<TriggerInstance> codec() {
		return TriggerInstance.CODEC;
	}

	public void trigger(ServerPlayer player, int coins) {
		trigger(player, e -> e.matches(coins));
	}

	public record TriggerInstance(
			Optional<ContextAwarePredicate> player,
			MinMaxBounds.Ints coins
	) implements SimpleCriterionTrigger.SimpleInstance {

		public static final Codec<TriggerInstance> CODEC = RecordCodecBuilder.create(i -> i.group(
						EntityPredicate.ADVANCEMENT_CODEC.optionalFieldOf("player").forGetter(TriggerInstance::player),
						MinMaxBounds.Ints.CODEC.fieldOf("coins").forGetter(TriggerInstance::coins)
				).apply(i, TriggerInstance::new)
		);

		public static Criterion<TriggerInstance> won(Val<JoonLotteryTrigger> trigger, MinMaxBounds.Ints coins) {
			return trigger.get().createCriterion(new TriggerInstance(Optional.empty(), coins));
		}

		public boolean matches(int coins) {
			return this.coins.matches(coins);
		}

	}

}
