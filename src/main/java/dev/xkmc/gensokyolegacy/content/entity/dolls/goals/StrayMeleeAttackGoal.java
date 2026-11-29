package dev.xkmc.gensokyolegacy.content.entity.dolls.goals;

import dev.xkmc.gensokyolegacy.content.entity.dolls.StrayDollEntity;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;

/**
 * Vanilla's melee cadence plus a random 0-20 tick pause after every landed hit, so a pack cannot
 * lock a target into a perfectly even rhythm.
 *
 * @see "doc/design/doll/stray.md"
 */
public class StrayMeleeAttackGoal extends MeleeAttackGoal {

	private static final int EXTRA_COOLDOWN = 20;

	private int extraCooldown;

	public StrayMeleeAttackGoal(StrayDollEntity doll) {
		super(doll, 1.0, true);
	}

	@Override
	public void start() {
		super.start();
		extraCooldown = 0;
	}

	@Override
	public void tick() {
		if (extraCooldown > 0) extraCooldown--;
		super.tick();
	}

	@Override
	protected boolean isTimeToAttack() {
		return extraCooldown <= 0 && super.isTimeToAttack();
	}

	@Override
	protected void checkAndPerformAttack(LivingEntity target, double distToTargetSqr) {
		if (distToTargetSqr > getAttackReachSqr(target)) return;
		resetAttackCooldown();
		mob.swing(InteractionHand.MAIN_HAND);
		if (mob.doHurtTarget(target))
			extraCooldown = getAttackInterval() + mob.getRandom().nextInt(EXTRA_COOLDOWN + 1);
	}

}
