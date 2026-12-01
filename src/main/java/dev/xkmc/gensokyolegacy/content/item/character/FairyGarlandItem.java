package dev.xkmc.gensokyolegacy.content.item.character;

import dev.xkmc.gensokyolegacy.init.GensokyoLegacy;
import dev.xkmc.gensokyolegacy.init.registrate.GLEffects;
import dev.xkmc.l2core.base.effects.EffectUtil;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

public class FairyGarlandItem extends TouhouHatItem {
    public FairyGarlandItem(Properties properties) {
        super(properties.durability(100));
    }

    @Override
    public @Nullable ResourceLocation getArmorTexture(ItemStack stack, Entity entity, EquipmentSlot slot, ArmorMaterial.Layer layer, boolean innerModel) {
        return GensokyoLegacy.loc("textures/model/fairy_garland.png");
    }

    @Override
    protected void tick(ItemStack stack, Level level, Player player) {
        if (level.getGameTime() % 4 == 0) {
            stack.hurtAndBreak(1, player, EquipmentSlot.HEAD);
            player.giveExperiencePoints(5);
            EffectUtil.refreshEffect(player, new MobEffectInstance(GLEffects.SPIRITUAL,40,0, true, true),player);
            EffectUtil.refreshEffect(player, new MobEffectInstance(MobEffects.REGENERATION,40,0, true, true),player);
        }
        super.tick(stack, level, player);
    }
}
