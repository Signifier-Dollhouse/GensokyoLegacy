package dev.xkmc.gensokyolegacy.content.particle;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.RandomSource;

/**
 * Moves exactly like the vanilla potion particle ({@code SpellParticle}) but always draws the same
 * baka sprite instead of a tinted swirl.
 */
public class BakaParticle extends TextureSheetParticle {

	private static final RandomSource RANDOM = RandomSource.create();

	private BakaParticle(ClientLevel level, double x, double y, double z,
						 double xSpeed, double ySpeed, double zSpeed, SpriteSet sprites) {
		super(level, x, y, z, 0.5 - RANDOM.nextDouble(), ySpeed, 0.5 - RANDOM.nextDouble());
		friction = 0.96F;
		gravity = -0.1F;
		speedUpWhenYMotionIsBlocked = true;
		yd *= 0.2F;
		if (xSpeed == 0 && zSpeed == 0) {
			xd *= 0.1F;
			zd *= 0.1F;
		}
		quadSize *= 0.75F;
		lifetime = (int) (8.0 / (Math.random() * 0.8 + 0.2));
		hasPhysics = false;
		pickSprite(sprites);
	}

	@Override
	public ParticleRenderType getRenderType() {
		return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
	}

	public static class Provider implements ParticleProvider<SimpleParticleType> {

		private final SpriteSet sprites;

		public Provider(SpriteSet sprites) {
			this.sprites = sprites;
		}

		@Override
		public Particle createParticle(SimpleParticleType type, ClientLevel level,
									   double x, double y, double z,
									   double xSpeed, double ySpeed, double zSpeed) {
			return new BakaParticle(level, x, y, z, xSpeed, ySpeed, zSpeed, sprites);
		}

	}

}
