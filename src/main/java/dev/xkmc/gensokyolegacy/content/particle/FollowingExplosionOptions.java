package dev.xkmc.gensokyolegacy.content.particle;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import dev.xkmc.gensokyolegacy.init.registrate.GLParticles;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

public record FollowingExplosionOptions(int targetId) implements ParticleOptions {

	@Override
	public ParticleType<?> getType() {
		return GLParticles.FOLLOWING_EXPLOSION.get();
	}

	public static class Type extends ParticleType<FollowingExplosionOptions> {

		private static final MapCodec<FollowingExplosionOptions> CODEC =
				Codec.INT.fieldOf("target").xmap(FollowingExplosionOptions::new, FollowingExplosionOptions::targetId);
		private static final StreamCodec<ByteBuf, FollowingExplosionOptions> STREAM_CODEC =
				ByteBufCodecs.VAR_INT.map(FollowingExplosionOptions::new, FollowingExplosionOptions::targetId);

		public Type() {
			super(true);
		}

		@Override
		public MapCodec<FollowingExplosionOptions> codec() {
			return CODEC;
		}

		@Override
		public StreamCodec<ByteBuf, FollowingExplosionOptions> streamCodec() {
			return STREAM_CODEC;
		}

	}

}
