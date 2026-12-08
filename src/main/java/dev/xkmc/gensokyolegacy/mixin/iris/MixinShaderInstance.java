package dev.xkmc.gensokyolegacy.mixin.iris;

import dev.xkmc.gensokyolegacy.compat.iris.IrisShaderState;
import net.minecraft.client.renderer.ShaderInstance;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Opens the unknown-shader window around the gap shaders only. The added handler names are what
 * {@code IrisCompat} probes for, so a failed injection keeps the baked fallback.
 *
 * @see "doc/design/item/gap_portal.md"
 */
@Mixin(ShaderInstance.class)
public abstract class MixinShaderInstance {

	@Inject(method = "apply", at = @At("HEAD"))
	private void gl$beginCustom(CallbackInfo ci) {
		IrisShaderState.setCustomActive(IrisShaderState.isCustom((ShaderInstance) (Object) this));
	}

	@Inject(method = "clear", at = @At("RETURN"))
	private void gl$endCustom(CallbackInfo ci) {
		if (IrisShaderState.isCustom((ShaderInstance) (Object) this)) {
			IrisShaderState.setCustomActive(false);
		}
	}

}
