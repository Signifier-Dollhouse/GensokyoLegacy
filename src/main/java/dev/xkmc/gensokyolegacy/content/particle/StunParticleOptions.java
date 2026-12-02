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

public record StunParticleOptions(int entityId, int index) implements ParticleOptions {

	public static final MapCodec<StunParticleOptions> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
			Codec.INT.fieldOf("entity").forGetter(StunParticleOptions::entityId),
			Codec.intRange(0, 2).fieldOf("index").forGetter(StunParticleOptions::index)
	).apply(i, StunParticleOptions::new));

	public static final StreamCodec<RegistryFriendlyByteBuf, StunParticleOptions> STREAM_CODEC = StreamCodec.composite(
			ByteBufCodecs.VAR_INT, StunParticleOptions::entityId,
			ByteBufCodecs.VAR_INT, StunParticleOptions::index, StunParticleOptions::new);

	@Override
	public ParticleType<?> getType() {
		return GLParticles.STUN.get();
	}

	public static class Type extends ParticleType<StunParticleOptions> {

		public Type() {
			super(true);
		}

		@Override
		public MapCodec<StunParticleOptions> codec() {
			return CODEC;
		}

		@Override
		public StreamCodec<RegistryFriendlyByteBuf, StunParticleOptions> streamCodec() {
			return STREAM_CODEC;
		}
	}

}
