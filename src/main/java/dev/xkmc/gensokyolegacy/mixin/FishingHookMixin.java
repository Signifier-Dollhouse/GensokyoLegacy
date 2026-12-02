package dev.xkmc.gensokyolegacy.mixin;

import dev.xkmc.gensokyolegacy.content.item.tool.MystiaFishingRodItem;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.projectile.FishingHook;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Makes hooks cast by the night sparrow's rod count down their lure wait faster.
 *
 * @see "doc/design/item/mystia_fishing_rod.md"
 */
@Mixin(FishingHook.class)
public class FishingHookMixin {

	@Shadow
	private int timeUntilLured;

	@Inject(method = "catchingFish", at = @At("HEAD"))
	private void gensokyolegacy$speedUpMystiaWait(BlockPos pos, CallbackInfo ci) {
		FishingHook hook = (FishingHook) (Object) this;
		if (timeUntilLured > 20) {
			timeUntilLured -= MystiaFishingRodItem.fastBiteTicks(hook);
		}
	}

}
