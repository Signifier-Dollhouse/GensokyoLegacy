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
 * Fires against the appeal a single party has served so far, so the criterion can ask for a total.
 */
public class PartyAppealTrigger extends SimpleCriterionTrigger<PartyAppealTrigger.TriggerInstance> {

	@Override
	public Codec<TriggerInstance> codec() {
		return TriggerInstance.CODEC;
	}

	public void trigger(ServerPlayer player, int appeal) {
		trigger(player, e -> e.matches(appeal));
	}

	public record TriggerInstance(
			Optional<ContextAwarePredicate> player,
			MinMaxBounds.Ints appeal
	) implements SimpleCriterionTrigger.SimpleInstance {

		public static final Codec<TriggerInstance> CODEC = RecordCodecBuilder.create(i -> i.group(
						EntityPredicate.ADVANCEMENT_CODEC.optionalFieldOf("player").forGetter(TriggerInstance::player),
						MinMaxBounds.Ints.CODEC.fieldOf("appeal").forGetter(TriggerInstance::appeal)
				).apply(i, TriggerInstance::new)
		);

		public static Criterion<TriggerInstance> served(Val<PartyAppealTrigger> trigger, MinMaxBounds.Ints appeal) {
			return trigger.get().createCriterion(new TriggerInstance(Optional.empty(), appeal));
		}

		public boolean matches(int appeal) {
			return this.appeal.matches(appeal);
		}

	}

}
