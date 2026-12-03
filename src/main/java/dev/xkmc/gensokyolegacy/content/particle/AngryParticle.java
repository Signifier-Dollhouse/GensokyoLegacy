package dev.xkmc.gensokyolegacy.content.particle;

import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.xkmc.gensokyolegacy.content.entity.youkai.YoukaiEntity;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** A two-frame anger mark fixed to the upper-right of the face, following head yaw and pitch. */
public class AngryParticle extends TextureSheetParticle {

	private static final int FRAME_TICKS = 3;

	private final YoukaiEntity owner;
	private final SpriteSet sprites;

	private AngryParticle(ClientLevel level, YoukaiEntity owner, SpriteSet sprites) {
		super(level, owner.getX(), owner.getY() + owner.getBbHeight(), owner.getZ());
		this.owner = owner;
		this.sprites = sprites;
		quadSize = 0.16F;
		lifetime = 1;
		hasPhysics = false;
		setSprite(sprites.get(0, 1));
	}

	@Override
	public void render(VertexConsumer buffer, Camera camera, float partialTick) {
		if (!owner.isAlive() || owner.isInvisible() || !owner.isAggressive()) return;
		setSprite(sprites.get(owner.tickCount / FRAME_TICKS % 2, 1));
		var rotation = headRotation(partialTick);
		var relative = position(partialTick, rotation).subtract(camera.getPosition());
		renderQuad(buffer, rotation, (float) relative.x, (float) relative.y,
				(float) relative.z, partialTick);
		renderQuad(buffer, rotation.rotateY(Mth.PI), (float) relative.x, (float) relative.y,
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

	private Quaternionf headRotation(float partialTick) {
		float yaw = Mth.rotLerp(partialTick, owner.yHeadRotO, owner.yHeadRot) * Mth.DEG_TO_RAD;
		float pitch = Mth.lerp(partialTick, owner.xRotO, owner.getXRot()) * Mth.DEG_TO_RAD;
		return new Quaternionf().rotationYXZ(-yaw, pitch, 0);
	}

	private Vec3 position(float partialTick, Quaternionf rotation) {
		var head = owner.getPosition(partialTick).add(0, owner.getBbHeight(), 0);
		float front = (float) Math.max(0.16, owner.getBbWidth() * 0.5 + 0.03);
		var offset = new Vector3f((float) sideOffset(), 0.12F, front).rotate(rotation);
		return head.add(offset.x, offset.y, offset.z);
	}

	private double sideOffset() {
		return Math.max(0.22, owner.getBbWidth() * 0.5 + 0.08);
	}

	@Override
	public ParticleRenderType getRenderType() {
		return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
	}

	@Override
	public int getLightColor(float partialTick) {
		return LightTexture.FULL_BRIGHT;
	}

	public static class Provider implements ParticleProvider<AngryParticleOptions> {

		private final SpriteSet sprites;

		public Provider(SpriteSet sprites) {
			this.sprites = sprites;
		}

		@Override
		public @Nullable Particle createParticle(AngryParticleOptions options, ClientLevel level,
				double x, double y, double z, double xSpeed, double ySpeed, double zSpeed) {
			if (!(level.getEntity(options.entityId()) instanceof YoukaiEntity owner)) return null;
			return new AngryParticle(level, owner, sprites);
		}
	}

}
