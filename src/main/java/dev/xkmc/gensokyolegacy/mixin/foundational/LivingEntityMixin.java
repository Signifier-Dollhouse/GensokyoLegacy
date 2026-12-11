package dev.xkmc.gensokyolegacy.mixin.foundational;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import dev.xkmc.gensokyolegacy.content.entity.foundation.ISleepOffsetEntity;
import dev.xkmc.gensokyolegacy.event.MixinHookHandlers;
import dev.xkmc.gensokyolegacy.init.registrate.GLEffects;
import dev.xkmc.gensokyolegacy.util.LavaEffectsHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.function.Consumer;

@Mixin(LivingEntity.class)
public abstract class LivingEntityMixin {

	@Shadow
	public abstract boolean hasEffect(Holder<MobEffect> effect);

	@Inject(at = @At("HEAD"), method = "setPosToBed", cancellable = true, require = 0)
	public void gensokyolegacy$setPosToBed(BlockPos pos, CallbackInfo ci) {
		LivingEntity self = (LivingEntity) (Object) this;
		// Vanilla hardcodes 0.6875 (vanilla mattress top 9/16 + 2/16 gap);
		// our beds are flat, so ask the entity for its own sleep height.
		if (self instanceof ISleepOffsetEntity e) {
			e.setPosToBedImpl(pos);
			ci.cancel();
		}
	}

	@Inject(at = @At("HEAD"), method = "canBeSeenAsEnemy", cancellable = true)
	public void gensokyolegacy$canBeSeenAsEnemy$unconscious(CallbackInfoReturnable<Boolean> cir) {
		LivingEntity self = (LivingEntity) (Object) this;
		if (self instanceof Player player && hasEffect(GLEffects.UNCONSCIOUS)) {
			cir.setReturnValue(false);
		}
	}

	@Inject(at = @At("HEAD"), method = "canAttack", cancellable = true)
	public void gensokyolegacy$canAttack$stun(LivingEntity target, CallbackInfoReturnable<Boolean> cir) {
		if (hasEffect(GLEffects.STUN)) {
			cir.setReturnValue(false);
		}
	}

	@WrapOperation(method = "travel", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;getGravity()D"))
	public double gensokyoLegacy$gravity(LivingEntity instance, Operation<Double> original) {
		return MixinHookHandlers.getGravity(instance, original.call(instance));
	}

	@WrapOperation(method = "getFrictionInfluencedSpeed", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;getFlyingSpeed()F"))
	public float gensokyoLegacy$flyingSpeed(LivingEntity instance, Operation<Float> original) {
		return MixinHookHandlers.getFlyingSpeed(instance, original.call(instance));
	}

	@WrapOperation(method = "dropFromLootTable", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/storage/loot/LootTable;getRandomItems(Lnet/minecraft/world/level/storage/loot/LootParams;JLjava/util/function/Consumer;)V"))
	public void gensokyoLegacy$dropIncrease(LootTable instance, LootParams params, long seed, Consumer<ItemStack> output, Operation<Void> original, @Local(argsOnly = true) DamageSource source) {
		MixinHookHandlers.alterDrops(source, seed, output, (s, c) -> original.call(instance, params, s, c));
	}

	@WrapOperation(method = "travel", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;moveRelative(FLnet/minecraft/world/phys/Vec3;)V", ordinal = 1))
	public void gensokyolegacy$travel$lavaSwim(LivingEntity instance, float v, Vec3 vec3, Operation<Void> original) {
		v = LavaEffectsHelper.lavaSwim(instance, v);
		original.call(instance, v, vec3);
	}

}
