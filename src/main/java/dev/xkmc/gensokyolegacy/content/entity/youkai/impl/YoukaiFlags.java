package dev.xkmc.gensokyolegacy.content.entity.youkai.impl;

public enum YoukaiFlags {
	/**
	 * Append-only: the enum ordinal is the bit index in the synced flag
	 * bitfield, so new flags go last.
	 */
	CHARGING, FAINTED, POWERED, NONE, FED, GIFTED, FLYING, VISITING,
	/**
	 * Panicking. Synced rather than kept server-side because it is what she moves
	 * on, and the client has to agree with the server about how fast that is.
	 */
	FLEEING,
	/**
	 * At a party. Synced for the same reason as {@link #FLEEING} - it is what she
	 * moves on, and it decides where she is standing.
	 */
	PARTYING,
	/**
	 * Lying down in {@code GLBrains.NAP}. Synced because the pose is a client-side decision and the client
	 * cannot ask the brain, the same reason {@code isSleeping()} and {@code isPassenger()} are authoritative.
	 */
	NAPPING,
	/**
	 * In {@code Activity.PLAY}. Synced because the render layer draws her default item from it on the
	 * client, which cannot read the brain. It never touches an equipment slot.
	 */
	PLAYING,
	/**
	 * Standing at a trade menu. Synced because the shop loop is a client-side state.
	 */
	TRADING,
    /**
	 * Mystia is working at her grill. Synced because the work clip is a client-side state.
	 */
	HELPING,
	/**
	 * Mystia is on hired party duty, from the walk in to the walk out. Synced because the renderer
	 * keeps her work outfit on for the whole job, and the client cannot read the brain's
	 * {@code PARTY_HELPER} activity.
	 */
	CATERING,
	/**
	 * Mystia is at her own grill during her daily work activity. Synced because the work clip and
	 * the work outfit are client-side decisions.
	 */
	WORKING,
	/**
	 * Dancing to a nearby toy trumpet. Synced because the dance clip is a client-side decision, the
	 * same reason {@link #NAPPING} is.
	 */
	DANCING
}
