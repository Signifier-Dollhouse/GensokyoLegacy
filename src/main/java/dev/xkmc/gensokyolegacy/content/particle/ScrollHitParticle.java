package dev.xkmc.gensokyolegacy.content.particle;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.core.particles.SimpleParticleType;

public class ScrollHitParticle extends TextureSheetParticle {

	private static final int FRAMES = 4;
	private final SpriteSet sprites;

	private ScrollHitParticle(ClientLevel level, double x, double y, double z, SpriteSet sprites) {
		super(level, x, y, z);
		this.sprites = sprites;
		quadSize = 1.2F;
		lifetime = FRAMES;
		hasPhysics = false;
		setSprite(sprites.get(0, FRAMES - 1));
	}

	@Override
	public void tick() {
		if (++age >= lifetime) {
			remove();
		} else {
			setSprite(sprites.get(age, FRAMES - 1));
		}
	}

	@Override
	public ParticleRenderType getRenderType() {
		return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
	}

	@Override
	public int getLightColor(float partialTick) {
		return LightTexture.FULL_BRIGHT;
	}

	public record Provider(SpriteSet sprites) implements ParticleProvider<SimpleParticleType> {

		@Override
		public Particle createParticle(SimpleParticleType type, ClientLevel level,
				double x, double y, double z, double xSpeed, double ySpeed, double zSpeed) {
			return new ScrollHitParticle(level, x, y, z, sprites);
		}

	}

}
