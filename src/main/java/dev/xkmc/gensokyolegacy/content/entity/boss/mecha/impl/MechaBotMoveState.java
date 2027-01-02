package dev.xkmc.gensokyolegacy.content.entity.boss.mecha.impl;

import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Transient movement memory: hover height hysteresis, the landing latch, melee retreat timer,
 * slam dive and dash direction. Not serialized; a reload starts from the defaults.
 */
public final class MechaBotMoveState {

	enum KeepMode {
		NONE, APPROACH, RETREAT
	}

	enum HeightMode {
		HOLD, RISE, FALL
	}

	KeepMode keepMode = KeepMode.NONE;
	HeightMode heightMode = HeightMode.HOLD;
	boolean landMode;
	int retreatTicks, retreatTotal;
	double hoverBase, slamFallSpeed;
	int slamPause;
	@Nullable
	Vec3 slamAim;
	@Nullable
	Vec3 dashDir;

}
