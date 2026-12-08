package dev.xkmc.gensokyolegacy.content.particle;

import com.mojang.brigadier.StringReader;
import com.mojang.serialization.Codec;
import dev.xkmc.gensokyolegacy.init.registrate.GLParticles;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.network.FriendlyByteBuf;

/**
 * A gap particle at a scale: 1 is the umbrella's ambient gap, while a travel charge or a teleport tears a
 * larger one. The quad size is proportional, so the render aspect is unchanged.
 */
public record GapParticleOptions(float size) implements ParticleOptions {

	public static final float DEFAULT_SIZE = 1;
	public static final GapParticleOptions DEFAULT = new GapParticleOptions(DEFAULT_SIZE);

	public static final Codec<GapParticleOptions> CODEC = Codec.FLOAT
			.xmap(GapParticleOptions::new, GapParticleOptions::size);

	@Override
	public ParticleType<?> getType() {
		return GLParticles.GAP.get();
	}

	@Override
	public void writeToNetwork(FriendlyByteBuf buf) {
		buf.writeFloat(size);
	}

	@Override
	public String writeToString() {
		return "gensokyolegacy:gap " + size;
	}

	public static class Type extends ParticleType<GapParticleOptions> {

		private static final ParticleOptions.Deserializer<GapParticleOptions> DESERIALIZER =
				new ParticleOptions.Deserializer<>() {
					@Override
					public GapParticleOptions fromCommand(ParticleType<GapParticleOptions> type, StringReader reader) {
						return DEFAULT;
					}

					@Override
					public GapParticleOptions fromNetwork(ParticleType<GapParticleOptions> type, FriendlyByteBuf buf) {
						return new GapParticleOptions(buf.readFloat());
					}
				};

		public Type() {
			super(false, DESERIALIZER);
		}

		@Override
		public Codec<GapParticleOptions> codec() {
			return CODEC;
		}

	}

}
