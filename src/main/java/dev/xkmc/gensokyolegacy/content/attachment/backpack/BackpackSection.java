package dev.xkmc.gensokyolegacy.content.attachment.backpack;

/**
 * Fixed section sizes. An upgrade item never resizes a section.
 */
public enum BackpackSection {

	OPEN(54),
	SECURED(54),
	UPGRADE(9),
	DOLL(9),
	CONSUMABLE(27);

	public final int size;

	BackpackSection(int size) {
		this.size = size;
	}

}
