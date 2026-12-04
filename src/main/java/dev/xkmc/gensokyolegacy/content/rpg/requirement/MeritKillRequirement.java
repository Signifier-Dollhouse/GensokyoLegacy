package dev.xkmc.gensokyolegacy.content.rpg.requirement;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.xkmc.gensokyolegacy.content.rpg.quest.QuestData;
import dev.xkmc.gensokyolegacy.content.rpg.trigger.KillTrigger;
import dev.xkmc.gensokyolegacy.content.rpg.trigger.QuestTrigger;
import net.minecraft.ChatFormatting;
import net.minecraft.advancements.critereon.EntityPredicate;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraft.world.entity.player.Player;

import java.util.List;

/**
 * A kill counter wiped by an unprovoked villager or animal kill — the merit of Byakuren's practice.
 */
public record MeritKillRequirement(
		String text, EntityPredicate target, int count
) implements QuestRequirement<MeritKillRequirement, KillTrigger> {

	public static final MapCodec<MeritKillRequirement> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
			Codec.STRING.fieldOf("text").forGetter(MeritKillRequirement::text),
			EntityPredicate.CODEC.fieldOf("target").forGetter(MeritKillRequirement::target),
			Codec.INT.fieldOf("count").forGetter(MeritKillRequirement::count)
	).apply(i, MeritKillRequirement::new));

	public MeritKillRequirement(String text, TagKey<EntityType<?>> type, int count) {
		this(text, EntityPredicate.Builder.entity().of(type).build(), count);
	}

	/**
	 * A villager or animal that is not currently attacking anything. A provoked wolf or a
	 * zombie villager does not count, so the reset only punishes an unprovoked kill.
	 */
	public static boolean isPassive(Entity entity) {
		if (entity instanceof Mob mob && mob.getTarget() != null) return false;
		return entity instanceof AbstractVillager || entity instanceof Animal;
	}

	@Override
	public MapCodec<MeritKillRequirement> codec() {
		return CODEC;
	}

	@Override
	public Class<KillTrigger> getTrigger() {
		return KillTrigger.class;
	}

	@Override
	public int match(KillTrigger trigger) {
		return target.matches(trigger.player(), trigger.target()) ? 1 : 0;
	}

	@Override
	public boolean reset(QuestTrigger<?> trigger) {
		return trigger instanceof KillTrigger kill && isPassive(kill.target());
	}

	@Override
	public List<Component> getDesc(Player player, QuestData data, String key) {
		int progress = data.progress.getOrDefault(key, 0);
		return List.of(Component.literal("- ").append(Component.translatable(text)).append(": ")
				.append(Component.literal("" + progress).withStyle(progress == count ? ChatFormatting.GREEN : ChatFormatting.RED))
				.append("/").append(Component.literal("" + count).withStyle(ChatFormatting.AQUA)));
	}

	@Override
	public int getMaxProgress() {
		return count;
	}

}
