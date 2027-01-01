package dev.xkmc.gensokyolegacy.content.client.model;

import dev.xkmc.gensokyolegacy.compat.curios.CuriosManager;
import dev.xkmc.gensokyolegacy.content.attachment.backpack.BackpackMechanicalArm;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.event.RenderHandEvent;

/**
 * Draws the wearer's mechanical arms in first person from the view-space mount behind the camera,
 * once per frame on whichever hand event fires first in the view-space pose stack.
 *
 * @see "doc/design/item/backpack_upgrades.md"
 */
public final class MechanicalArmFirstPersonRenderer {

	private static final MechanicalArmRenderer RENDERER = new MechanicalArmRenderer();
	private static boolean renderedThisFrame;

	private MechanicalArmFirstPersonRenderer() {
	}

	public static void beginFrame() {
		renderedThisFrame = false;
	}

	public static void onRenderHand(RenderHandEvent event) {
		if (renderedThisFrame) return;
		Minecraft mc = Minecraft.getInstance();
		LocalPlayer player = mc.player;
		if (player == null || mc.level == null) return;
		if (mc.getCameraEntity() != player) return;
		if (player.isInvisible() || player.isScoping()) return;
		ItemStack backpack = CuriosManager.getBackpack(player, true).orElse(null);
		if (backpack == null || BackpackMechanicalArm.installedMask(backpack) == 0) return;
		RENDERER.renderFirstPerson(event.getPoseStack(), event.getMultiBufferSource(),
				event.getPackedLight(), player, backpack, OverlayTexture.NO_OVERLAY,
				event.getPartialTick(), mc.gameRenderer.getMainCamera());
		renderedThisFrame = true;
	}

}
