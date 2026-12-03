package dev.xkmc.gensokyolegacy.content.particle;

import com.mojang.brigadier.StringReader;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.xkmc.gensokyolegacy.init.registrate.GLParticles;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.network.FriendlyByteBuf;

public record StunParticleOptions(int entityId, int index) implements ParticleOptions {

	public static final Codec<StunParticleOptions> CODEC = RecordCodecBuilder.create(i -> i.group(
			Codec.INT.fieldOf("entity").forGetter(StunParticleOptions::entityId),
			Codec.intRange(0, 2).fieldOf("index").forGetter(StunParticleOptions::index)
	).apply(i, StunParticleOptions::new));

	@Override
	public ParticleType<?> getType() {
		return GLParticles.STUN.get();
	}

	@Override
	public void writeToNetwork(FriendlyByteBuf buf) {
		buf.writeVarInt(entityId);
		buf.writeVarInt(index);
	}

	@Override
	public String writeToString() {
		return "gensokyolegacy:stun " + entityId + " " + index;
	}

	public static class Type extends ParticleType<StunParticleOptions> {

		private static final ParticleOptions.Deserializer<StunParticleOptions> DESERIALIZER =
				new ParticleOptions.Deserializer<>() {
					@Override
					public StunParticleOptions fromCommand(ParticleType<StunParticleOptions> type, StringReader reader) {
						return new StunParticleOptions(0, 0);
					}

					@Override
					public StunParticleOptions fromNetwork(ParticleType<StunParticleOptions> type, FriendlyByteBuf buf) {
						return new StunParticleOptions(buf.readVarInt(), buf.readVarInt());
					}
				};

		public Type() {
			super(true, DESERIALIZER);
		}

		@Override
		public Codec<StunParticleOptions> codec() {
			return CODEC;
		}
	}

}
