package dev.xkmc.gensokyolegacy.content.trigger;

import com.google.gson.JsonObject;
import dev.xkmc.gensokyolegacy.compat.l2lib.Val;
import net.minecraft.advancements.critereon.AbstractCriterionTriggerInstance;
import net.minecraft.advancements.critereon.ContextAwarePredicate;
import net.minecraft.advancements.critereon.DeserializationContext;
import net.minecraft.advancements.critereon.MinMaxBounds;
import net.minecraft.advancements.critereon.SerializationContext;
import net.minecraft.advancements.critereon.SimpleCriterionTrigger;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;

/**
 * Fires with the number of coins a lottery ticket paid out.
 */
public class JoonLotteryTrigger extends SimpleCriterionTrigger<JoonLotteryTrigger.TriggerInstance> {

	private final ResourceLocation id;

	public JoonLotteryTrigger(ResourceLocation id) {
		this.id = id;
	}

	public ResourceLocation getId() {
		return id;
	}

	@Override
	protected TriggerInstance createInstance(JsonObject json, ContextAwarePredicate player, DeserializationContext ctx) {
		return new TriggerInstance(id, player, MinMaxBounds.Ints.fromJson(json.get("coins")));
	}

	public void trigger(ServerPlayer player, int coins) {
		trigger(player, e -> e.matches(coins));
	}

	public static class TriggerInstance extends AbstractCriterionTriggerInstance {

		private final MinMaxBounds.Ints coins;

		public TriggerInstance(ResourceLocation id, ContextAwarePredicate player, MinMaxBounds.Ints coins) {
			super(id, player);
			this.coins = coins;
		}

		public static TriggerInstance won(Val<JoonLotteryTrigger> trigger, MinMaxBounds.Ints coins) {
			return new TriggerInstance(trigger.get().getId(), ContextAwarePredicate.ANY, coins);
		}

		public boolean matches(int coins) {
			return this.coins.matches(coins);
		}

		@Override
		public JsonObject serializeToJson(SerializationContext ctx) {
			JsonObject ans = super.serializeToJson(ctx);
			ans.add("coins", coins.serializeToJson());
			return ans;
		}

	}

}
