package dev.xkmc.gensokyolegacy.content.item.character;

import dev.xkmc.gensokyolegacy.content.client.model.FairyGarlandHatModel;
import dev.xkmc.gensokyolegacy.content.client.model.HatModel;
import dev.xkmc.gensokyolegacy.init.GensokyoLegacy;
import dev.xkmc.gensokyolegacy.init.registrate.GLEffects;
import dev.xkmc.l2library.base.effects.EffectUtil;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;
import org.jetbrains.annotations.Nullable;

import java.util.function.Consumer;

public class FairyGarlandItem extends TouhouHatItem {

	public FairyGarlandItem(Properties properties) {
		super(properties, 100);
	}

	@Override
	public void initializeClient(Consumer<IClientItemExtensions> consumer) {
		consumer.accept(new HatModel(FairyGarlandHatModel.FAIRY_GARLAND));
	}

	@Override
	public @Nullable String getArmorTexture(ItemStack stack, Entity entity, EquipmentSlot slot, String type) {
		return GensokyoLegacy.loc("textures/model/fairy_garland.png").toString();
	}

	@Override
	protected void tick(ItemStack stack, Level level, Player player) {
		if (level.getGameTime() % 100 == 0) {
			stack.hurtAndBreak(1, player, e -> e.broadcastBreakEvent(EquipmentSlot.HEAD));
			player.giveExperiencePoints(5);
			EffectUtil.refreshEffect(player, new MobEffectInstance(GLEffects.SPIRITUAL.get(), 200, 0, true, true),
					EffectUtil.AddReason.SELF, player);
			EffectUtil.refreshEffect(player, new MobEffectInstance(MobEffects.REGENERATION, 200, 0, true, true),
					EffectUtil.AddReason.SELF, player);
		}
		super.tick(stack, level, player);
	}

}
