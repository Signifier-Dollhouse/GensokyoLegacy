package dev.xkmc.gensokyolegacy.content.effect;

import dev.xkmc.gensokyolegacy.init.registrate.GLEffects;
import dev.xkmc.l2damagetracker.contents.attack.AttackCache;
import dev.xkmc.l2damagetracker.contents.attack.DamageModifier;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobType;
import net.minecraftforge.event.entity.living.LivingEvent;
import org.jetbrains.annotations.Nullable;

/**
 * Damage from the undead and from youkai is cut by 20/30/40%, and their sight of the blessed entity
 * is cut by half per level, at level I/II/III.
 * The hooks live in {@code GLAttackListener} and {@code MobEffectEventHandlers}, as {@link MobEffect} has no callbacks.
 */
public class HakureiBlessEffect extends MobEffect {

	public HakureiBlessEffect() {
		super(MobEffectCategory.BENEFICIAL, 0xFF943943);
	}

	/**
	 * Called from {@code GLAttackListener#onDamage}: a damage-stage modifier, so it applies after
	 * armor and potion reduction, before absorption.
	 */
	public static void onDamage(AttackCache cache) {
		MobEffectInstance ins = cache.getAttackTarget().getEffect(GLEffects.HAKUREI_BLESS.get());
		if (ins == null) return;
		if (!isUnholy(cache.getAttacker())) return;
		cache.addDealtModifier(DamageModifier.multTotal((float) Math.pow(0.8, 1 + ins.getAmplifier())));
	}

	private static boolean isUnholy(@Nullable Entity attacker) {
		return attacker instanceof LivingEntity le &&
				(le.getMobType() == MobType.UNDEAD || le.getType().is(EntityTypeTags.RAIDERS));
	}

	/**
	 * Called from {@code MobEffectEventHandlers#onVisibility}: an unholy mob sees the blessed entity at
	 * 50/25/12.5% at level I/II/III.
	 */
	public static void onVisibility(LivingEvent.LivingVisibilityEvent event) {
		MobEffectInstance ins = event.getEntity().getEffect(GLEffects.HAKUREI_BLESS.get());
		if (ins == null) return;
		if (!isUnholy(event.getLookingEntity())) return;
		event.modifyVisibility(Math.pow(0.5, 1 + ins.getAmplifier()));
	}

}
