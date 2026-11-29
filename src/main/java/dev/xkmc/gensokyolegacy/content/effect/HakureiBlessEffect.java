package dev.xkmc.gensokyolegacy.content.effect;

import dev.xkmc.gensokyolegacy.content.entity.youkai.YoukaiEntity;
import dev.xkmc.gensokyolegacy.init.registrate.GLEffects;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import org.jetbrains.annotations.Nullable;

/**
 * Damage from the undead and from youkai is cut by 20/30/40% at level I/II/III.
 * The damage hook lives in {@code MobEffectEventHandlers}, as {@link MobEffect} has no callback for it.
 */
public class HakureiBlessEffect extends MobEffect {

	/** Level I, II, III. */
	private static final float[] REDUCTION = {0.2F, 0.3F, 0.4F};

	public HakureiBlessEffect() {
		super(MobEffectCategory.BENEFICIAL, 0xFF943943);
	}

	/**
	 * Called from {@code MobEffectEventHandlers#onDamagePre}: after armor and potion reduction,
	 * before absorption, so the percentage is what the hit would otherwise cost.
	 */
	public static void onDamage(LivingDamageEvent.Pre event) {
		MobEffectInstance ins = event.getEntity().getEffect(GLEffects.HAKUREI_BLESS);
		if (ins == null) return;
		if (!isUnholy(event.getSource().getEntity())) return;
		int amp = Mth.clamp(ins.getAmplifier(), 0, REDUCTION.length - 1);
		event.setNewDamage(event.getNewDamage() * (1 - REDUCTION[amp]));
	}

	private static boolean isUnholy(@Nullable Entity attacker) {
		return attacker instanceof LivingEntity le &&
				(le.getType().is(EntityTypeTags.UNDEAD) || le instanceof YoukaiEntity);
	}

}
