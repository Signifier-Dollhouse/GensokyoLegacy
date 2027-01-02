package dev.xkmc.gensokyolegacy.content.entity.boss.mecha.impl;

import dev.xkmc.danmakuapi.content.entity.ItemBulletEntity;
import dev.xkmc.gensokyolegacy.content.entity.boss.mecha.MechaBotEntity;
import dev.xkmc.gensokyolegacy.content.entity.boss.mecha.MechaConst;
import dev.xkmc.gensokyolegacy.content.entity.boss.mecha.projectile.MechaLandmine;
import dev.xkmc.gensokyolegacy.content.entity.boss.mecha.projectile.MechaMissile;
import dev.xkmc.gensokyolegacy.init.registrate.GLEntities;
import dev.xkmc.gensokyolegacy.init.registrate.GLItems;
import dev.xkmc.gensokyolegacy.init.registrate.GLParticles;
import dev.xkmc.gensokyolegacy.util.MaceSmash;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.entity.EntityTypeTest;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/**
 * Targeting and everything that deals damage: missile fans, sustained fire, landmine throws,
 * melee sweeps, slam impacts and the dash hit pass.
 *
 * @see "doc/design/boss/mecha_bot.md"
 */
public interface MechaBotCombat extends MechaBotBaseImpl {

	/**
	 * Server AI tick: acquire or drop the target and keep facing it.
	 */
	default void tickTargeting() {
		MechaBotEntity self = asMecha();
		LivingEntity target = self.getTarget();
		if (target == null || !target.isAlive() || self.distanceToSqr(target) > 4096) {
			Player nearest = self.level().getNearestPlayer(self, 64);
			self.setTarget(nearest != null && !nearest.isCreative() && !nearest.isSpectator() ? nearest : null);
		}
		target = self.getTarget();
		if (target != null) self.lookAt(EntityAnchorArgument.Anchor.EYES, target.getEyePosition());
	}

	/**
	 * Shared melee knockback: strength 3 with a 0.4 upward pop.
	 */
	private static void knockback(LivingEntity target, double x, double z) {
		target.knockback(MechaConst.KNOCKBACK_STRENGTH, x, z);
		Vec3 motion = target.getDeltaMovement();
		target.setDeltaMovement(motion.x, Math.max(motion.y, MechaConst.KNOCKBACK_UP), motion.z);
	}

	/**
	 * One shot of a fan. Straight forms throw a danmaku bullet; homing forms launch a missile.
	 */
	default void fireMissile(int index, int count, float spread, float speed, boolean homing, int side) {
		MechaBotEntity self = asMecha();
		LivingEntity target = self.getTarget();
		Vec3 dir = target == null ? self.getLookAngle()
				: target.getEyePosition().subtract(self.getEyePosition()).normalize();
		Vec3 origin = self.getEyePosition();
		if (side != 0)
			origin = origin.add(new Vec3(-dir.z, 0, dir.x).scale(side * MechaConst.BULLET_SIDE_OFFSET));
		float angle = (index - (count - 1) * 0.5f) * spread * Mth.DEG_TO_RAD;
		Vec3 aim = dir.yRot(angle);
		if (homing && target != null) spawnMissile(aim, origin, target, speed);
		else spawnBullet(aim, origin, homing ? MechaConst.BULLET_SPEED : speed);
	}

	/**
	 * Phase 2 sustained fire plays the start clip and two cycles of alternating flashes.
	 */
	default void startSustain() {
		asMecha().broadcastAnim(MechaBotAnim.MISSILE_P2_SUSTAIN_START);
	}

	/**
	 * One shot of the sustained stream, always aimed straight at the player.
	 */
	default void fireSustainShot() {
		MechaBotEntity self = asMecha();
		LivingEntity target = self.getTarget();
		Vec3 dir = target == null ? self.getLookAngle()
				: target.getEyePosition().subtract(self.getEyePosition()).normalize();
		spawnBullet(dir, self.getEyePosition(), MechaConst.BULLET_SPEED);
	}

	default void endSustain() {
		asMecha().broadcastAnim(MechaBotAnim.MISSILE_P2_SUSTAIN_END);
	}

	private void spawnMissile(Vec3 dir, Vec3 origin, LivingEntity target, float speed) {
		MechaBotEntity self = asMecha();
		MechaMissile missile = new MechaMissile(self.level(), self);
		missile.launch(self, target, origin, dir, speed);
		self.level().addFreshEntity(missile);
	}

	private void spawnBullet(Vec3 dir, Vec3 origin, float speed) {
		MechaBotEntity self = asMecha();
		ItemBulletEntity bullet = new ItemBulletEntity(GLEntities.MECHA_BULLET.get(), self, self.level());
		bullet.setItem(GLItems.MECHA_BULLET.asStack());
		bullet.setup(MechaConst.BULLET_DAMAGE, MechaConst.BULLET_LIFE,
				false, false, dir.normalize().scale(speed));
		bullet.moveTo(origin);
		self.level().addFreshEntity(bullet);
	}

	private int landmineCap() {
		return switch (asMecha().phase()) {
			case 0 -> MechaConst.LANDMINE_CAP_P1;
			case 1 -> MechaConst.LANDMINE_CAP_P2;
			case 2 -> MechaConst.LANDMINE_CAP_P3;
			default -> 0;
		};
	}

	default boolean canThrowLandmine() {
		int cap = landmineCap();
		return cap > 0 && countLandmines() < cap;
	}

	default boolean canThrowLandmineGroup() {
		int cap = landmineCap();
		return cap > 0 && countLandmines() + MechaConst.LANDMINE_GROUP_MIN <= cap;
	}

	default void throwLandmine() {
		MechaBotEntity self = asMecha();
		if (!canThrowLandmine()) return;
		LivingEntity target = self.getTarget();
		if (target == null) return;
		Vec3 dir = target.getEyePosition().subtract(self.getEyePosition()).normalize();
		MechaLandmine mine = new MechaLandmine(self.level(), self);
		// a shallow arc from in front of the hull: a steep one trips the 32-block auto-blast at once
		mine.launch(self, self.getEyePosition().add(dir.scale(MechaConst.LANDMINE_BOSS_OFFSET)), dir,
				MechaConst.LANDMINE_BOSS_SPEED, MechaConst.LANDMINE_BOSS_UP);
		self.level().addFreshEntity(mine);
	}

	/**
	 * Scatters a volley around the player: gaussian yaw/pitch and speed variation on the base aim.
	 */
	default void throwLandmineGroup() {
		MechaBotEntity self = asMecha();
		if (!canThrowLandmineGroup()) return;
		LivingEntity target = self.getTarget();
		if (target == null) return;
		int room = landmineCap() - countLandmines();
		int count = Math.min(Mth.nextInt(self.getRandom(),
				MechaConst.LANDMINE_GROUP_MIN, MechaConst.LANDMINE_GROUP_MAX), room);
		Vec3 origin = self.getEyePosition();
		Vec3 aim = target.getEyePosition().subtract(origin).normalize();
		for (int i = 0; i < count; i++) {
			Vec3 dir = aim
					.yRot((float) (gaussian() * MechaConst.LANDMINE_GROUP_YAW_STD * Mth.DEG_TO_RAD))
					.xRot((float) (gaussian() * MechaConst.LANDMINE_GROUP_PITCH_STD * Mth.DEG_TO_RAD));
			float speed = (float) (MechaConst.LANDMINE_BOSS_SPEED
					* (1 + gaussian() * MechaConst.LANDMINE_GROUP_SPEED_STD));
			MechaLandmine mine = new MechaLandmine(self.level(), self);
			mine.launch(self, origin.add(dir.scale(MechaConst.LANDMINE_BOSS_OFFSET)), dir,
					Math.max(0.4f, speed), MechaConst.LANDMINE_BOSS_UP);
			self.level().addFreshEntity(mine);
		}
	}

	private double gaussian() {
		return Mth.clamp(asMecha().getRandom().nextGaussian(),
				-MechaConst.LANDMINE_GROUP_GAUSS_CLAMP, MechaConst.LANDMINE_GROUP_GAUSS_CLAMP);
	}

	private int countLandmines() {
		MechaBotEntity self = asMecha();
		return self.level().getEntities(EntityTypeTest.forClass(MechaLandmine.class),
				self.getBoundingBox().inflate(64), e -> e.isOwnedBy(self)).size();
	}

	/**
	 * Slam is only a ground attack; an airborne player is left to the missiles.
	 */
	default boolean targetOnGround() {
		LivingEntity target = asMecha().getTarget();
		return target != null && target.onGround();
	}

	default void swing() {
		MechaBotEntity self = asMecha();
		LivingEntity target = self.getTarget();
		Vec3 look = target == null ? self.getLookAngle()
				: target.position().subtract(self.position()).normalize();
		float damage = (float) self.getAttributeValue(Attributes.ATTACK_DAMAGE);
		AABB box = self.getBoundingBox().inflate(MechaConst.MELEE_RANGE);
		for (LivingEntity e : self.level().getEntities(EntityTypeTest.forClass(LivingEntity.class), box,
				e -> e != self && e.isAlive() && !self.isAlliedTo(e))) {
			Vec3 to = e.position().subtract(self.position());
			if (to.length() > MechaConst.MELEE_RANGE || to.normalize().dot(look) < 0) continue;
			e.hurt(self.damageSources().mobAttack(self), damage);
			knockback(e, -look.x, -look.z);
			self.meleeHits().add(e.getUUID());
		}
	}

	default void slamImpact() {
		MechaBotEntity self = asMecha();
		if (!self.onGround()) return;
		MaceSmash.at(self.level(), self.position());
		float damage = (float) self.getAttributeValue(Attributes.ATTACK_DAMAGE) * MechaConst.SLAM_DAMAGE_MULT;
		for (LivingEntity e : self.level().getEntities(EntityTypeTest.forClass(LivingEntity.class),
				self.getBoundingBox().inflate(MechaConst.SLAM_RADIUS),
				t -> t != self && t.isAlive() && !self.isAlliedTo(t))) {
			Vec3 to = e.position().subtract(self.position());
			if (to.length() > MechaConst.SLAM_RADIUS) continue;
			e.hurt(self.damageSources().mobAttack(self), damage);
			Vec3 push = new Vec3(-to.x, 0, -to.z).normalize();
			knockback(e, push.x, push.z);
		}
	}

	default void dashHit() {
		MechaBotEntity self = asMecha();
		if (!(self.level() instanceof ServerLevel level)) return;
		float damage = (float) self.getAttributeValue(Attributes.ATTACK_DAMAGE) * MechaConst.DASH_DAMAGE_MULT;
		Vec3 eye = self.getEyePosition();
		AABB box = self.getBoundingBox().inflate(MechaConst.DASH_HIT_RANGE);
		Set<UUID> global = self.dashTouches();
		Set<UUID> touching = new HashSet<>();
		for (LivingEntity e : level.getEntities(EntityTypeTest.forClass(LivingEntity.class), box,
				e -> e != self && e.isAlive() && !self.isAlliedTo(e))) {
			Vec3 to = e.getEyePosition().subtract(eye);
			if (to.length() > MechaConst.DASH_HIT_RANGE) continue;
			UUID id = e.getUUID();
			touching.add(id);
			// re-hit only after the target has left the hit zone; a held overlap is one contact
			if (!global.add(id)) continue;
			if (e.hurt(self.damageSources().mobAttack(self), damage)) {
				Vec3 center = e.getBoundingBox().getCenter();
				level.sendParticles(GLParticles.DEVIL_SCROLL_PUNCH.get(), center.x, center.y, center.z, 1, 0, 0, 0, 0);
			}
			Vec3 push = new Vec3(-to.x, 0, -to.z).normalize();
			knockback(e, push.x, push.z);
		}
		global.retainAll(touching);
	}

	default void clearHits() {
		MechaBotEntity self = asMecha();
		self.meleeHits().clear();
		self.dashTouches().clear();
	}

}
