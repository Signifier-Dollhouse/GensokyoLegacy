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
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * Three stars orbit the stunned character's head, evenly spaced and facing the camera.
 * Emitted from the entity tick, so the engine ticks it once before the frame draws it, then removes it.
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
	public void render(VertexConsumer buffer, Camera camera, float partialTick) {
		if (!owner.isAlive() || owner.isInvisible() || !owner.getFlag(YoukaiFlags.STUNNED)) return;
		var relative = position(partialTick).subtract(camera.getPosition());
		renderQuad(buffer, camera.rotation(), (float) relative.x, (float) relative.y,
				(float) relative.z, partialTick);
	}

	/**
	 * 1.20.1 has no rotated-quad helper on {@code Particle}; this is the vanilla single-quad vertex
	 * loop with an explicit orientation and offset instead of the camera rotation.
	 */
	private void renderQuad(VertexConsumer buffer, Quaternionf rot, float x, float y, float z, float partialTick) {
		Vector3f[] verts = new Vector3f[]{
				new Vector3f(-1.0F, -1.0F, 0.0F), new Vector3f(-1.0F, 1.0F, 0.0F),
				new Vector3f(1.0F, 1.0F, 0.0F), new Vector3f(1.0F, -1.0F, 0.0F)};
		float size = getQuadSize(partialTick);
		for (Vector3f v : verts) {
			v.rotate(rot);
			v.mul(size);
			v.add(x, y, z);
		}
		float u0 = getU0(), u1 = getU1(), v0 = getV0(), v1 = getV1();
		int light = getLightColor(partialTick);
		buffer.vertex(verts[0].x(), verts[0].y(), verts[0].z()).uv(u1, v1).color(rCol, gCol, bCol, alpha).uv2(light).endVertex();
		buffer.vertex(verts[1].x(), verts[1].y(), verts[1].z()).uv(u1, v0).color(rCol, gCol, bCol, alpha).uv2(light).endVertex();
		buffer.vertex(verts[2].x(), verts[2].y(), verts[2].z()).uv(u0, v0).color(rCol, gCol, bCol, alpha).uv2(light).endVertex();
		buffer.vertex(verts[3].x(), verts[3].y(), verts[3].z()).uv(u0, v1).color(rCol, gCol, bCol, alpha).uv2(light).endVertex();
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
