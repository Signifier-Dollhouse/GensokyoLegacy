package dev.xkmc.gensokyolegacy.mixin.foundational;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.xkmc.gensokyolegacy.content.entity.broom.BroomEntity;
import dev.xkmc.gensokyolegacy.content.item.devil.DevilScrollDash;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Player.class)
public abstract class PlayerMixin {

	@WrapOperation(method = "updatePlayerPose", require = 0, at = @At(value = "INVOKE",
			target = "Lnet/minecraft/world/entity/player/Player;isAutoSpinAttack()Z"))
	private boolean gensokyolegacy$scrollDashPose(Player player, Operation<Boolean> original) {
		return original.call(player) || DevilScrollDash.isDashing(player);
	}

	/**
	 * Sneak is the vanilla dismount, but the broom reads it as "descend" (see {@link BroomEntity}). Getting
	 * off is done by right-clicking instead, either the item or the broom itself.
	 */
	@Inject(at = @At("HEAD"), method = "wantsToStopRiding", cancellable = true)
	private void gensokyolegacy$noSneakDismountOnBroom(CallbackInfoReturnable<Boolean> cir) {
		if (((Player) (Object) this).getVehicle() instanceof BroomEntity) cir.setReturnValue(false);
	}

}
