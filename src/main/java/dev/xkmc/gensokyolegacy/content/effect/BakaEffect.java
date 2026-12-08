package dev.xkmc.gensokyolegacy.content.effect;

import dev.xkmc.gensokyolegacy.init.registrate.GLParticles;
import dev.xkmc.l2library.base.effects.api.ClientRenderEffect;
import dev.xkmc.l2library.base.effects.api.DelayedEntityRender;
import dev.xkmc.l2library.base.effects.api.FirstPlayerRenderEffect;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

import java.util.Map;
import java.util.WeakHashMap;
import java.util.function.Consumer;

/**
 * Emits baka particles in place of the vanilla potion swirl.
 */
public class BakaEffect extends EmptyEffect implements ClientRenderEffect, FirstPlayerRenderEffect {

	private static final Map<LivingEntity, Integer> LAST_TICK = new WeakHashMap<>();

	public BakaEffect() {
		super(MobEffectCategory.BENEFICIAL, 0xFF9AC0CD);
	}

	@Override
	public void render(LivingEntity entity, int lv, Consumer<DelayedEntityRender> adder) {
		emit(entity);
	}

	@OnlyIn(Dist.CLIENT)
	@Override
	public void onClientLevelRender(AbstractClientPlayer player, MobEffectInstance value) {
		emit(player);
	}

	/**
	 * Render fires every frame, so emit at most once per tick, and then at the vanilla potion rate.
	 */
	private static void emit(LivingEntity entity) {
		if (!entity.isAlive()) return;
		int tick = entity.tickCount;
		Integer last = LAST_TICK.put(entity, tick);
		if (last != null && last == tick) return;
		if (entity.getRandom().nextInt(entity.isInvisible() ? 15 : 4) != 0) return;
		entity.level().addParticle(GLParticles.BAKA.get(),
				entity.getRandomX(0.5), entity.getRandomY(), entity.getRandomZ(0.5), 1, 1, 1);
	}

}
