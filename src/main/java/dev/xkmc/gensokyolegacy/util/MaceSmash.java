package dev.xkmc.gensokyolegacy.util;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.LevelEvent;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * The mace-smash dust burst, shared by the anchor's impacts and the scroll's knockback slams.
 */
public final class MaceSmash {

	private static final int PARTICLES = 750;
	private static final int SEARCH = 4;

	private MaceSmash() {
	}

	public static void at(Level level, BlockPos pos) {
		if (level instanceof ServerLevel sl)
			sl.levelEvent(null, LevelEvent.PARTICLES_SMASH_ATTACK, pos, PARTICLES);
	}

	public static boolean at(Level level, Vec3 vec) {
		BlockPos pos = supportBelow(level, vec);
		if (pos == null) return false;
		at(level, pos);
		return true;
	}

	@Nullable
	private static BlockPos supportBelow(Level level, Vec3 vec) {
		BlockPos pos = BlockPos.containing(vec).below();
		for (int i = 0; i < SEARCH && level.getBlockState(pos).isAir(); i++)
			pos = pos.below();
		return level.getBlockState(pos).isAir() ? null : pos;
	}

}
