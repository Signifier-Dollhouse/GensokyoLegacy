package dev.xkmc.gensokyolegacy.content.attachment.backpack;

/**
 * Fixed section sizes. An upgrade item never resizes a section.
 */
public enum BackpackSection {

	OPEN(48),
	SECURED(54),
	UPGRADE(6),
	DOLL(8),
	CONSUMABLE(27);

	public final int size;

	BackpackSection(int size) {
		this.size = size;
	}

}
