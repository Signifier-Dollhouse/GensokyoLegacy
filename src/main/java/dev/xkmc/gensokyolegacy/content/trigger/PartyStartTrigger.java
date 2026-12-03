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
import net.minecraft.util.GsonHelper;
import org.jetbrains.annotations.Nullable;

/**
 * Fires when a party is sent out, with the frozen roster size and whether Mystia was hired.
 * One trigger serves the three start-shaped advancements; each criterion asks for the half it needs.
 */
public class PartyStartTrigger extends SimpleCriterionTrigger<PartyStartTrigger.TriggerInstance> {

	private final ResourceLocation id;

	public PartyStartTrigger(ResourceLocation id) {
		this.id = id;
	}

	public ResourceLocation getId() {
		return id;
	}

	@Override
	protected TriggerInstance createInstance(JsonObject json, ContextAwarePredicate player, DeserializationContext ctx) {
		return new TriggerInstance(id, player,
				json.has("guests") ? MinMaxBounds.Ints.fromJson(json.get("guests")) : MinMaxBounds.Ints.ANY,
				json.has("aid") ? GsonHelper.getAsBoolean(json, "aid") : null);
	}

	public void trigger(ServerPlayer player, int guests, boolean aid) {
		trigger(player, e -> e.matches(guests, aid));
	}

	public static class TriggerInstance extends AbstractCriterionTriggerInstance {

		private final MinMaxBounds.Ints guests;
		private final @Nullable Boolean aid;

		public TriggerInstance(ResourceLocation id, ContextAwarePredicate player,
							   MinMaxBounds.Ints guests, @Nullable Boolean aid) {
			super(id, player);
			this.guests = guests;
			this.aid = aid;
		}

		public static TriggerInstance started(
				Val<PartyStartTrigger> trigger, @Nullable MinMaxBounds.Ints guests, @Nullable Boolean aid
		) {
			return new TriggerInstance(trigger.get().getId(), ContextAwarePredicate.ANY,
					guests == null ? MinMaxBounds.Ints.ANY : guests, aid);
		}

		public boolean matches(int guests, boolean aid) {
			return this.guests.matches(guests) && (this.aid == null || this.aid == aid);
		}

		@Override
		public JsonObject serializeToJson(SerializationContext ctx) {
			JsonObject ans = super.serializeToJson(ctx);
			ans.add("guests", guests.serializeToJson());
			if (aid != null) ans.addProperty("aid", aid);
			return ans;
		}

	}

}
