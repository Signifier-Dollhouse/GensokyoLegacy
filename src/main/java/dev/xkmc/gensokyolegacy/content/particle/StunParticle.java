package dev.xkmc.gensokyolegacy.content.particle;

import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.xkmc.gensokyolegacy.content.entity.youkai.YoukaiEntity;
import dev.xkmc.gensokyolegacy.content.entity.youkai.impl.YoukaiFlags;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Three stars orbit the stunned character's head, evenly spaced and facing the camera.
 * Emitted after the particle tick, a one-tick lifetime keeps exactly three stars visible.
 */
public class StunParticle extends TextureSheetParticle {

	private static final double TURN_PER_TICK = Math.PI * 2 / 40;
	private static final double PHASE_STEP = Math.PI * 2 / 3;

	private final YoukaiEntity owner;
	private final int index;

	private StunParticle(ClientLevel level, YoukaiEntity owner, int index, SpriteSet sprites) {
		super(level, owner.getX(), owner.getY() + owner.getBbHeight() + 0.3, owner.getZ());
		this.owner = owner;
		this.index = index;
		quadSize = 0.12F;
		lifetime = 1;
		hasPhysics = false;
		pickSprite(sprites);
	}

	@Override
	public void tick() {
		remove();
	}

	@Override
	public void render(VertexConsumer buffer, Camera camera, float partialTick) {
		if (!owner.isAlive() || owner.isInvisible() || !owner.getFlag(YoukaiFlags.STUNNED)) return;
		var relative = position(partialTick).subtract(camera.getPosition());
		renderRotatedQuad(buffer, camera.rotation(), (float) relative.x, (float) relative.y,
				(float) relative.z, partialTick);
	}

	@Override
	public AABB getRenderBoundingBox(float partialTick) {
		var position = position(partialTick);
		return new AABB(position, position).inflate(quadSize);
	}

	private Vec3 position(float partialTick) {
		var center = owner.getPosition(partialTick).add(0, owner.getBbHeight() + 0.3, 0);
		double angle = (owner.tickCount + partialTick) * TURN_PER_TICK + index * PHASE_STEP;
		double radius = Math.max(0.3, owner.getBbWidth() * 0.75);
		return center.add(Math.cos(angle) * radius, 0, Math.sin(angle) * radius);
	}

	@Override
	public ParticleRenderType getRenderType() {
		return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
	}

	@Override
	public int getLightColor(float partialTick) {
		return LightTexture.FULL_BRIGHT;
	}

	public static class Provider implements ParticleProvider<StunParticleOptions> {

		private final SpriteSet sprites;

		public Provider(SpriteSet sprites) {
			this.sprites = sprites;
		}

		@Override
		public @Nullable Particle createParticle(StunParticleOptions options, ClientLevel level,
				double x, double y, double z, double xSpeed, double ySpeed, double zSpeed) {
			if (!(level.getEntity(options.entityId()) instanceof YoukaiEntity owner)) return null;
			return new StunParticle(level, owner, options.index(), sprites);
		}
	}

}
