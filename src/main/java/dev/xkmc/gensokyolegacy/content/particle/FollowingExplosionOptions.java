package dev.xkmc.gensokyolegacy.content.particle;

import com.mojang.brigadier.StringReader;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.serialization.Codec;
import dev.xkmc.gensokyolegacy.init.registrate.GLParticles;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.network.FriendlyByteBuf;

public record FollowingExplosionOptions(int targetId) implements ParticleOptions {

	@Override
	public ParticleType<?> getType() {
		return GLParticles.FOLLOWING_EXPLOSION.get();
	}

	@Override
	public void writeToNetwork(FriendlyByteBuf buf) {
		buf.writeVarInt(targetId);
	}

	@Override
	public String writeToString() {
		return "gensokyolegacy:following_explosion " + targetId;
	}

	public static class Type extends ParticleType<FollowingExplosionOptions> {

		private static final Codec<FollowingExplosionOptions> CODEC = Codec.INT
				.xmap(FollowingExplosionOptions::new, FollowingExplosionOptions::targetId);
		private static final ParticleOptions.Deserializer<FollowingExplosionOptions> DESERIALIZER =
				new ParticleOptions.Deserializer<>() {
					@Override
					public FollowingExplosionOptions fromCommand(ParticleType<FollowingExplosionOptions> type,
							StringReader reader) {
						try { return new FollowingExplosionOptions(reader.readInt()); }
						catch (CommandSyntaxException e) { return new FollowingExplosionOptions(0); }
					}

					@Override
					public FollowingExplosionOptions fromNetwork(ParticleType<FollowingExplosionOptions> type,
							FriendlyByteBuf buf) {
						return new FollowingExplosionOptions(buf.readVarInt());
					}
				};

		public Type() {
			super(true, DESERIALIZER);
		}

		@Override
		public Codec<FollowingExplosionOptions> codec() {
			return CODEC;
		}

	}

}
