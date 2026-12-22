package dev.xkmc.gensokyolegacy.mixin.misc;

import dev.xkmc.gensokyolegacy.content.item.tool.MystiaFishingRodItem;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Makes hooks cast by the night sparrow's rod count down their lure wait faster, and plays a note
 * block pling when the rod is reeled in.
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

	@Inject(method = "retrieve", at = @At("RETURN"))
	private void gensokyolegacy$noteOnMystiaRetrieve(ItemStack stack, CallbackInfoReturnable<Integer> cir) {
		if (!(stack.getItem() instanceof MystiaFishingRodItem)) return;
		FishingHook hook = (FishingHook) (Object) this;
		if (hook.level().isClientSide) return;
		MystiaFishingRodItem.playRetrieve(hook.level(), hook.position());
	}

}
