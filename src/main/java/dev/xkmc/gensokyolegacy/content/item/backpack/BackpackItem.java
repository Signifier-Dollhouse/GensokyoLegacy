package dev.xkmc.gensokyolegacy.content.item.backpack;

/**
 * Marker for an item that keeps its contents in backpack saved data. A backpack can never hold
 * another backpack, or a stack of two would alias and nest the same storage.
 *
 * @see "doc/design/item/nitori_backpack.md"
 */
public interface BackpackItem {

}
