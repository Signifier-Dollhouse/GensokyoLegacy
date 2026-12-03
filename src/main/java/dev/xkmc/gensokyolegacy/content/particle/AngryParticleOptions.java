package dev.xkmc.gensokyolegacy.content.particle;

import com.mojang.brigadier.StringReader;
import com.mojang.serialization.Codec;
import dev.xkmc.gensokyolegacy.init.registrate.GLParticles;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.network.FriendlyByteBuf;

public record AngryParticleOptions(int entityId) implements ParticleOptions {

	public static final Codec<AngryParticleOptions> CODEC =
			Codec.INT.xmap(AngryParticleOptions::new, AngryParticleOptions::entityId);

	@Override
	public ParticleType<?> getType() {
		return GLParticles.ANGRY.get();
	}

	@Override
	public void writeToNetwork(FriendlyByteBuf buf) {
		buf.writeVarInt(entityId);
	}

	@Override
	public String writeToString() {
		return "gensokyolegacy:angry " + entityId;
	}

	public static class Type extends ParticleType<AngryParticleOptions> {

		private static final ParticleOptions.Deserializer<AngryParticleOptions> DESERIALIZER =
				new ParticleOptions.Deserializer<>() {
					@Override
					public AngryParticleOptions fromCommand(ParticleType<AngryParticleOptions> type, StringReader reader) {
						return new AngryParticleOptions(0);
					}

					@Override
					public AngryParticleOptions fromNetwork(ParticleType<AngryParticleOptions> type, FriendlyByteBuf buf) {
						return new AngryParticleOptions(buf.readVarInt());
					}
				};

		public Type() {
			super(true, DESERIALIZER);
		}

		@Override
		public Codec<AngryParticleOptions> codec() {
			return CODEC;
		}
	}

}
