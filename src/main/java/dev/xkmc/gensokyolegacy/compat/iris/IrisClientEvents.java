package dev.xkmc.gensokyolegacy.compat.iris;

import dev.xkmc.gensokyolegacy.content.block.functional.portal.GapFieldBaker;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.client.event.RenderGuiEvent;
import net.minecraftforge.event.level.LevelEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

/**
 * The bake lifecycle of the gap field. Registered from {@code GLClient.clientSetup} only when Iris is
 * loaded, so none of it runs without the mod.
 *
 * @see "doc/design/item/gap_portal.md"
 */
@OnlyIn(Dist.CLIENT)
public class IrisClientEvents {

	@SubscribeEvent
	public static void onRenderGui(RenderGuiEvent.Pre event) {
		GapFieldBaker.onRenderGui();
	}

	@SubscribeEvent
	public static void onLevelUnload(LevelEvent.Unload event) {
		// the target is window-sized, so release it with the world that could have used it
		if (event.getLevel().isClientSide()) GapFieldBaker.reset();
	}

}
