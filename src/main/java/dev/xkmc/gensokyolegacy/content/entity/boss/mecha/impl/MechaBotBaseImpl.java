package dev.xkmc.gensokyolegacy.content.entity.boss.mecha.impl;

import dev.xkmc.gensokyolegacy.content.entity.boss.mecha.MechaBotEntity;
import net.minecraft.network.syncher.SynchedEntityData;

/**
 * Shared base for the mecha's impl facets: the typed self so every facet reaches the entity
 * without declaring its own cast. Named {@code asMecha()} to avoid clashing with
 * {@code DamageClampEntity#self()}.
 *
 * @see "doc/design/boss/mecha_bot.md"
 */
public interface MechaBotBaseImpl {

	default MechaBotEntity asMecha() {
		return (MechaBotEntity) this;
	}

	/**
	 * The vanilla synced data, redeclared here so defaults can read the accessors.
	 */
	SynchedEntityData entityData();

}
