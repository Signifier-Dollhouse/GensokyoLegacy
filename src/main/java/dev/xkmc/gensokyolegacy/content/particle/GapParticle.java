package dev.xkmc.gensokyolegacy.content.particle;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.*;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * A gap torn open in the air: four sprites run a fixed twelve-frame sequence at two ticks a frame and loop
 * until the particle expires. It holds its spot, so a drifting gap would read as a projectile.
 */
public class GapParticle extends TextureSheetParticle {

	private static final int FRAMES = 4;
	private static final int TICKS_PER_FRAME = 2;
	/**
	 * The quad of a size-1 gap: 0.1 wide, 0.2 tall through the 1:2 aspect. The options scale it.
	 */
	private static final float BASE_QUAD_SIZE = 0.1F;
	/**
	 * The frames of {@code particles/gap.json} in order: 1-2-3-4-4-4-4-4-4-3-2-1.
	 */
	private static final int[] SEQUENCE = {0, 1, 2, 3, 3, 3, 3, 3, 3, 2, 1, 0};
	private static final int LIFETIME = SEQUENCE.length * TICKS_PER_FRAME;
	/**
	 * The sprite is 16x32, so the quad is twice as tall as it is wide.
	 */
	private static final float ASPECT = 2.0F;

	private final SpriteSet sprites;

	protected GapParticle(ClientLevel level, double x, double y, double z, float size, SpriteSet sprites) {
		super(level, x, y, z);
		this.sprites = sprites;
		this.lifetime = LIFETIME;
		this.gravity = 0;
		this.friction = 1;
		this.quadSize = BASE_QUAD_SIZE * size;
		this.hasPhysics = false;
		this.setSprite(this.sprites.get(frameAt(0), FRAMES - 1));
	}

	@Override
	public void tick() {
		super.tick();
		if (this.removed) return;
		this.setSprite(this.sprites.get(frameAt(this.age), FRAMES - 1));
	}

	/**
	 * The sequence holds the widest frame, then runs back down to the first.
	 */
	private static int frameAt(int age) {
		return SEQUENCE[(age / TICKS_PER_FRAME) % SEQUENCE.length];
	}

	@Override
	public ParticleRenderType getRenderType() {
		return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
	}

	/**
	 * The sprite is 16x32, so the quad keeps that aspect instead of the square one {@link SingleQuadParticle} builds.
	 */
	@Override
	public void render(VertexConsumer buffer, Camera camera, float partialTick) {
		Quaternionf quaternion = new Quaternionf();
		this.getFacingCameraMode().setRotation(quaternion, camera, partialTick);
		if (this.roll != 0) {
			quaternion.rotateZ(Mth.lerp(partialTick, this.oRoll, this.roll));
		}
		Vec3 cam = camera.getPosition();
		float x = (float) (Mth.lerp(partialTick, this.xo, this.x) - cam.x());
		float y = (float) (Mth.lerp(partialTick, this.yo, this.y) - cam.y());
		float z = (float) (Mth.lerp(partialTick, this.zo, this.z) - cam.z());
		float size = this.getQuadSize(partialTick);
		float u0 = this.getU0(), u1 = this.getU1();
		float v0 = this.getV0(), v1 = this.getV1();
		int light = this.getLightColor(partialTick);
		this.vertex(buffer, quaternion, x, y, z, 1, -ASPECT, size, u1, v1, light);
		this.vertex(buffer, quaternion, x, y, z, 1, ASPECT, size, u1, v0, light);
		this.vertex(buffer, quaternion, x, y, z, -1, ASPECT, size, u0, v0, light);
		this.vertex(buffer, quaternion, x, y, z, -1, -ASPECT, size, u0, v1, light);
	}

	private void vertex(VertexConsumer buffer, Quaternionf quaternion, float x, float y, float z,
						float xOffset, float yOffset, float size, float u, float v, int light) {
		Vector3f pos = new Vector3f(xOffset, yOffset, 0).rotate(quaternion).mul(size).add(x, y, z);
		buffer.addVertex(pos.x(), pos.y(), pos.z())
				.setUv(u, v)
				.setColor(this.rCol, this.gCol, this.bCol, this.alpha)
				.setLight(light);
	}

	@Override
	public AABB getRenderBoundingBox(float partialTick) {
		float size = this.getQuadSize(partialTick);
		return new AABB(this.x - size, this.y - size * ASPECT, this.z - size,
				this.x + size, this.y + size * ASPECT, this.z + size);
	}

	@Override
	public int getLightColor(float partialTick) {
		return LightTexture.FULL_BRIGHT;
	}

	public static class Provider implements ParticleProvider<GapParticleOptions> {

		private final SpriteSet sprites;

		public Provider(SpriteSet sprites) {
			this.sprites = sprites;
		}

		@Override
		public Particle createParticle(GapParticleOptions options, ClientLevel level,
									   double x, double y, double z,
									   double xSpeed, double ySpeed, double zSpeed) {
			return new GapParticle(level, x, y, z, options.size(), sprites);
		}

	}

}
