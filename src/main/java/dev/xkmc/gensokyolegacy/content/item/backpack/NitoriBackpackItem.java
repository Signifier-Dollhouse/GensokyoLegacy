package dev.xkmc.gensokyolegacy.content.item.backpack;

import net.minecraft.core.Holder;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Equipable;
import net.minecraft.world.level.block.Block;

/**
 * The Nitori backpack: open and secured pages, and a worn chest/Curios supply source.
 *
 * @see "doc/design/item/nitori_backpack.md"
 */
public class NitoriBackpackItem extends AbstractBackpackItem implements Equipable {

	public NitoriBackpackItem(Block block, Properties props) {
		super(block, props, BackpackKind.NITORI);
	}

	@Override
	public EquipmentSlot getEquipmentSlot() {
		return EquipmentSlot.CHEST;
	}

	@Override
	public Holder<SoundEvent> getEquipSound() {
		return SoundEvents.ARMOR_EQUIP_LEATHER;
	}

}
