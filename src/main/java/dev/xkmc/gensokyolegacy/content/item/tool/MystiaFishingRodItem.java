package dev.xkmc.gensokyolegacy.content.item.tool;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.item.FishingRodItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.NoteBlock;
import net.minecraft.world.phys.Vec3;

/**
 * A fishing rod that only ever pulls up fish, and bites in half the time.
 *
 * @see "doc/design/item/mystia_fishing_rod.md"
 */
public class MystiaFishingRodItem extends FishingRodItem {

	private static final String FAST_BITE = "gensokyolegacy:mystia_fast_bite";
	private static final int FAST_BITE_TICKS = 1;

	public MystiaFishingRodItem(Item.Properties properties) {
		super(properties);
	}

	@Override
	public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
		boolean casting = player.fishing == null;
		InteractionResultHolder<ItemStack> result = super.use(level, player, hand);
		if (casting && player.fishing != null) {
			player.fishing.getPersistentData().putInt(FAST_BITE, FAST_BITE_TICKS);
		}
		return result;
	}

	/**
	 * Extra ticks a hook cast by this rod loses per tick while it still has a long wait, or 0 for a
	 * hook from any other rod.
	 */
	public static int fastBiteTicks(FishingHook hook) {
		return hook.getPersistentData().getInt(FAST_BITE);
	}

	/**
	 * A random note block pling at the hook when the reel is pulled in.
	 */
	public static void playRetrieve(Level level, Vec3 pos) {
		int note = level.getRandom().nextInt(25);
		level.playSound(null, pos.x, pos.y, pos.z, SoundEvents.NOTE_BLOCK_HARP.value(),
				SoundSource.PLAYERS, 1.0F, NoteBlock.getPitchFromNote(note));
		if (level instanceof ServerLevel server) {
			// the note particle reads its colour from the x speed, as the note block does
			server.sendParticles(ParticleTypes.NOTE, pos.x, pos.y, pos.z, 0, note / 24.0, 0.0, 0.0, 1.0);
		}
	}

}
