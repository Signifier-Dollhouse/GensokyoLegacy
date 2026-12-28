package dev.xkmc.gensokyolegacy.content.entity.boss.mecha.impl;

import dev.xkmc.gensokyolegacy.content.entity.boss.mecha.MechaBotEntity;
import dev.xkmc.gensokyolegacy.content.entity.boss.mecha.MechaBotStateMachine.Move;
import dev.xkmc.gensokyolegacy.content.entity.boss.mecha.MechaConst;
import dev.xkmc.gensokyolegacy.init.GensokyoLegacy;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;

/**
 * Phases, the explosion-charged stun, the forcefield and the attribute rebase they share. Vanilla
 * damage, death and knockback overrides stay on the entity and call in here.
 *
 * @see "doc/design/boss/mecha_bot.md"
 */
public interface MechaBotHurt extends MechaBotBaseImpl {

	ResourceLocation PHASE_ARMOR = GensokyoLegacy.loc("mecha_phase_armor");
	ResourceLocation PHASE_TOUGHNESS = GensokyoLegacy.loc("mecha_phase_toughness");

	float BASE_ARMOR = 20, BASE_TOUGHNESS = 12;

	/**
	 * The phase the client is allowed to see; the model picks its texture from this.
	 */
	default int syncedPhase() {
		return Math.min(entityData().get(MechaBotEntity.DATA_PHASE), 2);
	}

	default boolean isStunned() {
		return asMecha().stunTicks() > 0;
	}

	default boolean forcefieldActive() {
		return asMecha().phase() >= 2 || asMecha().state.move() == Move.DASH;
	}

	default int moveCooldown() {
		return switch (asMecha().phase()) {
			case 1 -> MechaConst.COOLDOWN_P2;
			case 2 -> MechaConst.COOLDOWN_P3;
			default -> MechaConst.COOLDOWN_P1;
		};
	}

	/**
	 * Server tick: latch the phase from HP, rebase attributes once after load, run the stun clock.
	 */
	default void tickPhase() {
		MechaBotEntity self = asMecha();
		float hp = self.getHealth();
		int next = hp <= 100 ? 2 : hp <= 200 ? 1 : 0;
		if (next > self.phase()) setPhase(next);
		if (self.needsAttributeSync()) {
			applyPhaseAttributes();
			self.setNeedsAttributeSync(false);
		}
		if (self.stunTicks() > 0) {
			self.setStunTicks(self.stunTicks() - 1);
			if (self.stunTicks() == 0) {
				self.setExplosionSum(0);
				applyPhaseAttributes();
				self.broadcastHeld(MechaBotAnim.STUN_END);
			}
		}
	}

	/**
	 * After loading: mark attributes stale, expose the persisted phase, skip the takeoff clip.
	 */
	default void onLoaded() {
		MechaBotEntity self = asMecha();
		self.setNeedsAttributeSync(true);
		entityData().set(MechaBotEntity.DATA_PHASE, (byte) self.phase());
		self.setTookOff(self.phase() < 2);
	}

	private void setPhase(int next) {
		MechaBotEntity self = asMecha();
		self.updatePhase(next);
		entityData().set(MechaBotEntity.DATA_PHASE, (byte) next);
		if (next == 2) {
			self.setStunTicks(0);
			self.setExplosionSum(0);
		}
		applyPhaseAttributes();
	}

	/**
	 * One id-keyed modifier per phase: no stale values survive a reload or a phase change.
	 */
	private void applyPhaseAttributes() {
		MechaBotEntity self = asMecha();
		var armor = self.getAttribute(Attributes.ARMOR);
		var tough = self.getAttribute(Attributes.ARMOR_TOUGHNESS);
		if (armor == null || tough == null) return;
		armor.removeModifier(PHASE_ARMOR);
		tough.removeModifier(PHASE_TOUGHNESS);
		float mult = isStunned() ? MechaConst.STUN_ARMOR_MULT : 1f;
		int phase = self.phase();
		float targetArmor = (phase == 0 ? 20 : phase == 1 ? 16 : 0) * mult;
		float targetTough = (phase == 0 ? 12 : phase == 1 ? 8 : 0) * mult;
		armor.addPermanentModifier(new AttributeModifier(PHASE_ARMOR,
				targetArmor - BASE_ARMOR, AttributeModifier.Operation.ADD_VALUE));
		tough.addPermanentModifier(new AttributeModifier(PHASE_TOUGHNESS,
				targetTough - BASE_TOUGHNESS, AttributeModifier.Operation.ADD_VALUE));
	}

	/**
	 * Before the vanilla damage pipeline: charge or cancel the stun and apply the forcefield.
	 */
	default void beforeHurt(DamageSource source, float amount) {
		MechaBotEntity self = asMecha();
		if (self.phase() < 2 && !forcefieldActive() && !isStunned() && source.is(DamageTypeTags.IS_EXPLOSION)) {
			// amount is the raw value at actuallyHurt entry, before armor and forcefield
			self.setExplosionSum(self.explosionSum() + amount);
			if (self.explosionSum() >= MechaConst.STUN_TRIGGER) {
				self.setExplosionSum(0);
				self.setStunTicks(MechaConst.STUN_TICKS);
				applyPhaseAttributes();
				self.broadcastAnim(MechaBotAnim.STUN_START);
			}
		} else if (self.phase() >= 2 && isStunned()) {
			self.setStunTicks(0);
			applyPhaseAttributes();
			// the start+loop stun chain has to be ended or it keeps owning the bones
			self.broadcastHeld(MechaBotAnim.STUN_END);
		}
		if (forcefieldActive() && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
			self.setNewDamage(amount * MechaConst.FORCEFIELD_DAMAGE_MULT);
		}
	}

	/**
	 * After vanilla damage: damage taken while stunned must not charge the next stun.
	 */
	default void afterHurt() {
		MechaBotEntity self = asMecha();
		if (self.isStunned()) self.setExplosionSum(0);
	}

	default void onDeath() {
		asMecha().broadcastAnim(MechaBotAnim.DEATH);
	}

}
