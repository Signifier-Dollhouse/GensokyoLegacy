package dev.xkmc.gensokyolegacy.content.particle;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.xkmc.gensokyolegacy.init.registrate.GLParticles;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

public record AngryParticleOptions(int entityId, int startedAt) implements ParticleOptions {

	public static final MapCodec<AngryParticleOptions> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
			Codec.INT.fieldOf("entity").forGetter(AngryParticleOptions::entityId),
			Codec.INT.fieldOf("started_at").forGetter(AngryParticleOptions::startedAt)
	).apply(i, AngryParticleOptions::new));

	public static final StreamCodec<RegistryFriendlyByteBuf, AngryParticleOptions> STREAM_CODEC = StreamCodec.composite(
			ByteBufCodecs.VAR_INT, AngryParticleOptions::entityId,
			ByteBufCodecs.VAR_INT, AngryParticleOptions::startedAt, AngryParticleOptions::new);

	@Override
	public ParticleType<?> getType() {
		return GLParticles.ANGRY.get();
	}

	public static class Type extends ParticleType<AngryParticleOptions> {

		public Type() {
			super(true);
		}

		@Override
		public MapCodec<AngryParticleOptions> codec() {
			return CODEC;
		}

		@Override
		public StreamCodec<RegistryFriendlyByteBuf, AngryParticleOptions> streamCodec() {
			return STREAM_CODEC;
		}
	}

}
