package dev.xkmc.gensokyolegacy.content.particle;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.HugeExplosionParticle;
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

	private FollowingExplosionParticle(ClientLevel level, LivingEntity target, SpriteSet sprites) {
		super(level, target.getX(), target.getY(0.5), target.getZ(), 0, sprites);
		this.target = target;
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
		return target.getPosition(partialTick).add(0, target.getBbHeight() * 0.5, 0);
	}

	public record Provider(SpriteSet sprites) implements ParticleProvider<FollowingExplosionOptions> {

		@Override
		public @Nullable Particle createParticle(FollowingExplosionOptions options, ClientLevel level,
				double x, double y, double z, double xSpeed, double ySpeed, double zSpeed) {
			if (!(level.getEntity(options.targetId()) instanceof LivingEntity target)) return null;
			return new FollowingExplosionParticle(level, target, sprites);
		}

	}

}
