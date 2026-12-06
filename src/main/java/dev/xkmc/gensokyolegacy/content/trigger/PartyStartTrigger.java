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
import org.jetbrains.annotations.Nullable;

import java.util.Optional;

/**
 * Fires when a party is sent out, with the frozen roster size and whether Mystia was hired.
 * One trigger serves the three start-shaped advancements; each criterion asks for the half it needs.
 */
public class PartyStartTrigger extends SimpleCriterionTrigger<PartyStartTrigger.TriggerInstance> {

	@Override
	public Codec<TriggerInstance> codec() {
		return TriggerInstance.CODEC;
	}

	public void trigger(ServerPlayer player, int guests, boolean aid) {
		trigger(player, e -> e.matches(guests, aid));
	}

	public record TriggerInstance(
			Optional<ContextAwarePredicate> player,
			MinMaxBounds.Ints guests,
			Optional<Boolean> aid
	) implements SimpleCriterionTrigger.SimpleInstance {

		public static final Codec<TriggerInstance> CODEC = RecordCodecBuilder.create(i -> i.group(
						EntityPredicate.ADVANCEMENT_CODEC.optionalFieldOf("player").forGetter(TriggerInstance::player),
						MinMaxBounds.Ints.CODEC.optionalFieldOf("guests", MinMaxBounds.Ints.ANY).forGetter(TriggerInstance::guests),
						Codec.BOOL.optionalFieldOf("aid").forGetter(TriggerInstance::aid)
				).apply(i, TriggerInstance::new)
		);

		public static Criterion<TriggerInstance> started(
				Val<PartyStartTrigger> trigger, @Nullable MinMaxBounds.Ints guests, @Nullable Boolean aid
		) {
			return trigger.get().createCriterion(new TriggerInstance(Optional.empty(),
					guests == null ? MinMaxBounds.Ints.ANY : guests, Optional.ofNullable(aid)));
		}

		public boolean matches(int guests, boolean aid) {
			return this.guests.matches(guests) && this.aid.map(b -> b == aid).orElse(true);
		}

	}

}
