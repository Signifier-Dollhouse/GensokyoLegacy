package dev.xkmc.gensokyolegacy.mixin.cosmetic;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.xkmc.gensokyolegacy.content.item.devil.DevilScrollDash;
import net.minecraft.client.renderer.entity.layers.SpinAttackEffectLayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(SpinAttackEffectLayer.class)
public abstract class SpinAttackEffectLayerMixin {

	@WrapOperation(method = "render", require = 0, at = @At(value = "INVOKE",
			target = "Lnet/minecraft/world/entity/LivingEntity;isAutoSpinAttack()Z"))
	private boolean gensokyolegacy$scrollDashRings(LivingEntity entity, Operation<Boolean> original) {
		return original.call(entity) || entity instanceof Player player && DevilScrollDash.isDashing(player);
	}

}
