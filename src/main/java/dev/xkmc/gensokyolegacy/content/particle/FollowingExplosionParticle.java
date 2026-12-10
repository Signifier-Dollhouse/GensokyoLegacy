package dev.xkmc.gensokyolegacy.content.particle;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.HugeExplosionParticle;
import net.minecraft.client.particle.NoRenderParticle;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Quaternionf;

public class FollowingExplosionParticle extends HugeExplosionParticle {

	private final LivingEntity target;
	private final Vec3 offset;

	private FollowingExplosionParticle(ClientLevel level, LivingEntity target, Vec3 offset,
									   double progress, SpriteSet sprites) {
		super(level, target.getX() + offset.x, target.getY(0.5) + offset.y, target.getZ() + offset.z,
				progress, sprites);
		this.target = target;
		this.offset = offset;
	}

	@Override
	public void tick() {
		if (target.isRemoved()) {
			remove();
		} else {
			super.tick();
		}
	}

	@Override
	protected void renderRotatedQuad(VertexConsumer buffer, Camera camera, Quaternionf rotation, float partialTick) {
		if (target.isRemoved()) return;
		Vec3 relative = followPosition(partialTick).subtract(camera.getPosition());
		renderRotatedQuad(buffer, rotation, (float) relative.x, (float) relative.y, (float) relative.z, partialTick);
	}

	@Override
	public AABB getRenderBoundingBox(float partialTick) {
		Vec3 center = followPosition(partialTick);
		return new AABB(center, center).inflate(getQuadSize(partialTick));
	}

	private Vec3 followPosition(float partialTick) {
		return target.getPosition(partialTick).add(offset.x, offset.y + target.getBbHeight() * 0.5, offset.z);
	}

	public record Provider(SpriteSet sprites) implements ParticleProvider<FollowingExplosionOptions> {

		@Override
		public @Nullable Particle createParticle(FollowingExplosionOptions options, ClientLevel level,
				double x, double y, double z, double xSpeed, double ySpeed, double zSpeed) {
			if (!(level.getEntity(options.targetId()) instanceof LivingEntity target)) return null;
			return new Emitter(level, target, sprites);
		}

	}

	private static class Emitter extends NoRenderParticle {

		private final LivingEntity target;
		private final SpriteSet sprites;

		private Emitter(ClientLevel level, LivingEntity target, SpriteSet sprites) {
			super(level, target.getX(), target.getY(0.5), target.getZ());
			this.target = target;
			this.sprites = sprites;
			lifetime = 8;
		}

		@Override
		public void tick() {
			if (target.isRemoved()) {
				remove();
				return;
			}
			var engine = Minecraft.getInstance().particleEngine;
			for (int i = 0; i < 6; i++) {
				Vec3 offset = new Vec3(randomOffset(), randomOffset(), randomOffset());
				engine.add(new FollowingExplosionParticle(level, target, offset, (float) age / lifetime, sprites));
			}
			if (++age == lifetime) remove();
		}

		private double randomOffset() {
			return (random.nextDouble() - random.nextDouble()) * 4.0;
		}

	}

}
