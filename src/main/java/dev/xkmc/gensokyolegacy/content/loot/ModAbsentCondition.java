package dev.xkmc.gensokyolegacy.content.loot;

import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonObject;
import com.google.gson.JsonSerializationContext;
import dev.xkmc.gensokyolegacy.init.registrate.GLMisc;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.Serializer;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.minecraft.world.level.storage.loot.predicates.LootItemConditionType;
import net.minecraftforge.fml.ModList;

/**
 * Passes when the named mod is not installed, so a duplicate loot injection is skipped.
 */
public record ModAbsentCondition(String modid) implements LootItemCondition {

	public static final Serializer<ModAbsentCondition> SERIALIZER = new Serializer<>() {
		@Override
		public void serialize(JsonObject json, ModAbsentCondition cond, JsonSerializationContext ctx) {
			json.addProperty("modid", cond.modid);
		}

		@Override
		public ModAbsentCondition deserialize(JsonObject json, JsonDeserializationContext ctx) {
			return new ModAbsentCondition(GsonHelper.getAsString(json, "modid"));
		}
	};

	@Override
	public LootItemConditionType getType() {
		return GLMisc.MOD_ABSENT.get();
	}

	@Override
	public boolean test(LootContext context) {
		return !ModList.get().isLoaded(modid);
	}

}
