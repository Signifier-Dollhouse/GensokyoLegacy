package dev.xkmc.gensokyolegacy.mixin.iris;

import dev.xkmc.gensokyolegacy.compat.iris.IrisShaderState;
import net.irisshaders.iris.config.IrisConfig;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Answers Iris's unknown-shader gate with true only while a gap shader is being applied, so Iris
 * binds its default target for that draw instead of masking the depth and colour writes.
 *
 * @see "doc/design/item/gap_portal.md"
 */
@Mixin(value = IrisConfig.class, remap = false)
public class MixinIrisConfig {

	@Inject(method = "shouldAllowUnknownShaders", at = @At("HEAD"), cancellable = true, require = 0)
	private void gl$allowCustomShader(CallbackInfoReturnable<Boolean> cir) {
		if (IrisShaderState.isCustomActive()) {
			cir.setReturnValue(true);
		}
	}

}
