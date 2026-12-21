package dev.xkmc.gensokyolegacy.content.particle;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.core.particles.SimpleParticleType;

/**
 * The water pistol's muzzle flash: one full-bright sprite that shrinks and fades over a few ticks, with no
 * motion of its own.
 */
public class GunShotParticle extends TextureSheetParticle {

	private static final int LIFETIME = 4;

	protected GunShotParticle(ClientLevel level, double x, double y, double z, SpriteSet sprites) {
		super(level, x, y, z);
		pickSprite(sprites);
		quadSize = 0.3F;
		lifetime = LIFETIME;
		friction = 1.0F;
		hasPhysics = false;
	}

	@Override
	public void tick() {
		super.tick();
		setAlpha(Math.max(0.0F, 1.0F - (float) age / LIFETIME));
	}

	@Override
	public float getQuadSize(float partialTick) {
		return quadSize * Math.max(0.0F, 1.0F - (age + partialTick) / LIFETIME);
	}

	@Override
	public ParticleRenderType getRenderType() {
		return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
	}

	@Override
	public int getLightColor(float partialTick) {
		return LightTexture.FULL_BRIGHT;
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
			return new GunShotParticle(level, x, y, z, sprites);
		}

	}

}
