package dev.xkmc.gensokyolegacy.content.rpg.requirement;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.xkmc.gensokyolegacy.content.rpg.quest.QuestData;
import dev.xkmc.gensokyolegacy.content.rpg.trigger.EmptyTrigger;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;

import java.util.List;

/**
 * Completes when the hired Mystia finishes a party. Progress is advanced by {@code PartyAid} at
 * party end, not by a gameplay trigger, so the quest stays open while the player simply waits.
 */
public record PartyAidRequirement(String text) implements QuestRequirement<PartyAidRequirement, EmptyTrigger> {

	public static final MapCodec<PartyAidRequirement> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
			Codec.STRING.fieldOf("text").forGetter(PartyAidRequirement::text)
	).apply(i, PartyAidRequirement::new));

	@Override
	public MapCodec<PartyAidRequirement> codec() {
		return CODEC;
	}

	@Override
	public Class<EmptyTrigger> getTrigger() {
		return EmptyTrigger.class;
	}

	@Override
	public int getMaxProgress() {
		return 1;
	}

	@Override
	public List<Component> getDesc(Player player, QuestData data, String key) {
		int progress = data.progress.getOrDefault(key, 0);
		return List.of(Component.literal("- ").append(Component.translatable(text)).append(": ")
				.append(Component.literal("" + progress).withStyle(progress > 0 ? ChatFormatting.GREEN : ChatFormatting.RED))
				.append("/").append(Component.literal("1").withStyle(ChatFormatting.AQUA)));
	}

}
