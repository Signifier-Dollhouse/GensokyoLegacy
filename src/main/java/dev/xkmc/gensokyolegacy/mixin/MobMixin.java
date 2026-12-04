package dev.xkmc.gensokyolegacy.mixin;

import dev.xkmc.gensokyolegacy.event.DevilScrollEventHandlers;
import net.minecraft.world.entity.Mob;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Mob.class)
public abstract class MobMixin {

	@Inject(method = "serverAiStep", at = @At("HEAD"), cancellable = true)
	private void gensokyolegacy$pauseAiDuringKnockback(CallbackInfo ci) {
		Mob self = (Mob) (Object) this;
		if (!DevilScrollEventHandlers.isAttackSuppressed(self)) return;
		self.setXxa(0);
		self.setYya(0);
		self.setZza(0);
		self.setJumping(false);
		ci.cancel();
	}

}
