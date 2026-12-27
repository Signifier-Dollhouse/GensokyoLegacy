package dev.xkmc.gensokyolegacy.init.registrate;

import dev.xkmc.gensokyolegacy.init.GensokyoLegacy;
import dev.xkmc.gensokyolegacy.compat.l2lib.SimpleEntry;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;

public class GLSounds {

	public static final SimpleEntry<SoundEvent> KOISHI_RING = reg("koishi_ring");

	/**
	 * The typewriter voice most characters speak in, and the fallback when no character is resolved.
	 */
	public static final SimpleEntry<SoundEvent> DIALOG_CHAT_REGULAR = reg("dialog_chat_regular");

	/**
	 * Two timbre variants of the same length as {@link #DIALOG_CHAT_REGULAR}, so they slot into the typewriter
	 * blip unchanged. A character picks its own through {@code YoukaiEntity#getDialogChatSound}.
	 */
	public static final SimpleEntry<SoundEvent> DIALOG_CHAT_YOUNG = reg("dialog_chat_young");

	public static final SimpleEntry<SoundEvent> DIALOG_CHAT_MATURE = reg("dialog_chat_mature");

	/**
	 * The generic strike voice, currently unused: {@link #DOLL_LANCE} and {@link #DOLL_SLAP} cover the two
	 * melee shapes a doll has today, and this stays the fallback for any weapon that arms one later.
	 */
	public static final SimpleEntry<SoundEvent> DOLL_ATTACK = reg("doll_attack");

	/**
	 * The lance charge's impact.
	 */
	public static final SimpleEntry<SoundEvent> DOLL_LANCE = reg("doll_lance");

	/**
	 * The bare-handed charge's impact.
	 */
	public static final SimpleEntry<SoundEvent> DOLL_SLAP = reg("doll_slap");

	public static final SimpleEntry<SoundEvent> DEVIL_SCROLL_PUNCH = reg("devil_scroll_punch");
	public static final SimpleEntry<SoundEvent> DEVIL_SCROLL_SMASH = reg("devil_scroll_smash");

	/**
	 * The toy trumpet's note, a quarter second long: {@code ZunTrumpetItem} retriggers it while the player
	 * holds the item, so the pitch can follow the look angle.
	 */
	public static final SimpleEntry<SoundEvent> TRUMPET = reg("trumpet");

	/**
	 * The water pistol's shot.
	 */
	public static final SimpleEntry<SoundEvent> GUN_SHOT = reg("gun_shot");

	private static SimpleEntry<SoundEvent> reg(String id) {
		ResourceLocation rl = GensokyoLegacy.loc(id);
		return new SimpleEntry<>(GensokyoLegacy.REGISTRATE.simple(id, Registries.SOUND_EVENT, () -> SoundEvent.createVariableRangeEvent(rl)));
	}

	public static void register() {
	}

}
