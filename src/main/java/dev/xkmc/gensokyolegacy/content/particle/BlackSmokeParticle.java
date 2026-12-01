package dev.xkmc.gensokyolegacy.content.particle;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.SmokeParticle;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.core.particles.SimpleParticleType;

/**
 * Vanilla smoke tinted black, so a stunned stray's fit reads as a dark puff instead of the usual
 * grey. Reuses vanilla's generic smoke sprites; only the color differs.
 */
public class BlackSmokeParticle extends SmokeParticle {

	protected BlackSmokeParticle(ClientLevel level, double x, double y, double z,
								 double xSpeed, double ySpeed, double zSpeed, SpriteSet sprites) {
		super(level, x, y, z, xSpeed, ySpeed, zSpeed, 1.0F, sprites);
		setColor(0.05F, 0.05F, 0.05F);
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
			return new BlackSmokeParticle(level, x, y, z, xSpeed, ySpeed, zSpeed, sprites);
		}

	}

}
