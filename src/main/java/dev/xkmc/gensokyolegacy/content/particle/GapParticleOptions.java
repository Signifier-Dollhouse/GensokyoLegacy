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

/**
 * A gap particle at a scale: 1 is the umbrella's ambient gap, while a travel charge or a teleport tears a
 * larger one. The quad size is proportional, so the render aspect is unchanged.
 */
public record GapParticleOptions(float size) implements ParticleOptions {

	public static final float DEFAULT_SIZE = 1;
	public static final GapParticleOptions DEFAULT = new GapParticleOptions(DEFAULT_SIZE);

	public static final MapCodec<GapParticleOptions> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
			Codec.FLOAT.fieldOf("size").forGetter(GapParticleOptions::size)
	).apply(i, GapParticleOptions::new));

	public static final StreamCodec<RegistryFriendlyByteBuf, GapParticleOptions> STREAM_CODEC =
			StreamCodec.composite(ByteBufCodecs.FLOAT, GapParticleOptions::size, GapParticleOptions::new);

	@Override
	public ParticleType<?> getType() {
		return GLParticles.GAP.get();
	}

	public static class Type extends ParticleType<GapParticleOptions> {

		public Type() {
			super(false);
		}

		@Override
		public MapCodec<GapParticleOptions> codec() {
			return CODEC;
		}

		@Override
		public StreamCodec<RegistryFriendlyByteBuf, GapParticleOptions> streamCodec() {
			return STREAM_CODEC;
		}

	}

}
