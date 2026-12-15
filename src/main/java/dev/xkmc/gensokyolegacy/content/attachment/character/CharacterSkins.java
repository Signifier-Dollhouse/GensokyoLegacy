package dev.xkmc.gensokyolegacy.content.attachment.character;

import com.mojang.serialization.Codec;
import dev.xkmc.gensokyolegacy.init.registrate.GLMeta;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;

import java.util.List;

/**
 * Daily outfit rotation from the {@code character_skins} entity type data map. Every instance of a
 * character wears the same skin for a day, and the game day seeds the pick, so no per-entity state.
 */
public record CharacterSkins(List<ResourceLocation> textures) {

	public static final Codec<CharacterSkins> CODEC = ResourceLocation.CODEC.listOf()
			.xmap(CharacterSkins::new, CharacterSkins::textures);

	/**
	 * The skin {@code entity} wears today, or {@code fallback} when the data map has no entry.
	 */
	public static ResourceLocation resolve(Entity entity, ResourceLocation fallback) {
		var holder = BuiltInRegistries.ENTITY_TYPE.wrapAsHolder(entity.getType());
		var data = GLMeta.SKIN_DATA.get(entity.level().registryAccess(), holder);
		if (data == null || data.textures().isEmpty()) return fallback;
		long day = entity.level().getDayTime() / 24000L;
		return data.textures().get(RandomSource.create(day).nextInt(data.textures().size()));
	}

}
