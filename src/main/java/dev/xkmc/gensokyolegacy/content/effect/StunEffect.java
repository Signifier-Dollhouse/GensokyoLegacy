package dev.xkmc.gensokyolegacy.content.effect;

import dev.xkmc.gensokyolegacy.content.particle.StunParticleOptions;
import dev.xkmc.gensokyolegacy.init.GensokyoLegacy;
import dev.xkmc.gensokyolegacy.init.registrate.GLEffects;
import dev.xkmc.l2library.base.effects.api.ClientRenderEffect;
import dev.xkmc.l2library.base.effects.api.DelayedEntityRender;
import dev.xkmc.l2library.base.effects.api.FirstPlayerRenderEffect;
import dev.xkmc.l2library.util.math.MathHelper;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

import java.util.Map;
import java.util.WeakHashMap;
import java.util.function.Consumer;

/**
 * Mirrors Cataclysm's stun: slower movement here, with attacking, jumping and item use blocked
 * by {@code StunEventHandlers}.
 */
public class StunEffect extends MobEffect implements ClientRenderEffect, FirstPlayerRenderEffect {

	public static final int STUN_TICKS = 20;
	public static final int STUN_CHARGED_TICKS = 40;
	private static final int STAR_COUNT = 3;
	private static final Map<LivingEntity, Integer> LAST_STAR_TICK = new WeakHashMap<>();

	public StunEffect() {
		super(MobEffectCategory.HARMFUL, 0xFF8C00);
		addAttributeModifier(Attributes.MOVEMENT_SPEED, MathHelper.getUUIDFromString("gensokyolegacy:stun_speed").toString(),
				-0.5, AttributeModifier.Operation.ADDITION);
	}

	@Override
	public void render(LivingEntity entity, int lv, Consumer<DelayedEntityRender> adder) {
		emitStars(entity);
	}

	@OnlyIn(Dist.CLIENT)
	@Override
	public void onClientLevelRender(AbstractClientPlayer player, MobEffectInstance value) {
		emitStars(player);
	}

	/**
	 * Render fires every frame, while the stars live one tick, so emit only when the tick changes.
	 */
	private static void emitStars(LivingEntity entity) {
		if (!entity.isAlive() || entity.isInvisible()) return;
		int tick = entity.tickCount;
		Integer last = LAST_STAR_TICK.put(entity, tick);
		if (last != null && last == tick) return;
		for (int i = 0; i < STAR_COUNT; i++) {
			entity.level().addParticle(new StunParticleOptions(entity.getId(), i),
					entity.getX(), entity.getY() + entity.getBbHeight() + 0.3, entity.getZ(),
					0, 0, 0);
		}
	}

	public static void apply(LivingEntity target, int ticks) {
		target.addEffect(new MobEffectInstance(GLEffects.STUN.get(), ticks));
	}

}
