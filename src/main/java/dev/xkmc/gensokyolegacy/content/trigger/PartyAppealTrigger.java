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
 * Fires against the appeal a single party has served so far, so the criterion can ask for a total.
 */
public class PartyAppealTrigger extends SimpleCriterionTrigger<PartyAppealTrigger.TriggerInstance> {

	private final ResourceLocation id;

	public PartyAppealTrigger(ResourceLocation id) {
		this.id = id;
	}

	public ResourceLocation getId() {
		return id;
	}

	@Override
	protected TriggerInstance createInstance(JsonObject json, ContextAwarePredicate player, DeserializationContext ctx) {
		return new TriggerInstance(id, player, MinMaxBounds.Ints.fromJson(json.get("appeal")));
	}

	public void trigger(ServerPlayer player, int appeal) {
		trigger(player, e -> e.matches(appeal));
	}

	public static class TriggerInstance extends AbstractCriterionTriggerInstance {

		private final MinMaxBounds.Ints appeal;

		public TriggerInstance(ResourceLocation id, ContextAwarePredicate player, MinMaxBounds.Ints appeal) {
			super(id, player);
			this.appeal = appeal;
		}

		public static TriggerInstance served(Val<PartyAppealTrigger> trigger, MinMaxBounds.Ints appeal) {
			return new TriggerInstance(trigger.get().getId(), ContextAwarePredicate.ANY, appeal);
		}

		public boolean matches(int appeal) {
			return this.appeal.matches(appeal);
		}

		@Override
		public JsonObject serializeToJson(SerializationContext ctx) {
			JsonObject ans = super.serializeToJson(ctx);
			ans.add("appeal", appeal.serializeToJson());
			return ans;
		}

	}

}
