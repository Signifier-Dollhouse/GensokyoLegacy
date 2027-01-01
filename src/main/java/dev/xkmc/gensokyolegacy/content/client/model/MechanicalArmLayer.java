package dev.xkmc.gensokyolegacy.content.client.model;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.xkmc.gensokyolegacy.compat.curios.CuriosManager;
import dev.xkmc.gensokyolegacy.content.attachment.backpack.BackpackMechanicalArm;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

/**
 * Draws up to four mechanical arms around a worn backpack from the packed arm-state component,
 * delegating the rig to {@link MechanicalArmRenderer}.
 *
 * @see "doc/design/item/backpack_upgrades.md"
 */
public class MechanicalArmLayer<T extends LivingEntity, M extends HumanoidModel<T>> extends RenderLayer<T, M> {

	private final MechanicalArmRenderer renderer = new MechanicalArmRenderer();

	public MechanicalArmLayer(RenderLayerParent<T, M> parent) {
		super(parent);
	}

	@Override
	public void render(PoseStack pose, MultiBufferSource buffer, int light, T entity, float limbSwing,
					   float limbSwingAmount, float partialTick, float ageInTicks, float netHeadYaw,
					   float headPitch) {
		ItemStack backpack = CuriosManager.getBackpack(entity, true).orElse(null);
		if (backpack == null) return;
		if (BackpackMechanicalArm.installedMask(backpack) == 0) return;
		if (entity.isInvisible() && !Minecraft.getInstance().shouldEntityAppearGlowing(entity)) return;
		renderer.renderThirdPerson(pose, buffer, light, entity, backpack,
				LivingEntityRenderer.getOverlayCoords(entity, 0), limbSwing, limbSwingAmount, partialTick,
				getParentModel().body);
	}

}
