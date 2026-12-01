package dev.xkmc.gensokyolegacy.content.block.deco.donation;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.xkmc.gensokyolegacy.init.registrate.GLItems;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/**
 * Draws the coins an accepted insert drops: each appears half a block above the lid and falls flat
 * through it, so the lid hides the last of the fall and the coin seems to go into the box.
 */
public class DonationBoxRenderer implements BlockEntityRenderer<DonationBoxBlockEntity> {

    private static final float FROM_Y = 1.5F;
    private static final float TO_Y = 15 / 16F;

    public DonationBoxRenderer(BlockEntityRendererProvider.Context ctx) {
    }

    @Override
    public void render(DonationBoxBlockEntity be, float pt, PoseStack pose, MultiBufferSource buffer, int light, int overlay) {
        var level = be.getLevel();
        if (level == null) return;
        // every insert keeps its own start tick, so repeated clicks drop several coins at once
        float now = level.getGameTime() + pt;
        for (var drop : be.getDrops()) {
            float t = (now - drop.start()) / DonationBoxBlockEntity.DROP_DURATION;
            if (t < 0 || t >= 1) continue;
            // gravity: the coin hangs at the top, then drops into the lid
            float fall = t * t;
            pose.pushPose();
            pose.translate(0.5F + drop.offX(), Mth.lerp(fall, FROM_Y, TO_Y), 0.5F + drop.offZ());
            pose.scale(0.5F, 0.5F, 0.5F);
            ItemStack stack = new ItemStack(drop.coins() > 1 ? GLItems.COIN_STACK.get() : GLItems.COIN.get());
            Minecraft.getInstance().getItemRenderer().renderStatic(stack, ItemDisplayContext.FIXED, light, overlay, pose, buffer, level, 0);
            pose.popPose();
        }
    }

}
