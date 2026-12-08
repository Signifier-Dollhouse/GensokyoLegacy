package dev.xkmc.gensokyolegacy.content.item.tool;

import dev.xkmc.gensokyolegacy.content.entity.characters.fairy.PlainFairyEntity;
import dev.xkmc.gensokyolegacy.init.registrate.GLBrains;
import dev.xkmc.gensokyolegacy.init.registrate.GLSounds;
import dev.xkmc.gensokyolegacy.util.BrainUtils;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * A toy trumpet: hold the right button to blow. The note is retriggered for as long as the item is held,
 * at a pitch taken from how far up or down the player looks, and the notes stream out of the bell.
 * <p>
 * The bell position is computed from the player's eye and look direction rather than synced: it is drawn
 * on the client only, where the local look direction is the one that matters.
 */
public class ZunTrumpetItem extends Item {

	/**
	 * How long the sheet is: a quarter second. Retriggering it this often keeps the tone going without a gap.
	 */
	private static final int NOTE_TICKS = 5;
	/**
	 * Ticks between two puffs of notes at the bell.
	 */
	private static final int PUFF_INTERVAL = 3;
	/**
	 * Straight down is the bottom of the range, straight up the top - vanilla's note block range.
	 */
	private static final float MIN_PITCH = 0.5F, MAX_PITCH = 2.0F;
	/**
	 * How far the tune reaches, and how long a fairy keeps dancing after the last note she heard.
	 */
	private static final double ATTRACT_RANGE = 8.0;
	private static final int DANCE_TICKS = 40;

	public ZunTrumpetItem(Properties properties) {
		super(properties);
	}

	@Override
	public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
		player.startUsingItem(hand);
		return InteractionResultHolder.consume(player.getItemInHand(hand));
	}

	/**
	 * Held rather than timed: the blow lasts until the button is released.
	 */
	@Override
	public int getUseDuration(ItemStack stack, LivingEntity entity) {
		return 72000;
	}

	/**
	 * The bow pose rather than the horn's: both arms come up as if drawing, and the first-person pull eases
	 * in over the first second and holds while the button is down.
	 */
	@Override
	public UseAnim getUseAnimation(ItemStack stack) {
		return UseAnim.BOW;
	}

	@Override
	public void onUseTick(Level level, LivingEntity living, ItemStack stack, int remaining) {
		if (!(living instanceof Player player)) return;
		if (level.isClientSide) {
			if (remaining % PUFF_INTERVAL == 0) puff(level, player);
		} else if (remaining % NOTE_TICKS == 0) {
			play(level, player);
			if (level instanceof ServerLevel server) attract(server, player);
		}
	}

	private static void play(Level level, Player player) {
		level.playSound(null, player.getX(), player.getY(), player.getZ(),
				GLSounds.TRUMPET.get(), SoundSource.PLAYERS, 1.0F, pitchOf(player));
	}

	/**
	 * Leaves the player in {@link GLBrains#MEM_DANCE} on every plain fairy in earshot. The memory is what
	 * puts her in the dance activity, and it is refreshed per note, so the dance outlives one note and
	 * lapses shortly after the music stops.
	 */
	private static void attract(ServerLevel level, Player player) {
		for (var fairy : level.getEntitiesOfClass(PlainFairyEntity.class,
				player.getBoundingBox().inflate(ATTRACT_RANGE))) {
			if (fairy.distanceToSqr(player) > ATTRACT_RANGE * ATTRACT_RANGE) continue;
			BrainUtils.setForgettableMemory(fairy, GLBrains.MEM_DANCE.get(), player, DANCE_TICKS);
		}
	}

	/**
	 * Looking up raises the note, looking down lowers it.
	 */
	private static float pitchOf(Player player) {
		float t = Mth.clamp((90.0F - player.getXRot()) / 180.0F, 0.0F, 1.0F);
		return Mth.lerp(t, MIN_PITCH, MAX_PITCH);
	}

	private static void puff(Level level, Player player) {
		Vec3 look = player.getLookAngle();
		Vec3 bell = player.getEyePosition().add(look.scale(0.72)).add(0.0, -0.14, 0.0);
		var random = player.getRandom();
		level.addParticle(ParticleTypes.NOTE,
				bell.x + (random.nextDouble() - 0.5) * 0.1,
				bell.y + (random.nextDouble() - 0.5) * 0.1,
				bell.z + (random.nextDouble() - 0.5) * 0.1,
				random.nextInt(25) / 24.0, 0.0, 0.0);
	}

}
