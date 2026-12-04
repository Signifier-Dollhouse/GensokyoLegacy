package dev.xkmc.gensokyolegacy.mixin;

import dev.xkmc.gensokyolegacy.event.DevilScrollEventHandlers;
import net.minecraft.world.entity.monster.Creeper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Creeper.class)
public abstract class CreeperMixin {

	@Inject(method = "explodeCreeper", at = @At("HEAD"), cancellable = true)
	private void gensokyolegacy$deferExplosionDuringKnockback(CallbackInfo ci) {
		if (DevilScrollEventHandlers.isAttackSuppressed((Creeper) (Object) this)) ci.cancel();
	}

}
